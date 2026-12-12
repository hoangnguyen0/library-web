package lib.desktop;

import lib.core.*;
import lib.core.Models.*;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.time.LocalDate;
import java.util.*;
import java.util.List;

/**
 * Tab "Lập phiếu mượn": (1) nhập/quét mã thẻ độc giả hoặc đăng ký thẻ mới, (2) chọn nhiều bản sao sách in
 * (không cho chọn bản sao đang được mượn) và/hoặc cấp quyền tài liệu số có thời hạn, (3) tự tính ngày hẹn trả, phí mượn, đặt cọc,
 * (4) xác nhận: lưu phiếu trong một giao dịch và cập nhật bản sao sang "Đang được mượn", rồi mở phiếu để in.
 */
public class BorrowPanel extends JPanel {
    /** Một mục trong giỏ mượn. kind: IN (bản sao) hoặc SO (quyền tài liệu số). */
    private record Item(String kind, int docId, String title, int copyId, String barcode, LocalDate due, long fee, long deposit) { }

    private final Account user;
    private final Window owner;
    private final Runnable onDone;
    private Reader reader;

    private final JTextField txtCard = new JTextField(14), txtBarcode = new JTextField(14), txtQ = new JTextField(16);
    private final JLabel lblReader = new JLabel("Chưa chọn độc giả.");
    private final DefaultTableModel mDoc = Ui.model("Mã", "Tên tài liệu", "Tác giả", "Hình thức", "Khả dụng");
    private final JTable tDoc = Ui.table(mDoc);
    private List<Map<String, Object>> docs = new ArrayList<>();
    private final DefaultTableModel mCopy = Ui.model("Mã BS", "Mã vạch", "Kệ", "Ngăn", "Tình trạng", "Lưu thông");
    private final JTable tCopy = Ui.table(mCopy);
    private List<Map<String, Object>> copies = new ArrayList<>();
    private final DefaultTableModel mCart = Ui.model("Loại", "Tài liệu", "Mã vạch", "Hẹn trả", "Phí", "Đặt cọc");
    private final JTable tCart = Ui.table(mCart);
    private final List<Item> cart = new ArrayList<>();
    private final JLabel lblTotal = new JLabel(" ");
    private final JButton btnDigital = new JButton("🔓 Cấp quyền đọc tài liệu số");

    public BorrowPanel(Account user, Window owner, Runnable onDone) {
        this.user = user; this.owner = owner; this.onDone = onDone;
        setLayout(new BorderLayout(10, 10));
        setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        add(buildReaderBar(), BorderLayout.NORTH);
        add(buildPicker(), BorderLayout.CENTER);
        add(buildCart(), BorderLayout.EAST);
    }

    /* ======================= ĐỘC GIẢ ======================= */
    private JComponent buildReaderBar() {
        txtCard.putClientProperty("JTextField.placeholderText", "Quét/nhập mã thẻ hoặc SĐT");
        JButton find = Ui.primary("Tìm độc giả"), pick = new JButton("Chọn từ DS"), reg = new JButton("➕ Đăng ký thẻ mới");
        JPanel in = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        in.add(new JLabel("Mã thẻ độc giả:")); in.add(txtCard); in.add(find); in.add(pick); in.add(reg);
        lblReader.setBorder(BorderFactory.createEmptyBorder(2, 10, 6, 10));
        JPanel p = new JPanel(new BorderLayout()); p.setBorder(BorderFactory.createTitledBorder("Độc giả"));
        p.add(in, BorderLayout.NORTH); p.add(lblReader, BorderLayout.CENTER);
        find.addActionListener(e -> findReader()); txtCard.addActionListener(e -> findReader());
        pick.addActionListener(e -> pickReader()); reg.addActionListener(e -> registerReader());
        return p;
    }

    private void findReader() {
        String key = txtCard.getText().trim();
        if (key.isEmpty()) { Ui.warn(this, "Hãy nhập hoặc quét mã thẻ độc giả (hoặc số điện thoại)."); return; }
        try {
            Reader r = ReaderDao.findByCardOrPhone(key);
            if (r == null) { reader = null; showReader(); Ui.warn(this, "Không tìm thấy độc giả «" + key + "». Có thể đăng ký thẻ mới."); return; }
            setReader(r);
        } catch (RuntimeException ex) { Ui.fail(this, ex); }
    }

    private void setReader(Reader r) { reader = r; txtCard.setText(r.cardNo()); cart.clear(); refreshCart(); showReader(); loadCopies(); }

    /** Hiển thị thông tin thẻ: mã, họ tên, SĐT, trạng thái thẻ, hạn mức mượn tối đa và còn lại. */
    private void showReader() {
        if (reader == null) { lblReader.setText("Chưa chọn độc giả."); return; }
        int[] q = ReaderDao.quota(reader);
        String err = reader.cardError();
        lblReader.setText("<html><b>" + Fmt.esc(reader.name()) + "</b> (" + reader.cardNo() + ") · " + Fmt.esc(reader.phone()) + " · " + reader.type()
                + " · Hạn thẻ " + Fmt.date(reader.expiry()) + " · Trạng thái: <b style='color:" + (err == null ? "#16A34A" : "#DC2626") + "'>" + (err == null ? "Hoạt động" : Fmt.esc(err)) + "</b>"
                + "<br>Hạn mức mượn tối đa: sách in <b>" + q[0] + "/" + q[1] + "</b> · tài liệu số <b>" + q[2] + "/" + q[3] + "</b></html>");
    }

    private void pickReader() {
        JTextField kw = new JTextField(); kw.putClientProperty("JTextField.placeholderText", "Tên / mã thẻ / SĐT, nhấn Enter...");
        DefaultTableModel m = Ui.model("Mã thẻ", "Họ tên", "SĐT", "Loại", "Hết hạn", "Trạng thái");
        JTable t = Ui.table(m);
        List<Map<String, Object>> cur = new ArrayList<>();
        Runnable load = () -> { m.setRowCount(0); cur.clear(); cur.addAll(ReaderDao.search(kw.getText().trim()));
            for (Map<String, Object> r : cur) m.addRow(new Object[]{r.get("cardNo"), r.get("name"), r.get("phone"), r.get("type"), Fmt.date(r.get("expiry")), r.get("status")}); };
        kw.addActionListener(e -> load.run()); load.run();
        JPanel p = new JPanel(new BorderLayout(4, 4)); p.add(kw, BorderLayout.NORTH); p.add(new JScrollPane(t), BorderLayout.CENTER); p.setPreferredSize(new Dimension(640, 340));
        if (JOptionPane.showConfirmDialog(this, p, "Chọn độc giả", JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE) == JOptionPane.OK_OPTION && t.getSelectedRow() >= 0)
            setReader(ReaderDao.findByCard(m.getValueAt(t.getSelectedRow(), 0).toString()));
    }

    /** Đăng ký thẻ độc giả mới ngay tại quầy (hiệu lực 1 năm, mật khẩu cổng độc giả mặc định 123456). */
    private void registerReader() {
        JTextField name = new JTextField(), phone = new JTextField(), email = new JTextField();
        JComboBox<String> type = new JComboBox<>(new String[]{"Sinh viên", "Giảng viên", "Bạn đọc tự do"});
        JPanel p = new JPanel(new GridBagLayout());
        Ui.addRow(p, 0, "Họ tên:", name); Ui.addRow(p, 1, "Số điện thoại:", phone); Ui.addRow(p, 2, "Email:", email); Ui.addRow(p, 3, "Loại độc giả:", type);
        if (JOptionPane.showConfirmDialog(this, p, "Đăng ký thẻ độc giả mới", JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE) != JOptionPane.OK_OPTION) return;
        try {
            Reader r = ReaderDao.register(name.getText(), phone.getText().trim(), email.getText().trim(), (String) type.getSelectedItem());
            setReader(r);
            Ui.info(this, "Đã cấp thẻ " + r.cardNo() + " cho " + r.name() + " (hết hạn " + Fmt.date(r.expiry()) + ").");
        } catch (RuntimeException ex) { Ui.fail(this, ex); }
    }

    /* ======================= CHỌN TÀI LIỆU ======================= */
    private JComponent buildPicker() {
        txtQ.putClientProperty("JTextField.placeholderText", "🔍 Tên/tác giả/ISBN");
        JButton find = Ui.primary("Tìm");
        txtBarcode.putClientProperty("JTextField.placeholderText", "Quét mã vạch");
        JButton addCode = new JButton("Thêm theo mã vạch");
        JPanel bar = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        bar.add(txtQ); bar.add(find); bar.add(new JLabel("   hoặc")); bar.add(txtBarcode); bar.add(addCode);

        JScrollPane spDoc = new JScrollPane(tDoc); spDoc.setBorder(BorderFactory.createTitledBorder("Tài liệu"));
        tCopy.setSelectionMode(ListSelectionModel.MULTIPLE_INTERVAL_SELECTION);
        JScrollPane spCopy = new JScrollPane(tCopy); spCopy.setBorder(BorderFactory.createTitledBorder("Bản sao có thể mượn (chọn một hoặc nhiều)"));
        JButton addCopies = Ui.primary("➕ Thêm bản sao đã chọn vào phiếu");
        JPanel acts = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4)); acts.add(addCopies); acts.add(btnDigital);
        JPanel lower = new JPanel(new BorderLayout()); lower.add(spCopy, BorderLayout.CENTER); lower.add(acts, BorderLayout.SOUTH);
        JSplitPane split = new JSplitPane(JSplitPane.VERTICAL_SPLIT, spDoc, lower); split.setResizeWeight(0.5); split.setBorder(null);

        JPanel p = new JPanel(new BorderLayout(0, 6)); p.add(bar, BorderLayout.NORTH); p.add(split, BorderLayout.CENTER);
        find.addActionListener(e -> loadDocs()); txtQ.addActionListener(e -> loadDocs());
        addCode.addActionListener(e -> addByBarcode()); txtBarcode.addActionListener(e -> addByBarcode());
        addCopies.addActionListener(e -> addSelectedCopies());
        btnDigital.addActionListener(e -> addDigital());
        tDoc.getSelectionModel().addListSelectionListener(e -> { if (!e.getValueIsAdjusting()) loadCopies(); });
        loadDocs();
        return p;
    }

    private void loadDocs() {
        try {
            docs = DocDao.search(new DocDao.Filter(txtQ.getText().trim(), "", null, null, null, false, true), 1, 300).items();
            mDoc.setRowCount(0);
            for (Map<String, Object> d : docs) mDoc.addRow(new Object[]{d.get("id"), d.get("title"), d.get("author"), d.get("format"), Fmt.i(d.get("available")) + "/" + Fmt.i(d.get("totalCopies"))});
            loadCopies();
        } catch (RuntimeException ex) { Ui.fail(this, ex); }
    }

    private Map<String, Object> selectedDoc() { int r = tDoc.getSelectedRow(); return r >= 0 && r < docs.size() ? docs.get(r) : null; }

    /** Nạp các bản sao CHỌN ĐƯỢC của tài liệu đang chọn: chỉ "Sẵn sàng", hoặc đang giữ riêng cho độc giả này. */
    private void loadCopies() {
        mCopy.setRowCount(0); copies = new ArrayList<>();
        Map<String, Object> d = selectedDoc();
        btnDigital.setEnabled(d != null && Fmt.i(d.get("hasFile")) == 1);
        if (d == null) return;
        copies = DocDao.copiesForBorrow(Fmt.i(d.get("id")), reader == null ? 0 : reader.id());
        for (Map<String, Object> c : copies) mCopy.addRow(new Object[]{c.get("id"), c.get("barcode"), c.get("shelf") + " - " + c.get("area"), c.get("slot"), c.get("condition"), c.get("status")});
    }

    private boolean needReader() {
        if (reader == null) { Ui.warn(this, "Vui lòng chọn độc giả trước."); return true; }
        if (reader.cardError() != null) { Ui.warn(this, reader.cardError()); return true; }
        return false;
    }

    private void addSelectedCopies() {
        if (needReader()) return;
        int[] rows = tCopy.getSelectedRows();
        if (rows.length == 0) { Ui.warn(this, "Hãy chọn ít nhất một bản sao."); return; }
        for (int r : rows) addCopy(copies.get(r));
        refreshCart();
    }

    /** Thêm bản sao vào giỏ (chặn trùng trong giỏ). Hẹn trả/phí tính theo chính sách của loại độc giả. */
    private void addCopy(Map<String, Object> c) {
        int id = Fmt.i(c.get("id"));
        if (cart.stream().anyMatch(i -> i.copyId() == id)) return;
        Policy p = PolicyDao.find(reader.type(), K.PRINT);
        cart.add(new Item("IN", Fmt.i(c.get("docId")), Fmt.s(c.get("title")), id, Fmt.s(c.get("barcode")), LocalDate.now().plusDays(p.days()), p.fee(), p.deposit()));
    }

    private void addByBarcode() {
        if (needReader()) return;
        String code = txtBarcode.getText().trim();
        if (code.isEmpty()) return;
        Map<String, Object> c = DocDao.copyByBarcode(code);
        if (c == null) { Ui.warn(this, "Không có bản sao nào với mã vạch «" + code + "»."); return; }
        boolean ok = DocDao.copiesForBorrow(Fmt.i(c.get("docId")), reader.id()).stream().anyMatch(x -> Fmt.i(x.get("id")) == Fmt.i(c.get("id")));
        if (!ok) { Ui.warn(this, "Bản sao «" + code + "» đang ở trạng thái «" + c.get("status") + "» nên không thể lập phiếu mượn."); return; }
        addCopy(c); refreshCart(); txtBarcode.setText("");
    }

    private void addDigital() {
        if (needReader()) return;
        Map<String, Object> d = selectedDoc();
        if (d == null) return;
        int docId = Fmt.i(d.get("id"));
        if (cart.stream().anyMatch(i -> i.kind().equals("SO") && i.docId() == docId)) return;
        Policy p = PolicyDao.find(reader.type(), K.DIGITAL);
        cart.add(new Item("SO", docId, Fmt.s(d.get("title")), 0, "(tài liệu số)", LocalDate.now().plusDays(p.days()),
                p.fee() + (Boolean.TRUE.equals(d.get("premium")) ? p.premiumFee() : 0), 0));
        refreshCart();
    }

    /* ======================= GIỎ MƯỢN & XÁC NHẬN ======================= */
    private JComponent buildCart() {
        JScrollPane sp = new JScrollPane(tCart); sp.setBorder(BorderFactory.createTitledBorder("Danh sách mượn"));
        JButton remove = new JButton("Bỏ mục chọn"), clear = new JButton("Xóa hết");
        JButton confirm = Ui.primary("✔  XÁC NHẬN LẬP PHIẾU MƯỢN"); confirm.setFont(confirm.getFont().deriveFont(Font.BOLD, 15f)); confirm.setPreferredSize(new Dimension(100, 46));
        lblTotal.setFont(lblTotal.getFont().deriveFont(Font.BOLD, 14f));
        JPanel row = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4)); row.add(remove); row.add(clear);
        JPanel south = new JPanel(new BorderLayout(0, 6)); south.add(row, BorderLayout.NORTH); south.add(lblTotal, BorderLayout.CENTER); south.add(confirm, BorderLayout.SOUTH);
        JPanel p = new JPanel(new BorderLayout(0, 6)); p.setPreferredSize(new Dimension(520, 100)); p.add(sp, BorderLayout.CENTER); p.add(south, BorderLayout.SOUTH);
        remove.addActionListener(e -> { int r = tCart.getSelectedRow(); if (r >= 0) { cart.remove(r); refreshCart(); } });
        clear.addActionListener(e -> { cart.clear(); refreshCart(); });
        confirm.addActionListener(e -> confirmBorrow());
        refreshCart();
        return p;
    }

    private void refreshCart() {
        mCart.setRowCount(0);
        long fee = 0, dep = 0;
        for (Item i : cart) {
            mCart.addRow(new Object[]{i.kind().equals("IN") ? "Sách in" : "Tài liệu số", i.title(), i.barcode(), Fmt.date(i.due()), Fmt.money(i.fee()), Fmt.money(i.deposit())});
            fee += i.fee(); dep += i.deposit();
        }
        lblTotal.setText("<html>Số mục: <b>" + cart.size() + "</b> · Phí mượn: <b>" + Fmt.money(fee) + "</b> · Đặt cọc: <b>" + Fmt.money(dep) + "</b> (hoàn lại khi trả nguyên vẹn)</html>");
    }

    private void confirmBorrow() {
        if (needReader()) return;
        if (cart.isEmpty()) { Ui.warn(this, "Chưa có tài liệu nào trong phiếu mượn."); return; }
        if (!Ui.confirm(this, "Lập phiếu mượn gồm " + cart.size() + " mục cho độc giả " + reader.name() + "?")) return;
        List<Integer> copyIds = new ArrayList<>(), docIds = new ArrayList<>();
        for (Item i : cart) { if (i.kind().equals("IN")) copyIds.add(i.copyId()); else docIds.add(i.docId()); }
        try {
            int slip = LoanService.borrow(reader.id(), user.id(), copyIds, docIds);        // một giao dịch: lưu phiếu + cập nhật trạng thái bản sao
            cart.clear(); refreshCart();
            reader = ReaderDao.findById(reader.id()); showReader(); loadDocs();
            if (onDone != null) onDone.run();
            new ReceiptDialog(owner, Receipts.build("PHIẾU MƯỢN", LoanService.slip(slip), null, user.name())).setVisible(true);
        } catch (RuntimeException ex) { Ui.fail(this, ex); loadCopies(); }
    }
}

package lib.desktop;

import lib.core.DocDao;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Tab "Tra cứu tài liệu": danh sách đầu tài liệu (tìm theo tên, tác giả, ISBN/ISSN hoặc thể loại), chi tiết kèm thông tin tệp số,
 * và bên dưới là các bản sao vật lý của tài liệu đang chọn với vị trí kệ, tình trạng vật lý và trạng thái lưu thông.
 */
public class DocPanel extends JPanel {
    private final JTextField txtQ = new JTextField(28);
    private final JComboBox<String> cboGenre = new JComboBox<>();
    private final List<Integer> genreIds = new ArrayList<>();
    private final DefaultTableModel mDoc = Ui.model("Mã", "Tên tài liệu", "Loại tài liệu", "Thể loại", "Tác giả", "Nhà xuất bản", "Năm", "Bản sao khả dụng");
    private final JTable tDoc = Ui.table(mDoc);
    private List<Map<String, Object>> docs = new ArrayList<>();
    private final JLabel lblDetail = new JLabel();
    private final DefaultTableModel mCopy = Ui.model("Mã vạch", "Khu vực", "Kệ sách", "Ngăn kệ", "Tình trạng vật lý", "Lưu thông");
    private final JTable tCopy = Ui.table(mCopy);
    private final JTextField txtBarcode = new JTextField(16);

    public DocPanel() {
        setLayout(new BorderLayout(10, 10));
        setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));

        // --- Thanh tìm kiếm ---
        txtQ.putClientProperty("JTextField.placeholderText", "🔍 Tên tài liệu, tác giả, ISBN/ISSN, thể loại...");
        JButton find = Ui.primary("Tìm kiếm"), all = new JButton("Hiện tất cả");
        cboGenre.addItem("Mọi thể loại"); genreIds.add(null);
        for (Map<String, Object> g : DocDao.genres()) { cboGenre.addItem(Fmt.s(g.get("name"))); genreIds.add(Fmt.i(g.get("id"))); }
        JPanel north = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        north.add(txtQ); north.add(cboGenre); north.add(find); north.add(all);
        add(north, BorderLayout.NORTH);

        // --- Phần trên: bảng tài liệu + chi tiết ---
        lblDetail.setVerticalAlignment(SwingConstants.TOP);
        JScrollPane spDetail = new JScrollPane(lblDetail); spDetail.setBorder(BorderFactory.createTitledBorder("Chi tiết tài liệu"));
        spDetail.setPreferredSize(new Dimension(380, 100));
        JPanel top = new JPanel(new BorderLayout(10, 0));
        top.add(new JScrollPane(tDoc), BorderLayout.CENTER); top.add(spDetail, BorderLayout.EAST);

        // --- Phần dưới: bản sao + quét mã vạch ---
        JButton scan = new JButton("Tra mã vạch");
        txtBarcode.putClientProperty("JTextField.placeholderText", "Quét/nhập mã vạch");
        JPanel scanBar = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        scanBar.add(new JLabel("Tra cứu nhanh theo mã vạch:")); scanBar.add(txtBarcode); scanBar.add(scan);
        JPanel bottom = new JPanel(new BorderLayout());
        bottom.setBorder(BorderFactory.createTitledBorder("Bản sao vật lý & vị trí kệ của tài liệu đang chọn"));
        bottom.add(new JScrollPane(tCopy), BorderLayout.CENTER); bottom.add(scanBar, BorderLayout.SOUTH);

        JSplitPane split = new JSplitPane(JSplitPane.VERTICAL_SPLIT, top, bottom);
        split.setResizeWeight(0.55); split.setBorder(null);
        add(split, BorderLayout.CENTER);

        find.addActionListener(e -> load()); txtQ.addActionListener(e -> load());
        cboGenre.addActionListener(e -> load());
        all.addActionListener(e -> { txtQ.setText(""); cboGenre.setSelectedIndex(0); load(); });
        scan.addActionListener(e -> lookupBarcode()); txtBarcode.addActionListener(e -> lookupBarcode());
        tDoc.getSelectionModel().addListSelectionListener(e -> { if (!e.getValueIsAdjusting()) showDetail(); });
        load();
    }

    private void load() {
        try {
            Integer genre = genreIds.get(Math.max(0, cboGenre.getSelectedIndex()));
            docs = DocDao.search(new DocDao.Filter(txtQ.getText().trim(), "", null, genre, null, false, true), 1, 500).items();
            mDoc.setRowCount(0);
            for (Map<String, Object> d : docs)
                mDoc.addRow(new Object[]{d.get("id"), d.get("title"), d.get("type"), d.get("genre"), d.get("author"), d.get("publisher"), d.get("year"),
                        "Sách in".equals(d.get("format")) || "Cả hai".equals(d.get("format")) ? Fmt.i(d.get("available")) + " / " + Fmt.i(d.get("totalCopies")) : "—"});
            if (!docs.isEmpty()) tDoc.setRowSelectionInterval(0, 0); else showDetail();
        } catch (RuntimeException ex) { Ui.fail(this, ex); }
    }

    /** Hiển thị chi tiết + xem trước thông tin tệp số (định dạng, dung lượng, trạng thái bản quyền) và nạp bản sao. */
    private void showDetail() {
        int r = tDoc.getSelectedRow();
        mCopy.setRowCount(0);
        if (r < 0 || r >= docs.size()) { lblDetail.setText(""); return; }
        Map<String, Object> d = docs.get(r);
        StringBuilder h = new StringBuilder("<html><body style='width:330px'><h3 style='margin:0'>" + Fmt.esc(Fmt.s(d.get("title"))) + "</h3>");
        h.append("<p style='margin:4px 0'><b>").append(Fmt.esc(Fmt.s(d.get("author")))).append("</b> · ").append(Fmt.esc(Fmt.s(d.get("publisher")))).append(" · ").append(Fmt.s(d.get("year"))).append("</p>");
        h.append(row("ISBN/ISSN", Fmt.s(d.get("isbn")))).append(row("Thể loại", Fmt.s(d.get("genre")))).append(row("Ngôn ngữ", Fmt.s(d.get("language"))))
         .append(row("Hình thức", Fmt.s(d.get("format")))).append(row("Giá bìa", Fmt.money(d.get("price"))));
        if (Fmt.i(d.get("hasFile")) == 1) {
            h.append("<hr><b>📄 Tệp số</b><br>").append(row("Định dạng", Fmt.s(d.get("fileType")))).append(row("Dung lượng", Fmt.s(d.get("fileSize")) + " KB"))
             .append(row("Bản quyền", Fmt.s(d.get("copyright"))))
             .append(row("Truy cập", switch (Fmt.s(d.get("accessMode"))) { case "MIEN_PHI" -> "Miễn phí"; case "DANG_NHAP" -> "Yêu cầu đăng nhập";
                 default -> "Giới hạn " + Fmt.s(d.get("concurrentLimit")) + " người đọc đồng thời"; }))
             .append(Boolean.TRUE.equals(d.get("premium")) ? "<i>Tài liệu cao cấp (có phí đọc/tải)</i><br>" : "");
        }
        h.append("<p><b>Mô tả:</b><br>").append(Fmt.esc(Fmt.s(d.get("description")))).append("</p></body></html>");
        lblDetail.setText(h.toString());
        for (Map<String, Object> c : DocDao.copies(Fmt.i(d.get("id"))))
            mCopy.addRow(new Object[]{c.get("barcode"), c.get("area"), c.get("shelf"), c.get("slot"), c.get("condition"), c.get("status")});
    }

    private static String row(String k, String v) { return "<b>" + k + ":</b> " + Fmt.esc(v) + "<br>"; }

    private void lookupBarcode() {
        String code = txtBarcode.getText().trim();
        if (code.isEmpty()) return;
        Map<String, Object> c = DocDao.copyByBarcode(code);
        if (c == null) { Ui.warn(this, "Không tìm thấy bản sao có mã vạch «" + code + "»."); return; }
        Ui.info(this, "Mã vạch: " + c.get("barcode") + "\nTài liệu: " + c.get("title") + "\nVị trí: " + c.get("area") + " - " + c.get("shelf") + " - " + c.get("slot")
                + "\nTình trạng vật lý: " + c.get("condition") + "\nTrạng thái lưu thông: " + c.get("status"));
        txtBarcode.setText("");
    }
}

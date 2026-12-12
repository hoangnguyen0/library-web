package lib.desktop;

import lib.core.*;
import lib.core.Models.*;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.*;
import java.util.List;

/**
 * Tab "Trả & Gia hạn": tra cứu mục đang mượn theo Mã phiếu hoặc Mã độc giả; ghi nhận trả từng cuốn hoặc toàn bộ phiếu,
 * kiểm tra tình trạng khi trả; tự tính tiền phạt quá hạn (số ngày trễ x đơn giá phạt) và bồi thường hư hỏng/mất;
 * gia hạn nếu chưa quá hạn và chưa có người đặt trước; sau khi trả bản sao về "Sẵn sàng cho mượn".
 */
public class ReturnPanel extends JPanel {
    private static final int COL_COND = 8;
    private final Account user;
    private final Window owner;
    private final Runnable onDone;
    private final JComboBox<String> cboBy = new JComboBox<>(new String[]{"Mã phiếu mượn", "Mã thẻ / SĐT độc giả"});
    private final JTextField txtKey = new JTextField(16);
    private final JLabel lblInfo = new JLabel(" ");
    private final DefaultTableModel model = new DefaultTableModel(new String[]{"Phiếu", "Tài liệu", "Loại", "Mã vạch", "Hẹn trả", "Trễ (ngày)", "Phạt dự kiến", "Gia hạn", "Tình trạng khi trả"}, 0) {
        @Override public boolean isCellEditable(int r, int c) { return c == COL_COND && "Sách in".equals(getValueAt(r, 2)); }   // chỉ sách in mới chọn tình trạng khi trả
    };
    private final JTable table = Ui.table(model);
    private List<Map<String, Object>> lines = new ArrayList<>();
    private Reader lastReader;

    public ReturnPanel(Account user, Window owner, Runnable onDone) {
        this.user = user; this.owner = owner; this.onDone = onDone;
        setLayout(new BorderLayout(10, 10));
        setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));

        txtKey.putClientProperty("JTextField.placeholderText", "Nhập hoặc quét mã...");
        JButton find = Ui.primary("Tìm");
        JPanel north = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        north.add(new JLabel("Tra cứu theo:")); north.add(cboBy); north.add(txtKey); north.add(find);
        JPanel head = new JPanel(new BorderLayout()); head.add(north, BorderLayout.NORTH); head.add(lblInfo, BorderLayout.CENTER);
        add(head, BorderLayout.NORTH);

        table.setSelectionMode(ListSelectionModel.MULTIPLE_INTERVAL_SELECTION);
        JComboBox<String> cond = new JComboBox<>(K.RETURN_CONDITIONS);
        table.getColumnModel().getColumn(COL_COND).setCellEditor(new DefaultCellEditor(cond));
        add(new JScrollPane(table), BorderLayout.CENTER);

        JButton retSel = Ui.primary("📥 Trả các mục đã chọn"), retAll = new JButton("Trả toàn bộ phiếu"), renew = new JButton("🔁 Gia hạn mục chọn");
        JLabel hint = new JLabel("  Tình trạng khi trả: Tốt · Hư hỏng nhẹ (bồi thường 20% giá bìa) · Hư hỏng nặng (50%) · Mất (100%)");
        hint.setForeground(Color.GRAY);
        JPanel south = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4)); south.add(retSel); south.add(retAll); south.add(renew); south.add(hint);
        add(south, BorderLayout.SOUTH);

        find.addActionListener(e -> search()); txtKey.addActionListener(e -> search());
        retSel.addActionListener(e -> doReturn(false)); retAll.addActionListener(e -> doReturn(true)); renew.addActionListener(e -> doRenew());
    }

    private void search() {
        String key = txtKey.getText().trim();
        if (key.isEmpty()) { Ui.warn(this, "Vui lòng nhập mã cần tra cứu."); return; }
        try {
            lines = new ArrayList<>(); lastReader = null;
            if (cboBy.getSelectedIndex() == 0) {
                Slip s = key.matches("\\d+") ? LoanService.slip(Integer.parseInt(key)) : null;
                if (s == null) { Ui.warn(this, "Không tìm thấy phiếu mượn «" + key + "»."); load(); return; }
                for (Map<String, Object> l : s.lines()) if (K.ACTIVE.equals(l.get("status"))) lines.add(l);
                lblInfo.setText("<html>Phiếu <b>#" + s.header().get("id") + "</b> · " + Fmt.esc(Fmt.s(s.header().get("readerName"))) + " · trạng thái " + s.header().get("status") + "</html>");
            } else {
                lastReader = ReaderDao.findByCardOrPhone(key);
                if (lastReader == null) { Ui.warn(this, "Không tìm thấy độc giả «" + key + "»."); load(); return; }
                lines = LoanService.activeLinesOfReader(lastReader.id());
                lblInfo.setText("<html>Độc giả <b>" + Fmt.esc(lastReader.name()) + "</b> (" + lastReader.cardNo() + ") · " + lastReader.type() + " · đang mượn " + lines.size() + " mục</html>");
            }
            load();
            if (lines.isEmpty()) Ui.info(this, "Không có mục nào đang mượn.");
        } catch (RuntimeException ex) { Ui.fail(this, ex); }
    }

    private void load() {
        if (table.isEditing()) table.getCellEditor().cancelCellEditing();
        model.setRowCount(0);
        for (Map<String, Object> l : lines) {
            boolean print = "IN".equals(l.get("kind"));
            int late = Fmt.i(l.get("lateDays"));
            model.addRow(new Object[]{"#" + l.get("slipId"), l.get("title"), print ? "Sách in" : "Tài liệu số", Fmt.s(l.get("barcode")), Fmt.date(l.get("due")),
                    late > 0 ? "⚠ " + late : "0", Fmt.money(l.get("estFine")), l.get("renewals"), print ? K.COND_OK : "—"});
        }
    }

    /** Trả các mục đã chọn (hoặc toàn bộ). Hiện biên lai kèm tiền phạt/bồi thường/cọc. */
    private void doReturn(boolean all) {
        if (table.isEditing()) table.getCellEditor().stopCellEditing();
        List<Integer> rows = new ArrayList<>();
        if (all) for (int i = 0; i < lines.size(); i++) rows.add(i);
        else for (int r : table.getSelectedRows()) rows.add(r);
        if (rows.isEmpty()) { Ui.warn(this, all ? "Không có mục nào để trả." : "Hãy chọn các mục cần trả."); return; }
        List<Integer> ids = new ArrayList<>();
        Map<Integer, String> cond = new HashMap<>();
        long est = 0;
        for (int r : rows) {
            int id = Fmt.i(lines.get(r).get("id")); ids.add(id); est += Fmt.l(lines.get(r).get("estFine"));
            if ("IN".equals(lines.get(r).get("kind"))) cond.put(id, Fmt.s(model.getValueAt(r, COL_COND)));
        }
        if (!Ui.confirm(this, "Ghi nhận trả " + ids.size() + " mục?\nTiền phạt quá hạn dự kiến: " + Fmt.money(est))) return;
        try {
            ReturnResult res = LoanService.returnLines(ids, cond, user.id());
            Set<Integer> idSet = new HashSet<>(ids);
            // Dựng biên lai từ dữ liệu đã lưu (phạt/bồi thường chính xác từng dòng)
            Map<String, Object> header = null;
            List<Map<String, Object>> done = new ArrayList<>();
            List<String> slipNames = new ArrayList<>();
            for (int sid : res.slipIds()) {
                Slip s = LoanService.slip(sid);
                if (header == null) header = new LinkedHashMap<>(s.header());
                slipNames.add("#" + sid);
                done.addAll(s.lines());
            }
            header.put("id", String.join(", ", slipNames));
            if (onDone != null) onDone.run();
            search();
            new ReceiptDialog(owner, Receipts.build("BIÊN LAI TRẢ & PHẠT", new Slip(header, done), idSet, user.name())).setVisible(true);
        } catch (RuntimeException ex) { Ui.fail(this, ex); search(); }
    }

    private void doRenew() {
        int r = table.getSelectedRow();
        if (r < 0) { Ui.warn(this, "Hãy chọn mục cần gia hạn."); return; }
        try {
            Object due = LoanService.renew(Fmt.i(lines.get(r).get("id")), null, false);
            Ui.info(this, "Gia hạn thành công. Hạn trả mới: " + Fmt.date(due));
            search();
        } catch (RuntimeException ex) { Ui.fail(this, ex); }
    }
}

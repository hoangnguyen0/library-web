package lib.desktop;

import lib.core.K;
import lib.core.LoanService;
import lib.core.Models.Account;
import lib.core.Models.Slip;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.io.File;
import java.io.PrintWriter;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Tab "Lịch sử mượn trả": danh sách phiếu đã lập; tìm theo mã phiếu, tên/SĐT độc giả, tên tài liệu, ngày lập, trạng thái
 * (Đang mượn / Quá hạn / Đã trả); xem chi tiết và in lại; thống kê số lượt mượn/trả do thủ thư xử lý trong ca.
 */
public class HistoryPanel extends JPanel {
    private final Account user;
    private final Window owner;
    private final JTextField txtId = new JTextField(6), txtReader = new JTextField(12), txtDoc = new JTextField(12), txtDate = new JTextField(9);
    private final JComboBox<String> cboStatus = new JComboBox<>(new String[]{"Mọi trạng thái", K.ACTIVE, K.OVERDUE, K.RETURNED, K.CANCELLED});
    private final JCheckBox chkMine = new JCheckBox("Chỉ phiếu tôi lập", true);
    private final DefaultTableModel model = Ui.model("Mã phiếu", "Độc giả", "SĐT", "Tài liệu", "Ngày lập", "Số mục", "Phí/Phạt", "Thủ thư", "Trạng thái");
    private final JTable table = Ui.table(model);
    private final JLabel lblTotal = new JLabel(" ");
    private List<Map<String, Object>> data = new ArrayList<>();

    public HistoryPanel(Account user, Window owner) {
        this.user = user; this.owner = owner;
        setLayout(new BorderLayout(8, 8));
        setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));
        JButton find = Ui.primary("Tìm kiếm"), clear = new JButton("Xóa lọc");
        JPanel f = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 4));
        f.add(new JLabel("Mã phiếu:")); f.add(txtId); f.add(new JLabel("Độc giả (tên/SĐT/mã thẻ):")); f.add(txtReader);
        f.add(new JLabel("Tài liệu:")); f.add(txtDoc); f.add(new JLabel("Ngày lập (dd/MM/yyyy):")); f.add(txtDate);
        f.add(cboStatus); f.add(chkMine); f.add(find); f.add(clear);
        add(f, BorderLayout.NORTH);
        add(new JScrollPane(table), BorderLayout.CENTER);

        JButton detail = Ui.primary("Xem chi tiết / In lại phiếu"), csv = new JButton("Xuất CSV");
        lblTotal.setFont(lblTotal.getFont().deriveFont(Font.BOLD));
        JPanel btns = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0)); btns.add(csv); btns.add(detail);
        JPanel south = new JPanel(new BorderLayout()); south.add(lblTotal, BorderLayout.WEST); south.add(btns, BorderLayout.EAST);
        add(south, BorderLayout.SOUTH);

        find.addActionListener(e -> reload());
        clear.addActionListener(e -> { txtId.setText(""); txtReader.setText(""); txtDoc.setText(""); txtDate.setText(""); cboStatus.setSelectedIndex(0); reload(); });
        detail.addActionListener(e -> showDetail()); csv.addActionListener(e -> exportCsv());
        table.addMouseListener(new java.awt.event.MouseAdapter() { @Override public void mouseClicked(java.awt.event.MouseEvent e) { if (e.getClickCount() == 2) showDetail(); } });
    }

    public void reload() {
        LocalDate day = null;
        if (!txtDate.getText().isBlank()) {
            try { day = LocalDate.parse(txtDate.getText().trim(), DateTimeFormatter.ofPattern("dd/MM/yyyy")); }
            catch (DateTimeParseException ex) { Ui.warn(this, "Ngày lập phải có dạng dd/MM/yyyy, ví dụ 25/12/2026."); return; }
        }
        String st = cboStatus.getSelectedIndex() == 0 ? "" : (String) cboStatus.getSelectedItem();
        try {
            data = LoanService.search(new LoanService.Filter(txtId.getText().trim(), txtReader.getText().trim(), txtDoc.getText().trim(), "", day, day, st, chkMine.isSelected() ? user.id() : 0));
            model.setRowCount(0);
            long money = 0; int items = 0;
            for (Map<String, Object> p : data) {
                model.addRow(new Object[]{"#" + p.get("id"), p.get("readerName"), p.get("phone"), p.get("titles"), Fmt.dateTime(p.get("borrowedAt")), p.get("itemCount"),
                        Fmt.money(p.get("total")), Fmt.s(p.get("staffName")), p.get("status")});
                if (!K.CANCELLED.equals(p.get("status"))) { money += Fmt.l(p.get("total")); items += Fmt.i(p.get("itemCount")); }
            }
            Map<String, Object> s = LoanService.shiftStats(user.id());
            lblTotal.setText("Số phiếu: " + data.size() + " · Tổng mục: " + items + " · Tổng phí/phạt: " + Fmt.money(money)
                    + "   |   Ca hôm nay của bạn: " + Fmt.i(s.get("borrowed")) + " lượt mượn, " + Fmt.i(s.get("returned")) + " lượt trả");
        } catch (RuntimeException ex) { Ui.fail(this, ex); }
    }

    private void showDetail() {
        int r = table.getSelectedRow();
        if (r < 0) { Ui.warn(this, "Hãy chọn một phiếu."); return; }
        Slip s = LoanService.slip(Fmt.i(data.get(r).get("id")));
        if (s != null) new ReceiptDialog(owner, Receipts.build("PHIẾU MƯỢN", s, null, Fmt.s(s.header().get("staffName")))).setVisible(true);
    }

    private void exportCsv() {
        if (data.isEmpty()) { Ui.warn(this, "Không có dữ liệu để xuất."); return; }
        JFileChooser fc = new JFileChooser(); fc.setSelectedFile(new File("lich-su-muon-tra.csv"));
        if (fc.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) return;
        try (PrintWriter w = new PrintWriter(fc.getSelectedFile(), "UTF-8")) {
            w.print('\uFEFF');                                          // BOM để Excel đọc đúng tiếng Việt
            for (int c = 0; c < model.getColumnCount(); c++) w.print((c > 0 ? "," : "") + '"' + model.getColumnName(c) + '"');
            w.println();
            for (int r = 0; r < model.getRowCount(); r++) {
                for (int c = 0; c < model.getColumnCount(); c++) w.print((c > 0 ? "," : "") + '"' + String.valueOf(model.getValueAt(r, c)).replace("\"", "\"\"") + '"');
                w.println();
            }
            Ui.info(this, "Đã xuất " + model.getRowCount() + " dòng:\n" + fc.getSelectedFile().getAbsolutePath());
        } catch (Exception ex) { Ui.error(this, "Lỗi xuất file: " + ex.getMessage()); }
    }
}

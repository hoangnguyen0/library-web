package lib.desktop;

import lib.core.K;
import lib.core.Models.Slip;

import java.util.*;

/** Dựng phiếu mượn / biên lai trả & phạt từ dữ liệu phiếu (Slip). */
public final class Receipts {
    /**
     * @param onlyLines null = phiếu mượn (hiện mọi dòng); khác null = biên lai trả (chỉ các dòng vừa trả, kèm "thực thu")
     * @param staff     tên thủ thư thực hiện
     */
    public static ReceiptPanel build(String title, Slip slip, Set<Integer> onlyLines, String staff) {
        Map<String, Object> h = slip.header();
        boolean ret = onlyLines != null;
        List<String[]> kv = new ArrayList<>(List.of(
                new String[]{"Mã phiếu", h.get("id") instanceof Number ? "#" + h.get("id") : Fmt.s(h.get("id"))},
                new String[]{"Trạng thái phiếu", Fmt.s(h.get("status"))},
                new String[]{"Độc giả", Fmt.s(h.get("readerName")) + " (" + Fmt.s(h.get("cardNo")) + ")"},
                new String[]{"Số điện thoại", Fmt.s(h.get("phone"))},
                new String[]{"Ngày lập phiếu", Fmt.dateTime(h.get("borrowedAt"))},
                new String[]{"Thủ thư thực hiện", staff == null || staff.isBlank() ? "Độc giả tự mượn" : staff}));
        if (ret) kv.add(new String[]{"Ngày trả", Fmt.dateTime(new java.sql.Timestamp(System.currentTimeMillis()))});

        List<String[]> rows = new ArrayList<>();
        long fee = 0, fine = 0, comp = 0, deposit = 0;
        for (Map<String, Object> l : slip.lines()) {
            if (ret && !onlyLines.contains(Fmt.i(l.get("id")))) continue;
            boolean active = K.ACTIVE.equals(l.get("status"));
            long lineFine = active ? Fmt.l(l.get("estFine")) : Fmt.l(l.get("fine")), lineComp = Fmt.l(l.get("compensation"));
            rows.add(new String[]{Fmt.s(l.get("title")), "IN".equals(l.get("kind")) ? "Sách in " + Fmt.s(l.get("barcode")) : "Tài liệu số",
                    Fmt.date(l.get("due")), l.get("returnedAt") == null ? "—" : Fmt.dateTime(l.get("returnedAt")),
                    Fmt.money(l.get("fee")), Fmt.money(lineFine + lineComp)});
            fee += Fmt.l(l.get("fee")); fine += lineFine; comp += lineComp; deposit += Fmt.l(l.get("deposit"));
        }
        List<String[]> totals = new ArrayList<>();
        totals.add(new String[]{"Phí mượn / phí đọc số", Fmt.money(fee)});
        totals.add(new String[]{"Tiền phạt quá hạn", Fmt.money(fine)});
        totals.add(new String[]{"Bồi thường hư hỏng/mất", Fmt.money(comp)});
        totals.add(new String[]{ret ? "Đặt cọc hoàn lại" : "Đặt cọc (hoàn khi trả nguyên vẹn)", Fmt.money(deposit)});
        totals.add(ret ? new String[]{"THỰC THU (phạt + bồi thường − cọc)", Fmt.money(fine + comp - deposit)}
                       : new String[]{"PHẢI THU (phí mượn + đặt cọc)", Fmt.money(fee + deposit)});
        return new ReceiptPanel(title, kv, new String[]{"Tài liệu", "Loại / Mã vạch", "Hẹn trả", "Ngày trả", "Phí", "Phạt + BT"},
                new double[]{2.8, 2.0, 1.7, 2.0, 1.2, 1.3}, rows, totals, "Cảm ơn quý độc giả! Vui lòng trả sách đúng hẹn.  (Số tiền âm = hoàn lại cho độc giả)");
    }
}

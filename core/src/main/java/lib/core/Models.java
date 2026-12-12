package lib.core;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/** Các kiểu dữ liệu nhỏ (record) dùng trong nghiệp vụ. Dữ liệu hiển thị dạng bảng dùng Map<String,Object> cho gọn. */
public final class Models {
    /** Nhân viên (Admin / Thủ thư). */
    public record Account(int id, String username, String name, String role, boolean active) {
        public boolean isAdmin() { return "ADMIN".equals(role); }
        public String roleName() { return isAdmin() ? "Quản trị viên" : "Thủ thư"; }
    }

    /** Độc giả. */
    public record Reader(int id, String cardNo, String name, String phone, String email, String type,
                         LocalDate expiry, String cardStatus, LocalDate birth, String gender, LocalDate issued) {
        /** Trả về thông báo lỗi nếu thẻ không dùng được (khóa / hết hạn), ngược lại null. */
        public String cardError() {
            if (!"Hoạt động".equals(cardStatus)) return "Thẻ độc giả đang bị khóa.";
            if (expiry.isBefore(LocalDate.now())) return "Thẻ độc giả đã hết hạn từ " + expiry + ".";
            return null;
        }
    }

    /** Chính sách mượn trả áp dụng cho (loại độc giả, loại tài liệu). */
    public record Policy(int maxItems, int days, int maxRenew, long finePerDay, long fee, long deposit, long premiumFee) { }

    /** Kết quả tìm kiếm có phân trang. */
    public record Page(long total, List<Map<String, Object>> items) { }

    /** Phiếu mượn đầy đủ để hiển thị / in: thông tin chung + các dòng chi tiết. */
    public record Slip(Map<String, Object> header, List<Map<String, Object>> lines) { }

    /** Kết quả trả sách: tổng phạt, bồi thường, tiền cọc và số tiền thực thu (âm = hoàn lại cho độc giả). */
    public record ReturnResult(long fine, long compensation, long deposit, List<Integer> slipIds) {
        public long net() { return fine + compensation - deposit; }
    }

    /** Quyền truy cập tài liệu số của 1 độc giả. */
    public record Access(boolean allowed, String reason, boolean canBorrow, Object expires) { }
}

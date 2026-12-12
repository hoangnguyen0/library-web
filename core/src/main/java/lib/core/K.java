package lib.core;

/** Hằng số chuỗi trạng thái - phải khớp với các ràng buộc CHECK trong database/LibraryDB.sql. */
public final class K {
    // Bản sao
    public static final String READY = "Sẵn sàng cho mượn", BORROWED = "Đang được mượn", RESERVED = "Đặt trước", MAINT = "Bảo trì/Thanh lý";
    // Phiếu / dòng mượn
    public static final String ACTIVE = "Đang mượn", RETURNED = "Đã trả", CANCELLED = "Đã hủy", LOST = "Mất", OVERDUE = "Quá hạn";
    // Đặt trước
    public static final String PENDING = "Chờ duyệt", HOLD = "Sẵn sàng nhận", DONE = "Hoàn tất";
    // Loại tài liệu trong chính sách
    public static final String PRINT = "Sách in", DIGITAL = "Tài liệu số";
    public static final String IN = "IN", SO = "SO";
    // Tình trạng khi trả
    public static final String COND_OK = "Tốt", COND_LIGHT = "Hư hỏng nhẹ", COND_HEAVY = "Hư hỏng nặng", COND_LOST = "Mất";
    public static final String[] RETURN_CONDITIONS = {COND_OK, COND_LIGHT, COND_HEAVY, COND_LOST};
    public static final String LIB_NAME = "Thư viện Trung tâm";
}

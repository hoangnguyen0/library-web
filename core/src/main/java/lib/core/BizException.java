package lib.core;

/** Lỗi nghiệp vụ có thông báo tiếng Việt thân thiện (hiển thị thẳng cho người dùng). */
public class BizException extends RuntimeException {
    private static final long serialVersionUID = 1L;
    public BizException(String message) { super(message); }
}

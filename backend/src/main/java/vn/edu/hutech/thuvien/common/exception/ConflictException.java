package vn.edu.hutech.thuvien.common.exception;

/** Xung đột dữ liệu: trùng khóa duy nhất, đối tượng đang được sử dụng (HTTP 409). */
public class ConflictException extends RuntimeException {

    public ConflictException(String message) {
        super(message);
    }
}

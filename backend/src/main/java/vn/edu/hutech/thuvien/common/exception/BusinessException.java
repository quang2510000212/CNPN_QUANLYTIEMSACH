package vn.edu.hutech.thuvien.common.exception;

/** Vi phạm quy tắc nghiệp vụ, ví dụ vượt số sách được mượn (HTTP 400). */
public class BusinessException extends RuntimeException {

    public BusinessException(String message) {
        super(message);
    }
}

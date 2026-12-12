package vn.edu.hutech.thuvien.common.exception;

/** Không tìm thấy đối tượng yêu cầu (HTTP 404). */
public class NotFoundException extends RuntimeException {

    public NotFoundException(String message) {
        super(message);
    }
}

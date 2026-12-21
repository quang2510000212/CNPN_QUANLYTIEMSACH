package vn.edu.hutech.thuvien.common.exception;

import java.time.Instant;
import java.util.List;

import com.fasterxml.jackson.annotation.JsonInclude;

/** Định dạng lỗi chung của API (docs/api-contract.md, mục "Lỗi"). */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record ApiError(
        Instant timestamp,
        int status,
        String error,
        String message,
        String path,
        List<FieldError> fieldErrors) {

    /** Lỗi theo từng trường dữ liệu đầu vào. */
    public record FieldError(String field, String message) {
    }
}

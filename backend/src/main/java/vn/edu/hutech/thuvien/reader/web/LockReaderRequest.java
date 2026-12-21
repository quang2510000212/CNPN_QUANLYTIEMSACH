package vn.edu.hutech.thuvien.reader.web;

import jakarta.validation.constraints.NotNull;

/** Body PUT /api/readers/{id}/lock: locked=true khóa thẻ, false mở khóa. */
public record LockReaderRequest(
        @NotNull(message = "Thiếu trường locked")
        Boolean locked) {
}

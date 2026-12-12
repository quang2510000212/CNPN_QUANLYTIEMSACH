package vn.edu.hutech.thuvien.reader.web;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

/** Body PUT /api/readers/{id}/extend. */
public record ExtendCardRequest(
        @NotNull(message = "Số tháng gia hạn không được để trống")
        @Min(value = 1, message = "Gia hạn tối thiểu 1 tháng")
        @Max(value = 48, message = "Gia hạn tối đa 48 tháng")
        Integer months) {
}

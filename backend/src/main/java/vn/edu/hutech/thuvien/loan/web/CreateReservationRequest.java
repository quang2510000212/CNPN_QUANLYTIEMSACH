package vn.edu.hutech.thuvien.loan.web;

import jakarta.validation.constraints.NotNull;

/** Body của POST /api/me/reservations. */
public record CreateReservationRequest(@NotNull(message = "Sách là bắt buộc") Long bookId) {
}

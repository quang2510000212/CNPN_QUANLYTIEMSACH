package vn.edu.hutech.thuvien.loan.service;

import java.time.Instant;

import vn.edu.hutech.thuvien.loan.entity.Reservation;
import vn.edu.hutech.thuvien.loan.entity.ReservationStatus;

/** Reservation theo docs/api-contract.md mục 7. queuePosition (từ 1) chỉ có khi status = WAITING, còn lại null. */
public record ReservationResponse(
        Long id,
        BookRef book,
        ReaderRef reader,
        ReservationStatus status,
        Integer queuePosition,
        Instant createdAt,
        Instant holdUntil) {

    public static ReservationResponse of(Reservation r, Integer queuePosition) {
        return new ReservationResponse(r.getId(), BookRef.of(r.getBook()), ReaderRef.of(r.getReader()),
                r.getStatus(), queuePosition, r.getCreatedAt(), r.getHoldUntil());
    }
}

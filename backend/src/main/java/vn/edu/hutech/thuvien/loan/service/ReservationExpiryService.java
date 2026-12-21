package vn.edu.hutech.thuvien.loan.service;

import java.time.Clock;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import vn.edu.hutech.thuvien.loan.entity.Reservation;
import vn.edu.hutech.thuvien.loan.entity.ReservationStatus;
import vn.edu.hutech.thuvien.loan.repository.ReservationRepository;

/** Hết hạn giữ sách: đặt trước READY quá hold_until chuyển EXPIRED và nhả bản sao cho người kế tiếp. */
@Service
public class ReservationExpiryService {

    private static final Logger log = LoggerFactory.getLogger(ReservationExpiryService.class);

    private final ReservationRepository reservations;
    private final ReservationService reservationService;
    private final Clock clock;

    public ReservationExpiryService(ReservationRepository reservations, ReservationService reservationService,
                                    Clock clock) {
        this.reservations = reservations;
        this.reservationService = reservationService;
        this.clock = clock;
    }

    /** Chạy 00:05 mỗi ngày (giờ Việt Nam); trả về số đặt trước vừa hết hạn. */
    @Scheduled(cron = "0 5 0 * * *", zone = "Asia/Ho_Chi_Minh")
    @Transactional
    public int expireOverdue() {
        List<Reservation> expired = reservations.findExpired(ReservationStatus.READY, clock.instant());
        for (Reservation reservation : expired) {
            reservation.setStatus(ReservationStatus.EXPIRED);
            reservations.save(reservation);
            reservationService.releaseHeldCopy(reservation.getBook().getId());
        }
        if (!expired.isEmpty()) {
            log.info("Đã hết hạn giữ sách của {} đặt trước", expired.size());
        }
        return expired.size();
    }
}

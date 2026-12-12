package vn.edu.hutech.thuvien.loan.web;

import java.util.List;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import vn.edu.hutech.thuvien.common.web.PageResponse;
import vn.edu.hutech.thuvien.loan.entity.ReservationStatus;
import vn.edu.hutech.thuvien.loan.service.ReservationResponse;
import vn.edu.hutech.thuvien.loan.service.ReservationService;
import vn.edu.hutech.thuvien.reader.service.ReaderService;

/** Đặt trước (docs/api-contract.md mục 1 và 7): của tôi cần RESERVATION_OWN, danh sách chung cần LOAN_CREATE. */
@RestController
public class ReservationController {

    private final ReaderService readerService;
    private final ReservationService service;

    public ReservationController(ReaderService readerService, ReservationService service) {
        this.readerService = readerService;
        this.service = service;
    }

    @GetMapping("/api/me/reservations")
    @PreAuthorize("hasAuthority('RESERVATION_OWN')")
    public List<ReservationResponse> mine(JwtAuthenticationToken auth) {
        return service.listMine(readerId(auth));
    }

    @PostMapping("/api/me/reservations")
    @PreAuthorize("hasAuthority('RESERVATION_OWN')")
    @ResponseStatus(HttpStatus.CREATED)
    public ReservationResponse create(JwtAuthenticationToken auth, @Valid @RequestBody CreateReservationRequest request) {
        return service.create(readerId(auth), request.bookId());
    }

    @DeleteMapping("/api/me/reservations/{id}")
    @PreAuthorize("hasAuthority('RESERVATION_OWN')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void cancel(JwtAuthenticationToken auth, @PathVariable Long id) {
        service.cancel(id, readerId(auth));
    }

    @GetMapping("/api/reservations")
    @PreAuthorize("hasAuthority('LOAN_CREATE')")
    public PageResponse<ReservationResponse> list(
            @RequestParam(required = false) ReservationStatus status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return service.search(status, page, size);
    }

    private Long readerId(JwtAuthenticationToken auth) {
        return readerService.requireByKeycloakId(auth.getToken().getSubject()).getId();
    }
}

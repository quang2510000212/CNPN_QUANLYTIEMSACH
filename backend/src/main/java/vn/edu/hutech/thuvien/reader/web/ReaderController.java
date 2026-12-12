package vn.edu.hutech.thuvien.reader.web;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import vn.edu.hutech.thuvien.common.web.PageResponse;
import vn.edu.hutech.thuvien.reader.entity.ReaderStatus;
import vn.edu.hutech.thuvien.reader.entity.ReaderType;
import vn.edu.hutech.thuvien.reader.service.ReaderManagementService;

/** Quản lý độc giả: xem cần READER_VIEW, ghi cần READER_MANAGE (docs/api-contract.md mục 6). */
@RestController
@RequestMapping("/api/readers")
public class ReaderController {

    private final ReaderManagementService service;

    public ReaderController(ReaderManagementService service) {
        this.service = service;
    }

    @GetMapping
    @PreAuthorize("hasAuthority('READER_VIEW')")
    public PageResponse<ReaderResponse> list(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) ReaderType type,
            @RequestParam(required = false) ReaderStatus status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return service.search(keyword, type, status, page, size);
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('READER_VIEW')")
    public ReaderResponse get(@PathVariable Long id) {
        return service.get(id);
    }

    @PostMapping
    @PreAuthorize("hasAuthority('READER_MANAGE')")
    @ResponseStatus(HttpStatus.CREATED)
    public ReaderResponse create(@Valid @RequestBody ReaderRequest request) {
        return service.create(request);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('READER_MANAGE')")
    public ReaderResponse update(@PathVariable Long id, @Valid @RequestBody ReaderRequest request) {
        return service.update(id, request);
    }

    @PutMapping("/{id}/extend")
    @PreAuthorize("hasAuthority('READER_MANAGE')")
    public ReaderResponse extend(@PathVariable Long id, @Valid @RequestBody ExtendCardRequest request) {
        return service.extend(id, request.months());
    }

    @PutMapping("/{id}/lock")
    @PreAuthorize("hasAuthority('READER_MANAGE')")
    public ReaderResponse lock(@PathVariable Long id, @Valid @RequestBody LockReaderRequest request) {
        return service.lock(id, request.locked());
    }
}

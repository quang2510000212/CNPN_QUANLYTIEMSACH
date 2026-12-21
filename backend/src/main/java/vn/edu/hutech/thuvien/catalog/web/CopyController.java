package vn.edu.hutech.thuvien.catalog.web;

import java.util.List;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import vn.edu.hutech.thuvien.catalog.service.CopyResponse;
import vn.edu.hutech.thuvien.catalog.service.CopyService;

/** Bản sao sách (docs/api-contract.md mục 5): xem cần BOOK_VIEW, ghi cần BOOK_MANAGE. */
@RestController
public class CopyController {

    private final CopyService service;

    public CopyController(CopyService service) {
        this.service = service;
    }

    @GetMapping("/api/books/{bookId}/copies")
    @PreAuthorize("hasAuthority('BOOK_VIEW')")
    public List<CopyResponse> list(@PathVariable Long bookId) {
        return service.list(bookId);
    }

    @PostMapping("/api/books/{bookId}/copies")
    @PreAuthorize("hasAuthority('BOOK_MANAGE')")
    @ResponseStatus(HttpStatus.CREATED)
    public CopyResponse create(@PathVariable Long bookId, @Valid @RequestBody CreateCopyRequest request) {
        return service.create(bookId, request);
    }

    @PutMapping("/api/copies/{id}")
    @PreAuthorize("hasAuthority('BOOK_MANAGE')")
    public CopyResponse update(@PathVariable Long id, @Valid @RequestBody UpdateCopyRequest request) {
        return service.update(id, request);
    }

    @DeleteMapping("/api/copies/{id}")
    @PreAuthorize("hasAuthority('BOOK_MANAGE')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        service.delete(id);
    }
}

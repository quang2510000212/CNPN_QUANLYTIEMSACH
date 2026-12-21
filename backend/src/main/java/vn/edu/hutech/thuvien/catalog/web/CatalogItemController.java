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

import vn.edu.hutech.thuvien.catalog.service.CatalogItemResponse;
import vn.edu.hutech.thuvien.catalog.service.CatalogItemService;

/**
 * Các endpoint chung của thể loại, tác giả, nhà xuất bản. Lớp con chỉ khai báo đường dẫn gốc.
 * GET công khai (SecurityConfig), POST/PUT/DELETE cần BOOK_MANAGE.
 */
public abstract class CatalogItemController {

    private final CatalogItemService<?> service;

    protected CatalogItemController(CatalogItemService<?> service) {
        this.service = service;
    }

    @GetMapping
    public List<CatalogItemResponse> list() {
        return service.list();
    }

    @PostMapping
    @PreAuthorize("hasAuthority('BOOK_MANAGE')")
    @ResponseStatus(HttpStatus.CREATED)
    public CatalogItemResponse create(@Valid @RequestBody CatalogItemRequest request) {
        return service.create(request.name(), request.description());
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('BOOK_MANAGE')")
    public CatalogItemResponse update(@PathVariable Long id, @Valid @RequestBody CatalogItemRequest request) {
        return service.update(id, request.name(), request.description());
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('BOOK_MANAGE')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        service.delete(id);
    }
}

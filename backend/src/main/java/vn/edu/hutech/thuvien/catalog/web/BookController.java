package vn.edu.hutech.thuvien.catalog.web;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import vn.edu.hutech.thuvien.catalog.service.BookDetail;
import vn.edu.hutech.thuvien.catalog.service.BookSearchCriteria;
import vn.edu.hutech.thuvien.catalog.service.BookService;
import vn.edu.hutech.thuvien.catalog.service.BookSummary;
import vn.edu.hutech.thuvien.catalog.service.CoverResponse;
import vn.edu.hutech.thuvien.common.web.PageResponse;

/** Đầu sách (docs/api-contract.md mục 5). GET công khai (SecurityConfig), ghi cần BOOK_MANAGE. */
@RestController
@RequestMapping("/api/books")
public class BookController {

    private final BookService service;

    public BookController(BookService service) {
        this.service = service;
    }

    @GetMapping
    public PageResponse<BookSummary> search(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Long categoryId,
            @RequestParam(required = false) Long authorId,
            @RequestParam(required = false) Long publisherId,
            @RequestParam(required = false) Integer yearFrom,
            @RequestParam(required = false) Integer yearTo,
            @RequestParam(defaultValue = "false") boolean available,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "title,asc") String sort) {
        BookSearchCriteria criteria = new BookSearchCriteria(keyword, categoryId, authorId, publisherId,
                yearFrom, yearTo, available);
        return service.search(criteria, page, size, sort);
    }

    @GetMapping("/{id}")
    public BookDetail get(@PathVariable Long id) {
        return service.get(id);
    }

    @PostMapping
    @PreAuthorize("hasAuthority('BOOK_MANAGE')")
    @ResponseStatus(HttpStatus.CREATED)
    public BookDetail create(@Valid @RequestBody BookRequest request) {
        return service.create(request);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('BOOK_MANAGE')")
    public BookDetail update(@PathVariable Long id, @Valid @RequestBody BookRequest request) {
        return service.update(id, request);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('BOOK_MANAGE')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        service.delete(id);
    }

    @PostMapping(value = "/{id}/cover", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasAuthority('BOOK_MANAGE')")
    public CoverResponse uploadCover(@PathVariable Long id, @RequestParam("file") MultipartFile file) {
        return service.uploadCover(id, file);
    }
}

package vn.edu.hutech.thuvien.common.web;

import java.util.List;
import java.util.function.Function;

import org.springframework.data.domain.Page;

/** Kết quả phân trang theo hợp đồng API: content, page, size, totalElements, totalPages. */
public record PageResponse<T>(
        List<T> content,
        int page,
        int size,
        long totalElements,
        int totalPages) {

    public static <T> PageResponse<T> of(Page<T> page) {
        return new PageResponse<>(page.getContent(), page.getNumber(), page.getSize(),
                page.getTotalElements(), page.getTotalPages());
    }

    /** Chuyển entity sang DTO rồi đóng gói. */
    public static <E, T> PageResponse<T> of(Page<E> page, Function<E, T> mapper) {
        return of(page.map(mapper));
    }
}

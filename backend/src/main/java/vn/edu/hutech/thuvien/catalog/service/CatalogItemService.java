package vn.edu.hutech.thuvien.catalog.service;

import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;
import java.util.function.Supplier;

import org.springframework.data.domain.Sort;
import org.springframework.transaction.annotation.Transactional;

import vn.edu.hutech.thuvien.catalog.entity.CatalogItem;
import vn.edu.hutech.thuvien.catalog.repository.NamedItemRepository;
import vn.edu.hutech.thuvien.common.exception.BusinessException;
import vn.edu.hutech.thuvien.common.exception.ConflictException;
import vn.edu.hutech.thuvien.common.exception.NotFoundException;

/**
 * CRUD dùng chung cho thể loại, tác giả, nhà xuất bản: tên bắt buộc và duy nhất (409),
 * không xóa khi còn sách sử dụng (409). Lớp con chỉ khai báo repository, cách tạo mới và cách kiểm tra "đang dùng".
 */
public abstract class CatalogItemService<T extends CatalogItem> {

    private final NamedItemRepository<T> repository;
    private final Supplier<T> factory;
    private final Predicate<Long> usedByBooks;
    private final String label;

    protected CatalogItemService(NamedItemRepository<T> repository, Supplier<T> factory,
                                 Predicate<Long> usedByBooks, String label) {
        this.repository = repository;
        this.factory = factory;
        this.usedByBooks = usedByBooks;
        this.label = label;
    }

    @Transactional(readOnly = true)
    public List<CatalogItemResponse> list() {
        return repository.findAll(Sort.by("name")).stream().map(CatalogItemResponse::from).toList();
    }

    @Transactional
    public CatalogItemResponse create(String name, String description) {
        String cleanName = requireName(name);
        assertNameFree(cleanName, null);
        T item = factory.get();
        item.setName(cleanName);
        item.setDescription(clean(description));
        return CatalogItemResponse.from(repository.save(item));
    }

    @Transactional
    public CatalogItemResponse update(Long id, String name, String description) {
        T item = find(id);
        String cleanName = requireName(name);
        assertNameFree(cleanName, id);
        item.setName(cleanName);
        item.setDescription(clean(description));
        return CatalogItemResponse.from(repository.save(item));
    }

    @Transactional
    public void delete(Long id) {
        T item = find(id);
        if (usedByBooks.test(id)) {
            throw new ConflictException("Không thể xóa " + label + " \"" + item.getName() + "\" vì đang có sách sử dụng");
        }
        repository.delete(item);
    }

    private T find(Long id) {
        return repository.findById(id).orElseThrow(() -> new NotFoundException("Không tìm thấy " + label));
    }

    private String requireName(String name) {
        if (name == null || name.isBlank()) {
            throw new BusinessException("Tên " + label + " không được để trống");
        }
        return name.trim();
    }

    private void assertNameFree(String name, Long selfId) {
        Optional<T> existing = repository.findByNameIgnoreCase(name);
        if (existing.isPresent() && !existing.get().getId().equals(selfId)) {
            throw new ConflictException("Tên " + label + " \"" + name + "\" đã tồn tại");
        }
    }

    private static String clean(String description) {
        return description == null || description.isBlank() ? null : description.trim();
    }
}

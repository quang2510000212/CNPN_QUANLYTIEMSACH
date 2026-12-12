package vn.edu.hutech.thuvien.catalog.service;

import vn.edu.hutech.thuvien.catalog.entity.CatalogItem;

/** Tham chiếu gọn {id, name} tới tác giả, thể loại, nhà xuất bản. */
public record IdName(Long id, String name) {

    static IdName of(CatalogItem item) {
        return new IdName(item.getId(), item.getName());
    }
}

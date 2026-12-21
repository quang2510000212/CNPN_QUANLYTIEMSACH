package vn.edu.hutech.thuvien.catalog.service;

import vn.edu.hutech.thuvien.catalog.entity.CatalogItem;

/** Category / Author / Publisher theo contract: { id, name, description }. */
public record CatalogItemResponse(Long id, String name, String description) {

    static CatalogItemResponse from(CatalogItem item) {
        return new CatalogItemResponse(item.getId(), item.getName(), item.getDescription());
    }
}

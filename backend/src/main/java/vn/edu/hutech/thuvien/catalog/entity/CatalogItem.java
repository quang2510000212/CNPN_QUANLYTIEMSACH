package vn.edu.hutech.thuvien.catalog.entity;

/** Điểm chung của thể loại, tác giả, nhà xuất bản: id, tên (duy nhất), mô tả. */
public interface CatalogItem {

    Long getId();

    String getName();

    void setName(String name);

    String getDescription();

    void setDescription(String description);
}

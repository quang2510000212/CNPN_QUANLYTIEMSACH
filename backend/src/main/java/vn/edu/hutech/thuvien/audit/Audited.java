package vn.edu.hutech.thuvien.audit;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Đánh dấu thao tác ghi cần lưu vào nhật ký hoạt động (bảng audit_logs). {@link AuditAspect} ghi một dòng
 * sau khi method chạy thành công, ví dụ {@code @Audited(action = "CREATE", entityType = "BOOK")}.
 */
@Documented
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
public @interface Audited {

    /** Hành động: CREATE, UPDATE, DELETE, PERMISSION_CHANGE... */
    String action();

    /** Loại đối tượng: BOOK, USER, ROLE... */
    String entityType();
}

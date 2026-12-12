package vn.edu.hutech.thuvien.security;

import java.util.Collection;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Service;

/**
 * Ánh xạ vai trò (realm role của Keycloak) sang quyền chi tiết lưu ở bảng role_permissions.
 * Ma trận quyền nằm trong PostgreSQL nên Admin đổi quyền mà không cần sửa code (US-03.3, KAN-23).
 */
@Service
public class PermissionService {

    public static final String CACHE_NAME = "rolePermissions";

    private static final String SQL = """
            SELECT DISTINCT p.code
            FROM role_permissions rp
            JOIN permissions p ON p.id = rp.permission_id
            WHERE rp.role_name IN (:roles)
            """;

    private final NamedParameterJdbcTemplate jdbc;

    public PermissionService(NamedParameterJdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    /** Trả về tập mã quyền (ví dụ BOOK_VIEW, LOAN_CREATE) của các vai trò cho trước. */
    @Cacheable(CACHE_NAME)
    public Set<String> permissionsForRoles(Collection<String> roles) {
        if (roles == null || roles.isEmpty()) {
            return Set.of();
        }
        List<String> codes = jdbc.queryForList(SQL, new MapSqlParameterSource("roles", roles), String.class);
        return new TreeSet<>(codes);
    }

    /** Gọi sau khi Admin cập nhật ma trận quyền để thay đổi có hiệu lực ngay lần gọi API tiếp theo. */
    @CacheEvict(cacheNames = CACHE_NAME, allEntries = true)
    public void evictCache() {
        // chỉ để xóa cache
    }
}

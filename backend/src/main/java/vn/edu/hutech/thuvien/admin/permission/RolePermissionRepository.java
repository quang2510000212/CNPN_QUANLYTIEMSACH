package vn.edu.hutech.thuvien.admin.permission;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface RolePermissionRepository extends JpaRepository<RolePermission, RolePermissionId> {

    List<RolePermission> findByRoleName(String roleName);

    /** Xóa toàn bộ quyền của một vai trò (flush trước và clear sau để ghi lại cùng khóa được an toàn). */
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("delete from RolePermission rp where rp.roleName = :roleName")
    void deleteByRoleName(@Param("roleName") String roleName);
}

package vn.edu.hutech.thuvien.web;

import java.util.List;
import java.util.stream.Collectors;
import java.util.Set;

import jakarta.validation.Valid;

import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import vn.edu.hutech.thuvien.reader.entity.Reader;
import vn.edu.hutech.thuvien.reader.service.ReaderService;
import vn.edu.hutech.thuvien.reader.web.ReaderResponse;
import vn.edu.hutech.thuvien.reader.web.UpdateProfileRequest;
import vn.edu.hutech.thuvien.security.KeycloakJwtConverter;

/** Thông tin người dùng hiện tại; frontend dùng /api/me/permissions để ẩn/hiện menu và nút. */
@RestController
@RequestMapping("/api/me")
public class MeController {

    private static final String READER_ROLE = "READER";

    private final ReaderService readerService;

    public MeController(ReaderService readerService) {
        this.readerService = readerService;
    }

    @GetMapping
    public MeResponse me(JwtAuthenticationToken auth) {
        List<String> roles = roles(auth);
        // Người có role READER: lần đầu gọi sẽ tự liên kết hoặc tạo hồ sơ độc giả
        Long readerId = roles.contains(READER_ROLE) ? syncReader(auth).getId() : null;
        return new MeResponse(
                nullToEmpty(auth.getToken().getSubject()),
                username(auth),
                nullToEmpty(auth.getToken().getClaimAsString("email")),
                nullToEmpty(auth.getToken().getClaimAsString("name")),
                roles,
                permissions(auth),
                readerId);
    }

    @GetMapping("/profile")
    public ReaderResponse profile(JwtAuthenticationToken auth) {
        return readerService.toResponse(currentReader(auth));
    }

    @PutMapping("/profile")
    public ReaderResponse updateProfile(JwtAuthenticationToken auth, @Valid @RequestBody UpdateProfileRequest request) {
        Reader reader = currentReader(auth);
        return readerService.updateProfile(reader.getId(), request.fullName(), request.phone());
    }

    @GetMapping("/permissions")
    public List<String> myPermissions(JwtAuthenticationToken auth) {
        return permissions(auth);
    }

    private Reader currentReader(JwtAuthenticationToken auth) {
        if (roles(auth).contains(READER_ROLE)) {
            return syncReader(auth);
        }
        return readerService.requireByKeycloakId(auth.getToken().getSubject());
    }

    private Reader syncReader(JwtAuthenticationToken auth) {
        return readerService.syncReader(
                auth.getToken().getSubject(),
                auth.getToken().getClaimAsString("email"),
                auth.getToken().getClaimAsString("name"),
                username(auth));
    }

    /**
     * Vai trò lấy từ claim realm_access.roles của token. Không suy từ tiền tố "ROLE_" của authority,
     * vì có mã quyền cũng bắt đầu bằng "ROLE_" (ROLE_MANAGE). Token không có claim này (test giả lập)
     * thì mới dùng authority "ROLE_*".
     */
    private static List<String> roles(JwtAuthenticationToken auth) {
        Set<String> fromToken = KeycloakJwtConverter.extractRealmRoles(auth.getToken());
        if (!fromToken.isEmpty() || auth.getToken().hasClaim("realm_access")) {
            return fromToken.stream().sorted().toList();
        }
        return auth.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .filter(a -> a.startsWith(KeycloakJwtConverter.ROLE_PREFIX))
                .map(a -> a.substring(KeycloakJwtConverter.ROLE_PREFIX.length()))
                .sorted()
                .toList();
    }

    /** Quyền = mọi authority trừ authority vai trò ("ROLE_" + tên vai trò). */
    private static List<String> permissions(JwtAuthenticationToken auth) {
        Set<String> roleAuthorities = roles(auth).stream()
                .map(r -> KeycloakJwtConverter.ROLE_PREFIX + r)
                .collect(Collectors.toSet());
        return auth.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .filter(a -> !roleAuthorities.contains(a))
                .distinct()
                .sorted()
                .toList();
    }

    private static String username(JwtAuthenticationToken auth) {
        String preferred = auth.getToken().getClaimAsString("preferred_username");
        return preferred != null ? preferred : auth.getName();
    }

    private static String nullToEmpty(String s) {
        return s == null ? "" : s;
    }
}

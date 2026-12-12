package vn.edu.hutech.thuvien.audit.web;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import vn.edu.hutech.thuvien.audit.service.AuditLogService;
import vn.edu.hutech.thuvien.common.web.PageResponse;

/** Nhật ký hoạt động, yêu cầu quyền AUDIT_VIEW. */
@RestController
@RequestMapping("/api/admin/audit-logs")
@PreAuthorize("hasAuthority('AUDIT_VIEW')")
public class AuditLogController {

    private final AuditLogService service;

    public AuditLogController(AuditLogService service) {
        this.service = service;
    }

    @GetMapping
    public PageResponse<AuditLogResponse> search(@RequestParam(required = false) String username,
                                                 @RequestParam(required = false) String action,
                                                 @RequestParam(required = false) String from,
                                                 @RequestParam(required = false) String to,
                                                 @RequestParam(defaultValue = "0") int page,
                                                 @RequestParam(defaultValue = "20") int size) {
        return service.search(username, action, from, to, page, size);
    }
}

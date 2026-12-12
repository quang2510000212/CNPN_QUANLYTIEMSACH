package vn.edu.hutech.thuvien.audit;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;

import jakarta.servlet.http.HttpServletRequest;

import org.aspectj.lang.JoinPoint;
import org.aspectj.lang.annotation.AfterReturning;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.reflect.MethodSignature;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.util.ReflectionUtils;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import vn.edu.hutech.thuvien.audit.entity.AuditLog;
import vn.edu.hutech.thuvien.audit.repository.AuditLogRepository;

/**
 * Ghi nhật ký sau khi method gắn {@link Audited} chạy thành công: người thực hiện lấy từ SecurityContext,
 * IP từ request, entityId từ giá trị trả về (id()/getId()), nếu không có thì từ tham số id/name, rồi tên trong kết quả.
 * Lỗi khi ghi nhật ký chỉ được log, không làm hỏng thao tác nghiệp vụ.
 */
@Aspect
@Component
public class AuditAspect {

    private static final Logger log = LoggerFactory.getLogger(AuditAspect.class);
    private static final int MAX_DETAIL = 250;

    private final AuditLogRepository auditLogs;

    public AuditAspect(AuditLogRepository auditLogs) {
        this.auditLogs = auditLogs;
    }

    @AfterReturning(pointcut = "@annotation(audited)", returning = "result")
    public void record(JoinPoint joinPoint, Audited audited, Object result) {
        try {
            List<Arg> args = loggableArgs(joinPoint);
            AuditLog entry = new AuditLog();
            entry.setUsername(currentUsername());
            entry.setAction(audited.action());
            entry.setEntityType(audited.entityType());
            entry.setEntityId(entityId(result, args));
            entry.setDetail(detail(joinPoint, args));
            entry.setIpAddress(currentIp());
            auditLogs.save(entry);
        } catch (RuntimeException e) {
            log.warn("Không ghi được nhật ký cho {}: {}", joinPoint.getSignature().toShortString(), e.getMessage());
        }
    }

    /** Tham số được phép đưa vào nhật ký: id, name, role, enabled và các tham số kết thúc bằng Id (không lấy mật khẩu, họ tên...). */
    private record Arg(String name, Object value) {
    }

    private static List<Arg> loggableArgs(JoinPoint joinPoint) {
        String[] names = ((MethodSignature) joinPoint.getSignature()).getParameterNames();
        Object[] values = joinPoint.getArgs();
        List<Arg> args = new ArrayList<>();
        for (int i = 0; i < values.length; i++) {
            String name = names != null && i < names.length ? names[i] : "arg" + i;
            if (values[i] != null && isSimple(values[i]) && isLoggableName(name)) {
                args.add(new Arg(name, values[i]));
            }
        }
        return args;
    }

    private static boolean isSimple(Object value) {
        return value instanceof String || value instanceof Number || value instanceof Boolean || value instanceof Enum<?>;
    }

    private static boolean isLoggableName(String name) {
        return name.equals("id") || name.equals("name") || name.equals("roleName") || name.equals("role")
                || name.equals("enabled") || name.endsWith("Id");
    }

    private static String entityId(Object result, List<Arg> args) {
        String fromResult = property(result, "id");
        if (fromResult != null) {
            return fromResult;
        }
        for (Arg arg : args) {
            if (!(arg.value() instanceof Boolean)) {
                return String.valueOf(arg.value());
            }
        }
        return property(result, "name");
    }

    /** Đọc thuộc tính theo kiểu record (id()) hoặc JavaBean (getId()); không có thì trả về null. */
    private static String property(Object target, String property) {
        if (target == null) {
            return null;
        }
        String getter = "get" + Character.toUpperCase(property.charAt(0)) + property.substring(1);
        Method method = ReflectionUtils.findMethod(target.getClass(), property);
        if (method == null) {
            method = ReflectionUtils.findMethod(target.getClass(), getter);
        }
        if (method == null || method.getParameterCount() != 0) {
            return null;
        }
        ReflectionUtils.makeAccessible(method);
        Object value = ReflectionUtils.invokeMethod(method, target);
        return value == null ? null : String.valueOf(value);
    }

    private static String detail(JoinPoint joinPoint, List<Arg> args) {
        StringBuilder text = new StringBuilder(joinPoint.getSignature().getName()).append('(');
        for (int i = 0; i < args.size(); i++) {
            if (i > 0) {
                text.append(", ");
            }
            text.append(args.get(i).name()).append('=').append(args.get(i).value());
        }
        text.append(')');
        return text.length() > MAX_DETAIL ? text.substring(0, MAX_DETAIL) : text.toString();
    }

    private static String currentUsername() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated() || "anonymousUser".equals(auth.getName())) {
            return "system";
        }
        return auth.getName();
    }

    private static String currentIp() {
        if (RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes attributes) {
            HttpServletRequest request = attributes.getRequest();
            String forwarded = request.getHeader("X-Forwarded-For");
            if (forwarded != null && !forwarded.isBlank()) {
                return forwarded.split(",")[0].trim();
            }
            return request.getRemoteAddr();
        }
        return null;
    }
}

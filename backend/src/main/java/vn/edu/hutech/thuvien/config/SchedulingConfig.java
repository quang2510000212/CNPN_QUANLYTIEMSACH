package vn.edu.hutech.thuvien.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

/** Bật @Scheduled (job kéo sự kiện đăng nhập Keycloak). Tách riêng để @WebMvcTest không nạp. */
@Configuration
@EnableScheduling
public class SchedulingConfig {
}

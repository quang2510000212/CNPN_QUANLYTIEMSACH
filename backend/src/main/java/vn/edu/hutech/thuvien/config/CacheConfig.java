package vn.edu.hutech.thuvien.config;

import org.springframework.cache.annotation.EnableCaching;
import org.springframework.context.annotation.Configuration;

/** Bật cache cho ánh xạ vai trò -> quyền (xem PermissionService). */
@Configuration
@EnableCaching
public class CacheConfig {
}

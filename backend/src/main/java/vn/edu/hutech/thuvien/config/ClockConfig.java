package vn.edu.hutech.thuvien.config;

import java.time.Clock;
import java.time.ZoneId;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Đồng hồ nghiệp vụ theo múi giờ Việt Nam; test thay bằng Clock.fixed. */
@Configuration
public class ClockConfig {

    public static final ZoneId ZONE = ZoneId.of("Asia/Ho_Chi_Minh");

    @Bean
    Clock businessClock() {
        return Clock.system(ZONE);
    }
}

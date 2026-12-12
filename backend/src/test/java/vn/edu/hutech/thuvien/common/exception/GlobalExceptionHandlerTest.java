package vn.edu.hutech.thuvien.common.exception;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import vn.edu.hutech.thuvien.config.SecurityConfig;
import vn.edu.hutech.thuvien.security.JsonSecurityHandlers;
import vn.edu.hutech.thuvien.security.KeycloakJwtConverter;
import vn.edu.hutech.thuvien.security.PermissionService;

@WebMvcTest(GlobalExceptionHandlerTest.DemoController.class)
@Import({SecurityConfig.class, KeycloakJwtConverter.class, JsonSecurityHandlers.class})
class GlobalExceptionHandlerTest {

    @Autowired
    MockMvc mockMvc;

    @MockitoBean
    JwtDecoder jwtDecoder;

    @MockitoBean
    PermissionService permissionService;

    private static RequestPostProcessor user() {
        return jwt().authorities(new SimpleGrantedAuthority("BOOK_VIEW"));
    }

    @Test
    void invalidBodyReturns400WithFieldErrors() throws Exception {
        mockMvc.perform(post("/demo/validate").with(user())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"\",\"qty\":0}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.error").value("Bad Request"))
                .andExpect(jsonPath("$.path").value("/demo/validate"))
                .andExpect(jsonPath("$.timestamp").exists())
                .andExpect(jsonPath("$.fieldErrors.length()").value(2))
                .andExpect(jsonPath("$.fieldErrors[?(@.field == 'name')].message").value("Tên không được để trống"))
                .andExpect(jsonPath("$.fieldErrors[?(@.field == 'qty')].message").value("Số lượng phải từ 1"));
    }

    @Test
    void malformedJsonReturns400() throws Exception {
        mockMvc.perform(post("/demo/validate").with(user())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{not json"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.fieldErrors").doesNotExist());
    }

    @Test
    void notFoundExceptionReturns404() throws Exception {
        mockMvc.perform(get("/demo/not-found").with(user()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.error").value("Not Found"))
                .andExpect(jsonPath("$.message").value("Không tìm thấy sách"))
                .andExpect(jsonPath("$.path").value("/demo/not-found"));
    }

    @Test
    void conflictExceptionReturns409() throws Exception {
        mockMvc.perform(get("/demo/conflict").with(user()))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.message").value("ISBN đã tồn tại"));
    }

    @Test
    void businessExceptionReturns400() throws Exception {
        mockMvc.perform(get("/demo/business").with(user()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Vượt số sách được mượn"));
    }

    @Test
    void missingAuthorityReturns403Json() throws Exception {
        mockMvc.perform(get("/demo/secured").with(user()))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403))
                .andExpect(jsonPath("$.error").value("Forbidden"));
    }

    @Test
    void unexpectedErrorReturns500WithoutLeakingDetails() throws Exception {
        mockMvc.perform(get("/demo/boom").with(user()))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.status").value(500))
                .andExpect(jsonPath("$.message").value("Đã xảy ra lỗi hệ thống, vui lòng thử lại sau"));
    }

    @Test
    void withoutTokenReturns401Json() throws Exception {
        mockMvc.perform(get("/demo/not-found"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));
    }

    @RestController
    @RequestMapping("/demo")
    public static class DemoController {

        public record Body(
                @NotBlank(message = "Tên không được để trống") String name,
                @Min(value = 1, message = "Số lượng phải từ 1") int qty) {
        }

        @PostMapping("/validate")
        public String validate(@Valid @RequestBody Body body) {
            return "ok";
        }

        @GetMapping("/not-found")
        public String notFound() {
            throw new NotFoundException("Không tìm thấy sách");
        }

        @GetMapping("/conflict")
        public String conflict() {
            throw new ConflictException("ISBN đã tồn tại");
        }

        @GetMapping("/business")
        public String business() {
            throw new BusinessException("Vượt số sách được mượn");
        }

        @GetMapping("/secured")
        @PreAuthorize("hasAuthority('BOOK_MANAGE')")
        public String secured() {
            return "ok";
        }

        @GetMapping("/boom")
        public String boom() {
            throw new IllegalStateException("chi tiết nội bộ");
        }
    }
}

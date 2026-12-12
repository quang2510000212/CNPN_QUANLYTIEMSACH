package vn.edu.hutech.thuvien;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.hamcrest.Matchers.hasItem;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import vn.edu.hutech.thuvien.admin.keycloak.KeycloakAdminClient;
import vn.edu.hutech.thuvien.admin.keycloak.KeycloakRole;
import vn.edu.hutech.thuvien.config.ClockConfig;
import vn.edu.hutech.thuvien.security.KeycloakJwtConverter;

/**
 * Integration test với PostgreSQL 16 thật (Testcontainers, cần Docker): kiểm tra context khởi động, Flyway V1..V6,
 * Hibernate validate (ddl-auto=validate) và các luồng chính qua MockMvc. Dữ liệu mẫu lấy từ V3__sample_data.sql.
 * Keycloak không chạy: JwtDecoder và KeycloakAdminClient được thay bằng mock; token được dựng thủ công rồi đi qua
 * KeycloakJwtConverter thật nên ma trận quyền lấy đúng từ bảng role_permissions.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Testcontainers
class ThuVienApplicationIT {

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine");

    @MockitoBean
    JwtDecoder jwtDecoder;

    @MockitoBean
    KeycloakAdminClient keycloak;

    @Autowired
    MockMvc mockMvc;

    @Autowired
    JdbcTemplate jdbc;

    @Autowired
    KeycloakJwtConverter jwtConverter;

    /** Token Keycloak giả với một vai trò nghiệp vụ, chuyển bằng KeycloakJwtConverter thật (quyền đọc từ PostgreSQL). */
    private RequestPostProcessor as(String role) {
        Instant now = Instant.now();
        Jwt jwt = Jwt.withTokenValue("it-token-" + role)
                .header("alg", "none")
                .subject("sub-" + role.toLowerCase())
                .claim("preferred_username", role.toLowerCase() + "-it")
                .claim("realm_access", Map.of("roles", List.of(role, "default-roles-thu-vien", "offline_access")))
                .issuedAt(now)
                .expiresAt(now.plus(1, ChronoUnit.HOURS))
                .build();
        return authentication(jwtConverter.convert(jwt));
    }

    // ------------------------------------------------------------------ khởi động

    @Test
    void contextStartsAndFlywayAppliedAllMigrations() {
        Integer applied = jdbc.queryForObject(
                "SELECT count(*) FROM flyway_schema_history WHERE success", Integer.class);
        assertThat(applied).isEqualTo(6);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM permissions", Integer.class)).isEqualTo(15);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM books", Integer.class)).isEqualTo(30);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM loan_rules", Integer.class)).isEqualTo(1);
        // V5: hàm bọc unaccent dùng trong BookSpecifications
        assertThat(jdbc.queryForObject("SELECT lower(f_unaccent('Đắc Nhân Tâm'))", String.class))
                .isEqualTo("dac nhan tam");
    }

    @Test
    void publicPingNeedsNoToken() throws Exception {
        mockMvc.perform(get("/api/public/ping"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ok"));
    }

    // ------------------------------------------------------------------ tra cứu sách công khai

    @Test
    void publicCatalogReturnsSeedData() throws Exception {
        mockMvc.perform(get("/api/categories"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(8));

        mockMvc.perform(get("/api/books").param("size", "50"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(30))
                .andExpect(jsonPath("$.content[0].authors").isNotEmpty())
                .andExpect(jsonPath("$.content[0].category.name").isNotEmpty());

        // tìm không dấu theo tên sách và theo tên tác giả (f_unaccent + lower trong Criteria API)
        mockMvc.perform(get("/api/books").param("keyword", "mat biec"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[*].title").value(hasItem("Mắt biếc")))
                .andExpect(jsonPath("$.content[0].totalCopies").value(greaterThanOrEqualTo(1)));
        mockMvc.perform(get("/api/books").param("keyword", "nguyen nhat anh"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(greaterThanOrEqualTo(7)));

        mockMvc.perform(get("/api/books/2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.isbn").value("9786041000002"))
                .andExpect(jsonPath("$.title").value("Mắt biếc"))
                .andExpect(jsonPath("$.totalCopies").value(3))
                .andExpect(jsonPath("$.price").value(110000));

        mockMvc.perform(get("/api/books/999999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }

    // ------------------------------------------------------------------ mượn -> trả trễ -> phạt

    @Test
    void borrowThenReturnLateCreatesFine() throws Exception {
        // độc giả DG000003 (id 3) không mượn gì và không nợ phạt trong V3; BC000001 là bản sao AVAILABLE
        mockMvc.perform(get("/api/loans/check").param("cardNumber", "DG000003").with(as("LIBRARIAN")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.eligible").value(true))
                .andExpect(jsonPath("$.maxBooks").value(5));

        String loanJson = mockMvc.perform(post("/api/loans").with(as("LIBRARIAN"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"readerId\":3,\"barcodes\":[\"BC000001\"]}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.reader.cardNumber").value("DG000003"))
                .andExpect(jsonPath("$.createdBy").value("librarian-it"))
                .andExpect(jsonPath("$.items[0].copyBarcode").value("BC000001"))
                .andReturn().getResponse().getContentAsString();
        long loanItemId = ((Number) JsonPath.read(loanJson, "$.items[0].id")).longValue();
        LocalDate dueDate = LocalDate.parse(JsonPath.read(loanJson, "$.items[0].dueDate"));
        assertThat(dueDate).isEqualTo(LocalDate.now(ClockConfig.ZONE).plusDays(14));
        assertThat(jdbc.queryForObject("SELECT status FROM book_copies WHERE barcode = 'BC000001'", String.class))
                .isEqualTo("BORROWED");
        assertThat(jdbc.queryForObject(
                "SELECT count(*) FROM audit_logs WHERE action = 'BORROW' AND username = 'librarian-it'",
                Integer.class)).isPositive();

        // bản sao đã mượn thì không mượn lần hai được
        mockMvc.perform(post("/api/loans").with(as("LIBRARIAN"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"readerId\":2,\"barcodes\":[\"BC000001\"]}"))
                .andExpect(status().isBadRequest());

        // giả lập sách trả trễ 2 ngày: dời hạn trả về 2 ngày trước (theo ngày Việt Nam, giống Clock của ứng dụng)
        jdbc.update("UPDATE loan_items SET due_date = ? WHERE id = ?",
                LocalDate.now(ClockConfig.ZONE).minusDays(2), loanItemId);

        mockMvc.perform(get("/api/loan-items/by-barcode/BC000001").with(as("LIBRARIAN")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.overdueDays").value(2))
                .andExpect(jsonPath("$.estimatedFine").value(10000));

        String returnJson = mockMvc.perform(post("/api/loans/return").with(as("LIBRARIAN"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"items\":[{\"loanItemId\":" + loanItemId + ",\"condition\":\"GOOD\"}]}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.returned[0].condition").value("GOOD"))
                .andExpect(jsonPath("$.fines.length()").value(1))
                .andExpect(jsonPath("$.fines[0].amount").value(10000))
                .andExpect(jsonPath("$.fines[0].reason").value("OVERDUE"))
                .andExpect(jsonPath("$.fines[0].status").value("UNPAID"))
                .andReturn().getResponse().getContentAsString();
        long fineId = ((Number) JsonPath.read(returnJson, "$.fines[0].id")).longValue();
        assertThat(jdbc.queryForObject("SELECT status FROM book_copies WHERE barcode = 'BC000001'", String.class))
                .isEqualTo("AVAILABLE");

        // còn khoản phạt chưa đóng -> không đủ điều kiện mượn tiếp
        mockMvc.perform(get("/api/loans/check").param("cardNumber", "DG000003").with(as("LIBRARIAN")))
                .andExpect(jsonPath("$.eligible").value(false))
                .andExpect(jsonPath("$.unpaidFines").value(1));
        mockMvc.perform(get("/api/fines").param("status", "UNPAID").param("readerId", "3").with(as("LIBRARIAN")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].reader.cardNumber").value("DG000003"));

        // biên nhận chỉ có sau khi thu tiền
        mockMvc.perform(get("/api/fines/" + fineId + "/receipt").with(as("LIBRARIAN")))
                .andExpect(status().isBadRequest());
        mockMvc.perform(post("/api/fines/" + fineId + "/pay").with(as("LIBRARIAN")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PAID"))
                .andExpect(jsonPath("$.collectedBy").value("librarian-it"));
        byte[] pdf = mockMvc.perform(get("/api/fines/" + fineId + "/receipt").with(as("LIBRARIAN")))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PDF))
                .andReturn().getResponse().getContentAsByteArray();
        assertThat(new String(pdf, 0, 4, java.nio.charset.StandardCharsets.ISO_8859_1)).isEqualTo("%PDF");
        mockMvc.perform(post("/api/fines/" + fineId + "/pay").with(as("LIBRARIAN")))
                .andExpect(status().isConflict());
    }

    @Test
    void seedOverdueLoanAndUnpaidFineAreVisibleToLibrarian() throws Exception {
        // V3: độc giả 2 đang giữ BC000013 quá hạn 16 ngày; độc giả 4 còn khoản phạt 30.000đ chưa thu
        mockMvc.perform(get("/api/loans").param("overdue", "true").with(as("LIBRARIAN")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[*].reader.cardNumber").value(hasItem("DG000002")));
        mockMvc.perform(get("/api/fines").param("status", "UNPAID").with(as("LIBRARIAN")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[*].reader.cardNumber").value(hasItem("DG000004")));
        mockMvc.perform(get("/api/dashboard/summary").with(as("LIBRARIAN")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalTitles").value(30))
                .andExpect(jsonPath("$.activeLoans").value(greaterThanOrEqualTo(4)))
                .andExpect(jsonPath("$.overdueLoans").value(greaterThanOrEqualTo(1)));
        mockMvc.perform(get("/api/dashboard/loans-by-month").param("months", "3").with(as("LIBRARIAN")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(3));
    }

    // ------------------------------------------------------------------ ma trận quyền (GET)

    @ParameterizedTest(name = "{0} GET {1} -> {2}")
    @CsvSource({
            "ADMIN,     /api/admin/audit-logs,            200",
            "ADMIN,     /api/admin/permissions,           200",
            "ADMIN,     /api/readers,                     200",
            "ADMIN,     /api/dashboard/summary,           200",
            "LIBRARIAN, /api/readers,                     200",
            "LIBRARIAN, /api/fines,                       200",
            "LIBRARIAN, /api/dashboard/summary,           200",
            "LIBRARIAN, /api/admin/audit-logs,            403",
            "LIBRARIAN, /api/admin/permissions,           403",
            "LIBRARIAN, /api/admin/users,                 403",
            "READER,    /api/readers,                     403",
            "READER,    /api/fines,                       403",
            "READER,    /api/dashboard/summary,           403",
            "READER,    /api/admin/audit-logs,            403",
            "READER,    /api/loan-rules,                  200",
            "READER,    /api/books,                       200"
    })
    void permissionMatrixIsEnforcedFromDatabase(String role, String path, int expected) throws Exception {
        mockMvc.perform(get(path).with(as(role)))
                .andExpect(status().is(expected));
    }

    @Test
    void anonymousIsRejectedOnProtectedPathsButNotOnPublicOnes() throws Exception {
        mockMvc.perform(get("/api/readers")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/me")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/books")).andExpect(status().isOk());
        mockMvc.perform(get("/actuator/health")).andExpect(status().isOk())
                .andExpect(content().string(containsString("UP")));
    }

    @Test
    void adminSeesFullMatrixIncludingRoleManage() throws Exception {
        org.mockito.Mockito.when(keycloak.listRoles()).thenReturn(List.of(
                new KeycloakRole("1", "ADMIN", "Quản trị"),
                new KeycloakRole("2", "LIBRARIAN", "Thủ thư"),
                new KeycloakRole("3", "READER", "Độc giả")));

        mockMvc.perform(get("/api/admin/role-permissions").with(as("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.permissions.length()").value(15))
                .andExpect(jsonPath("$.matrix.ADMIN.length()").value(15))
                .andExpect(jsonPath("$.matrix.ADMIN").value(hasItem("ROLE_MANAGE")))
                .andExpect(jsonPath("$.matrix.LIBRARIAN").value(hasItem("LOAN_CREATE")))
                .andExpect(jsonPath("$.matrix.READER").value(hasItem("LOAN_RENEW_OWN")));
        mockMvc.perform(get("/api/admin/role-permissions").with(as("LIBRARIAN")))
                .andExpect(status().isForbidden());
    }
}

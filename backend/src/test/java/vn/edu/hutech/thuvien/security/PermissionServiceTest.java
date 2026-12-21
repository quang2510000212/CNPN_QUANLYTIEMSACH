package vn.edu.hutech.thuvien.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.jdbc.core.namedparam.SqlParameterSource;

class PermissionServiceTest {

    private final NamedParameterJdbcTemplate jdbc = mock(NamedParameterJdbcTemplate.class);
    private final PermissionService service = new PermissionService(jdbc);

    @Test
    void nullOrEmptyRolesGiveNoPermissionsAndSkipDatabase() {
        assertThat(service.permissionsForRoles(null)).isEmpty();
        assertThat(service.permissionsForRoles(List.of())).isEmpty();
        verifyNoInteractions(jdbc);
    }

    @Test
    void returnsSortedDistinctCodesFromDatabase() {
        when(jdbc.queryForList(any(String.class), any(SqlParameterSource.class), eq(String.class)))
                .thenReturn(List.of("LOAN_CREATE", "BOOK_VIEW", "BOOK_VIEW"));

        Set<String> codes = service.permissionsForRoles(List.of("LIBRARIAN", "READER"));

        assertThat(codes).containsExactly("BOOK_VIEW", "LOAN_CREATE");
    }
}

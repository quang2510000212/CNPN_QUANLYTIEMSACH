package vn.edu.hutech.thuvien.catalog;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.mockito.ArgumentCaptor;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import vn.edu.hutech.thuvien.catalog.service.BookDetail;
import vn.edu.hutech.thuvien.catalog.service.BookSearchCriteria;
import vn.edu.hutech.thuvien.catalog.service.BookSummary;
import vn.edu.hutech.thuvien.catalog.service.BookService;
import vn.edu.hutech.thuvien.catalog.service.CoverResponse;
import vn.edu.hutech.thuvien.catalog.service.CoverStorage;
import vn.edu.hutech.thuvien.catalog.service.IdName;
import vn.edu.hutech.thuvien.catalog.web.BookController;
import vn.edu.hutech.thuvien.catalog.web.FileController;
import vn.edu.hutech.thuvien.common.exception.ConflictException;
import vn.edu.hutech.thuvien.common.exception.NotFoundException;
import vn.edu.hutech.thuvien.common.exception.BusinessException;
import vn.edu.hutech.thuvien.common.web.PageResponse;
import vn.edu.hutech.thuvien.config.SecurityConfig;
import vn.edu.hutech.thuvien.security.JsonSecurityHandlers;
import vn.edu.hutech.thuvien.security.KeycloakJwtConverter;
import vn.edu.hutech.thuvien.security.PermissionService;

@WebMvcTest({BookController.class, FileController.class})
@Import({SecurityConfig.class, KeycloakJwtConverter.class, JsonSecurityHandlers.class})
class BookControllerTest {

    private static final String VALID_BODY = "{\"isbn\":\"978-0-13-235088-4\",\"title\":\"Clean Code\","
            + "\"authorIds\":[1],\"categoryId\":1,\"publisherId\":1,\"publishYear\":2008,\"price\":300000}";

    @Autowired
    MockMvc mockMvc;

    @MockitoBean
    JwtDecoder jwtDecoder;

    @MockitoBean
    PermissionService permissionService;

    @MockitoBean
    BookService bookService;

    @MockitoBean
    CoverStorage coverStorage;

    private static BookDetail detail() {
        return new BookDetail(5L, "9780132350884", "Clean Code", List.of(new IdName(1L, "Robert C. Martin")),
                new IdName(1L, "Tin học"), new IdName(1L, "NXB Trẻ"), 2008, null, 2, 1, null, 300000, null, null);
    }

    @Test
    void searchIsPublicAndPassesFilters() throws Exception {
        BookSummary summary = new BookSummary(5L, "9780132350884", "Clean Code", List.of(new IdName(1L, "A")),
                new IdName(1L, "Tin học"), new IdName(1L, "NXB Trẻ"), 2008, null, 2, 1);
        when(bookService.search(any(), org.mockito.ArgumentMatchers.anyInt(), org.mockito.ArgumentMatchers.anyInt(),
                org.mockito.ArgumentMatchers.anyString()))
                .thenReturn(new PageResponse<>(List.of(summary), 1, 10, 11, 2));

        mockMvc.perform(get("/api/books")
                        .param("keyword", "lập trình").param("categoryId", "3").param("authorId", "4")
                        .param("publisherId", "5").param("yearFrom", "2000").param("yearTo", "2020")
                        .param("available", "true").param("page", "1").param("size", "10")
                        .param("sort", "publishYear,desc"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].title").value("Clean Code"))
                .andExpect(jsonPath("$.totalElements").value(11))
                .andExpect(jsonPath("$.totalPages").value(2));

        ArgumentCaptor<BookSearchCriteria> captor = ArgumentCaptor.forClass(BookSearchCriteria.class);
        verify(bookService).search(captor.capture(), org.mockito.ArgumentMatchers.eq(1),
                org.mockito.ArgumentMatchers.eq(10), org.mockito.ArgumentMatchers.eq("publishYear,desc"));
        BookSearchCriteria c = captor.getValue();
        org.assertj.core.api.Assertions.assertThat(c.keyword()).isEqualTo("lập trình");
        org.assertj.core.api.Assertions.assertThat(c.categoryId()).isEqualTo(3L);
        org.assertj.core.api.Assertions.assertThat(c.authorId()).isEqualTo(4L);
        org.assertj.core.api.Assertions.assertThat(c.publisherId()).isEqualTo(5L);
        org.assertj.core.api.Assertions.assertThat(c.yearFrom()).isEqualTo(2000);
        org.assertj.core.api.Assertions.assertThat(c.yearTo()).isEqualTo(2020);
        org.assertj.core.api.Assertions.assertThat(c.availableOnly()).isTrue();
    }

    @Test
    void searchUsesDefaultsWhenNoParams() throws Exception {
        when(bookService.search(any(), org.mockito.ArgumentMatchers.anyInt(), org.mockito.ArgumentMatchers.anyInt(),
                org.mockito.ArgumentMatchers.anyString()))
                .thenReturn(new PageResponse<>(List.of(), 0, 20, 0, 0));
        mockMvc.perform(get("/api/books")).andExpect(status().isOk());
        verify(bookService).search(any(), org.mockito.ArgumentMatchers.eq(0), org.mockito.ArgumentMatchers.eq(20),
                org.mockito.ArgumentMatchers.eq("title,asc"));
    }

    @Test
    void searchWithInvalidSortReturns400() throws Exception {
        when(bookService.search(any(), org.mockito.ArgumentMatchers.anyInt(), org.mockito.ArgumentMatchers.anyInt(),
                org.mockito.ArgumentMatchers.anyString()))
                .thenThrow(new BusinessException("Chỉ được sắp xếp theo: title, publishYear, createdAt"));
        mockMvc.perform(get("/api/books").param("sort", "price,asc")).andExpect(status().isBadRequest());
    }

    @Test
    void searchWithNonNumericCategoryReturns400() throws Exception {
        mockMvc.perform(get("/api/books").param("categoryId", "abc")).andExpect(status().isBadRequest());
    }

    @Test
    void getByIdIsPublic() throws Exception {
        when(bookService.get(5L)).thenReturn(detail());
        mockMvc.perform(get("/api/books/5"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Clean Code"))
                .andExpect(jsonPath("$.totalCopies").value(2))
                .andExpect(jsonPath("$.authors[0].name").value("Robert C. Martin"));
    }

    @Test
    void getUnknownReturns404() throws Exception {
        when(bookService.get(9L)).thenThrow(new NotFoundException("Không tìm thấy sách"));
        mockMvc.perform(get("/api/books/9")).andExpect(status().isNotFound());
    }

    @Test
    void postWithoutTokenReturns401() throws Exception {
        mockMvc.perform(post("/api/books").contentType(MediaType.APPLICATION_JSON).content(VALID_BODY))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void postWithoutBookManageReturns403() throws Exception {
        mockMvc.perform(post("/api/books")
                        .with(jwt().authorities(new SimpleGrantedAuthority("BOOK_VIEW")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_BODY))
                .andExpect(status().isForbidden());
        verify(bookService, never()).create(any());
    }

    @Test
    void postCreatesAndReturns201() throws Exception {
        when(bookService.create(any())).thenReturn(detail());
        mockMvc.perform(post("/api/books")
                        .with(jwt().authorities(new SimpleGrantedAuthority("BOOK_MANAGE")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_BODY))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(5));
    }

    @Test
    void postWithInvalidIsbnAndNoAuthorsReturns400() throws Exception {
        String body = "{\"isbn\":\"12AB\",\"title\":\"\",\"authorIds\":[],\"categoryId\":1,\"publisherId\":1}";
        mockMvc.perform(post("/api/books")
                        .with(jwt().authorities(new SimpleGrantedAuthority("BOOK_MANAGE")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.length()").value(3));
        verify(bookService, never()).create(any());
    }

    @Test
    void postWithoutCategoryReturns400() throws Exception {
        String body = "{\"isbn\":\"9780132350884\",\"title\":\"A\",\"authorIds\":[1],\"publisherId\":1}";
        mockMvc.perform(post("/api/books")
                        .with(jwt().authorities(new SimpleGrantedAuthority("BOOK_MANAGE")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors[0].field").value("categoryId"));
    }

    @Test
    void postDuplicateIsbnReturns409() throws Exception {
        when(bookService.create(any())).thenThrow(new ConflictException("ISBN đã tồn tại"));
        mockMvc.perform(post("/api/books")
                        .with(jwt().authorities(new SimpleGrantedAuthority("BOOK_MANAGE")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_BODY))
                .andExpect(status().isConflict());
    }

    @Test
    void putUpdatesBook() throws Exception {
        when(bookService.update(org.mockito.ArgumentMatchers.eq(5L), any())).thenReturn(detail());
        mockMvc.perform(put("/api/books/5")
                        .with(jwt().authorities(new SimpleGrantedAuthority("BOOK_MANAGE")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_BODY))
                .andExpect(status().isOk());
    }

    @Test
    void deleteWithoutPermissionReturns403() throws Exception {
        mockMvc.perform(delete("/api/books/5")
                        .with(jwt().authorities(new SimpleGrantedAuthority("BOOK_VIEW"))))
                .andExpect(status().isForbidden());
    }

    @Test
    void deleteWithBorrowedCopyReturns409() throws Exception {
        doThrow(new ConflictException("còn bản sao đang mượn")).when(bookService).delete(5L);
        mockMvc.perform(delete("/api/books/5")
                        .with(jwt().authorities(new SimpleGrantedAuthority("BOOK_MANAGE"))))
                .andExpect(status().isConflict());
    }

    @Test
    void deleteReturns204() throws Exception {
        mockMvc.perform(delete("/api/books/5")
                        .with(jwt().authorities(new SimpleGrantedAuthority("BOOK_MANAGE"))))
                .andExpect(status().isNoContent());
        verify(bookService).delete(5L);
    }

    @Test
    void uploadCoverWithoutPermissionReturns403() throws Exception {
        MockMultipartFile file = new MockMultipartFile("file", "a.png", "image/png", new byte[] {1});
        mockMvc.perform(multipart("/api/books/5/cover").file(file)
                        .with(jwt().authorities(new SimpleGrantedAuthority("BOOK_VIEW"))))
                .andExpect(status().isForbidden());
    }

    @Test
    void uploadCoverReturnsUrl() throws Exception {
        MockMultipartFile file = new MockMultipartFile("file", "a.png", "image/png", new byte[] {1});
        when(bookService.uploadCover(org.mockito.ArgumentMatchers.eq(5L), any()))
                .thenReturn(new CoverResponse("/api/files/covers/book-5-x.png"));
        mockMvc.perform(multipart("/api/books/5/cover").file(file)
                        .with(jwt().authorities(new SimpleGrantedAuthority("BOOK_MANAGE"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.coverUrl").value("/api/files/covers/book-5-x.png"));
    }

    @Test
    void coverFileIsPublicAndHasContentType() throws Exception {
        Path file = Files.createTempFile("book-5-", ".png");
        file.toFile().deleteOnExit();
        Files.write(file, new byte[] {1, 2, 3});
        when(coverStorage.resolve("book-5-x.png")).thenReturn(Optional.of(file));
        when(coverStorage.contentType("book-5-x.png")).thenReturn(MediaType.IMAGE_PNG);
        mockMvc.perform(get("/api/files/covers/book-5-x.png"))
                .andExpect(status().isOk())
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.content()
                        .contentType(MediaType.IMAGE_PNG));
    }

    @Test
    void coverFileNotFoundReturns404() throws Exception {
        when(coverStorage.resolve("nope.png")).thenReturn(Optional.empty());
        mockMvc.perform(get("/api/files/covers/nope.png")).andExpect(status().isNotFound());
    }
}

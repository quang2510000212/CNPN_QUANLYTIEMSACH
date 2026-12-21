package vn.edu.hutech.thuvien.catalog;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import vn.edu.hutech.thuvien.catalog.entity.Category;
import vn.edu.hutech.thuvien.catalog.repository.BookRepository;
import vn.edu.hutech.thuvien.catalog.repository.CategoryRepository;
import vn.edu.hutech.thuvien.catalog.service.CatalogItemResponse;
import vn.edu.hutech.thuvien.catalog.service.CategoryService;
import vn.edu.hutech.thuvien.common.exception.BusinessException;
import vn.edu.hutech.thuvien.common.exception.ConflictException;
import vn.edu.hutech.thuvien.common.exception.NotFoundException;

/** Kiểm thử logic chung (CatalogItemService) qua CategoryService. */
@ExtendWith(MockitoExtension.class)
class CatalogItemServiceTest {

    @Mock
    CategoryRepository categories;

    @Mock
    BookRepository books;

    CategoryService service;

    @BeforeEach
    void setUp() {
        service = new CategoryService(categories, books);
    }

    private static Category category(long id, String name) {
        Category c = new Category();
        ReflectionTestUtils.setField(c, "id", id);
        c.setName(name);
        return c;
    }

    @Test
    void createTrimsNameAndSaves() {
        when(categories.findByNameIgnoreCase("Tin học")).thenReturn(Optional.empty());
        when(categories.save(any(Category.class))).thenAnswer(inv -> {
            Category c = inv.getArgument(0);
            ReflectionTestUtils.setField(c, "id", 9L);
            return c;
        });

        CatalogItemResponse created = service.create("  Tin học ", " ");

        assertThat(created).isEqualTo(new CatalogItemResponse(9L, "Tin học", null));
    }

    @Test
    void createBlankNameIsRejected() {
        assertThatThrownBy(() -> service.create("   ", null)).isInstanceOf(BusinessException.class);
        verify(categories, never()).save(any());
    }

    @Test
    void createDuplicateNameIsConflict() {
        when(categories.findByNameIgnoreCase("Tin học")).thenReturn(Optional.of(category(1, "Tin học")));

        assertThatThrownBy(() -> service.create("Tin học", null)).isInstanceOf(ConflictException.class);
        verify(categories, never()).save(any());
    }

    @Test
    void updateKeepingOwnNameIsAllowed() {
        Category existing = category(1, "Tin học");
        when(categories.findById(1L)).thenReturn(Optional.of(existing));
        when(categories.findByNameIgnoreCase("tin học")).thenReturn(Optional.of(existing));
        when(categories.save(existing)).thenReturn(existing);

        CatalogItemResponse updated = service.update(1L, "tin học", "mô tả mới");

        assertThat(updated.name()).isEqualTo("tin học");
        assertThat(updated.description()).isEqualTo("mô tả mới");
    }

    @Test
    void updateToNameOfAnotherItemIsConflict() {
        when(categories.findById(1L)).thenReturn(Optional.of(category(1, "Tin học")));
        when(categories.findByNameIgnoreCase("Văn học")).thenReturn(Optional.of(category(2, "Văn học")));

        assertThatThrownBy(() -> service.update(1L, "Văn học", null)).isInstanceOf(ConflictException.class);
    }

    @Test
    void updateUnknownIdIsNotFound() {
        when(categories.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.update(99L, "A", null)).isInstanceOf(NotFoundException.class);
    }

    @Test
    void deleteInUseIsConflict() {
        Category used = category(1, "Tin học");
        when(categories.findById(1L)).thenReturn(Optional.of(used));
        when(books.existsByCategoryId(1L)).thenReturn(true);

        assertThatThrownBy(() -> service.delete(1L)).isInstanceOf(ConflictException.class);
        verify(categories, never()).delete(any());
    }

    @Test
    void deleteUnusedRemovesItem() {
        Category unused = category(2, "Văn học");
        when(categories.findById(2L)).thenReturn(Optional.of(unused));
        when(books.existsByCategoryId(2L)).thenReturn(false);

        service.delete(2L);

        ArgumentCaptor<Category> captor = ArgumentCaptor.forClass(Category.class);
        verify(categories).delete(captor.capture());
        assertThat(captor.getValue().getName()).isEqualTo("Văn học");
    }
}

package vn.edu.hutech.thuvien.catalog;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;

import vn.edu.hutech.thuvien.catalog.service.CoverStorage;
import vn.edu.hutech.thuvien.common.exception.BusinessException;

class CoverStorageTest {

    private static final byte[] PNG = {(byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A, 0};
    private static final byte[] JPG = {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xE0, 0};

    @TempDir
    Path tempDir;

    CoverStorage storage;

    @BeforeEach
    void setUp() {
        storage = new CoverStorage(tempDir.toString());
    }

    @Test
    void storesPngWithGeneratedName() throws Exception {
        String name = storage.store(7L, new MockMultipartFile("file", "x.png", "image/png", PNG));

        assertThat(name).matches("book-7-[0-9a-f-]{36}\\.png");
        assertThat(Files.exists(tempDir.resolve("covers").resolve(name))).isTrue();
        assertThat(storage.resolve(name)).isPresent();
        assertThat(storage.contentType(name)).isEqualTo(MediaType.IMAGE_PNG);
    }

    @Test
    void detectsJpegByContentNotByFileName() {
        String name = storage.store(7L, new MockMultipartFile("file", "x.png", "image/png", JPG));
        assertThat(name).endsWith(".jpg");
        assertThat(storage.contentType(name)).isEqualTo(MediaType.IMAGE_JPEG);
    }

    @Test
    void rejectsNonImage() {
        MockMultipartFile text = new MockMultipartFile("file", "x.png", "image/png", "hello world".getBytes());
        assertThatThrownBy(() -> storage.store(7L, text)).isInstanceOf(BusinessException.class);
    }

    @Test
    void rejectsFileOver2MB() {
        byte[] big = new byte[(int) CoverStorage.MAX_BYTES + 1];
        System.arraycopy(PNG, 0, big, 0, PNG.length);
        MockMultipartFile file = new MockMultipartFile("file", "x.png", "image/png", big);
        assertThatThrownBy(() -> storage.store(7L, file)).isInstanceOf(BusinessException.class);
    }

    @Test
    void rejectsEmptyFile() {
        MockMultipartFile file = new MockMultipartFile("file", "x.png", "image/png", new byte[0]);
        assertThatThrownBy(() -> storage.store(7L, file)).isInstanceOf(BusinessException.class);
    }

    @Test
    void resolveBlocksPathTraversal() throws Exception {
        Files.writeString(tempDir.resolve("secret.txt"), "secret");
        assertThat(storage.resolve("../secret.txt")).isEmpty();
        assertThat(storage.resolve("..%2Fsecret.txt")).isEmpty();
        assertThat(storage.resolve("a/b.png")).isEmpty();
        assertThat(storage.resolve("missing.png")).isEmpty();
        assertThat(storage.resolve(null)).isEmpty();
    }

    @Test
    void deleteRemovesFile() {
        String name = storage.store(7L, new MockMultipartFile("file", "x.png", "image/png", PNG));
        storage.delete(name);
        assertThat(storage.resolve(name)).isEmpty();
    }
}

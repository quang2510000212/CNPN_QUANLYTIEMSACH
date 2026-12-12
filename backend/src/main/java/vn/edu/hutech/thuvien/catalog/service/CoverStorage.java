package vn.edu.hutech.thuvien.catalog.service;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;
import java.util.UUID;
import java.util.regex.Pattern;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import vn.edu.hutech.thuvien.common.exception.BusinessException;

/**
 * Lưu ảnh bìa trên đĩa tại {app.upload-dir}/covers với tên book-{id}-{uuid}.{jpg|png}.
 * Định dạng xác định theo byte đầu của file (không tin tên file hay content-type do client gửi).
 */
@Component
public class CoverStorage {

    public static final long MAX_BYTES = 2L * 1024 * 1024;

    private static final Logger log = LoggerFactory.getLogger(CoverStorage.class);
    private static final Pattern SAFE_NAME = Pattern.compile("^[A-Za-z0-9][A-Za-z0-9._-]*$");

    private final Path dir;

    public CoverStorage(@Value("${app.upload-dir:uploads}") String uploadDir) {
        this.dir = Path.of(uploadDir, "covers").toAbsolutePath().normalize();
    }

    /** Ghi file ảnh mới, trả về tên file đã lưu. */
    public String store(Long bookId, MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BusinessException("Chưa chọn file ảnh bìa");
        }
        if (file.getSize() > MAX_BYTES) {
            throw new BusinessException("Ảnh bìa tối đa 2MB");
        }
        try {
            byte[] data = file.getBytes();
            String ext = detectExtension(data);
            if (ext == null) {
                throw new BusinessException("Ảnh bìa chỉ chấp nhận định dạng JPG hoặc PNG");
            }
            String filename = "book-" + bookId + "-" + UUID.randomUUID() + "." + ext;
            Files.createDirectories(dir);
            Files.write(dir.resolve(filename), data);
            return filename;
        } catch (IOException e) {
            throw new UncheckedIOException("Không lưu được ảnh bìa", e);
        }
    }

    /** Xóa file ảnh; lỗi khi xóa chỉ được log. */
    public void delete(String filename) {
        resolve(filename).ifPresent(path -> {
            try {
                Files.deleteIfExists(path);
            } catch (IOException e) {
                log.warn("Không xóa được ảnh bìa {}: {}", filename, e.getMessage());
            }
        });
    }

    /** Đường dẫn file nếu tên hợp lệ, nằm trong thư mục covers và tồn tại; chặn path traversal. */
    public Optional<Path> resolve(String filename) {
        if (filename == null || !SAFE_NAME.matcher(filename).matches() || filename.contains("..")) {
            return Optional.empty();
        }
        Path path = dir.resolve(filename).normalize();
        if (!path.startsWith(dir) || !Files.isRegularFile(path)) {
            return Optional.empty();
        }
        return Optional.of(path);
    }

    public MediaType contentType(String filename) {
        return filename.toLowerCase().endsWith(".png") ? MediaType.IMAGE_PNG : MediaType.IMAGE_JPEG;
    }

    private static String detectExtension(byte[] data) {
        if (data.length >= 3 && (data[0] & 0xFF) == 0xFF && (data[1] & 0xFF) == 0xD8 && (data[2] & 0xFF) == 0xFF) {
            return "jpg";
        }
        if (data.length >= 8 && (data[0] & 0xFF) == 0x89 && data[1] == 'P' && data[2] == 'N' && data[3] == 'G') {
            return "png";
        }
        return null;
    }
}

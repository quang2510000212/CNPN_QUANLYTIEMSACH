package vn.edu.hutech.thuvien.catalog.web;

import java.nio.file.Path;
import java.time.Duration;

import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import vn.edu.hutech.thuvien.catalog.service.CoverStorage;
import vn.edu.hutech.thuvien.common.exception.NotFoundException;

/** Phục vụ ảnh bìa công khai: GET /api/files/covers/{filename}. */
@RestController
@RequestMapping("/api/files")
public class FileController {

    private final CoverStorage storage;

    public FileController(CoverStorage storage) {
        this.storage = storage;
    }

    @GetMapping("/covers/{filename:.+}")
    public ResponseEntity<Resource> cover(@PathVariable String filename) {
        Path path = storage.resolve(filename).orElseThrow(() -> new NotFoundException("Không tìm thấy ảnh bìa"));
        return ResponseEntity.ok()
                .contentType(storage.contentType(filename))
                .cacheControl(CacheControl.maxAge(Duration.ofDays(30)).cachePublic())
                .body(new FileSystemResource(path));
    }
}

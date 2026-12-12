package vn.edu.hutech.thuvien.catalog.web;

import java.util.List;

import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import vn.edu.hutech.thuvien.catalog.service.BookSummary;
import vn.edu.hutech.thuvien.catalog.service.RecommendationService;

/**
 * Gợi ý sách (docs/api-contract.md mục 1 và 5): /api/me/recommendations cần đăng nhập,
 * /api/books/{id}/similar công khai (SecurityConfig).
 */
@RestController
public class RecommendationController {

    private final RecommendationService service;

    public RecommendationController(RecommendationService service) {
        this.service = service;
    }

    @GetMapping("/api/me/recommendations")
    public List<BookSummary> recommendations(JwtAuthenticationToken auth,
                                             @RequestParam(defaultValue = "10") int limit) {
        return service.recommendFor(auth.getToken().getSubject(), limit);
    }

    @GetMapping("/api/books/{id:\\d+}/similar")
    public List<BookSummary> similar(@PathVariable Long id, @RequestParam(defaultValue = "6") int limit) {
        return service.similar(id, limit);
    }
}

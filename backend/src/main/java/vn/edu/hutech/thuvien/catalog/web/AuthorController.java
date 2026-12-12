package vn.edu.hutech.thuvien.catalog.web;

import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import vn.edu.hutech.thuvien.catalog.service.AuthorService;

@RestController
@RequestMapping("/api/authors")
public class AuthorController extends CatalogItemController {

    public AuthorController(AuthorService service) {
        super(service);
    }
}

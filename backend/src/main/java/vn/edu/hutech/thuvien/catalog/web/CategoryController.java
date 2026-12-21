package vn.edu.hutech.thuvien.catalog.web;

import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import vn.edu.hutech.thuvien.catalog.service.CategoryService;

@RestController
@RequestMapping("/api/categories")
public class CategoryController extends CatalogItemController {

    public CategoryController(CategoryService service) {
        super(service);
    }
}

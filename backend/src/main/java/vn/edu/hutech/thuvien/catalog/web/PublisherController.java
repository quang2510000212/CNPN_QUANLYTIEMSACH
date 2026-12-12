package vn.edu.hutech.thuvien.catalog.web;

import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import vn.edu.hutech.thuvien.catalog.service.PublisherService;

@RestController
@RequestMapping("/api/publishers")
public class PublisherController extends CatalogItemController {

    public PublisherController(PublisherService service) {
        super(service);
    }
}

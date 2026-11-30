package com.srk.traveler.backend.catalog;

import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/services")
public class CatalogController {

    private final CatalogService catalogService;

    public CatalogController(CatalogService catalogService) {
        this.catalogService = catalogService;
    }

    @GetMapping
    public ServicesResponse list(@RequestParam(required = false) String category) {
        List<ServiceListing> services = catalogService.list(category);
        return new ServicesResponse(services);
    }

    public record ServicesResponse(List<ServiceListing> services) {
    }
}

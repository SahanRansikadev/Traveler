package com.srk.traveler.backend.admin;

import com.srk.traveler.backend.auth.SessionUserResolver;
import com.srk.traveler.backend.catalog.CatalogService;
import com.srk.traveler.backend.catalog.ServiceListing;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/services")
public class AdminServiceController {

    private final CatalogService catalogService;
    private final SessionUserResolver sessionUserResolver;

    public AdminServiceController(CatalogService catalogService, SessionUserResolver sessionUserResolver) {
        this.catalogService = catalogService;
        this.sessionUserResolver = sessionUserResolver;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ServiceListing create(
            @RequestBody(required = false) CatalogService.ServiceListingRequest request,
            HttpServletRequest servletRequest
    ) {
        sessionUserResolver.requireAdmin(servletRequest);
        return catalogService.create(request);
    }

    @PutMapping("/{id}")
    public ServiceListing update(
            @PathVariable String id,
            @RequestBody(required = false) CatalogService.ServiceListingRequest request,
            HttpServletRequest servletRequest
    ) {
        sessionUserResolver.requireAdmin(servletRequest);
        return catalogService.update(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable String id, HttpServletRequest request) {
        sessionUserResolver.requireAdmin(request);
        catalogService.delete(id);
    }
}

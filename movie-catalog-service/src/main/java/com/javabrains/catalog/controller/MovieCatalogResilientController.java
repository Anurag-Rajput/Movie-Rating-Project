package com.javabrains.catalog.controller;

import com.javabrains.catalog.model.CatalogResponse;
import com.javabrains.catalog.service.CatalogResilienceService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class MovieCatalogResilientController {
    private final CatalogResilienceService catalogService;

    public MovieCatalogResilientController(CatalogResilienceService catalogService) {
        this.catalogService = catalogService;
    }

    @GetMapping("/catalog-resilient/{userId}")
    public CatalogResponse getCatalog(@PathVariable String userId) {
        return catalogService.getCatalog(userId);
    }
}

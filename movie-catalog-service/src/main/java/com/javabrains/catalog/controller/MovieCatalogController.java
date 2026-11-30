package com.javabrains.catalog.controller;

import com.javabrains.catalog.model.CatalogResponse;
import com.javabrains.catalog.service.CatalogService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class MovieCatalogController {
    private final CatalogService catalogService;

    public MovieCatalogController(CatalogService catalogService) {
        this.catalogService = catalogService;
    }

    @GetMapping("/catalog/{userId}")
    public CatalogResponse getCatalog(@PathVariable String userId) {
        return catalogService.getCatalog(userId);
    }
}

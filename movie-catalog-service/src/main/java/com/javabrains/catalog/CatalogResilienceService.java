package com.javabrains.catalog;

import com.netflix.hystrix.contrib.javanica.annotation.HystrixCommand;
import org.springframework.stereotype.Service;

@Service
public class CatalogResilienceService {
    private final CatalogService catalogService;

    public CatalogResilienceService(CatalogService catalogService) {
        this.catalogService = catalogService;
    }

    @HystrixCommand(fallbackMethod = "getFallbackCatalog")
    public CatalogResponse getCatalog(String userId) {
        return catalogService.getCatalog(userId);
    }

    public CatalogResponse getFallbackCatalog(String userId, Throwable cause) {
        return new CatalogResponse(userId, java.util.Collections.emptyList(), true,
                "Catalog temporarily unavailable; try again later.");
    }
}

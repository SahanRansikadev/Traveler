package com.srk.traveler.backend.catalog;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "catalog_seed_markers")
public class CatalogSeedMarker {

    @Id
    private String id;

    protected CatalogSeedMarker() {
    }

    public CatalogSeedMarker(String id) {
        this.id = id;
    }
}

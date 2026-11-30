package com.srk.traveler.backend.catalog;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ServiceListingRepository extends JpaRepository<ServiceListing, String> {
    List<ServiceListing> findAllByCategoryOrderByNameAsc(String category);
}

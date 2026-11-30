package com.srk.traveler.backend.catalog;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ServiceListingRepository extends JpaRepository<ServiceListing, String> {
    List<ServiceListing> findAllByCategoryOrderByNameAsc(String category);

    List<ServiceListing> findAllByAgencyIdOrderByNameAsc(Long agencyId);

    Optional<ServiceListing> findByIdAndAgencyId(String id, Long agencyId);
}

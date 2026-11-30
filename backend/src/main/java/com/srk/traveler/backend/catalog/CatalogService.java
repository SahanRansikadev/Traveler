package com.srk.traveler.backend.catalog;

import java.net.URI;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class CatalogService {

    private static final Set<String> CATEGORIES = Set.of("hotel", "transport", "travel");
    private static final String PRICE_PATTERN = "^LKR\\s+(?:0|[1-9]\\d*|[1-9]\\d{0,2}(?:,\\d{3})+)(?:\\.\\d{2})?$";

    private final ServiceListingRepository repository;

    public CatalogService(ServiceListingRepository repository) {
        this.repository = repository;
    }

    @Transactional(readOnly = true)
    public List<ServiceListing> list(String category) {
        if (category == null || category.isBlank()) {
            return repository.findAll();
        }

        String normalizedCategory = category.trim().toLowerCase(Locale.ROOT);
        if (!CATEGORIES.contains(normalizedCategory)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Choose a valid service category.");
        }
        return repository.findAllByCategoryOrderByNameAsc(normalizedCategory);
    }

    @Transactional
    public ServiceListing create(ServiceListingRequest request) {
        return create(request, null);
    }

    @Transactional
    public ServiceListing createForAgency(ServiceListingRequest request, Long agencyId) {
        return create(request, agencyId);
    }

    private ServiceListing create(ServiceListingRequest request, Long agencyId) {
        ValidatedListing listing = validate(request);
        return repository.save(new ServiceListing(
                UUID.randomUUID().toString(),
                listing.category(),
                listing.name(),
                listing.country(),
                listing.location(),
                listing.rating(),
                listing.price(),
                listing.image(),
                listing.description(),
                listing.facilities(),
                agencyId
        ));
    }

    @Transactional
    public ServiceListing update(String id, ServiceListingRequest request) {
        ServiceListing existing = repository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Service not found."));
        ValidatedListing listing = validate(request);
        existing.update(
                listing.category(),
                listing.name(),
                listing.country(),
                listing.location(),
                listing.rating(),
                listing.price(),
                listing.image(),
                listing.description(),
                listing.facilities()
        );
        return repository.save(existing);
    }

    @Transactional
    public ServiceListing updateForAgency(String id, Long agencyId, ServiceListingRequest request) {
        return updateForAgency(id, agencyId, request, null);
    }

    @Transactional
    public ServiceListing updateForAgency(
            String id,
            Long agencyId,
            ServiceListingRequest request,
            List<String> allowedCategories
    ) {
        ServiceListing existing = repository.findByIdAndAgencyId(id, agencyId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Service not found."));
        if (allowedCategories != null && !allowedCategories.contains(existing.getCategory())) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Service not found.");
        }
        ValidatedListing listing = validate(request);
        if (allowedCategories != null && !allowedCategories.contains(listing.category())) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Your account is not assigned to manage this service type."
            );
        }
        existing.update(
                listing.category(),
                listing.name(),
                listing.country(),
                listing.location(),
                listing.rating(),
                listing.price(),
                listing.image(),
                listing.description(),
                listing.facilities()
        );
        return repository.save(existing);
    }

    @Transactional
    public void delete(String id) {
        if (!repository.existsById(id)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Service not found.");
        }
        repository.deleteById(id);
    }

    @Transactional
    public void deleteForAgency(String id, Long agencyId) {
        deleteForAgency(id, agencyId, null);
    }

    @Transactional
    public void deleteForAgency(String id, Long agencyId, List<String> allowedCategories) {
        ServiceListing listing = repository.findByIdAndAgencyId(id, agencyId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Service not found."));
        if (allowedCategories != null && !allowedCategories.contains(listing.getCategory())) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Service not found.");
        }
        repository.delete(listing);
    }

    @Transactional(readOnly = true)
    public List<ServiceListing> listForAgency(Long agencyId) {
        return repository.findAllByAgencyIdOrderByNameAsc(agencyId);
    }

    private ValidatedListing validate(ServiceListingRequest request) {
        if (request == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Enter the service details.");
        }

        String category = required(request.category(), "category", 20).toLowerCase(Locale.ROOT);
        if (!CATEGORIES.contains(category)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Choose a valid service category.");
        }
        String name = required(request.name(), "name", 120);
        String country = required(request.country(), "country", 100);
        String location = required(request.location(), "location", 160);
        String rating = required(request.rating(), "rating", 8);
        try {
            double numericRating = Double.parseDouble(rating);
            if (!Double.isFinite(numericRating) || numericRating < 0 || numericRating > 5) {
                throw new NumberFormatException();
            }
        } catch (NumberFormatException exception) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Rating must be between 0 and 5.");
        }

        String price = required(request.price(), "price", 60);
        if (!price.matches(PRICE_PATTERN)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Enter the price in LKR.");
        }
        String image = required(request.image(), "image", 1000);
        try {
            URI imageUri = URI.create(image);
            if (!imageUri.isAbsolute()
                    || imageUri.getHost() == null
                    || (!"https".equalsIgnoreCase(imageUri.getScheme())
                    && !"http".equalsIgnoreCase(imageUri.getScheme()))) {
                throw new IllegalArgumentException();
            }
        } catch (IllegalArgumentException exception) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Enter a valid image URL.");
        }
        String description = required(request.description(), "description", 4000);
        if (request.facilities() != null && request.facilities().stream().anyMatch(Objects::isNull)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Facilities cannot contain empty values.");
        }
        List<String> facilities = request.facilities() == null
                ? List.of()
                : request.facilities().stream()
                        .map(String::trim)
                        .filter(value -> !value.isEmpty())
                        .toList();
        if (facilities.size() > 20 || facilities.stream().anyMatch(value -> value.length() > 120)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Enter up to 20 facilities of 120 characters each.");
        }

        return new ValidatedListing(
                category, name, country, location, rating, price, image, description, facilities
        );
    }

    private String required(String value, String field, int maximumLength) {
        String normalized = value == null ? "" : value.trim();
        if (normalized.isEmpty() || normalized.length() > maximumLength) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Enter a " + field + " of up to " + maximumLength + " characters."
            );
        }
        return normalized;
    }

    public record ServiceListingRequest(
            String category,
            String name,
            String country,
            String location,
            String rating,
            String price,
            String image,
            String description,
            List<String> facilities
    ) {
    }

    private record ValidatedListing(
            String category,
            String name,
            String country,
            String location,
            String rating,
            String price,
            String image,
            String description,
            List<String> facilities
    ) {
    }
}

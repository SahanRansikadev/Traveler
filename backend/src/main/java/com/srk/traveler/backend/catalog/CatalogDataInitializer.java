package com.srk.traveler.backend.catalog;

import java.util.List;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class CatalogDataInitializer implements CommandLineRunner {

    private static final String INITIAL_CATALOG_MARKER = "default-catalog-v1";

    private final ServiceListingRepository listingRepository;
    private final CatalogSeedMarkerRepository markerRepository;

    public CatalogDataInitializer(
            ServiceListingRepository listingRepository,
            CatalogSeedMarkerRepository markerRepository
    ) {
        this.listingRepository = listingRepository;
        this.markerRepository = markerRepository;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (markerRepository.existsById(INITIAL_CATALOG_MARKER)) {
            return;
        }

        if (listingRepository.count() == 0) {
            listingRepository.saveAll(defaultListings());
        }
        markerRepository.save(new CatalogSeedMarker(INITIAL_CATALOG_MARKER));
    }

    private List<ServiceListing> defaultListings() {
        return List.of(
                listing("ella-grand", "hotel", "Ella Grand View", "Ella, Sri Lanka", "4.9", "LKR 18,500",
                        "https://res.cloudinary.com/dt2xaqo32/image/upload/v1793513222/Gemini_Generated_Image_aygsx2aygsx2aygs_eiuy8b.jpg",
                        "Wake up to misty mountain views, tea country trails, and the charm of Ella.",
                        "Mountain views", "Tea country trails", "Garden", "Breakfast"),
                listing("galle-fort", "hotel", "Galle Fort House", "Galle, Sri Lanka", "4.8", "LKR 22,000",
                        "https://res.cloudinary.com/dt2xaqo32/image/upload/v1793454699/454952-sri-lanka-wallpaper_hl4gwv.jpg",
                        "A relaxed coastal stay close to Galle Fort, historic streets, and the beach.",
                        "Near Galle Fort", "Coastal access", "Air conditioning", "Free Wi-Fi"),
                listing("sigiriya-lodge", "hotel", "Sigiriya Jungle Lodge", "Sigiriya, Sri Lanka", "4.7", "LKR 16,000",
                        "https://res.cloudinary.com/dt2xaqo32/image/upload/v1793544504/5d0ff2b4b6e6857f1e14ebf3b4fa1cd912f578b6a641a0e3d8271cfc5e1c891c_yoshoy.avif",
                        "Stay among tropical gardens with easy access to Sigiriya Rock and local wildlife.",
                        "Tropical gardens", "Near Sigiriya Rock", "On-site dining", "Parking"),
                listing("ella-train", "transport", "Scenic Ella Train", "Kandy to Ella", "4.9", "LKR 3,500",
                        "https://res.cloudinary.com/dt2xaqo32/image/upload/v1793513222/Gemini_Generated_Image_aygsx2aygsx2aygs_eiuy8b.jpg",
                        "Travel through tea estates and mountain scenery on Sri Lanka's famous hill-country railway.",
                        "Scenic rail journey", "Reserved seating", "Luggage space", "Hill-country route"),
                listing("airport-transfer", "transport", "Airport Transfer", "Colombo Airport", "4.8", "LKR 12,000",
                        "https://res.cloudinary.com/dt2xaqo32/image/upload/v1793453480/3558149_latkif.jpg",
                        "Arrange a comfortable private transfer between the airport and your accommodation.",
                        "Private vehicle", "Airport pickup", "Luggage space", "Air conditioning"),
                listing("southern-driver", "transport", "Southern Coast Driver", "Galle and the South", "4.7", "LKR 15,000",
                        "https://res.cloudinary.com/dt2xaqo32/image/upload/v1793454699/454952-sri-lanka-wallpaper_hl4gwv.jpg",
                        "Explore southern coastal towns with a private driver for your day's journey.",
                        "Private driver", "Flexible stops", "Hotel pickup", "Air conditioning"),
                listing("island-highlights", "travel", "Island Highlights", "Colombo, Sigiriya and Kandy", "4.9", "LKR 85,000",
                        "https://res.cloudinary.com/dt2xaqo32/image/upload/v1793544504/5d0ff2b4b6e6857f1e14ebf3b4fa1cd912f578b6a641a0e3d8271cfc5e1c891c_yoshoy.avif",
                        "Discover ancient landmarks, lively cities, and cultural highlights on one island route.",
                        "Guided sightseeing", "Local transport", "Cultural landmarks", "Multi-stop itinerary"),
                listing("hill-country-escape", "travel", "Hill Country Escape", "Kandy, Nuwara Eliya and Ella", "4.8", "LKR 72,000",
                        "https://res.cloudinary.com/dt2xaqo32/image/upload/v1793513222/Gemini_Generated_Image_aygsx2aygsx2aygs_eiuy8b.jpg",
                        "Spend your trip among mountain views, cool-climate towns, and tea plantations.",
                        "Mountain routes", "Tea plantation visits", "Local transport", "Multi-stop itinerary"),
                listing("southern-coast", "travel", "Southern Coast Getaway", "Galle, Mirissa and Tangalle", "4.7", "LKR 68,000",
                        "https://res.cloudinary.com/dt2xaqo32/image/upload/v1793454699/454952-sri-lanka-wallpaper_hl4gwv.jpg",
                        "Enjoy historic coastal towns, golden beaches, and a slower southern rhythm.",
                        "Coastal towns", "Beach visits", "Local transport", "Flexible itinerary")
        );
    }

    private ServiceListing listing(
            String id,
            String category,
            String name,
            String location,
            String rating,
            String price,
            String image,
            String description,
            String... facilities
    ) {
        return new ServiceListing(
                id,
                category,
                name,
                "Sri Lanka",
                location,
                rating,
                price,
                image,
                description,
                List.of(facilities)
        );
    }
}

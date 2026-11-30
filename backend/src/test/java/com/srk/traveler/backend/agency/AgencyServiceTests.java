package com.srk.traveler.backend.agency;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.srk.traveler.backend.auth.AuthService;
import com.srk.traveler.backend.booking.BookingService;
import com.srk.traveler.backend.catalog.CatalogService;
import com.srk.traveler.backend.catalog.ServiceListing;
import com.srk.traveler.backend.user.User;
import com.srk.traveler.backend.user.UserRepository;
import com.srk.traveler.backend.user.UserRole;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@SpringBootTest
@Transactional
class AgencyServiceTests {

    @Autowired
    private AuthService authService;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private AgencyService agencyService;

    @Autowired
    private CatalogService catalogService;

    @Autowired
    private BookingService bookingService;

    @Test
    void agentListingsAndBookingsAreScopedToTheirAgency() {
        User agent = createAgent("agent@example.com");
        Agency agency = agencyService.create(new AgencyService.AgencyRequest(
                "Island Travel", "contact@island.example", "0771234567", "Colombo", "Local tours", agent.getId()
        ));
        ServiceListing listing = catalogService.createForAgency(
                new CatalogService.ServiceListingRequest(
                        "travel",
                        "Coast Tour",
                        "Sri Lanka",
                        "Galle",
                        "4.8",
                        "LKR 25,000",
                        "https://example.com/coast.jpg",
                        "A guided coastal trip.",
                        List.of("Guide")
                ),
                agency.getId()
        );
        User customer = authService.register("Traveler", "traveler@example.com", "password123");
        String reference = bookingService.create(customer, new BookingService.CreateBookingRequest(
                "travel",
                listing.getId(),
                "Guest",
                "guest@example.com",
                "0777654321",
                LocalDate.now().plusDays(2),
                1,
                ""
        ));

        assertEquals(agency.getId(), catalogService.listForAgency(agency.getId()).get(0).getAgencyId());
        assertEquals(reference, bookingService.listForAgency(agency.getId()).get(0).reference());
        assertEquals(agency.getId(), bookingService.listForAgency(agency.getId()).get(0).agencyId());
        assertThrows(
                ResponseStatusException.class,
                () -> catalogService.updateForAgency(
                        "ella-grand",
                        agency.getId(),
                        new CatalogService.ServiceListingRequest(
                                "hotel", "Changed", "Sri Lanka", "Ella", "4.8", "LKR 10,000",
                                "https://example.com/hotel.jpg", "Changed listing", List.of()
                        )
                )
        );
    }

    @Test
    void anAgentCannotBeAssignedToMultipleAgencies() {
        User agent = createAgent("agent@example.com");
        agencyService.create(new AgencyService.AgencyRequest(
                "First Agency", "first@example.com", "0771234567", "Colombo", "", agent.getId()
        ));

        assertThrows(
                ResponseStatusException.class,
                () -> agencyService.create(new AgencyService.AgencyRequest(
                        "Second Agency", "second@example.com", "0777654321", "Kandy", "", agent.getId()
                ))
        );
    }

    @Test
    void agentProfileStoresMultipleAllowedTypesAndRejectsUnassignedTypes() {
        User agent = createAgent("agent@example.com");
        Agency agency = agencyService.assignAgent(agent, List.of("hotel", "travel"));

        assertEquals(List.of("hotel", "travel"), agency.getServiceTypes());
        assertThrows(
                ResponseStatusException.class,
                () -> agencyService.requireAllowedServiceType(agency, "transport")
        );

        Agency updated = agencyService.updateAgentProfile(agent.getId(), new AgencyService.AgentProfileRequest(
                "Island Stays",
                "Island Stays (Pvt) Ltd",
                "contact@island.example",
                "0771234567",
                "Galle",
                "Boutique accommodation"
        ));
        assertEquals("Island Stays", updated.getName());
        assertEquals("Island Stays (Pvt) Ltd", updated.getRegistrationName());
        assertEquals("contact@island.example", updated.getEmail());
        assertEquals(List.of("hotel", "travel"), updated.getServiceTypes());
    }

    private User createAgent(String email) {
        User agent = authService.register("Agency Agent", email, "password123");
        agent.setRole(UserRole.AGENT);
        return userRepository.save(agent);
    }
}

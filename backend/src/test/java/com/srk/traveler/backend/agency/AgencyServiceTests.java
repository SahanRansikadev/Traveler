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
    void agentMustReceiveApprovalBeforeManagingRequestedServiceTypes() {
        User agent = createAgent("agent@example.com");
        AgentServiceRequest request = agencyService.submitServiceRequest(agent.getId(),
                new AgencyService.AgentServiceRequestRequest(
                        "Island Stays",
                        "Island Stays (Pvt) Ltd",
                        "0771234567",
                        "Galle",
                        "Boutique accommodation",
                        List.of("hotel", "travel")
                ));

        assertEquals(AgentServiceRequestStatus.PENDING, request.getStatus());
        assertEquals(java.util.Optional.empty(), agencyService.findOptionalForAgent(agent.getId()));

        AgentServiceRequest approved = agencyService.reviewServiceRequest(request.getId(), true);
        Agency agency = agencyService.findForAgent(agent.getId());
        assertEquals(AgentServiceRequestStatus.APPROVED, approved.getStatus());
        assertEquals(List.of("hotel", "travel"), agency.getServiceTypes());
        assertEquals("Island Stays (Pvt) Ltd", agency.getRegistrationName());
        assertThrows(
                ResponseStatusException.class,
                () -> agencyService.requireAllowedServiceType(agency, "transport")
        );
    }

    @Test
    void anAgentCanOnlyRequestUnapprovedServicesAndAtMostThreeTypes() {
        User agent = createAgent("agent@example.com");
        AgentServiceRequest request = agencyService.submitServiceRequest(agent.getId(),
                new AgencyService.AgentServiceRequestRequest(
                        "Island Stays", "Island Stays Ltd", "0771234567", "Galle", "", List.of("hotel")
                ));
        agencyService.reviewServiceRequest(request.getId(), true);

        assertThrows(ResponseStatusException.class, () -> agencyService.submitServiceRequest(agent.getId(),
                new AgencyService.AgentServiceRequestRequest(
                        "Island Stays", "Island Stays Ltd", "0771234567", "Galle", "", List.of("hotel")
                )));

        AgentServiceRequest secondRequest = agencyService.submitServiceRequest(agent.getId(),
                new AgencyService.AgentServiceRequestRequest(
                        "Island Stays", "Island Stays Ltd", "0771234567", "Galle", "",
                        List.of("transport", "travel")
                ));
        agencyService.reviewServiceRequest(secondRequest.getId(), true);
        assertThrows(ResponseStatusException.class, () -> agencyService.submitServiceRequest(agent.getId(),
                new AgencyService.AgentServiceRequestRequest(
                        "Island Stays", "Island Stays Ltd", "0771234567", "Galle", "", List.of("travel")
                )));
        assertEquals(AgentServiceRequestStatus.APPROVED, secondRequest.getStatus());
    }

    @Test
    void cancelledRequestDoesNotCreateAnAgencyAndCannotBeReviewedAgain() {
        User agent = createAgent("agent@example.com");
        AgentServiceRequest request = agencyService.submitServiceRequest(agent.getId(),
                new AgencyService.AgentServiceRequestRequest(
                        "Island Stays", "Island Stays Ltd", "0771234567", "Galle", "", List.of("hotel")
                ));

        AgentServiceRequest cancelled = agencyService.reviewServiceRequest(request.getId(), false);

        assertEquals(AgentServiceRequestStatus.CANCELLED, cancelled.getStatus());
        assertEquals(java.util.Optional.empty(), agencyService.findOptionalForAgent(agent.getId()));
        assertThrows(ResponseStatusException.class,
                () -> agencyService.reviewServiceRequest(request.getId(), true));
    }

    private User createAgent(String email) {
        User agent = authService.register("Agency Agent", email, "password123");
        agent.setRole(UserRole.AGENT);
        return userRepository.save(agent);
    }
}

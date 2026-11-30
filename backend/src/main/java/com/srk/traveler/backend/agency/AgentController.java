package com.srk.traveler.backend.agency;

import com.srk.traveler.backend.auth.SessionUserResolver;
import com.srk.traveler.backend.booking.BookingService;
import com.srk.traveler.backend.catalog.CatalogService;
import com.srk.traveler.backend.catalog.ServiceListing;
import com.srk.traveler.backend.user.User;
import jakarta.servlet.http.HttpServletRequest;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/agent")
public class AgentController {

    private final AgencyService agencyService;
    private final BookingService bookingService;
    private final CatalogService catalogService;
    private final SessionUserResolver sessionUserResolver;

    public AgentController(
            AgencyService agencyService,
            BookingService bookingService,
            CatalogService catalogService,
            SessionUserResolver sessionUserResolver
    ) {
        this.agencyService = agencyService;
        this.bookingService = bookingService;
        this.catalogService = catalogService;
        this.sessionUserResolver = sessionUserResolver;
    }

    @GetMapping
    @Transactional
    public AgentDashboardResponse dashboard(HttpServletRequest request) {
        User agent = sessionUserResolver.requireAgent(request);
        Agency agency = agencyService.findOptionalForAgent(agent.getId()).orElse(null);
        return new AgentDashboardResponse(
                agent.getName(),
                agent.getEmail(),
                agency == null ? null : AgencyProfile.from(agency),
                agency == null ? List.of() : catalogService.listForAgency(agency.getId()).stream()
                        .filter(service -> agency.getServiceTypes().contains(service.getCategory()))
                        .toList(),
                agency == null ? List.of() : bookingService.listForAgency(agency.getId(), agency.getServiceTypes()),
                agencyService.serviceRequestsForAgent(agent.getId()).stream()
                        .map(AgentServiceRequestSummary::from)
                        .toList()
        );
    }

    @PostMapping("/service-requests")
    @ResponseStatus(HttpStatus.CREATED)
    @Transactional
    public AgentServiceRequestSummary submitServiceRequest(
            @RequestBody(required = false) AgencyService.AgentServiceRequestRequest serviceRequest,
            HttpServletRequest request
    ) {
        User agent = sessionUserResolver.requireAgent(request);
        return AgentServiceRequestSummary.from(agencyService.submitServiceRequest(agent.getId(), serviceRequest));
    }

    @PostMapping("/services")
    @ResponseStatus(HttpStatus.CREATED)
    public ServiceListing createService(
            @RequestBody(required = false) CatalogService.ServiceListingRequest listing,
            HttpServletRequest request
    ) {
        Agency agency = requireAgency(request);
        agencyService.requireAllowedServiceType(agency, listing == null ? null : listing.category());
        return catalogService.createForAgency(listing, agency.getId());
    }

    @PutMapping("/services/{id}")
    public ServiceListing updateService(
            @PathVariable String id,
            @RequestBody(required = false) CatalogService.ServiceListingRequest listing,
            HttpServletRequest request
    ) {
        Agency agency = requireAgency(request);
        return catalogService.updateForAgency(id, agency.getId(), listing, agency.getServiceTypes());
    }

    @DeleteMapping("/services/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteService(@PathVariable String id, HttpServletRequest request) {
        Agency agency = requireAgency(request);
        catalogService.deleteForAgency(id, agency.getId(), agency.getServiceTypes());
    }

    @PatchMapping("/bookings/{reference}")
    public BookingService.BookingResponse updateBooking(
            @PathVariable String reference,
            @RequestBody(required = false) BookingService.UpdateBookingRequest booking,
            HttpServletRequest request
    ) {
        Agency agency = requireAgency(request);
        return bookingService.updateForAgency(agency.getId(), reference, booking, agency.getServiceTypes());
    }

    private Agency requireAgency(HttpServletRequest request) {
        User agent = sessionUserResolver.requireAgent(request);
        return agencyService.findForAgent(agent.getId());
    }

    public record AgencyProfile(
            Long id,
            String name,
            String email,
            String phone,
            String location,
            String registrationName,
            String description,
            List<String> serviceTypes
    ) {
        static AgencyProfile from(Agency agency) {
            return new AgencyProfile(
                    agency.getId(),
                    agency.getName(),
                    agency.getEmail(),
                    agency.getPhone(),
                    agency.getLocation(),
                    agency.getRegistrationName(),
                    agency.getDescription(),
                    agency.getServiceTypes()
            );
        }
    }

    public record AgentDashboardResponse(
            String agentName,
            String agentEmail,
            AgencyProfile agency,
            List<ServiceListing> services,
            List<BookingService.BookingResponse> bookings,
            List<AgentServiceRequestSummary> serviceRequests
    ) {
    }

    public record AgentServiceRequestSummary(
            Long id,
            Long agentUserId,
            String agentName,
            String agentEmail,
            String companyName,
            String registrationName,
            String phone,
            String location,
            String description,
            List<String> serviceTypes,
            String status,
            java.time.Instant createdAt
    ) {
        static AgentServiceRequestSummary from(AgentServiceRequest serviceRequest) {
            User agent = serviceRequest.getAgent();
            return new AgentServiceRequestSummary(
                    serviceRequest.getId(),
                    agent.getId(),
                    agent.getName(),
                    agent.getEmail(),
                    serviceRequest.getCompanyName(),
                    serviceRequest.getRegistrationName(),
                    serviceRequest.getPhone(),
                    serviceRequest.getLocation(),
                    serviceRequest.getDescription(),
                    serviceRequest.getServiceTypes(),
                    serviceRequest.getStatus().name(),
                    serviceRequest.getCreatedAt()
            );
        }
    }
}

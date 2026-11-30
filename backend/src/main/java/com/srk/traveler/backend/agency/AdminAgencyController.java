package com.srk.traveler.backend.agency;

import com.srk.traveler.backend.auth.SessionUserResolver;
import com.srk.traveler.backend.user.User;
import jakarta.servlet.http.HttpServletRequest;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/agencies")
public class AdminAgencyController {

    private final AgencyService agencyService;
    private final SessionUserResolver sessionUserResolver;

    public AdminAgencyController(AgencyService agencyService, SessionUserResolver sessionUserResolver) {
        this.agencyService = agencyService;
        this.sessionUserResolver = sessionUserResolver;
    }

    @GetMapping
    @Transactional(readOnly = true)
    public AgenciesResponse list(HttpServletRequest request) {
        sessionUserResolver.requireAdmin(request);
        return new AgenciesResponse(agencyService.list().stream().map(AgencySummary::from).toList());
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Transactional
    public AgencySummary create(
            @RequestBody(required = false) AgencyService.AgencyRequest request,
            HttpServletRequest servletRequest
    ) {
        sessionUserResolver.requireAdmin(servletRequest);
        return AgencySummary.from(agencyService.create(request));
    }

    @PutMapping("/{id}")
    @Transactional
    public AgencySummary update(
            @PathVariable Long id,
            @RequestBody(required = false) AgencyService.AgencyRequest request,
            HttpServletRequest servletRequest
    ) {
        sessionUserResolver.requireAdmin(servletRequest);
        return AgencySummary.from(agencyService.update(id, request));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id, HttpServletRequest request) {
        sessionUserResolver.requireAdmin(request);
        agencyService.delete(id);
    }

    @GetMapping("/service-requests")
    @Transactional(readOnly = true)
    public ServiceRequestsResponse listServiceRequests(HttpServletRequest request) {
        sessionUserResolver.requireAdmin(request);
        return new ServiceRequestsResponse(agencyService.listServiceRequests().stream()
                .map(AgentServiceRequestSummary::from)
                .toList());
    }

    @PostMapping("/service-requests/{id}/approve")
    @Transactional
    public AgentServiceRequestSummary approveServiceRequest(@PathVariable Long id, HttpServletRequest request) {
        sessionUserResolver.requireAdmin(request);
        return AgentServiceRequestSummary.from(agencyService.reviewServiceRequest(id, true));
    }

    @PostMapping("/service-requests/{id}/cancel")
    @Transactional
    public AgentServiceRequestSummary cancelServiceRequest(@PathVariable Long id, HttpServletRequest request) {
        sessionUserResolver.requireAdmin(request);
        return AgentServiceRequestSummary.from(agencyService.reviewServiceRequest(id, false));
    }

    public record AgencySummary(
            Long id,
            String name,
            String email,
            String phone,
            String location,
            String description,
            String registrationName,
            List<String> serviceTypes,
            Long agentUserId,
            String agentName,
            String agentEmail
    ) {
        static AgencySummary from(Agency agency) {
            User agent = agency.getAgent();
            return new AgencySummary(
                    agency.getId(),
                    agency.getName(),
                    agency.getEmail(),
                    agency.getPhone(),
                    agency.getLocation(),
                    agency.getDescription(),
                    agency.getRegistrationName(),
                    agency.getServiceTypes(),
                    agent == null ? null : agent.getId(),
                    agent == null ? null : agent.getName(),
                    agent == null ? null : agent.getEmail()
            );
        }
    }

    public record AgenciesResponse(List<AgencySummary> agencies) {
    }

    public record ServiceRequestsResponse(List<AgentServiceRequestSummary> serviceRequests) {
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

package com.srk.traveler.backend.agency;

import com.srk.traveler.backend.catalog.ServiceListing;
import com.srk.traveler.backend.catalog.ServiceListingRepository;
import com.srk.traveler.backend.user.User;
import com.srk.traveler.backend.user.UserRepository;
import com.srk.traveler.backend.user.UserRole;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class AgencyService {

    private static final Pattern EMAIL_PATTERN = Pattern.compile("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$");
    private static final Set<String> SERVICE_TYPES = Set.of("hotel", "transport", "travel");

    private final AgencyRepository agencyRepository;
    private final AgentServiceRequestRepository serviceRequestRepository;
    private final UserRepository userRepository;
    private final ServiceListingRepository listingRepository;

    public AgencyService(
            AgencyRepository agencyRepository,
            AgentServiceRequestRepository serviceRequestRepository,
            UserRepository userRepository,
            ServiceListingRepository listingRepository
    ) {
        this.agencyRepository = agencyRepository;
        this.serviceRequestRepository = serviceRequestRepository;
        this.userRepository = userRepository;
        this.listingRepository = listingRepository;
    }

    @Transactional(readOnly = true)
    public List<Agency> list() {
        return agencyRepository.findAllByOrderByNameAsc();
    }

    @Transactional
    public Agency findForAgent(Long userId) {
        return agencyRepository.findByAgent_Id(userId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "Submit your agency details and service types for approval first."
                ));
    }

    @Transactional(readOnly = true)
    public java.util.Optional<Agency> findOptionalForAgent(Long userId) {
        return agencyRepository.findByAgent_Id(userId);
    }

    @Transactional
    public Agency create(AgencyRequest request) {
        ValidatedAgency agency = validate(request, null);
        return agencyRepository.save(new Agency(
                agency.name(),
                agency.email(),
                agency.phone(),
                agency.location(),
                agency.registrationName(),
                agency.description(),
                agency.agent(),
                agency.serviceTypes()
        ));
    }

    @Transactional
    public Agency update(Long id, AgencyRequest request) {
        Agency existing = agencyRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Agency not found."));
        ValidatedAgency agency = validate(request, id);

        User previousAgent = existing.getAgent();
        if (previousAgent != null
                && (agency.agent() == null || !previousAgent.getId().equals(agency.agent().getId()))) {
            previousAgent.setRole(UserRole.USER);
            userRepository.save(previousAgent);
            serviceRequestRepository.deleteAllByAgent_Id(previousAgent.getId());
        }

        existing.update(
                agency.name(),
                agency.email(),
                agency.phone(),
                agency.location(),
                agency.registrationName(),
                agency.description(),
                agency.agent(),
                agency.serviceTypes()
        );
        return agencyRepository.save(existing);
    }

    @Transactional
    public void unassignAgent(Long userId) {
        agencyRepository.findByAgent_Id(userId).ifPresent(Agency::unassignAgent);
        serviceRequestRepository.deleteAllByAgent_Id(userId);
    }

    @Transactional(readOnly = true)
    public List<String> serviceTypesForAgent(Long userId) {
        return agencyRepository.findByAgent_Id(userId)
                .map(Agency::getServiceTypes)
                .orElse(List.of());
    }

    @Transactional
    public AgentServiceRequest submitServiceRequest(Long userId, AgentServiceRequestRequest request) {
        if (request == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Enter your company details and service types.");
        }
        User agent = userRepository.findById(userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Agent account not found."));
        if (agent.getRole() != UserRole.AGENT) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only agents can request service types.");
        }
        if (serviceRequestRepository.existsByAgent_IdAndStatus(userId, AgentServiceRequestStatus.PENDING)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "You already have a service request awaiting approval.");
        }
        String name = required(request.companyName(), "company name", 120);
        String registrationName = required(request.registrationName(), "registered name", 120);
        String phone = required(request.phone(), "contact phone", 25);
        if (phone.length() < 7) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Enter a valid contact phone number.");
        }
        String location = required(request.location(), "location", 160);
        String description = request.description() == null ? "" : request.description().trim();
        if (description.length() > 2000) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Profile description cannot exceed 2000 characters.");
        }
        List<String> serviceTypes = normalizeServiceTypes(request.serviceTypes(), true);
        List<String> alreadyApproved = agencyRepository.findByAgent_Id(userId)
                .map(Agency::getServiceTypes)
                .orElse(List.of());
        if (serviceTypes.stream().anyMatch(alreadyApproved::contains)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Choose only service types not already approved.");
        }
        if (alreadyApproved.size() + serviceTypes.size() > SERVICE_TYPES.size()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "An agent can have at most three service types.");
        }
        return serviceRequestRepository.save(new AgentServiceRequest(
                agent,
                name,
                registrationName,
                phone,
                location,
                description,
                serviceTypes
        ));
    }

    @Transactional(readOnly = true)
    public List<AgentServiceRequest> serviceRequestsForAgent(Long userId) {
        return serviceRequestRepository.findAllByAgent_IdOrderByCreatedAtDesc(userId);
    }

    @Transactional(readOnly = true)
    public List<AgentServiceRequest> listServiceRequests() {
        return serviceRequestRepository.findAllByOrderByCreatedAtDesc();
    }

    @Transactional
    public AgentServiceRequest reviewServiceRequest(Long requestId, boolean approve) {
        AgentServiceRequest serviceRequest = serviceRequestRepository.findById(requestId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Service request not found."));
        if (serviceRequest.getStatus() != AgentServiceRequestStatus.PENDING) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "This service request has already been reviewed.");
        }
        if (approve) {
            User agent = serviceRequest.getAgent();
            if (agent.getRole() != UserRole.AGENT) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "The agent account is no longer active.");
            }
            Agency agency = agencyRepository.findByAgent_Id(agent.getId()).orElse(null);
            List<String> combinedServiceTypes = new java.util.ArrayList<>();
            if (agency != null) {
                combinedServiceTypes.addAll(agency.getServiceTypes());
            }
            combinedServiceTypes.addAll(serviceRequest.getServiceTypes());
            if (combinedServiceTypes.size() > SERVICE_TYPES.size()) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "The agent cannot have more than three service types.");
            }
            if (agency == null) {
                agency = new Agency(
                        serviceRequest.getCompanyName(),
                        agent.getEmail(),
                        serviceRequest.getPhone(),
                        serviceRequest.getLocation(),
                        serviceRequest.getRegistrationName(),
                        serviceRequest.getDescription(),
                        agent,
                        combinedServiceTypes
                );
            } else {
                agency.update(
                        serviceRequest.getCompanyName(),
                        agent.getEmail(),
                        serviceRequest.getPhone(),
                        serviceRequest.getLocation(),
                        serviceRequest.getRegistrationName(),
                        serviceRequest.getDescription(),
                        agent,
                        combinedServiceTypes
                );
            }
            agencyRepository.save(agency);
            serviceRequest.approve();
        } else {
            serviceRequest.cancel();
        }
        return serviceRequestRepository.save(serviceRequest);
    }

    @Transactional
    public void delete(Long id) {
        Agency agency = agencyRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Agency not found."));
        if (agency.getAgent() != null) {
            agency.getAgent().setRole(UserRole.USER);
            userRepository.save(agency.getAgent());
            serviceRequestRepository.deleteAllByAgent_Id(agency.getAgent().getId());
        }
        List<ServiceListing> agencyListings = listingRepository.findAllByAgencyIdOrderByNameAsc(id);
        listingRepository.deleteAll(agencyListings);
        agencyRepository.delete(agency);
    }

    private ValidatedAgency validate(AgencyRequest request, Long currentAgencyId) {
        if (request == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Enter the agency details.");
        }
        String name = required(request.name(), "agency name", 120);
        String email = required(request.email(), "agency email", 254).toLowerCase(Locale.ROOT);
        if (!EMAIL_PATTERN.matcher(email).matches()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Enter a valid agency email address.");
        }
        String phone = required(request.phone(), "agency phone", 25);
        if (phone.length() < 7) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Enter a valid agency phone number.");
        }
        String location = required(request.location(), "agency location", 160);
        String registrationName = request.registrationName() == null || request.registrationName().isBlank()
                ? null
                : required(request.registrationName(), "registered name", 120);
        String description = request.description() == null ? "" : request.description().trim();
        if (description.length() > 2000) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Agency description cannot exceed 2000 characters.");
        }
        if (request.agentUserId() == null) {
            if (currentAgencyId == null) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Assign an AGENT account to this agency.");
            }
            return new ValidatedAgency(
                    name,
                    email,
                    phone,
                    location,
                    registrationName,
                    description,
                    null,
                    normalizeServiceTypes(request.serviceTypes(), false)
            );
        }
        User agent = userRepository.findById(request.agentUserId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Agent account not found."));
        if (agent.getRole() != UserRole.AGENT) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "The assigned account must have the AGENT role.");
        }
        agencyRepository.findByAgent_Id(agent.getId()).ifPresent(assignedAgency -> {
            if (!assignedAgency.getId().equals(currentAgencyId)) {
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "An agent account can only be assigned to one agency."
                );
            }
        });

        List<String> serviceTypes = normalizeServiceTypes(request.serviceTypes(), false);
        return new ValidatedAgency(name, email, phone, location, registrationName, description, agent, serviceTypes);
    }

    private List<String> normalizeServiceTypes(List<String> values, boolean required) {
        if (values == null || values.isEmpty()) {
            if (required) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Select at least one service type.");
            }
            return List.copyOf(SERVICE_TYPES);
        }
        LinkedHashSet<String> normalized = new LinkedHashSet<>();
        for (String value : values) {
            String serviceType = value == null ? "" : value.trim().toLowerCase(Locale.ROOT);
            if (!SERVICE_TYPES.contains(serviceType)) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Choose valid service types.");
            }
            normalized.add(serviceType);
        }
        if (required && normalized.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Select at least one service type.");
        }
        return List.copyOf(normalized);
    }

    public void requireAllowedServiceType(Agency agency, String serviceType) {
        String normalized = serviceType == null ? "" : serviceType.trim().toLowerCase(Locale.ROOT);
        if (!agency.getServiceTypes().contains(normalized)) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Your account is not assigned to manage this service type."
            );
        }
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

    public record AgencyRequest(
            String name,
            String email,
            String phone,
            String location,
            String description,
            Long agentUserId,
            String registrationName,
            List<String> serviceTypes
    ) {
        public AgencyRequest(
                String name,
                String email,
                String phone,
                String location,
                String description,
                Long agentUserId
        ) {
            this(name, email, phone, location, description, agentUserId, null, null);
        }
    }

    public record AgentServiceRequestRequest(
            String companyName,
            String registrationName,
            String phone,
            String location,
            String description,
            List<String> serviceTypes
    ) {
    }

    private record ValidatedAgency(
            String name,
            String email,
            String phone,
            String location,
            String registrationName,
            String description,
            User agent,
            List<String> serviceTypes
    ) {
    }
}

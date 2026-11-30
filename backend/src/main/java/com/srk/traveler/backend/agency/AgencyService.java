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
    private final UserRepository userRepository;
    private final ServiceListingRepository listingRepository;

    public AgencyService(
            AgencyRepository agencyRepository,
            UserRepository userRepository,
            ServiceListingRepository listingRepository
    ) {
        this.agencyRepository = agencyRepository;
        this.userRepository = userRepository;
        this.listingRepository = listingRepository;
    }

    @Transactional(readOnly = true)
    public List<Agency> list() {
        return agencyRepository.findAllByOrderByNameAsc();
    }

    @Transactional
    public Agency findForAgent(Long userId) {
        Agency agency = agencyRepository.findByAgent_Id(userId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "Your AGENT account has not been assigned to an agency."
                ));
        if (agency.getServiceTypes().isEmpty()) {
            agency.update(
                    agency.getName(),
                    agency.getEmail(),
                    agency.getPhone(),
                    agency.getLocation(),
                    agency.getRegistrationName(),
                    agency.getDescription(),
                    agency.getAgent(),
                    List.of("hotel", "transport", "travel")
            );
            return agencyRepository.save(agency);
        }
        return agency;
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
    public Agency assignAgent(User agent, List<String> requestedServiceTypes) {
        List<String> serviceTypes = normalizeServiceTypes(requestedServiceTypes, true);
        Agency existing = agencyRepository.findByAgent_Id(agent.getId()).orElse(null);
        if (existing != null) {
            existing.update(
                    existing.getName(),
                    existing.getEmail(),
                    existing.getPhone(),
                    existing.getLocation(),
                    existing.getRegistrationName(),
                    existing.getDescription(),
                    agent,
                    serviceTypes
            );
            return agencyRepository.save(existing);
        }

        return agencyRepository.save(new Agency(
                agent.getName(),
                agent.getEmail(),
                "Not provided",
                "Not provided",
                null,
                "",
                agent,
                serviceTypes
        ));
    }

    @Transactional
    public void unassignAgent(Long userId) {
        agencyRepository.findByAgent_Id(userId).ifPresent(Agency::unassignAgent);
    }

    @Transactional(readOnly = true)
    public List<String> serviceTypesForAgent(Long userId) {
        return agencyRepository.findByAgent_Id(userId)
                .map(agency -> agency.getServiceTypes().isEmpty()
                        ? List.of("hotel", "transport", "travel")
                        : agency.getServiceTypes())
                .orElse(List.of());
    }

    @Transactional
    public Agency updateAgentProfile(Long userId, AgentProfileRequest request) {
        if (request == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Enter your profile details.");
        }
        Agency agency = findForAgent(userId);
        String name = required(request.name(), "company name", 120);
        String registrationName = required(request.registrationName(), "registered name", 120);
        String email = required(request.email(), "contact email", 254).toLowerCase(Locale.ROOT);
        if (!EMAIL_PATTERN.matcher(email).matches()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Enter a valid contact email address.");
        }
        String phone = required(request.phone(), "contact phone", 25);
        if (phone.length() < 7) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Enter a valid contact phone number.");
        }
        String location = required(request.location(), "location", 160);
        String description = request.description() == null ? "" : request.description().trim();
        if (description.length() > 2000) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Profile description cannot exceed 2000 characters.");
        }
        agency.update(
                name,
                email,
                phone,
                location,
                registrationName,
                description,
                agency.getAgent(),
                agency.getServiceTypes()
        );
        return agencyRepository.save(agency);
    }

    @Transactional
    public void delete(Long id) {
        Agency agency = agencyRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Agency not found."));
        if (agency.getAgent() != null) {
            agency.getAgent().setRole(UserRole.USER);
            userRepository.save(agency.getAgent());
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

    public record AgentProfileRequest(
            String name,
            String registrationName,
            String email,
            String phone,
            String location,
            String description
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

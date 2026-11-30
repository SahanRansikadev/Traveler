package com.srk.traveler.backend.agency;

import com.srk.traveler.backend.catalog.ServiceListing;
import com.srk.traveler.backend.catalog.ServiceListingRepository;
import com.srk.traveler.backend.user.User;
import com.srk.traveler.backend.user.UserRepository;
import com.srk.traveler.backend.user.UserRole;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class AgencyService {

    private static final Pattern EMAIL_PATTERN = Pattern.compile("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$");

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

    @Transactional(readOnly = true)
    public Agency findForAgent(Long userId) {
        return agencyRepository.findByAgent_Id(userId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "Your AGENT account has not been assigned to an agency."
                ));
    }

    @Transactional
    public Agency create(AgencyRequest request) {
        ValidatedAgency agency = validate(request, null);
        return agencyRepository.save(new Agency(
                agency.name(),
                agency.email(),
                agency.phone(),
                agency.location(),
                agency.description(),
                agency.agent()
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
                agency.description(),
                agency.agent()
        );
        return agencyRepository.save(existing);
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
        String description = request.description() == null ? "" : request.description().trim();
        if (description.length() > 2000) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Agency description cannot exceed 2000 characters.");
        }
        if (request.agentUserId() == null) {
            if (currentAgencyId == null) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Assign an AGENT account to this agency.");
            }
            return new ValidatedAgency(name, email, phone, location, description, null);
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

        return new ValidatedAgency(name, email, phone, location, description, agent);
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
            Long agentUserId
    ) {
    }

    private record ValidatedAgency(
            String name,
            String email,
            String phone,
            String location,
            String description,
            User agent
    ) {
    }
}

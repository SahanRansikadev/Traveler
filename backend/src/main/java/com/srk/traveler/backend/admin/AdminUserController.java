package com.srk.traveler.backend.admin;

import com.srk.traveler.backend.agency.AgencyService;
import com.srk.traveler.backend.auth.SessionUserResolver;
import com.srk.traveler.backend.booking.BookingRepository;
import com.srk.traveler.backend.user.User;
import com.srk.traveler.backend.user.UserRepository;
import com.srk.traveler.backend.user.UserRole;
import jakarta.servlet.http.HttpServletRequest;
import java.util.List;
import java.util.Locale;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/admin/users")
public class AdminUserController {

    private final UserRepository userRepository;
    private final AgencyService agencyService;
    private final BookingRepository bookingRepository;
    private final SessionUserResolver sessionUserResolver;

    public AdminUserController(
            UserRepository userRepository,
            AgencyService agencyService,
            BookingRepository bookingRepository,
            SessionUserResolver sessionUserResolver
    ) {
        this.userRepository = userRepository;
        this.agencyService = agencyService;
        this.bookingRepository = bookingRepository;
        this.sessionUserResolver = sessionUserResolver;
    }

    @GetMapping
    @Transactional(readOnly = true)
    public UsersResponse list(HttpServletRequest request) {
        sessionUserResolver.requireAdmin(request);
        return new UsersResponse(userRepository.findAll().stream()
                .map(user -> UserSummary.from(user, agencyService))
                .toList());
    }

    @PatchMapping("/{id}/role")
    @Transactional
    public UserSummary updateRole(
            @PathVariable Long id,
            @RequestBody(required = false) RoleRequest request,
            HttpServletRequest servletRequest
    ) {
        sessionUserResolver.requireAdmin(servletRequest);
        if (request == null || request.role() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Choose an account role.");
        }

        UserRole requestedRole;
        try {
            requestedRole = UserRole.valueOf(request.role().trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException exception) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Choose USER, AGENT, or ADMIN.");
        }

        User user = userRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found."));
        if (user.getRole() == UserRole.ADMIN
                && requestedRole != UserRole.ADMIN
                && userRepository.countByRole(UserRole.ADMIN) <= 1) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "The last administrator cannot be demoted.");
        }

        if (requestedRole == UserRole.AGENT) {
            agencyService.assignAgent(user, request.serviceTypes());
        } else if (user.getRole() == UserRole.AGENT) {
            agencyService.unassignAgent(user.getId());
        }
        user.setRole(requestedRole);
        return UserSummary.from(userRepository.save(user), agencyService);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Transactional
    public void delete(@PathVariable Long id, HttpServletRequest request) {
        User administrator = sessionUserResolver.requireAdmin(request);
        User user = userRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found."));
        if (administrator.getId().equals(user.getId())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "You cannot delete your own administrator account.");
        }
        if (user.getRole() == UserRole.ADMIN && userRepository.countByRole(UserRole.ADMIN) <= 1) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "The last administrator cannot be deleted.");
        }
        if (user.getRole() == UserRole.AGENT) {
            agencyService.unassignAgent(user.getId());
        }
        bookingRepository.deleteAllByUser_Id(user.getId());
        userRepository.delete(user);
    }

    public record RoleRequest(String role, List<String> serviceTypes) {
        public RoleRequest(String role) {
            this(role, null);
        }
    }

    public record UserSummary(Long id, String name, String email, String role, List<String> serviceTypes) {
        static UserSummary from(User user, AgencyService agencyService) {
            List<String> serviceTypes = user.getRole() == UserRole.AGENT
                    ? agencyService.serviceTypesForAgent(user.getId())
                    : List.of();
            return new UserSummary(user.getId(), user.getName(), user.getEmail(), user.getRole().name(), serviceTypes);
        }
    }

    public record UsersResponse(List<UserSummary> users) {
    }

}

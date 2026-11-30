package com.srk.traveler.backend.admin;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.srk.traveler.backend.auth.AuthService;
import com.srk.traveler.backend.auth.SessionUserResolver;
import com.srk.traveler.backend.user.User;
import com.srk.traveler.backend.user.UserRepository;
import com.srk.traveler.backend.user.UserRole;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@SpringBootTest
@Transactional
class AdminUserControllerTests {

    @Autowired
    private AuthService authService;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private AdminUserController adminUserController;

    @Test
    void lastAdministratorCannotBeChangedToAgent() {
        User administrator = authService.register("Administrator", "admin@example.com", "password123");
        administrator.setRole(UserRole.ADMIN);
        User savedAdministrator = userRepository.save(administrator);
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.getSession(true).setAttribute(SessionUserResolver.USER_ID_ATTRIBUTE, savedAdministrator.getId());

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> adminUserController.updateRole(
                        savedAdministrator.getId(),
                                new AdminUserController.RoleRequest("AGENT", java.util.List.of("hotel")),
                        request
                )
        );

        assertEquals(409, exception.getStatusCode().value());
    }

    @Test
    void administratorCanPromoteAUserToAgent() {
        User administrator = authService.register("Administrator", "admin@example.com", "password123");
        administrator.setRole(UserRole.ADMIN);
        userRepository.save(administrator);
        User user = authService.register("Agency Agent", "agent@example.com", "password123");
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.getSession(true).setAttribute(SessionUserResolver.USER_ID_ATTRIBUTE, administrator.getId());

        AdminUserController.UserSummary result = adminUserController.updateRole(
                user.getId(),
                new AdminUserController.RoleRequest("AGENT", java.util.List.of("hotel", "travel")),
                request
        );

        assertEquals("AGENT", result.role());
        assertEquals(java.util.List.of("hotel", "travel"), result.serviceTypes());
    }

    @Test
    void agentPromotionRequiresAtLeastOneServiceType() {
        User administrator = authService.register("Administrator", "admin@example.com", "password123");
        administrator.setRole(UserRole.ADMIN);
        userRepository.save(administrator);
        User user = authService.register("Agency Agent", "agent@example.com", "password123");
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.getSession(true).setAttribute(SessionUserResolver.USER_ID_ATTRIBUTE, administrator.getId());

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> adminUserController.updateRole(
                        user.getId(),
                        new AdminUserController.RoleRequest("AGENT", java.util.List.of()),
                        request
                )
        );

        assertEquals(400, exception.getStatusCode().value());
        assertEquals(UserRole.USER, userRepository.findById(user.getId()).orElseThrow().getRole());
    }

    @Test
    void administratorCanDeleteAUserAccount() {
        User administrator = authService.register("Administrator", "admin@example.com", "password123");
        administrator.setRole(UserRole.ADMIN);
        userRepository.save(administrator);
        User user = authService.register("Traveler", "traveler@example.com", "password123");
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.getSession(true).setAttribute(SessionUserResolver.USER_ID_ATTRIBUTE, administrator.getId());

        adminUserController.delete(user.getId(), request);

        assertFalse(userRepository.existsById(user.getId()));
    }
}

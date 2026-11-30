package com.srk.traveler.backend.auth;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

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
class SessionUserResolverTests {

    @Autowired
    private AuthService authService;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private SessionUserResolver sessionUserResolver;

    @Test
    void regularAccountCannotAccessAdminOperations() {
        User user = authService.register("Traveler", "traveler@example.com", "password123");
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.getSession(true).setAttribute(SessionUserResolver.USER_ID_ATTRIBUTE, user.getId());

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> sessionUserResolver.requireAdmin(request)
        );

        assertEquals(403, exception.getStatusCode().value());
    }

    @Test
    void regularAccountCannotAccessAgencyOperations() {
        User user = authService.register("Traveler", "traveler@example.com", "password123");
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.getSession(true).setAttribute(SessionUserResolver.USER_ID_ATTRIBUTE, user.getId());

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> sessionUserResolver.requireAgent(request)
        );

        assertEquals(403, exception.getStatusCode().value());
    }

    @Test
    void agentCannotAccessCustomerBookingOperations() {
        User user = authService.register("Agency Agent", "agent@example.com", "password123");
        user.setRole(UserRole.AGENT);
        userRepository.save(user);
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.getSession(true).setAttribute(SessionUserResolver.USER_ID_ATTRIBUTE, user.getId());

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> sessionUserResolver.requireCustomer(request)
        );

        assertEquals(403, exception.getStatusCode().value());
    }
}

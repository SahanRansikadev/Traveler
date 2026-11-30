package com.srk.traveler.backend.auth;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.srk.traveler.backend.user.User;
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
}

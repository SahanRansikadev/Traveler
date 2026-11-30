package com.srk.traveler.backend.auth;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.srk.traveler.backend.user.User;
import com.srk.traveler.backend.user.UserRepository;
import com.srk.traveler.backend.user.UserRole;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@Transactional
class AuthServiceTests {

    @Autowired
    private AuthService authService;

    @Autowired
    private UserRepository userRepository;

    @Test
    void registrationStoresHashedPasswordAndAllowsSignIn() {
        User user = authService.register("Traveler", "TRAVELER@example.com", "password123");

        assertNotEquals("password123", user.getPasswordHash());
        assertEquals(UserRole.USER, user.getRole());
        assertTrue(userRepository.findByEmail("traveler@example.com").isPresent());
        assertTrue(authService.authenticate(" traveler@example.com ", "password123").isPresent());
    }

    @Test
    void registrationRejectsAnEmailThatAlreadyExists() {
        authService.register("Traveler", "traveler@example.com", "password123");

        assertThrows(EmailAlreadyRegisteredException.class,
                () -> authService.register("Another traveler", "TRAVELER@example.com", "password456"));
    }

    @Test
    void signInRejectsAnIncorrectPassword() {
        authService.register("Traveler", "traveler@example.com", "password123");

        assertTrue(authService.authenticate("traveler@example.com", "incorrect").isEmpty());
    }
}

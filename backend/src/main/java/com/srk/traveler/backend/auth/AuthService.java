package com.srk.traveler.backend.auth;

import com.srk.traveler.backend.user.User;
import com.srk.traveler.backend.user.UserRepository;
import java.util.Locale;
import java.util.Optional;
import java.util.regex.Pattern;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

    private static final Pattern EMAIL_PATTERN =
            Pattern.compile("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$");

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public AuthService(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public User register(String name, String email, String password) {
        String normalizedName = name == null ? "" : name.trim();
        String normalizedEmail = normalizeEmail(email);

        if (normalizedName.isEmpty() || normalizedName.length() > 100) {
            throw new InvalidRegistrationException("Enter a name of up to 100 characters.");
        }
        if (normalizedEmail.length() > 254 || !EMAIL_PATTERN.matcher(normalizedEmail).matches()) {
            throw new InvalidRegistrationException("Enter a valid email address.");
        }
        if (password == null || password.length() < 8 || password.length() > 72) {
            throw new InvalidRegistrationException("Password must contain 8 to 72 characters.");
        }
        if (userRepository.existsByEmail(normalizedEmail)) {
            throw new EmailAlreadyRegisteredException();
        }

        try {
            return userRepository.saveAndFlush(new User(
                    normalizedName,
                    normalizedEmail,
                    passwordEncoder.encode(password)
            ));
        } catch (DataIntegrityViolationException exception) {
            throw new EmailAlreadyRegisteredException();
        }
    }

    @Transactional(readOnly = true)
    public Optional<User> authenticate(String email, String password) {
        if (email == null || email.length() > 254 || password == null || password.length() > 72) {
            return Optional.empty();
        }

        return userRepository.findByEmail(normalizeEmail(email))
                .filter(user -> passwordEncoder.matches(password, user.getPasswordHash()));
    }

    @Transactional(readOnly = true)
    public Optional<User> findById(Long id) {
        return userRepository.findById(id);
    }

    private String normalizeEmail(String email) {
        return email == null ? "" : email.trim().toLowerCase(Locale.ROOT);
    }
}

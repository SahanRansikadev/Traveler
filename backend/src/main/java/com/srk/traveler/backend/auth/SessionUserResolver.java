package com.srk.traveler.backend.auth;

import com.srk.traveler.backend.user.User;
import com.srk.traveler.backend.user.UserRepository;
import com.srk.traveler.backend.user.UserRole;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

@Component
public class SessionUserResolver {

    public static final String USER_ID_ATTRIBUTE = "authenticatedUserId";

    private final UserRepository userRepository;

    public SessionUserResolver(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    public User requireUser(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        Object userId = session == null ? null : session.getAttribute(USER_ID_ATTRIBUTE);
        if (!(userId instanceof Long id)) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Sign in to continue.");
        }

        return userRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.UNAUTHORIZED,
                        "Your account session is no longer valid."
                ));
    }

    public User requireCustomer(HttpServletRequest request) {
        User user = requireUser(request);
        if (user.getRole() != UserRole.USER) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Customer access is required.");
        }
        return user;
    }

    public User requireAdmin(HttpServletRequest request) {
        User user = requireUser(request);
        if (user.getRole() != UserRole.ADMIN) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Administrator access is required.");
        }
        return user;
    }

    public User requireAgent(HttpServletRequest request) {
        User user = requireUser(request);
        if (user.getRole() != UserRole.AGENT) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Agency agent access is required.");
        }
        return user;
    }
}

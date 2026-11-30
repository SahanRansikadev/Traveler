package com.srk.traveler.backend.auth;

import com.srk.traveler.backend.user.User;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import java.util.Map;
import java.util.Optional;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/signup")
    public ResponseEntity<?> signup(
            @RequestBody SignupRequest request,
            HttpServletRequest servletRequest
    ) {
        if (request == null) {
            return ResponseEntity.badRequest().body(Map.of("message", "Enter your account details."));
        }

        try {
            User user = authService.register(request.name(), request.email(), request.password());
            startSession(servletRequest, user);
            return ResponseEntity.status(HttpStatus.CREATED).body(sessionResponse(user));
        } catch (InvalidRegistrationException exception) {
            return ResponseEntity.badRequest().body(Map.of("message", exception.getMessage()));
        } catch (EmailAlreadyRegisteredException exception) {
            return ResponseEntity.status(HttpStatus.CONFLICT)
                    .body(Map.of("message", "An account with this email already exists."));
        }
    }

    @PostMapping("/signin")
    public ResponseEntity<?> signin(
            @RequestBody SigninRequest request,
            HttpServletRequest servletRequest
    ) {
        if (request == null) {
            return ResponseEntity.badRequest().body(Map.of("message", "Enter your email and password."));
        }

        Optional<User> user = authService.authenticate(request.email(), request.password());
        if (user.isEmpty()) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("message", "Email or password is incorrect."));
        }

        startSession(servletRequest, user.get());
        return ResponseEntity.ok(sessionResponse(user.get()));
    }

    @GetMapping("/session")
    public ResponseEntity<SessionResponse> session(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        if (session == null) {
            return ResponseEntity.ok(new SessionResponse(false, null, null, null));
        }

        Object userId = session.getAttribute(SessionUserResolver.USER_ID_ATTRIBUTE);
        if (!(userId instanceof Long id)) {
            return ResponseEntity.ok(new SessionResponse(false, null, null, null));
        }

        return authService.findById(id)
                .map(user -> ResponseEntity.ok(sessionResponse(user)))
                .orElseGet(() -> {
                    session.invalidate();
                    return ResponseEntity.ok(new SessionResponse(false, null, null, null));
                });
    }

    @PostMapping("/signout")
    public ResponseEntity<Void> signout(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        if (session != null) {
            session.invalidate();
        }
        return ResponseEntity.noContent().build();
    }

    private void startSession(HttpServletRequest request, User user) {
        HttpSession existingSession = request.getSession(false);
        if (existingSession != null) {
            existingSession.invalidate();
        }
        request.getSession(true).setAttribute(SessionUserResolver.USER_ID_ATTRIBUTE, user.getId());
    }

    private SessionResponse sessionResponse(User user) {
        return new SessionResponse(true, user.getName(), user.getEmail(), user.getRole().name());
    }

    public record SignupRequest(String name, String email, String password) {
    }

    public record SigninRequest(String email, String password) {
    }

    public record SessionResponse(boolean authenticated, String name, String email, String role) {
    }
}

package com.srk.traveler.backend.booking;

import com.srk.traveler.backend.auth.SessionUserResolver;
import com.srk.traveler.backend.user.User;
import jakarta.servlet.http.HttpServletRequest;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/bookings")
public class BookingController {

    private final BookingService bookingService;
    private final SessionUserResolver sessionUserResolver;

    public BookingController(BookingService bookingService, SessionUserResolver sessionUserResolver) {
        this.bookingService = bookingService;
        this.sessionUserResolver = sessionUserResolver;
    }

    @PostMapping
    public ResponseEntity<?> create(
            @RequestBody(required = false) BookingService.CreateBookingRequest request,
            HttpServletRequest servletRequest
    ) {
        User user = sessionUserResolver.requireCustomer(servletRequest);
        String reference = bookingService.create(user, request);
        return ResponseEntity.status(HttpStatus.CREATED).body(Map.of("reference", reference));
    }

    @GetMapping
    public BookingsResponse list(HttpServletRequest request) {
        User user = sessionUserResolver.requireCustomer(request);
        return new BookingsResponse(bookingService.listForUser(user));
    }

    @GetMapping("/{reference}")
    public BookingService.BookingResponse get(
            @PathVariable String reference,
            HttpServletRequest request
    ) {
        User user = sessionUserResolver.requireCustomer(request);
        return bookingService.findForUser(user, reference);
    }

    @PatchMapping("/{reference}")
    public BookingService.BookingResponse update(
            @PathVariable String reference,
            @RequestBody(required = false) BookingService.UpdateBookingRequest request,
            HttpServletRequest servletRequest
    ) {
        User user = sessionUserResolver.requireCustomer(servletRequest);
        return bookingService.updateForUser(user, reference, request);
    }

    public record BookingsResponse(List<BookingService.BookingResponse> bookings) {
    }
}

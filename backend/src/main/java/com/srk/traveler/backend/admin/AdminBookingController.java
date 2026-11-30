package com.srk.traveler.backend.admin;

import com.srk.traveler.backend.auth.SessionUserResolver;
import com.srk.traveler.backend.booking.BookingService;
import jakarta.servlet.http.HttpServletRequest;
import java.time.LocalDate;
import java.util.List;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/bookings")
public class AdminBookingController {

    private final BookingService bookingService;
    private final SessionUserResolver sessionUserResolver;

    public AdminBookingController(BookingService bookingService, SessionUserResolver sessionUserResolver) {
        this.bookingService = bookingService;
        this.sessionUserResolver = sessionUserResolver;
    }

    @GetMapping
    public BookingsResponse list(
            @RequestParam(required = false) LocalDate date,
            HttpServletRequest request
    ) {
        sessionUserResolver.requireAdmin(request);
        return new BookingsResponse(bookingService.listForAdmin(date));
    }

    @PatchMapping("/{reference}")
    public BookingService.BookingResponse update(
            @PathVariable String reference,
            @RequestBody(required = false) BookingService.UpdateBookingRequest request,
            HttpServletRequest servletRequest
    ) {
        sessionUserResolver.requireAdmin(servletRequest);
        return bookingService.updateForAdmin(reference, request);
    }

    @DeleteMapping("/{reference}")
    public void delete(@PathVariable String reference, HttpServletRequest request) {
        sessionUserResolver.requireAdmin(request);
        bookingService.deleteForAdmin(reference);
    }

    public record BookingsResponse(List<BookingService.BookingResponse> bookings) {
    }
}

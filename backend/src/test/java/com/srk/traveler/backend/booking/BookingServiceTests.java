package com.srk.traveler.backend.booking;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.srk.traveler.backend.auth.AuthService;
import com.srk.traveler.backend.user.User;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@SpringBootTest
@Transactional
class BookingServiceTests {

    @Autowired
    private AuthService authService;

    @Autowired
    private BookingService bookingService;

    @Test
    void bookingIsSavedWithItsAccountAndBookingTime() {
        User user = authService.register("Traveler", "traveler@example.com", "password123");
        LocalDate date = LocalDate.now().plusDays(3);
        String reference = bookingService.create(user, new BookingService.CreateBookingRequest(
                "hotel",
                "ella-grand",
                "Guest Name",
                "guest@example.com",
                "0771234567",
                date,
                2,
                ""
        ));

        BookingService.BookingResponse booking = bookingService.findForUser(user, reference);

        assertEquals("Ella Grand View", booking.bookingName());
        assertEquals("hotel", booking.category());
        assertEquals(date, booking.date());
        assertEquals("Traveler", booking.userName());
        assertEquals("traveler@example.com", booking.userEmail());
        assertNotNull(booking.bookedAt());

        User otherUser = authService.register("Another Traveler", "another@example.com", "password123");
        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> bookingService.findForUser(otherUser, reference)
        );
        assertEquals(404, exception.getStatusCode().value());
    }
}

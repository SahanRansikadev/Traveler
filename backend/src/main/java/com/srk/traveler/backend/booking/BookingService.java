package com.srk.traveler.backend.booking;

import com.srk.traveler.backend.catalog.ServiceListing;
import com.srk.traveler.backend.catalog.ServiceListingRepository;
import com.srk.traveler.backend.user.User;
import java.time.LocalDate;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.regex.Pattern;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class BookingService {

    private static final Pattern EMAIL_PATTERN = Pattern.compile("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$");
    private static final List<String> STATUSES = List.of("pending", "confirmed", "cancelled");

    private final BookingRepository bookingRepository;
    private final ServiceListingRepository listingRepository;

    public BookingService(BookingRepository bookingRepository, ServiceListingRepository listingRepository) {
        this.bookingRepository = bookingRepository;
        this.listingRepository = listingRepository;
    }

    @Transactional
    public String create(User user, CreateBookingRequest request) {
        if (request == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Enter your booking details.");
        }

        String category = required(request.category(), "booking category", 20).toLowerCase(Locale.ROOT);
        String bookingId = required(request.bookingId(), "service", 40);
        ServiceListing listing = listingRepository.findById(bookingId)
                .filter(service -> service.getCategory().equals(category))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Service not found."));
        String name = required(request.name(), "name", 80);
        if (name.length() < 2) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Enter a valid guest name.");
        }

        String email = required(request.email(), "email", 254).toLowerCase(Locale.ROOT);
        if (!EMAIL_PATTERN.matcher(email).matches()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Enter a valid email address.");
        }
        String phone = required(request.phone(), "phone", 25);
        if (phone.length() < 7) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Enter a valid phone number.");
        }
        if (request.date() == null || request.date().isBefore(LocalDate.now())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Choose today or a future booking date.");
        }
        if (request.quantity() < 1 || request.quantity() > 20) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Quantity must be between 1 and 20.");
        }
        String notes = request.notes() == null ? "" : request.notes().trim();
        if (notes.length() > 500) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Notes cannot exceed 500 characters.");
        }

        String reference = UUID.randomUUID().toString();
        bookingRepository.save(new Booking(
                reference,
                user,
                listing.getId(),
                listing.getName(),
                listing.getCategory(),
                name,
                email,
                phone,
                request.date(),
                request.quantity(),
                listing.getPrice(),
                listing.getAgencyId(),
                notes
        ));
        return reference;
    }

    @Transactional(readOnly = true)
    public List<BookingResponse> listForUser(User user) {
        return bookingRepository.findAllByUser_IdOrderByBookedAtDesc(user.getId())
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public BookingResponse findForUser(User user, String reference) {
        return bookingRepository.findByReferenceAndUser_Id(reference, user.getId())
                .map(this::toResponse)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Booking not found."));
    }

    @Transactional
    public BookingResponse updateForUser(User user, String reference, UpdateBookingRequest request) {
        Booking booking = bookingRepository.findByReferenceAndUser_Id(reference, user.getId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Booking not found."));
        applyUpdate(booking, request, false);
        return toResponse(bookingRepository.save(booking));
    }

    @Transactional(readOnly = true)
    public List<BookingResponse> listForAdmin(LocalDate date) {
        List<Booking> bookings = date == null
                ? bookingRepository.findAllByOrderByBookedAtDesc()
                : bookingRepository.findAllByDateOrderByBookedAtAsc(date);
        return bookings.stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public List<BookingResponse> listForAgency(Long agencyId) {
        return bookingRepository.findAllByAgencyIdOrderByBookedAtDesc(agencyId)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<BookingResponse> listForAgency(Long agencyId, List<String> serviceTypes) {
        return bookingRepository.findAllByAgencyIdOrderByBookedAtDesc(agencyId)
                .stream()
                .filter(booking -> serviceTypes.contains(booking.getCategory()))
                .map(this::toResponse)
                .toList();
    }

    @Transactional
    public BookingResponse updateForAdmin(String reference, UpdateBookingRequest request) {
        Booking booking = findByReference(reference);
        applyUpdate(booking, request, true);
        return toResponse(bookingRepository.save(booking));
    }

    @Transactional
    public BookingResponse updateForAgency(
            Long agencyId,
            String reference,
            UpdateBookingRequest request,
            List<String> serviceTypes
    ) {
        Booking booking = bookingRepository.findByReferenceAndAgencyId(reference, agencyId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Booking not found."));
        if (!serviceTypes.contains(booking.getCategory())) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Booking not found.");
        }
        applyUpdate(booking, request, true);
        return toResponse(bookingRepository.save(booking));
    }

    @Transactional
    public void deleteForAdmin(String reference) {
        bookingRepository.delete(findByReference(reference));
    }

    private Booking findByReference(String reference) {
        return bookingRepository.findByReference(reference)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Booking not found."));
    }

    private void applyUpdate(Booking booking, UpdateBookingRequest request, boolean admin) {
        if (request == null || (request.date() == null && request.status() == null)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Provide a date or status to update.");
        }
        if (request.date() != null) {
            if (!request.date().equals(booking.getDate()) && request.date().isBefore(LocalDate.now())) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Booking date cannot be in the past.");
            }
            booking.updateDate(request.date());
        }
        if (request.status() != null) {
            String status = request.status().trim().toLowerCase(Locale.ROOT);
            if (!STATUSES.contains(status) || (!admin && status.equals("pending"))) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Choose a valid booking status.");
            }
            booking.updateStatus(status);
        }
    }

    private BookingResponse toResponse(Booking booking) {
        User user = booking.getUser();
        return new BookingResponse(
                booking.getReference(),
                booking.getBookingId(),
                booking.getBookingName(),
                booking.getCategory(),
                booking.getName(),
                booking.getEmail(),
                booking.getPhone(),
                booking.getDate(),
                booking.getQuantity(),
                booking.getPrice(),
                booking.getStatus(),
                booking.getBookedAt(),
                booking.getAgencyId(),
                user.getId(),
                user.getName(),
                user.getEmail()
        );
    }

    private String required(String value, String field, int maximumLength) {
        String normalized = value == null ? "" : value.trim();
        if (normalized.isEmpty() || normalized.length() > maximumLength) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Enter a " + field + " of up to " + maximumLength + " characters."
            );
        }
        return normalized;
    }

    public record CreateBookingRequest(
            String category,
            String bookingId,
            String name,
            String email,
            String phone,
            LocalDate date,
            int quantity,
            String notes
    ) {
    }

    public record UpdateBookingRequest(LocalDate date, String status) {
    }

    public record BookingResponse(
            String reference,
            String bookingId,
            String bookingName,
            String category,
            String name,
            String email,
            String phone,
            LocalDate date,
            int quantity,
            String price,
            String status,
            java.time.Instant bookedAt,
            Long agencyId,
            Long userId,
            String userName,
            String userEmail
    ) {
    }
}

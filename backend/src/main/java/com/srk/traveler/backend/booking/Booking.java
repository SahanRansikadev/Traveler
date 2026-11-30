package com.srk.traveler.backend.booking;

import com.srk.traveler.backend.user.User;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.Instant;
import java.time.LocalDate;

@Entity
@Table(name = "bookings")
public class Booking {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 40)
    private String reference;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Column(name = "booking_id", nullable = false, length = 40)
    private String bookingId;

    @Column(name = "booking_name", nullable = false, length = 120)
    private String bookingName;

    @Column(nullable = false, length = 20)
    private String category;

    @Column(name = "guest_name", nullable = false, length = 80)
    private String name;

    @Column(name = "guest_email", nullable = false, length = 254)
    private String email;

    @Column(nullable = false, length = 25)
    private String phone;

    @Column(name = "booking_date", nullable = false)
    private LocalDate date;

    @Column(nullable = false)
    private int quantity;

    @Column(nullable = false, length = 60)
    private String price;

    @Column(name = "agency_id")
    private Long agencyId;

    @Column(nullable = false, length = 500)
    private String notes;

    @Column(nullable = false, length = 20)
    private String status;

    @Column(name = "booked_at", nullable = false)
    private Instant bookedAt;

    protected Booking() {
    }

    public Booking(
            String reference,
            User user,
            String bookingId,
            String bookingName,
            String category,
            String name,
            String email,
            String phone,
            LocalDate date,
            int quantity,
            String price,
            Long agencyId,
            String notes
    ) {
        this.reference = reference;
        this.user = user;
        this.bookingId = bookingId;
        this.bookingName = bookingName;
        this.category = category;
        this.name = name;
        this.email = email;
        this.phone = phone;
        this.date = date;
        this.quantity = quantity;
        this.price = price;
        this.agencyId = agencyId;
        this.notes = notes;
        this.status = "pending";
        this.bookedAt = Instant.now();
    }

    public Long getId() {
        return id;
    }

    public String getReference() {
        return reference;
    }

    public User getUser() {
        return user;
    }

    public String getBookingId() {
        return bookingId;
    }

    public String getBookingName() {
        return bookingName;
    }

    public String getCategory() {
        return category;
    }

    public String getName() {
        return name;
    }

    public String getEmail() {
        return email;
    }

    public String getPhone() {
        return phone;
    }

    public LocalDate getDate() {
        return date;
    }

    public int getQuantity() {
        return quantity;
    }

    public String getPrice() {
        return price;
    }

    public Long getAgencyId() {
        return agencyId;
    }

    public String getNotes() {
        return notes;
    }

    public String getStatus() {
        return status;
    }

    public Instant getBookedAt() {
        return bookedAt;
    }

    public void updateDate(LocalDate date) {
        this.date = date;
    }

    public void updateStatus(String status) {
        this.status = status;
    }
}

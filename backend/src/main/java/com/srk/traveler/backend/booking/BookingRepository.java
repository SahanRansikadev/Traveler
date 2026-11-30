package com.srk.traveler.backend.booking;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BookingRepository extends JpaRepository<Booking, Long> {
    List<Booking> findAllByOrderByBookedAtDesc();

    List<Booking> findAllByDateOrderByBookedAtAsc(LocalDate date);

    List<Booking> findAllByUser_IdOrderByBookedAtDesc(Long userId);

    Optional<Booking> findByReference(String reference);

    Optional<Booking> findByReferenceAndUser_Id(String reference, Long userId);
}

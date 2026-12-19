package com.schedulo.modules.bookings.data.repository;

import com.schedulo.modules.bookings.data.enums.BookingStatus;
import com.schedulo.modules.bookings.data.models.Booking;
import com.schedulo.modules.provider.data.enums.DaysOfTheWeek;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;
import java.util.Optional;

public interface BookingRepository extends MongoRepository<Booking, String> {

    Optional<Booking> findByBookingId(String bookingId);

    List<Booking> findAllBySlugAndStatus(String slug, BookingStatus status);

    List<Booking> findTop100ByStatusAndNotificationRequestedTrueAndNotificationEventPublishedFalseOrderByIdAsc(
            BookingStatus status);

    boolean existsBySlugAndDayAndStartMinuteAndEndMinuteAndStatus(
            String slug, DaysOfTheWeek day, int startMinute, int endMinute, BookingStatus status);

    // ADDED for the provider dashboard: every confirmed booking belonging to one provider.
    List<Booking> findAllByProviderUserIdAndStatus(String providerUserId, BookingStatus status);
}

package com.schedulo.modules.bookings.services;

import com.schedulo.common.exceptions.BookingTimeSlotAlreadyTakenException;
import com.schedulo.common.exceptions.InvalidBookingRequestException;
import com.schedulo.common.exceptions.ProviderDoesNotExistException;
// ADDED for provider phone number coverage.
import com.schedulo.modules.auth.data.models.User;
import com.schedulo.modules.auth.data.repositories.UserRepository;
import com.schedulo.modules.bookings.data.enums.BookingStatus;
import com.schedulo.modules.bookings.data.models.Booking;
import com.schedulo.modules.bookings.data.repository.BookingRepository;
import com.schedulo.modules.bookings.dtos.requests.BookMeetingRequest;
import com.schedulo.modules.bookings.dtos.requests.CheckAvailabilityRequest;
import com.schedulo.modules.bookings.dtos.response.AvailableTimeChunkResponse;
import com.schedulo.modules.bookings.dtos.response.BookMeetingResponse;
import com.schedulo.modules.bookings.dtos.response.CheckAvailabilityResponse;
// ADDED for dashboard bookings coverage.
import com.schedulo.modules.bookings.dtos.response.ProviderBookingResponse;
import com.schedulo.modules.provider.data.enums.DaysOfTheWeek;
import com.schedulo.modules.provider.data.models.DayRule;
import com.schedulo.modules.provider.data.models.Provider;
import com.schedulo.modules.provider.data.models.TimeChunk;
import com.schedulo.modules.provider.data.repository.ProviderRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.Arrays;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
class BookingServiceImplTest {
    @Autowired
    private ProviderRepository providerRepository;

    @Autowired
    private BookingRepository bookingRepository;

    @Autowired
    private BookingServiceImpl bookingService;

    // ADDED: used by the provider phone number test.
    @Autowired
    private UserRepository userRepository;

    private String slug;

    @BeforeEach
    void setUp() {
        slug = "booking-test-" + UUID.randomUUID();
    }

    @AfterEach
    void cleanUp() {
        bookingRepository.deleteAll(bookingRepository.findAllBySlugAndStatus(slug, BookingStatus.CONFIRMED));
        bookingRepository.findByBookingId(slug + "-cancelled").ifPresent(bookingRepository::delete);
        providerRepository.findBySlug(slug).ifPresent(providerRepository::delete);
        // ADDED: remove the provider owner user created by the phone number test.
        userRepository.findById("provider-user-" + slug).ifPresent(userRepository::delete);
    }

    @Test
    void checkAvailability_returnsCompleteChunksForOpenDays() {
        saveProvider(30, List.of(
                dayRule(DaysOfTheWeek.MONDAY, true, 540, 640),
                dayRule(DaysOfTheWeek.TUESDAY, false, 540, 630)));

        CheckAvailabilityResponse response = bookingService.checkAvailability(request(slug));

        assertEquals(3, response.getAvailableTimeChunks().size());
        assertChunk(response.getAvailableTimeChunks().get(0), DaysOfTheWeek.MONDAY, 540, 570);
        assertChunk(response.getAvailableTimeChunks().get(1), DaysOfTheWeek.MONDAY, 570, 600);
        assertChunk(response.getAvailableTimeChunks().get(2), DaysOfTheWeek.MONDAY, 600, 630);
    }

    @Test
    void checkAvailability_throwsWhenProviderSlugDoesNotExist() {
        assertThrows(ProviderDoesNotExistException.class, () -> bookingService.checkAvailability(request(slug)));
    }

    @Test
    void checkAvailability_returnsNoChunksWhenDurationIsInvalid() {
        saveProvider(0, List.of(dayRule(DaysOfTheWeek.MONDAY, true, 540, 600)));

        CheckAvailabilityResponse response = bookingService.checkAvailability(request(slug));

        assertTrue(response.getAvailableTimeChunks().isEmpty());
    }

    @Test
    void checkAvailability_returnsNoChunksWhenProviderHasNoTimeChunk() {
        saveProvider(null, List.of(dayRule(DaysOfTheWeek.MONDAY, true, 540, 600)));

        CheckAvailabilityResponse response = bookingService.checkAvailability(request(slug));

        assertTrue(response.getAvailableTimeChunks().isEmpty());
    }

    @Test
    void checkAvailability_returnsNoChunksWhenProviderHasNoWorkingDays() {
        saveProvider(30, null);

        // Act: request availability without any working-day rules.
        CheckAvailabilityResponse response = bookingService.checkAvailability(request(slug));

        assertTrue(response.getAvailableTimeChunks().isEmpty());
    }

    @Test
    void checkAvailability_ignoresMalformedAndIncompleteWorkingRanges() {
        saveProvider(30, Arrays.asList(
                null,
                dayRule(DaysOfTheWeek.MONDAY, false, 540, 600),
                dayRule(DaysOfTheWeek.TUESDAY, true, -1, 600),
                dayRule(DaysOfTheWeek.WEDNESDAY, true, 540, 1441),
                dayRule(DaysOfTheWeek.THURSDAY, true, 600, 540),
                dayRule(DaysOfTheWeek.FRIDAY, true, 540, 560)));

        CheckAvailabilityResponse response = bookingService.checkAvailability(request(slug));

        assertTrue(response.getAvailableTimeChunks().isEmpty());
    }

    @Test
    void checkAvailability_excludesConfirmedBookings() {
        saveAvailableProvider();
        bookingService.bookMeeting(bookRequest(slug, DaysOfTheWeek.MONDAY, 540, 570));

        CheckAvailabilityResponse response = bookingService.checkAvailability(request(slug));

        assertEquals(1, response.getAvailableTimeChunks().size());
        assertChunk(response.getAvailableTimeChunks().get(0), DaysOfTheWeek.MONDAY, 570, 600);
    }

    @Test
    void checkAvailability_keepsCancelledBookingSlotAvailable() {
        saveAvailableProvider();
        Booking booking = new Booking();
        booking.setSlug(slug);
        booking.setBookingId(slug + "-cancelled");
        booking.setStatus(BookingStatus.CANCELLED);
        booking.setDay(DaysOfTheWeek.MONDAY);
        booking.setStartMinute(540);
        booking.setEndMinute(570);
        bookingRepository.save(booking);

        CheckAvailabilityResponse response = bookingService.checkAvailability(request(slug));

        assertEquals(2, response.getAvailableTimeChunks().size());
        assertChunk(response.getAvailableTimeChunks().get(0), DaysOfTheWeek.MONDAY, 540, 570);
    }

    @Test
    void bookMeeting_savesSelectedAvailableChunkWithProviderScopedBookingId() {
        saveAvailableProvider();

        BookMeetingResponse response = bookingService.bookMeeting(bookRequest(slug, DaysOfTheWeek.MONDAY, 540, 570));

        assertNotNull(response.getBookingId());
        assertTrue(response.getBookingId().startsWith(slug + "-"));
        assertEquals(540, response.getAllocatedTime().getStartMinute());
        assertEquals(570, response.getAllocatedTime().getEndMinute());
        assertEquals("Consultation", response.getServiceName());
        assertEquals("Test Provider", response.getProviderName());
        Booking savedBooking = bookingRepository.findByBookingId(response.getBookingId()).orElseThrow();
        assertEquals(slug, savedBooking.getSlug());
        assertEquals(DaysOfTheWeek.MONDAY, savedBooking.getDay());
        assertEquals(540, savedBooking.getStartMinute());
        assertEquals(570, savedBooking.getEndMinute());
        assertEquals(BookingStatus.CONFIRMED, savedBooking.getStatus());
        assertEquals("Jordan Lee", savedBooking.getCustomerName());
        assertEquals("Initial consultation", savedBooking.getDescription());
        assertEquals("provider-user-" + slug, savedBooking.getProviderUserId());
        assertTrue(savedBooking.isNotificationRequested());
        assertFalse(savedBooking.isNotificationEventPublished());
    }

    @Test
    void bookMeeting_rejectsAlreadyBookedChunk() {
        saveAvailableProvider();
        bookingService.bookMeeting(bookRequest(slug, DaysOfTheWeek.MONDAY, 540, 570));

        assertThrows(BookingTimeSlotAlreadyTakenException.class,
                () -> bookingService.bookMeeting(bookRequest(slug, DaysOfTheWeek.MONDAY, 540, 570)));
        assertEquals(1, bookingRepository.findAllBySlugAndStatus(slug, BookingStatus.CONFIRMED).size());
    }

    @Test
    void bookMeeting_allowsOnlyOneConcurrentBookingForSameSlot() throws Exception {
        saveAvailableProvider();
        ExecutorService executor = Executors.newFixedThreadPool(2);
        CountDownLatch start = new CountDownLatch(1);

        try {
            Future<Boolean> firstAttempt = executor.submit(() -> tryBookAfter(start));
            Future<Boolean> secondAttempt = executor.submit(() -> tryBookAfter(start));
            start.countDown();

            assertNotEquals(firstAttempt.get(10, TimeUnit.SECONDS), secondAttempt.get(10, TimeUnit.SECONDS));
            assertEquals(1, bookingRepository.findAllBySlugAndStatus(slug, BookingStatus.CONFIRMED).size());
        } finally {
            executor.shutdownNow();
        }
    }

    private boolean tryBookAfter(CountDownLatch start) throws InterruptedException {
        start.await();
        try {
            bookingService.bookMeeting(bookRequest(slug, DaysOfTheWeek.MONDAY, 540, 570));
            return true;
        } catch (BookingTimeSlotAlreadyTakenException exception) {
            return false;
        }
    }

    @Test
    void bookMeeting_rejectsChunkNotReturnedByAvailability() {
        saveAvailableProvider();

        assertThrows(InvalidBookingRequestException.class,
                () -> bookingService.bookMeeting(bookRequest(slug, DaysOfTheWeek.MONDAY, 550, 580)));
        assertTrue(bookingRepository.findAllBySlugAndStatus(slug, BookingStatus.CONFIRMED).isEmpty());
    }

    @Test
    void bookMeeting_throwsWhenProviderSlugDoesNotExist() {
        assertThrows(ProviderDoesNotExistException.class,
                () -> bookingService.bookMeeting(bookRequest(slug, DaysOfTheWeek.MONDAY, 540, 570)));
    }

    @Test
    void bookMeeting_rejectsNullRequest() {
        assertThrows(InvalidBookingRequestException.class, () -> bookingService.bookMeeting(null));
    }

    @Test
    void bookMeeting_rejectsBlankProviderSlug() {
        assertThrows(InvalidBookingRequestException.class,
                () -> bookingService.bookMeeting(bookRequest(" ", DaysOfTheWeek.MONDAY, 540, 570)));
    }

    @Test
    void bookMeeting_rejectsNullProviderSlug() {
        assertThrows(InvalidBookingRequestException.class,
                () -> bookingService.bookMeeting(bookRequest(null, DaysOfTheWeek.MONDAY, 540, 570)));
    }

    @Test
    void bookMeeting_rejectsMissingSelectedDay() {
        assertThrows(InvalidBookingRequestException.class,
                () -> bookingService.bookMeeting(bookRequest(slug, null, 540, 570)));
    }

    @Test
    void bookMeeting_rejectsMissingBookerName() {
        saveAvailableProvider();
        BookMeetingRequest request = bookRequest(slug, DaysOfTheWeek.MONDAY, 540, 570);
        request.setName(" ");

        assertThrows(InvalidBookingRequestException.class, () -> bookingService.bookMeeting(request));
        assertTrue(bookingRepository.findAllBySlugAndStatus(slug, BookingStatus.CONFIRMED).isEmpty());
    }

    @Test
    void bookMeeting_rejectsMissingDescription() {
        saveAvailableProvider();
        BookMeetingRequest request = bookRequest(slug, DaysOfTheWeek.MONDAY, 540, 570);
        request.setDescription(" ");

        assertThrows(InvalidBookingRequestException.class, () -> bookingService.bookMeeting(request));
        assertTrue(bookingRepository.findAllBySlugAndStatus(slug, BookingStatus.CONFIRMED).isEmpty());
    }

    // ADDED: the booking response carries the provider owner's phone number for the WhatsApp button.
    @Test
    void bookMeeting_returnsProviderPhoneNumberWhenOwnerExists() {
        saveAvailableProvider();
        User owner = new User();
        owner.setId("provider-user-" + slug);
        owner.setEmail("owner-" + slug + "@example.com");
        owner.setPhoneNumber("+2348012345678");
        userRepository.save(owner);

        BookMeetingResponse response = bookingService.bookMeeting(bookRequest(slug, DaysOfTheWeek.MONDAY, 540, 570));

        assertEquals("+2348012345678", response.getProviderPhoneNumber());
    }

    // ADDED: a missing provider owner must not break booking - phone number is simply null.
    @Test
    void bookMeeting_returnsNullProviderPhoneNumberWhenOwnerDoesNotExist() {
        saveAvailableProvider();

        BookMeetingResponse response = bookingService.bookMeeting(bookRequest(slug, DaysOfTheWeek.MONDAY, 540, 570));

        assertNull(response.getProviderPhoneNumber());
    }

    // ADDED: dashboard bookings are returned Monday-first, then by start minute.
    @Test
    void getProviderBookings_returnsConfirmedBookingsSortedByDayThenStartMinute() {
        saveAvailableProvider();
        bookingService.bookMeeting(bookRequest(slug, DaysOfTheWeek.MONDAY, 570, 600));
        bookingService.bookMeeting(bookRequest(slug, DaysOfTheWeek.MONDAY, 540, 570));

        List<ProviderBookingResponse> bookings = bookingService.getProviderBookings("provider-user-" + slug);

        assertEquals(2, bookings.size());
        assertEquals(540, bookings.get(0).getStartMinute());
        assertEquals(570, bookings.get(1).getStartMinute());
        assertEquals(DaysOfTheWeek.MONDAY, bookings.get(0).getDay());
        assertEquals("Jordan Lee", bookings.get(0).getCustomerName());
        assertEquals("Initial consultation", bookings.get(0).getDescription());
        assertEquals("Consultation", bookings.get(0).getServiceName());
    }

    private void saveAvailableProvider() {
        saveProvider(30, List.of(dayRule(DaysOfTheWeek.MONDAY, true, 540, 600)));
    }

    private void saveProvider(int duration, List<DayRule> weekRules) {
        saveProvider(new TimeChunk(duration), weekRules);
    }

    private void saveProvider(TimeChunk timeChunk, List<DayRule> weekRules) {
        Provider provider = new Provider();
        provider.setSlug(slug);
        provider.setUserId("provider-user-" + slug);
        provider.setBusinessName("Test Provider");
        provider.setServiceName("Consultation");
        provider.setTimeChunk(timeChunk);
        provider.setWeekRules(weekRules);
        providerRepository.save(provider);
    }

    private BookMeetingRequest bookRequest(String slug, DaysOfTheWeek day, int startMinute, int endMinute) {
        BookMeetingRequest request = new BookMeetingRequest();
        request.setSlug(slug);
        request.setDay(day);
        request.setStartMinute(startMinute);
        request.setEndMinute(endMinute);
        request.setName("Jordan Lee");
        request.setDescription("Initial consultation");
        return request;
    }

    private CheckAvailabilityRequest request(String slug) {
        CheckAvailabilityRequest request = new CheckAvailabilityRequest();
        request.setSlug(slug);
        return request;
    }

    private DayRule dayRule(DaysOfTheWeek day, boolean open, int startMinute, int endMinute) {
        DayRule dayRule = new DayRule();
        dayRule.setDay(day);
        dayRule.setOpen(open);
        dayRule.setRangeStartMinute(startMinute);
        dayRule.setRangeEndMinute(endMinute);
        return dayRule;
    }

    private void assertChunk(AvailableTimeChunkResponse chunk, DaysOfTheWeek day, int startMinute, int endMinute) {
        assertEquals(day, chunk.getDay());
        assertEquals(startMinute, chunk.getStartMinute());
        assertEquals(endMinute, chunk.getEndMinute());
    }
}
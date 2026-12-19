package com.schedulo.modules.bookings.services;

import com.schedulo.common.exceptions.BookingTimeSlotAlreadyTakenException;
import com.schedulo.common.exceptions.InvalidBookingRequestException;
import com.schedulo.common.exceptions.ProviderDoesNotExistException;
// ADDED: used to resolve the provider owner's phone number for the booking response.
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
// ADDED for the provider dashboard.
import com.schedulo.modules.bookings.dtos.response.ProviderBookingResponse;
import com.schedulo.modules.provider.data.enums.DaysOfTheWeek;
import com.schedulo.modules.provider.data.models.DayRule;
import com.schedulo.modules.provider.data.models.Provider;
import com.schedulo.modules.provider.data.models.TimeChunk;
import com.schedulo.modules.provider.data.repository.ProviderRepository;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import static com.schedulo.common.utils.BookingMappers.*;

@Service
public class BookingServiceImpl implements BookingService {
    private final ProviderRepository providerRepository;
    private final BookingRepository bookingRepository;
    // ADDED: read-only lookup of the provider owner, used only to include a phone number
    // in the booking response for the frontend WhatsApp notify button.
    private final UserRepository userRepository;

    public BookingServiceImpl(ProviderRepository providerRepository, BookingRepository bookingRepository,
                              UserRepository userRepository) {
        this.providerRepository = providerRepository;
        this.bookingRepository = bookingRepository;
        this.userRepository = userRepository;
    }

    @Override
    public CheckAvailabilityResponse checkAvailability(CheckAvailabilityRequest request) {
        Provider provider = providerRepository.findBySlug(request.getSlug())
                .orElseThrow(() -> new ProviderDoesNotExistException(
                        "Provider with slug " + request.getSlug() + " does not exist"));

        List<AvailableTimeChunkResponse> availableTimeChunks = generateAvailableTimeChunks(provider);
        List<Booking> confirmedBookings = bookingRepository.findAllBySlugAndStatus(
                provider.getSlug(), BookingStatus.CONFIRMED);
        availableTimeChunks.removeIf(chunk -> isBooked(chunk, confirmedBookings));
        return responseWith(availableTimeChunks);
    }

    @Override
    public BookMeetingResponse bookMeeting(BookMeetingRequest request) {
        if (request == null || request.getSlug() == null || request.getSlug().isBlank() || request.getDay() == null
                || request.getName() == null || request.getName().isBlank()
                || request.getDescription() == null || request.getDescription().isBlank()) {
            throw new InvalidBookingRequestException(
                    "Provider slug, selected time chunk, booker name, and description are required");
        }

        Provider provider = providerRepository.findBySlug(request.getSlug())
                .orElseThrow(() -> new ProviderDoesNotExistException("Provider with slug " + request.getSlug() + " does not exist"));

        AvailableTimeChunkResponse selectedChunk = mapChunk(request);
        validateBookingTime(provider, selectedChunk);
        checkDuplicateBooking(provider,request);


        Booking booking = mapBooking(provider,request);

        try {
            bookingRepository.save(booking);
        } catch (DuplicateKeyException exception) {
            throw slotAlreadyTaken(provider.getSlug(), request.getDay(), request.getStartMinute());
        }

        return mapResponse(booking, provider, providerPhoneNumber(provider));
    }

    // ADDED: best-effort lookup of the provider owner's phone number. A missing user or a
    // missing phone simply yields null so that booking keeps working exactly as before.
    private String providerPhoneNumber(Provider provider) {
        if (provider.getUserId() == null) {
            return null;
        }
        return userRepository.findById(provider.getUserId())
                .map(User::getPhoneNumber)
                .orElse(null);
    }

    // ADDED for the provider dashboard: returns the provider's confirmed bookings
    // sorted Monday-first, then by start time, so the frontend can render the week.
    @Override
    public List<ProviderBookingResponse> getProviderBookings(String userId) {
        if (userId == null || userId.isBlank()) {
            throw new InvalidBookingRequestException("Provider user id is required");
        }
        return bookingRepository.findAllByProviderUserIdAndStatus(userId, BookingStatus.CONFIRMED)
                .stream()
                .sorted(Comparator.comparing(Booking::getDay)
                        .thenComparingInt(Booking::getStartMinute))
                .map(this::mapProviderBooking)
                .toList();
    }

    // ADDED: maps a Booking document to the dashboard's compact response.
    private ProviderBookingResponse mapProviderBooking(Booking booking) {
        ProviderBookingResponse response = new ProviderBookingResponse();
        response.setBookingId(booking.getBookingId());
        response.setDay(booking.getDay());
        response.setStartMinute(booking.getStartMinute());
        response.setEndMinute(booking.getEndMinute());
        response.setCustomerName(booking.getCustomerName());
        response.setDescription(booking.getDescription());
        response.setServiceName(booking.getServiceName());
        response.setStatus(booking.getStatus());
        return response;
    }

    private List<AvailableTimeChunkResponse> generateAvailableTimeChunks(Provider provider) {
        List<AvailableTimeChunkResponse> availableTimeChunks = new ArrayList<>();
        TimeChunk timeChunk = provider.getTimeChunk();
        if (timeChunk == null || timeChunk.getChunkDuration() <= 0 || provider.getWeekRules() == null) {
            return availableTimeChunks;
        }

        int chunkDuration = timeChunk.getChunkDuration();
        for (DayRule dayRule : provider.getWeekRules()) {
            if (dayRule == null || !dayRule.isOpen()) {
                continue;
            }

            int rangeStartMinute = dayRule.getRangeStartMinute();
            int rangeEndMinute = dayRule.getRangeEndMinute();
            if (rangeStartMinute < 0 || rangeEndMinute > 1440 || rangeEndMinute <= rangeStartMinute) {
                continue;
            }

            for (int startMinute = rangeStartMinute; (long) startMinute + chunkDuration <= rangeEndMinute;
                 startMinute += chunkDuration) {
                AvailableTimeChunkResponse availableTimeChunk = new AvailableTimeChunkResponse();
                availableTimeChunk.setDay(dayRule.getDay());
                availableTimeChunk.setStartMinute(startMinute);
                availableTimeChunk.setEndMinute(startMinute + chunkDuration);
                availableTimeChunks.add(availableTimeChunk);
            }
        }

        return availableTimeChunks;
    }

    private boolean isBooked(AvailableTimeChunkResponse chunk, List<Booking> bookings) {
        return bookings.stream().anyMatch(booking -> booking.getDay() == chunk.getDay()
                && booking.getStartMinute() == chunk.getStartMinute()
                && booking.getEndMinute() == chunk.getEndMinute());
    }

    private boolean sameChunk(AvailableTimeChunkResponse first, AvailableTimeChunkResponse second) {
        return first.getDay() == second.getDay()
                && first.getStartMinute() == second.getStartMinute()
                && first.getEndMinute() == second.getEndMinute();
    }

    private BookingTimeSlotAlreadyTakenException slotAlreadyTaken(String slug, DaysOfTheWeek day, int startMinute) {
        return new BookingTimeSlotAlreadyTakenException(
                "The selected time slot for " + slug + " on " + day + " at minute " + startMinute + " is already taken");
    }

    private CheckAvailabilityResponse responseWith(List<AvailableTimeChunkResponse> availableTimeChunks) {
        CheckAvailabilityResponse response = new CheckAvailabilityResponse();
        response.setAvailableTimeChunks(availableTimeChunks);
        return response;
    }

    private void validateBookingTime(Provider provider, AvailableTimeChunkResponse availableTimeChunk) {
        if (generateAvailableTimeChunks(provider).stream().noneMatch(chunk -> sameChunk(chunk, availableTimeChunk))) {
            throw new InvalidBookingRequestException("Selected time chunk is not available for this provider");
        }
    }

    private void checkDuplicateBooking(Provider provider, BookMeetingRequest request){
        if (bookingRepository.existsBySlugAndDayAndStartMinuteAndEndMinuteAndStatus(
                provider.getSlug(), request.getDay(), request.getStartMinute(), request.getEndMinute(),
                BookingStatus.CONFIRMED)) {
            throw slotAlreadyTaken(provider.getSlug(), request.getDay(), request.getStartMinute());
        }
    }
}

package service;

import main.java.com.skillbox.hotel.service.BookingService;
import main.java.com.skillbox.hotel.service.RoomService;
import main.java.com.skillbox.hotel.service.external.NotificationService;
import main.java.com.skillbox.hotel.model.Booking;
import main.java.com.skillbox.hotel.model.Room;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.*;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

@ExtendWith(MockitoExtension.class)
public class BookingServiceTest {
    @Mock
    private RoomService roomService;
    @Mock
    private NotificationService notificationService;
    @InjectMocks
    private BookingService bookingService;

    public static Stream<Arguments> Correct_Data() {
        return Stream.of(
                Arguments.of(1L, 1L, 1L, LocalDate.of(2027, 1, 22),
                        LocalDate.of(2030, 2, 25))
        );
    }

    @ParameterizedTest
    @MethodSource("Correct_Data")
    @DisplayName("Valid Data")
    void createBooking_validData_Test(Long bookingId, Long roomId,
                                      Long customerId, LocalDate startDate,
                                      LocalDate endDate) {

        assertThat(bookingId).isPositive();
        assertThat(roomId).isPositive();
        assertThat(customerId).isPositive();
        assertThat(startDate)
                .isAfterOrEqualTo(LocalDate.of(2025, 1, 1));
        assertThat(endDate).isNotNull()
                .isBeforeOrEqualTo(LocalDate.of(2050, 1, 1));
    }

    public static Stream<Arguments> Invalid_Data_isNull() {
        return Stream.of(
                Arguments.of(null, 1L, 1L, LocalDate.of(2027, 1, 22),
                        LocalDate.of(2030, 2, 25)),
                Arguments.of(1L, null, 1L, LocalDate.of(2027, 1, 22),
                        LocalDate.of(2030, 2, 25)),
                Arguments.of(1L, 1L, null, LocalDate.of(2027, 1, 22),
                        LocalDate.of(2030, 2, 25)),
                Arguments.of(10L, 10L, 10L, null,
                        LocalDate.of(2028, 2, 25)),
                Arguments.of(1L, 1L, 1L, LocalDate.of(2027, 1, 22),
                        null),
                Arguments.of(1L, 1L, 1L, LocalDate.of(2027, 1, 22),
                        null)
        );
    }

    @ParameterizedTest
    @MethodSource("Invalid_Data_isNull")
    @DisplayName("Invalid Data")
    void createBooking_invalidData_Test(Long bookingId, Long roomId,
                                        Long customerId, LocalDate startDate,
                                        LocalDate endDate) {

        assertThatThrownBy(() -> bookingService.createBooking(bookingId, roomId,
                customerId, startDate, endDate))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Недопустимые параметры бронирования");
    }


    public static Stream<Arguments> Invalid_Data_Start_isBig_thanEnd() {
        return Stream.of(
                Arguments.of(1L, 1L, 1L,
                        LocalDate.of(2025, 2, 15),
                        LocalDate.of(2015, 2, 23))
        );
    }

    @ParameterizedTest
    @MethodSource("Invalid_Data_Start_isBig_thanEnd")
    @DisplayName("Start is biger than end")
    void createBooking_Date_Test(Long bookingId, Long roomId,
                                 Long customerId, LocalDate startDate,
                                 LocalDate endDate) {
        assertThatThrownBy(() -> bookingService.createBooking(bookingId, roomId,
                customerId, startDate, endDate))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Дата начала бронирования должна быть раньше даты окончания");
    }

    @ParameterizedTest
    @MethodSource("Correct_Data")
    @DisplayName("Inaccessible Room")
    void createBooking_inaccessible_room_Test(Long bookingId, Long roomId,
                                              Long customerId, LocalDate startDate,
                                              LocalDate endDate) {
        Room room = new Room(roomId, "type", 0.5, false);
        when(roomService.findRoomById(roomId)).thenReturn(Optional.of(room));
        assertThatThrownBy(() -> {
            bookingService.createBooking(bookingId, roomId,
                    customerId, startDate, endDate);
        })
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Номер с ID " + roomId + " недоступен для бронирования.");
    }

    @ParameterizedTest
    @MethodSource("Correct_Data")
    @DisplayName("Notification Sending Test")
    void createBooking_sending_notification_Test(Long bookingId, Long roomId,
                                                 Long customerId, LocalDate startDate,
                                                 LocalDate endDate) {
        Room room = new Room(roomId, "type", 0.5, true);
        when(roomService.findRoomById(roomId)).thenReturn(Optional.of(room));
        Booking booking = new Booking(bookingId, roomId, customerId, startDate, endDate);
        bookingService.createBooking(bookingId, roomId, customerId,
                startDate, endDate);
        verify(notificationService, times(1))
                .sendNotification(customerId, "Ваше бронирование подтверждено: " + booking);
    }

    @ParameterizedTest
    @ValueSource(longs = {1L})
    @DisplayName("Booking Correct Cancelling")
    void cancelBooking_correct_Test(Long bookingId) {
        Room room = new Room(1L, "type", 0.5, true);
        when(roomService.findRoomById(1L)).thenReturn(Optional.of(room));

        Booking booking = bookingService.createBooking(1L, 1L, 1L,
                LocalDate.of(2020, 01, 01), LocalDate.of(2024, 01, 01));

        bookingService.cancelBooking(bookingId);

        verify(notificationService).sendNotification(booking.getCustomerId(),
                "Ваше бронирование отменено: " + booking);
        assertThat(!room.isAvailable());
    }

    @ParameterizedTest
    @ValueSource(longs = {1L})
    @DisplayName("Cancel Exeption Notification")
    void cancelBooking_exeption_Test(Long bookingId) {
        Room room = new Room(1L, "type", 0.5, true);
        when(roomService.findRoomById(1L)).thenReturn(Optional.of(room));

        bookingService.createBooking(bookingId + 2L, 1L, 1L,
                LocalDate.of(2020, 01, 01), LocalDate.of(2024, 01, 01));

        assertThatThrownBy(() -> {
            bookingService.cancelBooking(bookingId);
        })
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Бронирование с ID " + bookingId + " не найдено.");
    }

    @Test
    @DisplayName("Get All Bookings")
    void getAllBookings_Test() {
        Room room1 = new Room(1L, "type", 0.5, true);
        Room room2 = new Room(2L, "type", 0.3, true);
        Room room3 = new Room(3L, "type", 0.8, true);

        roomService.addRoom(room1);
        roomService.addRoom(room2);
        roomService.addRoom(room3);

        when(roomService.findRoomById(1L)).thenReturn(Optional.of(room1));
        when(roomService.findRoomById(2L)).thenReturn(Optional.of(room2));
        when(roomService.findRoomById(3L)).thenReturn(Optional.of(room3));

        Booking booking1 = bookingService.createBooking(1L, 1L, 1L,
                LocalDate.of(2020, 01, 02), LocalDate.of(2021, 02, 12));
        Booking booking2 = bookingService.createBooking(2L, 2L, 1L,
                LocalDate.of(2020, 01, 02), LocalDate.of(2021, 02, 12));
        Booking booking3 = bookingService.createBooking(3L, 3L, 3L,
                LocalDate.of(2020, 01, 02), LocalDate.of(2021, 02, 12));

        List<Booking> bookings = bookingService.getAllBookings();

        assertThat(bookings).containsExactlyInAnyOrder(booking1,booking2,booking3);
    }

    @Test
    @DisplayName("Get All Bookings Exception")
    void getAllBookings_Exception_Test() {
        Room room1 = new Room(1L, "type", 0.5, true);
        Room room2 = new Room(2L, "type", 0.3, true);
        Room room3 = new Room(3L, "type", 0.8, true);

        roomService.addRoom(room1);
        roomService.addRoom(room2);
        roomService.addRoom(room3);

        when(roomService.findRoomById(1L)).thenReturn(Optional.of(room1));
        when(roomService.findRoomById(2L)).thenReturn(Optional.of(room2));
        when(roomService.findRoomById(3L)).thenReturn(Optional.of(room3));

        Booking booking1 = bookingService.createBooking(1L, 1L, 1L,
                LocalDate.of(2020, 01, 02), LocalDate.of(2021, 02, 12));
        Booking booking2 = bookingService.createBooking(2L, 2L, 1L,
                LocalDate.of(2020, 01, 02), LocalDate.of(2021, 02, 12));
        Booking booking3 = bookingService.createBooking(3L, 3L, 3L,
                LocalDate.of(2020, 01, 02), LocalDate.of(2021, 02, 12));
        Booking booking4 = bookingService.createBooking(4L, 3L, 3L,
                LocalDate.of(2020, 01, 02), LocalDate.of(2021, 02, 12));

        List<Booking> bookings = bookingService.getAllBookings();

        assertThatThrownBy(()->{bookings.add(booking4);
        }).isInstanceOf(UnsupportedOperationException.class);

        assertThatThrownBy(()->{bookings.remove(1);
        }).isInstanceOf(UnsupportedOperationException.class);
    }
}
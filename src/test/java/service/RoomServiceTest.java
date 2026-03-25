package service;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.Mock;
import org.mockito.Mockito.*;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.assertj.core.api.Assertions.*;
import static org.assertj.core.api.InstanceOfAssertFactories.predicate;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.mockito.ArgumentMatchers.isNotNull;
import static org.mockito.Mockito.verify;

import main.java.com.skillbox.hotel.model.Room;
import main.java.com.skillbox.hotel.service.RoomService;
import main.java.com.skillbox.hotel.service.external.NotificationService;

import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;
import java.util.stream.Stream;

@ExtendWith(MockitoExtension.class)
public class RoomServiceTest {
    RoomService roomService = new RoomService();
    @Mock
    private NotificationService notificationService;

    public static Stream<Room> addRoom() {
        return Stream.of(
                new Room(1L, "type", 0.8, true)
        );
    }

    @ParameterizedTest
    @MethodSource("addRoom")
    @DisplayName("Add Room")
    void addRoom_Test(Room room) {
        roomService.addRoom(room);
        assertThat(roomService.getAllRooms()).contains(room);
    }

    public static Stream<Room> add_null() {
        return Stream.of(
                new Room(null, "type", 0.8, true)
        );
    }

    @ParameterizedTest
    @MethodSource("add_null")
    @DisplayName("Add null")
    void addRoom_null_Test(Room room) {
        assertDoesNotThrow(() -> roomService.addRoom(room));
    }

    public static Stream<Arguments> getAvailableRooms() {
        Room room1 = new Room(1L, "type", 0.5, true);
        Room room2 = new Room(1L, "type", 1.5, false);
        Room room3 = new Room(1L, "type", 2.5, true);

        return Stream.of(
                Arguments.of(
                        (Predicate<Room>) room -> room.isAvailable(),
                        List.of(room1, room3)
                ),

                Arguments.of(
                        (Predicate<Room>) room -> room.getPrice() < 1.0,
                        List.of(room1)
                ),

                Arguments.of(
                        (Predicate<Room>) room -> room.getPrice() > 1.0,
                        List.of(room2, room3)
                )
        );
    }

    @ParameterizedTest
    @MethodSource("getAvailableRooms")
    @DisplayName("Get Available Rooms")
    void getAvailableRooms_Test(Predicate<Room> filter, List<Room> expected) {
        Room room1 = new Room(1L, "type", 0.5, true);
        Room room2 = new Room(1L, "type", 1.5, false);
        Room room3 = new Room(1L, "type", 2.5, true);

        roomService.addRoom(room1);
        roomService.addRoom(room2);
        roomService.addRoom(room3);
        roomService.addRoom(null);

        List<Room> rooms = roomService.getAvailableRooms(filter);
        assertThat(rooms).doesNotContainNull();
        assertThat(rooms).isEqualTo(expected);
    }

    @ParameterizedTest
    @ValueSource(longs = {1L})
    @DisplayName("Find Room By Id")
    void findRoom_byId_Test(Long roomId) {
        Room room = new Room(roomId, "type", 0.6, true);
        roomService.addRoom(room);

        Optional<Room> result = roomService.findRoomById(roomId);
        assertThat(result).isPresent();
        assertThat(result.get()).isEqualTo(room);
    }

    @ParameterizedTest
    @ValueSource(longs = {1L})
    @DisplayName("Find Room By Id")
    void findRoom_byId_null_Test(Long roomId) {
        Room room = new Room(roomId, "type", 0.6, true);
        roomService.addRoom(room);

        assertThat(roomService.findRoomById(null)).isEmpty();
    }

    public static Stream<Arguments> updateAvailability() {
        return Stream.of(
                Arguments.of(1L, true),
                Arguments.of(1L, false)
        );
    }

    @ParameterizedTest
    @MethodSource("updateAvailability")
    @DisplayName("Update Availability")
    void updateRoomUvailability_Test(Long roomId, boolean available) {
        Room room = new Room(roomId, "type", 0.5, available);
        roomService.addRoom(room);
        roomService.updateRoomAvailability(roomId, !available);
        assertThat(room.isAvailable()).isNotEqualTo(available);
    }

    @Test
    @DisplayName("Get All Rooms")
    void getAllRooms_Test() {
        final Room room1 = new Room(1L, "type", 0.5, true);
        final Room room2 = new Room(2L, "type", 0.3, true);
        final Room room3 = new Room(3L, "type", 0.8, true);

        roomService.addRoom(room1);
        roomService.addRoom(room2);
        roomService.addRoom(room3);

        List<Room> rooms = roomService.getAllRooms();

        assertThat(rooms).containsExactlyInAnyOrder(room1, room2, room3);
    }

    @Test
    @DisplayName("Get All Rooms Exception")
    void getAllRooms_Exception_Test() {
        final Room room1 = new Room(1L, "type", 0.5, true);
        final Room room2 = new Room(2L, "type", 0.3, true);
        final Room room3 = new Room(3L, "type", 0.8, true);
        final Room room4 = new Room(4L, "type", 0.8, true);

        roomService.addRoom(room1);
        roomService.addRoom(room2);
        roomService.addRoom(room3);

        List<Room> rooms = roomService.getAllRooms();

        assertThatThrownBy(() -> {
            rooms.add(room4);
        }).isInstanceOf(UnsupportedOperationException.class);

        assertThatThrownBy(() -> {
            rooms.remove(1);
        }).isInstanceOf(UnsupportedOperationException.class);
    }
}
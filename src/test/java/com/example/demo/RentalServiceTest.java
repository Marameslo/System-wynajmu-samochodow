package com.example.demo;

import com.example.demo.Models.Car;
import com.example.demo.Models.RentalModel;
import com.example.demo.Models.UserModel;
import com.example.demo.dto.ActiveRentalRenter;
import com.example.demo.repository.CarRepository;
import com.example.demo.repository.RentalRepository;
import com.example.demo.repository.UserRepository;
import com.example.demo.servise.RentalService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;
import java.util.Date;
import java.util.List;
import java.sql.Timestamp;
import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.any;
import static org.mockito.Mockito.eq;

@ExtendWith(MockitoExtension.class)
class RentalServiceTest {

    @Mock
    private RentalRepository rentalRepository;

    @Mock
    private CarRepository carRepository;

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private RentalService rentalService;

    // Test to verify that toggleLock() locks and then unlocks a car
    @Test
    void toggleLockShouldLockAndThenUnlockCar() {
        Car car = new Car();
        car.setId(1L);
        when(carRepository.findById(1L)).thenReturn(Optional.of(car));
        when(carRepository.save(car)).thenReturn(car);

        assertThat(rentalService.toggleLock(1L).isLocked()).isTrue();
        assertThat(rentalService.toggleLock(1L).isLocked()).isFalse();

        verify(carRepository, times(2)).save(car);
    }

    // Test to verify that returnCar() makes the car available and clears the user's car reference
    @Test
    void returnCarShouldMakeItAvailableAndClearUsersCar() {
        Car car = new Car();
        car.setId(1L);
        car.setAvailable(false);
        car.setLocked(false);
        UserModel user = new UserModel();
        user.setCarId(1L);
        RentalModel rental = activeRental(1L);
        when(carRepository.findById(1L)).thenReturn(Optional.of(car));
        when(userRepository.findByEmail("user@example.com")).thenReturn(Optional.of(user));
        when(carRepository.save(car)).thenReturn(car);
        when(userRepository.save(user)).thenReturn(user);
        when(rentalRepository.findByUserIdAndEndDateAfter(eq("user@example.com"), any(Date.class)))
                .thenReturn(List.of(rental));

        Car returnedCar = rentalService.returnCar(1L, "user@example.com");

        assertThat(returnedCar.isAvailable()).isTrue();
        assertThat(returnedCar.isLocked()).isTrue();
        assertThat(user.getCarId()).isNull();
        verify(carRepository).save(car);
        verify(userRepository).save(user);
    }

    // Test to verify that returnCar() rejects a car not rented by the user
    @Test
    void returnCarShouldRejectCarNotRentedByUser() {
        Car car = new Car();
        car.setId(1L);
        UserModel user = new UserModel();
        user.setCarId(1L);
        when(carRepository.findById(1L)).thenReturn(Optional.of(car));
        when(userRepository.findByEmail("user@example.com")).thenReturn(Optional.of(user));
        when(rentalRepository.findByUserIdAndEndDateAfter(eq("user@example.com"), any(Date.class)))
                .thenReturn(List.of());

        assertThatThrownBy(() -> rentalService.returnCar(1L, "user@example.com"))
                .isInstanceOf(IllegalStateException.class);
    }

    // Test to verify that returnCar() rejects a car with no active rental
    @Test
    void returnCarShouldAcceptActiveRentalWhenUsersCarIdIsNotSet() {
        Car car = new Car();
        car.setId(1L);
        car.setAvailable(false);
        UserModel user = new UserModel();
        RentalModel rental = new RentalModel();
        rental.setCarId("1");
        rental.setEndDate(Timestamp.from(Instant.now().plusSeconds(3600)));
        when(carRepository.findById(1L)).thenReturn(Optional.of(car));
        when(userRepository.findByEmail("user@example.com")).thenReturn(Optional.of(user));
        when(rentalRepository.findByUserIdAndEndDateAfter(eq("user@example.com"), any(Date.class)))
                .thenReturn(List.of(rental));

        rentalService.returnCar(1L, "user@example.com");

        assertThat(rental.getEndDate()).isNotNull().isBeforeOrEqualTo(Timestamp.from(Instant.now()));
        verify(rentalRepository).save(rental);
    }

    // Test to verify that returnCar() preserves the user's other rental reference
    @Test
    void returnCarShouldPreserveUsersOtherRentalReference() {
        Car car = new Car();
        car.setId(1L);
        UserModel user = new UserModel();
        user.setCarId(2L);
        RentalModel rental = activeRental(1L);
        when(carRepository.findById(1L)).thenReturn(Optional.of(car));
        when(userRepository.findByEmail("user@example.com")).thenReturn(Optional.of(user));
        when(rentalRepository.findByUserIdAndEndDateAfter(eq("user@example.com"), any(Date.class)))
                .thenReturn(List.of(rental));

        rentalService.returnCar(1L, "user@example.com");

        assertThat(user.getCarId()).isEqualTo(2L);
        verify(userRepository, org.mockito.Mockito.never()).save(user);
    }

    // Test to verify that getMyCars() resolves only the requested user's active rentals
    @Test
    void getMyCarsShouldResolveOnlyTheRequestedUsersActiveRentals() {
        RentalModel rental = activeRental(1L);
        Car car = new Car();
        car.setId(1L);
        when(rentalRepository.findByUserIdAndEndDateAfter(eq("alice@example.com"), any(Date.class)))
                .thenReturn(List.of(rental));
        when(carRepository.findById(1L)).thenReturn(Optional.of(car));

        assertThat(rentalService.getMyCars("alice@example.com")).containsExactly(car);
    }

    // Test to verify that getActiveRenters() returns renter details for each active rental
    @Test
    void getActiveRentersShouldReturnRenterDetailsForEachActiveRental() {
        RentalModel rental = activeRental(1L);
        rental.setUserId("alice@example.com");
        UserModel user = new UserModel();
        user.setName("Alice");
        user.setEmail("alice@example.com");
        when(rentalRepository.findByEndDateAfter(any(Date.class))).thenReturn(List.of(rental));
        when(userRepository.findByEmail("alice@example.com")).thenReturn(Optional.of(user));

        assertThat(rentalService.getActiveRenters())
                .containsExactly(new ActiveRentalRenter(1L, "Alice", "alice@example.com"));
    }

    // Helper method to create an active rental for a given car ID
    private RentalModel activeRental(Long carId) {
        RentalModel rental = new RentalModel();
        rental.setCarId(String.valueOf(carId));
        rental.setEndDate(Timestamp.from(Instant.now().plusSeconds(3600)));
        return rental;
    }
}

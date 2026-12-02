package com.example.demo;

import com.example.demo.Models.Car;
import com.example.demo.Models.RentalModel;
import com.example.demo.Models.UserModel;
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
import java.sql.Timestamp;
import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.times;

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

    @Test
    void returnCarShouldMakeItAvailableAndClearUsersCar() {
        Car car = new Car();
        car.setId(1L);
        car.setAvailable(false);
        car.setLocked(false);
        UserModel user = new UserModel();
        user.setCarId(1L);
        when(carRepository.findById(1L)).thenReturn(Optional.of(car));
        when(userRepository.findByEmail("user@example.com")).thenReturn(Optional.of(user));
        when(carRepository.save(car)).thenReturn(car);
        when(userRepository.save(user)).thenReturn(user);

        Car returnedCar = rentalService.returnCar(1L, "user@example.com");

        assertThat(returnedCar.isAvailable()).isTrue();
        assertThat(returnedCar.isLocked()).isTrue();
        assertThat(user.getCarId()).isNull();
        verify(carRepository).save(car);
        verify(userRepository).save(user);
    }

    @Test
    void returnCarShouldRejectCarNotRentedByUser() {
        Car car = new Car();
        car.setId(1L);
        UserModel user = new UserModel();
        user.setCarId(2L);
        when(carRepository.findById(1L)).thenReturn(Optional.of(car));
        when(userRepository.findByEmail("user@example.com")).thenReturn(Optional.of(user));

        assertThatThrownBy(() -> rentalService.returnCar(1L, "user@example.com"))
                .isInstanceOf(IllegalStateException.class);
    }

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
        when(rentalRepository.findByUserId("user@example.com")).thenReturn(java.util.List.of(rental));

        rentalService.returnCar(1L, "user@example.com");

        assertThat(rental.getEndDate()).isNotNull().isBeforeOrEqualTo(Timestamp.from(Instant.now()));
        verify(rentalRepository).save(rental);
    }
}

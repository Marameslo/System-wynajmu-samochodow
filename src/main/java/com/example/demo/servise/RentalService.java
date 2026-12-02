package com.example.demo.servise;

import com.example.demo.Models.Car;
import com.example.demo.Models.RentalModel;
import com.example.demo.Models.UserModel;
import com.example.demo.dto.ActiveRentalRenter;
import com.example.demo.repository.CarRepository;
import com.example.demo.repository.RentalRepository;
import com.example.demo.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.sql.Timestamp;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Date;
import java.util.List;
import java.util.Objects;

@Service
public class RentalService {

    private final RentalRepository rentalRepository;
    private final CarRepository carRepository;
    private final UserRepository userRepository;

    public RentalService(RentalRepository rentalRepository, CarRepository carRepository, UserRepository userRepository) {
        this.rentalRepository = rentalRepository;
        this.carRepository = carRepository;
        this.userRepository = userRepository;
    }

    // Rent a car for a user, creating a rental record and updating the car and user status
    @Transactional
    public RentalModel rentCar(Long carId, String email) {
        Car car = carRepository.findById(carId)
                .orElseThrow(() -> new IllegalArgumentException("Car with ID " + carId + " not found."));

        if (!car.isAvailable()) {
            throw new IllegalStateException("Car is not available for rental.");
        }

        UserModel user = userRepository.findByEmail(email)
                .orElseThrow(() -> new IllegalArgumentException("User not found."));

        Instant start = Instant.now();
        Instant end = start.plus(1, ChronoUnit.DAYS);

        RentalModel rental = new RentalModel();
        rental.setUserId(email);
        rental.setCarId(String.valueOf(carId));
        rental.setPricindId(0L);
        rental.setTotalRentalPrice(BigDecimal.valueOf(car.getPricePerDay()));
        rental.setStartDate(Timestamp.from(start));
        rental.setEndDate(Timestamp.from(end));

        car.setAvailable(false);
        car.setLocked(true);
        carRepository.save(car);

        user.setCarId(carId);
        userRepository.save(user);

        return rentalRepository.save(rental);
    }

    // Get a list of cars currently rented by a user, based on active rentals
    @Transactional(readOnly = true)
    public List<Car> getMyCars(String email) {
        Date now = Timestamp.from(Instant.now());
        return rentalRepository.findByUserIdAndEndDateAfter(email, now).stream()
                .map(rental -> {
                    Long carId = Long.valueOf(rental.getCarId());
                    return carRepository.findById(carId)
                            .orElseThrow(() -> new IllegalStateException(
                                    "Car with ID " + carId + " for an active rental was not found."));
                })
                .toList();
    }

    // Get a list of active renters
    @Transactional(readOnly = true)
    public List<ActiveRentalRenter> getActiveRenters() {
        Date now = Timestamp.from(Instant.now());
        return rentalRepository.findByEndDateAfter(now).stream()
                .map(rental -> {
                    Long carId = Long.valueOf(rental.getCarId());
                    UserModel user = userRepository.findByEmail(rental.getUserId())
                            .orElseThrow(() -> new IllegalStateException(
                                    "User for active rental of car " + carId + " was not found."));
                    return new ActiveRentalRenter(carId, user.getName(), user.getEmail());
                })
                .toList();
    }
    
    // Toggle the lock status of a car, making it either locked or unlocked
    @Transactional
    public Car toggleLock(Long carId) {
        Car car = carRepository.findById(carId)
                .orElseThrow(() -> new IllegalArgumentException("Car with ID " + carId + " not found."));

        car.setLocked(!car.isLocked());
        return carRepository.save(car);
    }

    // Return a rented car, updating the rental record, car availability, and user status
    @Transactional
    public Car returnCar(Long carId, String email) {
        Car car = carRepository.findById(carId)
                .orElseThrow(() -> new IllegalArgumentException("Car with ID " + carId + " not found."));
        UserModel user = userRepository.findByEmail(email)
                .orElseThrow(() -> new IllegalArgumentException("User not found."));

        Instant now = Instant.now();
        Timestamp returnedAt = Timestamp.from(now);
        RentalModel activeRental = rentalRepository.findByUserIdAndEndDateAfter(email, returnedAt).stream()
                .filter(rental -> Objects.equals(rental.getCarId(), String.valueOf(carId)))
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("Car is not rented by this user."));

        car.setAvailable(true);
        car.setLocked(true);
        activeRental.setEndDate(returnedAt);
        rentalRepository.save(activeRental);
        if (Objects.equals(carId, user.getCarId())) {
            user.setCarId(null);
            userRepository.save(user);
        }
        carRepository.save(car);
        return car;
    }
}
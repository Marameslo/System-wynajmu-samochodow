package com.example.demo.servise;

import com.example.demo.Models.Car;
import com.example.demo.Models.RentalModel;
import com.example.demo.Models.UserModel;
import com.example.demo.repository.CarRepository;
import com.example.demo.repository.RentalRepository;
import com.example.demo.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.sql.Timestamp;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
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

    @Transactional
    public RentalModel rentCar(Long carId, String email) {
        Car car = carRepository.findById(carId)
                .orElseThrow(() -> new IllegalArgumentException("Car with ID " + carId + " not found."));

        // Тільки доступність. isLocked - це стан дверей, а не заборона оренди.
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

    @Transactional
    public Car toggleLock(Long carId) {
        Car car = carRepository.findById(carId)
                .orElseThrow(() -> new IllegalArgumentException("Car with ID " + carId + " not found."));

        car.setLocked(!car.isLocked());
        return carRepository.save(car);
    }

    @Transactional
    public Car returnCar(Long carId, String email) {
        Car car = carRepository.findById(carId)
                .orElseThrow(() -> new IllegalArgumentException("Car with ID " + carId + " not found."));
        UserModel user = userRepository.findByEmail(email)
                .orElseThrow(() -> new IllegalArgumentException("User not found."));

        Instant now = Instant.now();
        Timestamp returnedAt = Timestamp.from(now);
        RentalModel activeRental = rentalRepository.findByUserId(email).stream()
                .filter(rental -> Objects.equals(rental.getCarId(), String.valueOf(carId)))
                .filter(rental -> rental.getEndDate() != null
                        && rental.getEndDate().after(returnedAt))
                .findFirst()
                .orElse(null);

        if (!Objects.equals(carId, user.getCarId()) && activeRental == null) {
            throw new IllegalStateException("Car is not rented by this user.");
        }

        car.setAvailable(true);
        car.setLocked(true);
        user.setCarId(null);
        if (activeRental != null) {
            activeRental.setEndDate(returnedAt);
            rentalRepository.save(activeRental);
        }
        carRepository.save(car);
        userRepository.save(user);
        return car;
    }
}
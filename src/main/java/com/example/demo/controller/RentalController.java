package com.example.demo.controller;

import com.example.demo.Models.Car;
import com.example.demo.Models.RentalModel;
import com.example.demo.dto.ActiveRentalRenter;
import com.example.demo.servise.RentalService;
import org.springframework.dao.DataAccessException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/rentals")
public class RentalController {

    private final RentalService rentalService;

    public RentalController(RentalService rentalService) {
        this.rentalService = rentalService;
    }

    @GetMapping("/my")
    public ResponseEntity<List<Car>> getMyRentals(Authentication authentication) {
        return ResponseEntity.ok(rentalService.getMyCars(authentication.getName()));
    }

    @GetMapping("/active")
    @PreAuthorize("hasAuthority('ADMIN')")
    public ResponseEntity<List<ActiveRentalRenter>> getActiveRenters() {
        return ResponseEntity.ok(rentalService.getActiveRenters());
    }

    @PostMapping("/rent/{carId}")
    public ResponseEntity<?> rentVehicle(@PathVariable("carId") Long carId,
                                         Authentication authentication) {
        try {
            RentalModel rental = rentalService.rentCar(carId, authentication.getName());
            return ResponseEntity.ok(rental);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(e.getMessage());
        } catch (IllegalStateException e) {
            return ResponseEntity.status(HttpStatus.CONFLICT).body(e.getMessage());
        } catch (DataAccessException e) {
            return ResponseEntity.internalServerError().body("Database error");
        }
    }

    @PostMapping("/toggle-lock/{carId}")
    public ResponseEntity<?> toggleLock(@PathVariable("carId") Long carId) {
        try {
            Car car = rentalService.toggleLock(carId);
            return ResponseEntity.ok(car);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(e.getMessage());
        }
    }

    @PostMapping("/return/{carId}")
    public ResponseEntity<?> returnVehicle(@PathVariable("carId") Long carId,
                                           Authentication authentication) {
        try {
            Car car = rentalService.returnCar(carId, authentication.getName());
            return ResponseEntity.ok(car);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(e.getMessage());
        } catch (IllegalStateException e) {
            return ResponseEntity.status(HttpStatus.CONFLICT).body(e.getMessage());
        } catch (DataAccessException e) {
            return ResponseEntity.internalServerError().body("Database error");
        }
    }
}
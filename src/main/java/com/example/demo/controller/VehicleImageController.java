package com.example.demo.controller;

import com.example.demo.Models.Car;
import com.example.demo.repository.CarRepository;
import com.example.demo.servise.ImageStorageService;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.Map;
import java.util.Optional;

@RestController
@RequestMapping("/api/vehicles/{id}/image")
public class VehicleImageController {

    private final CarRepository carRepository;
    private final ImageStorageService storage;

    public VehicleImageController(CarRepository carRepository, ImageStorageService storage) {
        this.carRepository = carRepository;
        this.storage = storage;
    }

    // Upload an image for a specific vehicle
    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasAuthority('ADMIN')")
    public ResponseEntity<?> upload(@PathVariable("id") Long id, @RequestParam("file") MultipartFile file) {
        Optional<Car> opt = carRepository.findById(id);
        if (opt.isEmpty()) return ResponseEntity.notFound().build();
        Car car = opt.get();

        String newUrl;
        try {
            newUrl = storage.store(file);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        } catch (IOException e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("error", "Could not save file"));
        }

        String oldUrl = car.getImageUrl();
        car.setImageUrl(newUrl);
        carRepository.save(car);
        storage.delete(oldUrl);

        return ResponseEntity.ok(Map.of("imageUrl", newUrl));
    }

    // Remove the image for a specific vehicle
    @DeleteMapping
    @PreAuthorize("hasAuthority('ADMIN')")
    public ResponseEntity<?> remove(@PathVariable("id") Long id) {
        Optional<Car> opt = carRepository.findById(id);
        if (opt.isEmpty()) return ResponseEntity.notFound().build();
        Car car = opt.get();

        String oldUrl = car.getImageUrl();
        car.setImageUrl(null);
        carRepository.save(car);
        storage.delete(oldUrl);
        return ResponseEntity.noContent().build();
    }

    // Handle file size limit exceeded exception
    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ResponseEntity<?> tooLarge() {
        return ResponseEntity.status(HttpStatus.PAYLOAD_TOO_LARGE)
                .body(Map.of("error", "File is too large (max 2MB)"));
    }
}
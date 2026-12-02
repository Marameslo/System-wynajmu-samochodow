package com.example.demo.servise;

import com.example.demo.Models.Car;
import com.example.demo.dto.CarDTO;
import com.example.demo.repository.CarRepository;

import jakarta.transaction.Transactional;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Service
public class CarService {

    private final CarRepository carRepository;

    @Autowired
    public CarService(CarRepository carRepository) {
        this.carRepository = carRepository;
    }

    public List<Car> getAllCars() {
        return carRepository.findAll();
    }

    // Export all cars from the repository to a list of CarDTOs
    public List<CarDTO> exportCars() {
        return carRepository.findAll().stream()
                .map(car -> {
                    CarDTO dto = new CarDTO();
                    dto.setModel(car.getModel());
                    dto.setDescription(car.getDescription());
                    dto.setAvailable(car.isAvailable());
                    dto.setLocked(car.isLocked());
                    dto.setPricePerDay(car.getPricePerDay());
                    dto.setImageUrl(car.getImageUrl());
                    dto.setPositionX(car.getPositionX());
                    dto.setPositionY(car.getPositionY());
                    return dto;
                })
                .toList();
    }

    // Import a list of CarDTOs into the repository, ensuring no duplicate models exist
    @Transactional
    public List<Car> importCars(List<CarDTO> carDTOs) {
        if (carDTOs == null || carDTOs.isEmpty()) {
            throw new IllegalArgumentException("The JSON file must contain at least one vehicle.");
        }

        Set<String> importedModels = new HashSet<>();
        for (CarDTO carDTO : carDTOs) {
            String model = carDTO.getModel();
            if (!importedModels.add(model) || carRepository.existsByModel(model)) {
                throw new IllegalArgumentException("A vehicle with model '" + model + "' already exists.");
            }
        }

        return carDTOs.stream().map(this::toCar).map(carRepository::save).toList();
    }

    public Car getCar(Long id) {
        return carRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Car with ID " + id + " not found."));
    }

    @Transactional
    public void deleteCar(Long id) {
        if (!carRepository.existsById(id)) {
            throw new IllegalArgumentException("Car with ID " + id + " not found.");
        }
        carRepository.deleteById(id);
    }

    public Car addCar(CarDTO carDTO) {
        return carRepository.save(toCar(carDTO));
    }

    // Convert a CarDTO to a Car entity
    private Car toCar(CarDTO carDTO) {
        Car car = new Car();
        car.setModel(carDTO.getModel());
        car.setDescription(carDTO.getDescription());
        car.setAvailable(carDTO.isAvailable());
        car.setLocked(carDTO.isLocked());
        car.setPricePerDay(carDTO.getPricePerDay());
        car.setImageUrl(carDTO.getImageUrl());
        car.setPositionX(carDTO.getPositionX());
        car.setPositionY(carDTO.getPositionY());
        return car;
    }

    // Update an existing car with new details from a CarDTO
    public Car updateCar(Long id, CarDTO carDTO) {
        Car existingCar = carRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Car with ID " + id + " not found."));

        existingCar.setModel(carDTO.getModel());
        existingCar.setDescription(carDTO.getDescription());
        existingCar.setAvailable(carDTO.isAvailable());
        existingCar.setLocked(carDTO.isLocked());
        existingCar.setPricePerDay(carDTO.getPricePerDay());
        if (carDTO.getImageUrl() != null) {
            existingCar.setImageUrl(carDTO.getImageUrl());
        }
        existingCar.setPositionX(carDTO.getPositionX());
        existingCar.setPositionY(carDTO.getPositionY());

        return carRepository.save(existingCar);
    }
}
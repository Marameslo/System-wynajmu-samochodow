package com.example.demo;

import com.example.demo.Models.Car;
import com.example.demo.dto.CarDTO;
import com.example.demo.repository.CarRepository;
import com.example.demo.servise.CarService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CarServiceTest {

    @Mock
    private CarRepository carRepository;

    @InjectMocks
    private CarService carService;

    // Test to verify that getAllCars() returns the cars from the repository
    @Test
    void getAllCarsShouldReturnRepositoryCars() {
        Car car = new Car();
        car.setId(1L);
        car.setModel("Test model");
        when(carRepository.findAll()).thenReturn(List.of(car));

        assertThat(carService.getAllCars()).containsExactly(car);
    }

    // Test to verify that exportCars() returns the correct DTOs from the repository cars
    @Test
    void importCarsShouldCreateVehiclesWithoutTakingIdsFromInput() {
        CarDTO dto = new CarDTO();
        dto.setModel("Imported model");
        dto.setDescription("Imported description");
        dto.setAvailable(true);
        dto.setLocked(true);
        dto.setPricePerDay(25.0);
        when(carRepository.existsByModel("Imported model")).thenReturn(false);
        when(carRepository.save(org.mockito.ArgumentMatchers.any(Car.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        List<Car> imported = carService.importCars(List.of(dto));

        assertThat(imported).hasSize(1);
        assertThat(imported.get(0).getModel()).isEqualTo("Imported model");
        assertThat(imported.get(0).getId()).isNull();
        verify(carRepository).save(org.mockito.ArgumentMatchers.any(Car.class));
    }

    // Test to verify that exportCars() returns the correct DTOs from the repository cars
    @Test
    void importCarsShouldRejectExistingModelBeforeSaving() {
        CarDTO dto = new CarDTO();
        dto.setModel("Existing model");
        when(carRepository.existsByModel("Existing model")).thenReturn(true);

        assertThatThrownBy(() -> carService.importCars(List.of(dto)))
                .isInstanceOf(IllegalArgumentException.class);
        org.mockito.Mockito.verify(carRepository, org.mockito.Mockito.never())
                .save(org.mockito.ArgumentMatchers.any(Car.class));
    }
}

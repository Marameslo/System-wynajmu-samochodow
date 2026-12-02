package com.example.demo;

import com.example.demo.Models.Car;
import com.example.demo.repository.CarRepository;
import com.example.demo.servise.CarService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CarServiceTest {

    @Mock
    private CarRepository carRepository;

    @InjectMocks
    private CarService carService;

    @Test
    void getAllCarsShouldReturnRepositoryCars() {
        Car car = new Car();
        car.setId(1L);
        car.setModel("Test model");
        when(carRepository.findAll()).thenReturn(List.of(car));

        assertThat(carService.getAllCars()).containsExactly(car);
    }
}

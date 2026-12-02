package com.example.demo;

import com.example.demo.Models.Car;
import com.example.demo.dto.CarDTO;
import com.example.demo.servise.CarService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.FilterType;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(
        controllers = com.example.demo.controller.VehicleController.class,
        excludeFilters = @ComponentScan.Filter(
                type = FilterType.ASSIGNABLE_TYPE,
                classes = com.example.demo.security.JwtAuthenticationFilter.class))
@AutoConfigureMockMvc
@Import(ControllerMethodSecurityTestConfig.class)
class VehicleControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private CarService carService;
    // Test to verify that export() returns JSON and requires admin role
    @Test
    void exportShouldReturnJsonAndRequireAdminRole() throws Exception {
        CarDTO car = new CarDTO();
        car.setModel("Tesla Model 3");
        car.setDescription("Electric car");
        car.setPricePerDay(95);
        when(carService.exportCars()).thenReturn(List.of(car));

        mockMvc.perform(get("/api/vehicles/export").with(authenticatedAs("admin", "ADMIN")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].model").value("Tesla Model 3"))
                .andExpect(jsonPath("$[0].pricePerDay").value(95.0))
                .andExpect(jsonPath("$[0].id").doesNotExist());

        mockMvc.perform(get("/api/vehicles/export").with(authenticatedAs("member", "USER")))
                .andExpect(status().isForbidden());
    }

    // Test to verify that import() deserializes JSON, validates it, and requires admin role
    @Test
    void importShouldDeserializeAndValidateVehicleJson() throws Exception {
        Car importedCar = new Car();
        importedCar.setId(8L);
        importedCar.setModel("Imported car");
        when(carService.importCars(anyList())).thenReturn(List.of(importedCar));

        mockMvc.perform(post("/api/vehicles/import")
                        .with(authenticatedAs("admin", "ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                [{
                                  "model": "Imported car",
                                  "description": "Imported description",
                                  "available": true,
                                  "locked": true,
                                  "pricePerDay": 25,
                                  "imageUrl": "/images/vehicles/car.jpg",
                                  "positionX": 1.5,
                                  "positionY": 2.5
                                }]
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(8))
                .andExpect(jsonPath("$[0].model").value("Imported car"));

        verify(carService).importCars(anyList());
    }

    // Test to verify that import() rejects vehicles with invalid price
    @Test
    void importShouldRejectVehicleWithInvalidPrice() throws Exception {
        mockMvc.perform(post("/api/vehicles/import")
                        .with(authenticatedAs("admin", "ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                [{
                                  "model": "Invalid car",
                                  "description": "Description",
                                  "pricePerDay": 0
                                }]
                                """))
                .andExpect(status().isBadRequest());
    }

          private RequestPostProcessor authenticatedAs(String username, String authority) {
            return request -> {
              SecurityContext context = SecurityContextHolder.createEmptyContext();
              context.setAuthentication(new UsernamePasswordAuthenticationToken(
                  username, "", List.of(new SimpleGrantedAuthority(authority))));
              request.getSession(true).setAttribute(
                  HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY, context);
              return request;
            };
          }
}

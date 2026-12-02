package com.example.demo.Models;
import java.math.BigDecimal;
import java.util.Date;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.validation.constraints.NotBlank;
import jakarta.persistence.Id;
import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@Entity
public class RentalModel {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @NotBlank 
    private String userId;
    @NotBlank
    private Long carId;
    private Long pricingId;
    private BigDecimal totalRentalPrice;
    private Date startDate;
    private Date endDate;

    public RentalModel(Long id, String userId, Long carId, Long pricingId, BigDecimal totalRentalPrice, Date startDate, Date endDate) {
        this.id = id;
        this.userId = userId;
        this.carId = carId;
        this.pricingId = pricingId;
        this.totalRentalPrice = totalRentalPrice;
        this.startDate = startDate;
        this.endDate = endDate;
      
    }
}
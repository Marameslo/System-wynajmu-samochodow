package com.example.demo.repository;

import com.example.demo.Models.RentalModel;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Date;
import java.util.List;

@Repository
public interface RentalRepository extends JpaRepository<RentalModel, Long> {
    List<RentalModel> findByEndDateAfter(Date endDate);

    List<RentalModel> findByUserIdAndEndDateAfter(String userId, Date endDate);
}

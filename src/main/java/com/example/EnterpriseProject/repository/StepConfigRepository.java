package com.example.EnterpriseProject.repository;

import com.example.EnterpriseProject.entity.StepConfig;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface StepConfigRepository extends JpaRepository<StepConfig, Long> {

    List<StepConfig> findByProductNameAndProductType(String productName, String productType);

    List<StepConfig> findByProductTypeOrderByStepAsc(String productType);

    Optional<StepConfig> findByProductNameAndProductTypeAndStep(String productName, String productType, Integer step);

    List<StepConfig> findByLineName(String lineName);

    @Query("SELECT s FROM StepConfig s WHERE s.productName = :productName " +
            "AND COALESCE(s.productType, '') = COALESCE(:productType, '') " +
            "AND s.lineName = :lineName AND s.step = :step ORDER BY s.twinStep ASC, s.id ASC")
    List<StepConfig> findByMachineScope(
            @Param("productName") String productName,
            @Param("productType") String productType,
            @Param("lineName") String lineName,
            @Param("step") Integer step);
}


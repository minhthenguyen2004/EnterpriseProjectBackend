package com.example.EnterpriseProject.repository;

import com.example.EnterpriseProject.entity.UphConfig;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface UphConfigRepository extends JpaRepository<UphConfig, Long> {

    List<UphConfig> findByProductName(String productName);

    Optional<UphConfig> findByProductNameAndProductTypeAndLineNameAndStep(
            String productName, String productType, String lineName, Integer step);

    @Query("SELECT u FROM UphConfig u WHERE u.productName = :productName " +
            "AND COALESCE(u.productType, '') = COALESCE(:productType, '') " +
            "AND u.lineName = :lineName AND u.step = :step ORDER BY u.id ASC")
    List<UphConfig> findByMachineScope(
            @Param("productName") String productName,
            @Param("productType") String productType,
            @Param("lineName") String lineName,
            @Param("step") Integer step);
}


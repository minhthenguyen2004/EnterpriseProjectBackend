package com.example.EnterpriseProject.repository;

import com.example.EnterpriseProject.entity.PressFitConfig;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface PressFitConfigRepository extends JpaRepository<PressFitConfig, Long> {

    List<PressFitConfig> findByProductNameAndLineName(String productName, String lineName);

    List<PressFitConfig> findByProductNameAndProductTypeAndStep(String productName, String productType, Integer step);

    @Query("SELECT p FROM PressFitConfig p WHERE COALESCE(p.productName, '') = COALESCE(:productName, '') " +
            "AND COALESCE(p.productType, '') = COALESCE(:productType, '') " +
            "AND COALESCE(p.lineName, '') = COALESCE(:lineName, '') " +
            "AND p.step = :step " +
            "AND (p.machineName IS NULL OR p.machineName = '' OR p.machineName = :machineName) " +
            "ORDER BY p.id ASC")
    List<PressFitConfig> findByMachineScope(
            @Param("productName") String productName,
            @Param("productType") String productType,
            @Param("lineName") String lineName,
            @Param("step") Integer step,
            @Param("machineName") String machineName);
}


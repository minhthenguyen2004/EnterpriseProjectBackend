package com.example.EnterpriseProject.repository;

import com.example.EnterpriseProject.entity.ScrewConfig;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ScrewConfigRepository extends JpaRepository<ScrewConfig, Long> {

    List<ScrewConfig> findByProductNameAndLineName(String productName, String lineName);

    List<ScrewConfig> findByProductNameAndProductTypeAndStep(String productName, String productType, Integer step);

    @Query("SELECT s FROM ScrewConfig s WHERE COALESCE(s.productName, '') = COALESCE(:productName, '') " +
            "AND COALESCE(s.productType, '') = COALESCE(:productType, '') " +
            "AND COALESCE(s.lineName, '') = COALESCE(:lineName, '') " +
            "AND s.step = :step " +
            "AND (s.machineName IS NULL OR s.machineName = '' OR s.machineName = :machineName) " +
            "ORDER BY s.id ASC")
    List<ScrewConfig> findByMachineScope(
            @Param("productName") String productName,
            @Param("productType") String productType,
            @Param("lineName") String lineName,
            @Param("step") Integer step,
            @Param("machineName") String machineName);
}


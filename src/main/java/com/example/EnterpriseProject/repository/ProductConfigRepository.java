package com.example.EnterpriseProject.repository;

import com.example.EnterpriseProject.entity.ProductConfig;
import com.example.EnterpriseProject.enums.BooleanFlag;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ProductConfigRepository extends JpaRepository<ProductConfig, Long> {

    List<ProductConfig> findByProductNameOrderByStepAscIdAsc(String productName);

    List<ProductConfig> findByProductNameAndStep(String productName, Integer step);

    List<ProductConfig> findByProductNameAndProductTypeAndStep(String productName, String productType, Integer step);

    List<ProductConfig> findByProductNameAndProductTypeAndStepAndGroupName(
            String productName, String productType, Integer step, String groupName);

    List<ProductConfig> findByProductNameAndProductTypeAndStepAndIsActiveTrue(
            String productName, String productType, Integer step);

    @Query("SELECT p FROM ProductConfig p WHERE p.productName = :productName " +
            "AND COALESCE(p.productType, '') = COALESCE(:productType, '') " +
            "AND p.step = :step AND p.groupName = :groupName ORDER BY p.id ASC")
    List<ProductConfig> findByMachineScope(
            @Param("productName") String productName,
            @Param("productType") String productType,
            @Param("step") Integer step,
            @Param("groupName") String groupName);

    @Query("SELECT p.productName, p.productType, p.step, p.groupName, " +
            "COUNT(p), " +
            "SUM(CASE WHEN p.isSfc = :sfcFlag THEN 1L ELSE 0L END) " +
            "FROM ProductConfig p " +
            "GROUP BY p.productName, p.productType, p.step, p.groupName")
    List<Object[]> countKeysGrouped(@Param("sfcFlag") BooleanFlag sfcFlag);
}

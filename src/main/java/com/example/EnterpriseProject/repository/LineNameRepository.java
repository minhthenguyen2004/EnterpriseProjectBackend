package com.example.EnterpriseProject.repository;

import com.example.EnterpriseProject.entity.LineName;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface LineNameRepository extends JpaRepository<LineName, Integer> {

    List<LineName> findByLineName(String lineName);

    List<LineName> findByFactory(String factory);

    Optional<LineName> findByLineNameAndFactoryAndProductName(String lineName, String factory, String productName);
}


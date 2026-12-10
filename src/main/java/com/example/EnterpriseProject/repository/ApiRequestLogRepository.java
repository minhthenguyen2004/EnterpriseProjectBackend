package com.example.EnterpriseProject.repository;

import com.example.EnterpriseProject.entity.ApiRequestLog;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;

@Repository
public interface ApiRequestLogRepository extends JpaRepository<ApiRequestLog, Long> {

    @Query("""
            SELECT a FROM ApiRequestLog a
            WHERE (:startTime IS NULL OR a.requestTime >= :startTime)
              AND (:area IS NULL OR LOWER(TRIM(a.area)) = LOWER(TRIM(:area)))
              AND (:controller IS NULL OR LOWER(TRIM(a.controller)) = LOWER(TRIM(:controller)))
              AND (:action IS NULL OR LOWER(TRIM(a.action)) = LOWER(TRIM(:action)))
              AND (:clientIp IS NULL OR TRIM(a.clientIp) = TRIM(:clientIp))
            ORDER BY a.requestTime DESC, a.id DESC
            """)
    List<ApiRequestLog> findByFilterCriteria(
            @Param("startTime") Instant startTime,
            @Param("area") String area,
            @Param("controller") String controller,
            @Param("action") String action,
            @Param("clientIp") String clientIp,
            Pageable pageable
    );

    @Query("SELECT DISTINCT a.area FROM ApiRequestLog a WHERE a.area IS NOT NULL AND TRIM(a.area) <> '' ORDER BY a.area")
    List<String> findDistinctAreas();

    @Query("SELECT DISTINCT a.controller FROM ApiRequestLog a WHERE a.controller IS NOT NULL AND TRIM(a.controller) <> '' ORDER BY a.controller")
    List<String> findDistinctControllers();

    @Query("SELECT DISTINCT a.action FROM ApiRequestLog a WHERE a.action IS NOT NULL AND TRIM(a.action) <> '' ORDER BY a.action")
    List<String> findDistinctActions();

    @Query("SELECT DISTINCT a.clientIp FROM ApiRequestLog a WHERE a.clientIp IS NOT NULL AND TRIM(a.clientIp) <> '' ORDER BY a.clientIp")
    List<String> findDistinctClientIps();
}


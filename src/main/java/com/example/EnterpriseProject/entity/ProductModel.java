package com.example.EnterpriseProject.entity;

import jakarta.persistence.*;
import lombok.*;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.Instant;

/**
 * Danh mục dòng sản phẩm & Model (Product Models)
 */
@Entity
@Table(
        name = "product_models",
        indexes = {
                @Index(name = "idx_pm_model_serial", columnList = "model_serial"),
                @Index(name = "idx_pm_product_name", columnList = "product_name")
        }
)
@EntityListeners(AuditingEntityListener.class)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ProductModel {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "customer", length = 100, nullable = false)
    private String customer;

    @Column(name = "model_serial", length = 100, nullable = false, unique = true)
    private String modelSerial;

    @Column(name = "product_name", length = 150, nullable = false)
    private String productName;

    @Column(name = "model_name", length = 500, nullable = false)
    private String modelName;

    @Column(name = "serial_prefix", length = 100)
    private String serialPrefix;

    @Builder.Default
    @Column(name = "status", length = 20)
    private String status = "ACTIVE";

    @CreatedDate
    @Column(name = "create_date", updatable = false)
    private Instant createDate;

    @LastModifiedDate
    @Column(name = "update_date")
    private Instant updateDate;
}


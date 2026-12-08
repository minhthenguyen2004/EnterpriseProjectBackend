package com.example.EnterpriseProject.entity;

import jakarta.persistence.*;
import lombok.*;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.Instant;


/**
 * Cấu hình trạm máy trên dây chuyền sản xuất (Machine Config)
 */


@Entity
@Table(
        name = "machine_configs",
        indexes = {
                @Index(name = "idx_mc_station_ip", columnList = "station_ip"),
                @Index(name = "idx_mc_line_name", columnList = "line_name"),
                @Index(name = "idx_mc_product_name", columnList = "product_name")
        }
)
@EntityListeners(AuditingEntityListener.class)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class MachineConfig {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "customer", length = 100)
    private String customer;

    @Column(name = "factory", length = 150)
    private String factory;

    @Column(name = "floor", length = 50)
    private String floor;

    @Column(name = "product_name", length = 100)
    private String productName;

    @Column(name = "product_type", length = 55)
    private String productType;

    @Column(name = "line_name", length = 100)
    private String lineName;

    @Column(name = "group_name", length = 100)
    private String groupName;

    @Column(name = "step")
    private Integer step;

    @Column(name = "machine_name", length = 100, nullable = false)
    private String machineName;

    @Column(name = "station_ip", length = 45, nullable = false)
    private String stationIp;

    @Column(name = "host_name", length = 150, nullable = false)
    private String hostName;

    @Column(name = "description", length = 500)
    private String description;

    @Builder.Default
    @Column(name = "is_active")
    private boolean isActive = true;

    @CreatedDate
    @Column(name = "create_date", updatable = false)
    private Instant createDate;

    @LastModifiedDate
    @Column(name = "update_date")
    private Instant updateDate;
}


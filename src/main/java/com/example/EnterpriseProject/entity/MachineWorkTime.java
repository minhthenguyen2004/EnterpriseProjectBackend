package com.example.EnterpriseProject.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;

/**
 * Thống kê thời gian vận hành máy theo ca và khung giờ (OEE / Downtime History)
 */
@Entity
@Table(
        name = "machine_work_time",
        indexes = {
                @Index(name = "idx_mwt_work", columnList = "work_date, work_section"),
                @Index(name = "idx_mwt_line_station", columnList = "line_name, station_name")
        }
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class MachineWorkTime {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "date_time")
    private Instant dateTime;

    @Column(name = "work_date", length = 20)
    private String workDate;

    @Column(name = "work_section")
    private Integer workSection;

    @Column(name = "factory", length = 50)
    private String factory;

    @Column(name = "floor", length = 20)
    private String floor;

    @Column(name = "line_name", length = 100)
    private String lineName;

    @Column(name = "group_name", length = 100)
    private String groupName;

    @Column(name = "station_name", length = 100)
    private String stationName;

    @Builder.Default
    @Column(name = "run_time")
    private Long runTime = 0L;

    @Builder.Default
    @Column(name = "stop_time")
    private Long stopTime = 0L;

    @Builder.Default
    @Column(name = "windows_time")
    private Long windowsTime = 0L;

    @Builder.Default
    @Column(name = "emc_time")
    private Long emcTime = 0L;
}


package com.example.EnterpriseProject.entity;

import jakarta.persistence.*;
import lombok.*;

/**
 * Thống kê thời gian chạy/dừng tức thời theo máy và sản lượng trong ngày
 */
@Entity
@Table(
        name = "machine_stop_time",
        indexes = {
                @Index(name = "idx_mst_machine_date", columnList = "machine_name, date_now")
        }
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class MachineStopTime {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(name = "machine_name", length = 100, nullable = false)
    private String machineName;

    @Builder.Default
    @Column(name = "time_run")
    private Long timeRun = 0L;

    @Builder.Default
    @Column(name = "time_window")
    private Long timeWindow = 0L;

    @Builder.Default
    @Column(name = "time_norun")
    private Long timeNorun = 0L;

    @Builder.Default
    @Column(name = "time_lockfixture")
    private Long timeLockfixture = 0L;

    @Builder.Default
    @Column(name = "pass")
    private Integer pass = 0;

    @Builder.Default
    @Column(name = "fail")
    private Integer fail = 0;

    @Column(name = "date_now", length = 20)
    private String dateNow;

    @Column(name = "time_now", length = 20)
    private String timeNow;
}


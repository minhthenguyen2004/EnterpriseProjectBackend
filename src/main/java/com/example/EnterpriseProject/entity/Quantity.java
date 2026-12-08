package com.example.EnterpriseProject.entity;

import jakarta.persistence.*;
import lombok.*;

/**
 * Tổng hợp sản lượng (WIP / PASS / FAIL) theo trạm máy, ca làm việc và lệnh sản xuất (MO)
 */
@Entity
@Table(
        name = "quantity",
        indexes = {
                @Index(name = "idx_qty_work", columnList = "work_date, work_section"),
                @Index(name = "idx_qty_mo", columnList = "mo_number")
        }
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Quantity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_machine", nullable = false, foreignKey = @ForeignKey(name = "fk_qty_machine_config"))
    private MachineConfig machineConfig;

    @Column(name = "work_date", length = 20)
    private String workDate;

    @Column(name = "work_section")
    private Integer workSection;

    @Column(name = "class", length = 20)
    private String shiftClass;

    @Column(name = "class_date", length = 20)
    private String classDate;

    @Column(name = "mo_number", length = 100)
    private String moNumber;

    @Column(name = "model_name", length = 100)
    private String modelName;

    @Builder.Default
    @Column(name = "wip")
    private Integer wip = 0;

    @Builder.Default
    @Column(name = "pass")
    private Integer pass = 0;

    @Builder.Default
    @Column(name = "fail")
    private Integer fail = 0;
}


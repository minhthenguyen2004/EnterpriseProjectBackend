package com.example.EnterpriseProject.entity;

import jakarta.persistence.*;
import lombok.*;

/**
 * Danh mục nhóm công đoạn thuộc dây chuyền (Group Master Data)
 */
@Entity
@Table(
        name = "group_name",
        indexes = {
                @Index(name = "idx_gn_line", columnList = "id_line_name")
        }
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class GroupName {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(name = "group_name", length = 100, nullable = false)
    private String groupName;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_line_name", nullable = false, foreignKey = @ForeignKey(name = "fk_gn_line"))
    private LineName line;
}


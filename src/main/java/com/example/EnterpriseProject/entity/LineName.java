package com.example.EnterpriseProject.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.*;

import java.util.ArrayList;
import java.util.List;

/**
 * Danh mục chuyền sản xuất (Line Master Data)
 */
@Entity
@Table(
        name = "line_name",
        uniqueConstraints = {
                @UniqueConstraint(name = "uk_line_factory_product", columnNames = {"line_name", "factory", "product_name"})
        }
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class LineName {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(name = "line_name", length = 100, nullable = false)
    private String lineName;

    @Column(name = "factory", length = 50)
    private String factory;

    @Column(name = "product_name", length = 100)
    private String productName;

    @Column(name = "process", length = 100)
    private String process;

    @JsonIgnore
    @OneToMany(mappedBy = "line", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    @Builder.Default
    private List<GroupName> groups = new ArrayList<>();
}


package com.example.EnterpriseProject.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.HashSet;
import java.util.Set;

@Entity
@Table(name = "permissions")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class Permission {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 100)
    private String code;

    @Column(nullable = false, length = 50)
    private String module;

    private String description;

    @Column(name = "http_method", length = 10)
    private String httpMethod;

    @Column(name = "url_pattern", length = 255)
    private String urlPattern;

    @com.fasterxml.jackson.annotation.JsonIgnore
    @ManyToMany(mappedBy = "permissions")
    private Set<Role> roles = new HashSet<>();

    public Permission(String code, String module, String description, String httpMethod, String urlPattern) {
        this.code = code;
        this.module = module;
        this.description = description;
        this.httpMethod = httpMethod;
        this.urlPattern = urlPattern;
    }
}


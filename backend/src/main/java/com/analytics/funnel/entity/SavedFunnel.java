package com.analytics.funnel.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;

@Entity
@Table(name = "saved_funnels", indexes = @Index(name = "idx_owner", columnList = "owner"))
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SavedFunnel {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 200)
    private String name;

    @Column(nullable = false, length = 100)
    private String owner;

    @Column(name = "module_name", length = 100)
    private String module;

    /** Stored as JSON string. */
    @Lob
    @Column(name = "definition_json", nullable = false)
    private String definitionJson;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @PrePersist
    void prePersist() {
        if (createdAt == null)
            createdAt = Instant.now();
    }
}

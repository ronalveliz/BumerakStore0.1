package com.BumerakStore.Backend.domain.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

/**
 * Relación N-N entre User y Store.
 */
@Entity
@Table(name = "store_employees",
        uniqueConstraints = @UniqueConstraint(columnNames = {"store_id", "user_id"}))
@Getter @Setter
@NoArgsConstructor @AllArgsConstructor @Builder
@ToString(exclude = {"store", "user"})
@EqualsAndHashCode(onlyExplicitlyIncluded = true)
public class StoreEmployee {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @EqualsAndHashCode.Include
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "store_id", nullable = false)
    private Store store;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Column(nullable = false)
    private String position;

    @Column(name = "hired_at", nullable = false)
    private LocalDateTime hiredAt;
}
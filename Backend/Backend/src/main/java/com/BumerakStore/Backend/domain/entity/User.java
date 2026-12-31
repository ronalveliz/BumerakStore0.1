package com.BumerakStore.Backend.domain.entity;


import com.BumerakStore.Backend.domain.enums.RolName;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.util.ArrayList;
import java.util.List;

/**
 * Usuario registrado en la plataforma.
 * Puede ser cliente, dueño de tiendas o empleado.
 */
@Entity
@Table(name = "users")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@ToString(exclude = {"stores", "cart"})
@EqualsAndHashCode(onlyExplicitlyIncluded = true)
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @EqualsAndHashCode.Include
    private Long id;

    @Column(nullable = false, unique = true)
    private String email;

    @Column(nullable = false)
    private String password;

    @Column(nullable = false)
    private String nombre;

    @Column(length = 2)
    @JdbcTypeCode(SqlTypes.CHAR)
    private String countryCode;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private RolName rol;

    @Column(nullable = false)
    @Builder.Default
    private boolean enabled = true;

    @Column(name = "recovery_version", insertable = false, updatable = false)
    private int recoveryVersion;

    @OneToMany(mappedBy = "owner", fetch = FetchType.LAZY)
    @Builder.Default
    private List<Store> stores = new ArrayList<>();

    @OneToOne(mappedBy = "user", fetch = FetchType.LAZY)
    private ShoppingCart cart;
}

package com.BumerakStore.Backend.domain.entity;


import com.BumerakStore.Backend.domain.enums.StoreStatus;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.util.ArrayList;
import java.util.List;

/**
 * Tienda del marketplace.
 */
@Entity
@Table(name = "stores")
@Getter @Setter
@NoArgsConstructor @AllArgsConstructor @Builder
@ToString(exclude = {"owner", "products", "employees", "payoutBankName", "payoutAccountHolder",
        "payoutAccountNumber", "payoutYapeNumber"})
@EqualsAndHashCode(onlyExplicitlyIncluded = true)
public class Store {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @EqualsAndHashCode.Include
    private Long id;

    @Column(nullable = false)
    private String name;

    private String description;

    private String imageUrl;

    @org.hibernate.annotations.Generated(event = org.hibernate.generator.EventType.INSERT)
    @Column(length = 100, insertable = false, updatable = false)
    private String slug;

    @Column(length = 500)
    private String coverUrl;
    @Column(length = 80)
    private String seoTitle;
    @Column(length = 180)
    private String seoDescription;

    @Column(nullable = false, length = 2)
    @JdbcTypeCode(SqlTypes.CHAR)
    private String countryCode;

    @Column(nullable = false, length = 3)
    @JdbcTypeCode(SqlTypes.CHAR)
    private String currencyCode;

    @Column(length = 15)
    private String whatsappNumber;

    @Column(length = 254)
    private String contactEmail;

    @Column(length = 100)
    private String payoutBankName;

    @Column(length = 150)
    private String payoutAccountHolder;

    @Column(length = 24)
    private String payoutAccountNumber;

    @Column(length = 9)
    private String payoutYapeNumber;

    @Column(name = "show_bank_to_buyer", nullable = false)
    private boolean showBankToBuyer;

    @Column(name = "show_yape_to_buyer", nullable = false)
    private boolean showYapeToBuyer;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "owner_id", nullable = false)
    private User owner;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    @Builder.Default
    private StoreStatus status = StoreStatus.PENDING_APPROVAL;

    @OneToMany(mappedBy = "store", fetch = FetchType.LAZY, cascade = CascadeType.ALL, orphanRemoval = true)
    @Builder.Default
    private List<Product> products = new ArrayList<>();

    @OneToMany(mappedBy = "store", fetch = FetchType.LAZY, cascade = CascadeType.ALL, orphanRemoval = true)
    @Builder.Default
    private List<StoreEmployee> employees = new ArrayList<>();
}

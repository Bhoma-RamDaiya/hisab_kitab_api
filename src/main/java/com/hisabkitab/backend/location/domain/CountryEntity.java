package com.hisabkitab.backend.location.domain;


import jakarta.persistence.*;
import lombok.*;

import java.util.List;

@Entity
@Table(
        name = "countries",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uk_country_code",
                        columnNames = "country_code"
                ),
                @UniqueConstraint(
                        name = "uk_country_name",
                        columnNames = "country_name"
                )
        }
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CountryEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(
            name = "country_name",
            nullable = false,
            length = 100
    )
    private String countryName;

    @Column(
            name = "country_code",
            nullable = false,
            length = 2
    )
    private String countryCode;

    @Column(
            name = "phone_code",
            nullable = false,
            length = 10
    )
    private String phoneCode;

    @Builder.Default
    @Column(
            name = "is_active",
            nullable = false
    )
    private Boolean active = true;

    @OneToMany(
            mappedBy = "country",
            fetch = FetchType.LAZY
    )
    private List<StateEntity> states;
}
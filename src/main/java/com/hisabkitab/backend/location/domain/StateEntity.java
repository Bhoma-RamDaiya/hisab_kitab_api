package com.hisabkitab.backend.location.domain;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(
        name = "states",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uk_state_country_name",
                        columnNames = {"country_id", "state_name"}
                ),
                @UniqueConstraint(
                        name = "uk_state_country_code",
                        columnNames = {"country_id", "state_code"}
                ),
                @UniqueConstraint(
                        name = "uk_state_gst_code",
                        columnNames = "gst_state_       code"
                )
        }
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class StateEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(
            name = "state_name",
            nullable = false,
            length = 100
    )
    private String stateName;

    /**
     * Indian postal/administrative abbreviation.
     * Example: RJ, HR, DL
     */
    @Column(
            name = "state_code",
            nullable = false,
            length = 5
    )
    private String stateCode;

    /**
     * GST State/UT code.
     * Example:
     * Rajasthan = 08
     * Haryana   = 06
     * Delhi     = 07
     */
    @Column(
            name = "gst_state_code",
            nullable = false,
            length = 2
    )
    private String gstStateCode;

    @Builder.Default
    @Column(
            name = "is_active",
            nullable = false
    )
    private Boolean active = true;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(
            name = "country_id",
            nullable = false,
            foreignKey = @ForeignKey(
                    name = "fk_state_country"
            )
    )
    private CountryEntity country;
}
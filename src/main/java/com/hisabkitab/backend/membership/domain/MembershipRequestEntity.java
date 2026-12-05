package com.hisabkitab.backend.membership.domain;

import com.hisabkitab.backend.membership.interfaces.RequestType;
import com.hisabkitab.backend.organization.domain.OrganizationEntity;
import com.hisabkitab.backend.user.domain.UserEntity;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;

@Entity
@Table(
        name = "membership_requests"
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class MembershipRequestEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // -------------------------
    // SENDER
    // -------------------------

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "sender_user_id")
    private UserEntity senderUser;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "sender_organization_id")
    private OrganizationEntity senderOrganization;


    // -------------------------
    // RECEIVER
    // -------------------------

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "receiver_user_id")
    private UserEntity receiverUser;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "receiver_organization_id")
    private OrganizationEntity receiverOrganization;


    // -------------------------
    // REQUEST STATUS
    // -------------------------

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private MembershipRequestStatus status;


    // -------------------------
    // PROCESSING
    // -------------------------

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "processed_by")
    private UserEntity processedBy;

    private LocalDateTime processedAt;

    @Column(length = 500)
    private String remark;


    @CreationTimestamp
    private LocalDateTime createdAt;

    @UpdateTimestamp
    private LocalDateTime updatedAt;


    // -------------------------
    // VALIDATION
    // -------------------------

    @PrePersist
    @PreUpdate
    private void validateRequest() {

        boolean hasSenderUser = senderUser != null;
        boolean hasSenderOrganization = senderOrganization != null;

        boolean hasReceiverUser = receiverUser != null;
        boolean hasReceiverOrganization = receiverOrganization != null;

        // Exactly one sender
        if (hasSenderUser == hasSenderOrganization) {
            throw new IllegalStateException(
                    "Request must have exactly one sender: user or organization."
            );
        }

        // Exactly one receiver
        if (hasReceiverUser == hasReceiverOrganization) {
            throw new IllegalStateException(
                    "Request must have exactly one receiver: user or organization."
            );
        }
    }
}
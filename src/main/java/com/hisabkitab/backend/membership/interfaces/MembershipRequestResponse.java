package com.hisabkitab.backend.membership.interfaces;

import com.hisabkitab.backend.membership.domain.MembershipRequestStatus;
import lombok.*;

import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class MembershipRequestResponse {

    private Long requestId;

    // ============================================================
    // SENDER
    // ============================================================

    /*
     * Sender can be either:
     * - User
     * - Organization
     *
     * Exactly one of senderUserId / senderOrganizationId
     * will be populated.
     */

    private Long senderUserId;
    private String senderUserName;

    private Long senderOrganizationId;
    private String senderOrganizationName;


    // ============================================================
    // RECEIVER
    // ============================================================

    /*
     * Receiver can be either:
     * - User
     * - Organization
     *
     * Exactly one of receiverUserId / receiverOrganizationId
     * will be populated.
     */

    private Long receiverUserId;
    private String receiverUserName;

    private Long receiverOrganizationId;
    private String receiverOrganizationName;


    // ============================================================
    // REQUEST
    // ============================================================

    private MembershipRequestStatus status;

    private LocalDateTime createdAt;
}
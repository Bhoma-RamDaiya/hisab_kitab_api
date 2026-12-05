package com.hisabkitab.backend.membership.interfaces;


import lombok.*;
import org.springframework.lang.Nullable;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class MembershipRequestRequest {

    @Nullable
    private Long senderOrganizationId;

    @Nullable
    private Long receiverUserId;

    @Nullable
    private Long receiverOrganizationId;
}
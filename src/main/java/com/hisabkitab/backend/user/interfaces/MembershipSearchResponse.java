package com.hisabkitab.backend.user.interfaces;

import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class MembershipSearchResponse {

    private Long id;

    private String name;

    private String username;

    private SearchResultType type;

    private boolean alreadyMember;
    private boolean requestPending;
}

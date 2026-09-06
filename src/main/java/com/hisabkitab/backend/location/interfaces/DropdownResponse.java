package com.hisabkitab.backend.location.interfaces;

import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class DropdownResponse {
    private String text;
    private Long value;
    private String gstCode;
    private Long parentId;
}

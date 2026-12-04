package com.dgtcp.gbufet_backend.iam.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PermissionDTO {
    private String publicId;
    private String name;
    private String description;
    /** Lecture seule : « ADMIN » (rôle Administrateur seulement), « AUDIT » (non attribuable), sinon null. */
    private String reservee;
}


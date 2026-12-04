package com.dgtcp.gbufet_backend.iam.dto;
import com.dgtcp.gbufet_backend.iam.enums.RoleName;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.util.Set;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RoleDTO {
    private String publicId;
    private RoleName name;
    private String description;
    private Boolean active;
    private Set<PermissionDTO> permissions;
}



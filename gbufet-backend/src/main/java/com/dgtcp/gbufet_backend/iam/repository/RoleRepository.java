package com.dgtcp.gbufet_backend.iam.repository;
import com.dgtcp.gbufet_backend.iam.enums.RoleName;
import com.dgtcp.gbufet_backend.iam.model.Role;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface RoleRepository extends JpaRepository<Role, Long> {
    Optional<Role> findByPublicId(String publicId);
    Optional<Role> findByName(RoleName name);
}



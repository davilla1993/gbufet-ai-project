package com.dgtcp.gbufet_backend.iam.repository;
import com.dgtcp.gbufet_backend.iam.model.Permission;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface PermissionRepository extends JpaRepository<Permission, Long> {
    Optional<Permission> findByPublicId(String publicId);
    Optional<Permission> findByName(String name);
}



package com.ecommerce.project.repository;

import com.ecommerce.project.model.AppRole;
import com.ecommerce.project.model.User;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface UserRepository extends JpaRepository<User, Long> {
    Optional<User> findByUserName(String username);

    boolean existsByUserName(String userName);

    boolean existsByEmail(String username);

    @Query("SELECT u FROM User u JOIN u.roles r WHERE r.roleName = :role")
    Page<User> findByRoleName(@Param("role") AppRole role, Pageable pageable);

    @Query("SELECT COUNT(DISTINCT u) FROM User u JOIN u.roles r WHERE r.roleName = :role")
    long countByRole(@Param("role") AppRole role);

    @Query("SELECT COUNT(DISTINCT u) FROM User u JOIN u.roles r "
            + "WHERE r.roleName = :role AND (u.enabled IS NULL OR u.enabled = true)")
    long countActiveByRole(@Param("role") AppRole role);

    /**
     * Super Admin user directory: optional free-text query (username/email)
     * and optional role filter, with normal pagination + sorting.
     */
    @Query("SELECT u FROM User u WHERE "
            + "(:q IS NULL OR :q = '' "
            + "  OR LOWER(u.userName) LIKE :q OR LOWER(u.email) LIKE :q) "
            + "AND (:role IS NULL OR EXISTS (SELECT r FROM u.roles r WHERE r.roleName = :role))")
    Page<User> searchUsers(@Param("q") String q,
                           @Param("role") AppRole role,
                           Pageable pageable);
}

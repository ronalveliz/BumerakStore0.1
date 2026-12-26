package com.BumerakStore.Backend.repository;

import com.BumerakStore.Backend.domain.entity.User;
import com.BumerakStore.Backend.domain.enums.RolName;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface UserRepository extends JpaRepository<User, Long> {
    // Necesario para el login (buscar por email)
    Optional<User> findByEmail(String email);

    // Para validar en el registro si el email ya existe
    boolean existsByEmail(String email);

    boolean existsByRolAndEnabledTrue(RolName rol);

    @Modifying
    @Query("""
            update User u set u.password = :newHash
            where u.id = :id and u.password = :currentHash and u.enabled = true
            """)
    int updatePassword(@Param("id") Long id, @Param("currentHash") String currentHash,
                       @Param("newHash") String newHash);
}

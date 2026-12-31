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
    @Query("select u from User u where lower(u.email) = lower(:email)")
    Optional<User> findByEmail(@Param("email") String email);

    // Para validar en el registro si el email ya existe
    @Query("select case when count(u) > 0 then true else false end from User u where lower(u.email) = lower(:email)")
    boolean existsByEmail(@Param("email") String email);

    @org.springframework.data.jpa.repository.Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
    @Query("select u from User u where u.id = :id")
    Optional<User> lockForRoleChange(@Param("id") Long id);

    @Modifying
    @Query(value = "UPDATE users SET recovery_digest = NULL, recovery_until = NULL WHERE id = :id", nativeQuery = true)
    void cancelRecovery(@Param("id") Long id);

    boolean existsByRolAndEnabledTrue(RolName rol);

    @Modifying
    @Query("""
            update User u set u.password = :newHash
            where u.id = :id and u.password = :currentHash and u.enabled = true
            """)
    int updatePassword(@Param("id") Long id, @Param("currentHash") String currentHash,
                       @Param("newHash") String newHash);
}

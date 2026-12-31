package com.BumerakStore.Backend.security;

import com.BumerakStore.Backend.domain.entity.User;
import com.BumerakStore.Backend.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * Conecta Spring Security con nuestra base de datos.
 */
@Service
@RequiredArgsConstructor
public class CustomUserDetailsService implements UserDetailsService {

    private final UserRepository userRepository;

    @Override
    public UserDetails loadUserByUsername(String email) throws UsernameNotFoundException {
        return loadAtVersion(email, null);
    }

    public UserDetails loadAtVersion(String email, Integer version) {
        User u = userRepository.findByEmail(email)
                .orElseThrow(() -> new UsernameNotFoundException("Usuario no encontrado: " + email));

        if (version != null && version != u.getRecoveryVersion()) {
            throw new UsernameNotFoundException("Sesión caducada");
        }
        return org.springframework.security.core.userdetails.User.builder()
                .username(u.getEmail())
                .password(u.getPassword())
                .disabled(!u.isEnabled()) // Si el admin lo baneó, se bloquea
                .authorities(u.getRol() == com.BumerakStore.Backend.domain.enums.RolName.SUPERADMIN
                        ? List.of(new SimpleGrantedAuthority("ROLE_SUPERADMIN"), new SimpleGrantedAuthority("ROLE_ADMIN"))
                        : List.of(new SimpleGrantedAuthority("ROLE_" + u.getRol().name())))
                .build();
    }
}
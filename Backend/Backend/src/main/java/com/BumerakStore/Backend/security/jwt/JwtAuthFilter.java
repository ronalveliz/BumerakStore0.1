package com.BumerakStore.Backend.security.jwt;

import com.BumerakStore.Backend.security.CustomUserDetailsService;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.lang.NonNull;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

/**
 * Filtro que intercepta las peticiones para verificar el Token JWT.
 */
@Component
@RequiredArgsConstructor
public class JwtAuthFilter extends OncePerRequestFilter {

    private final JwtService jwtService;
    private final CustomUserDetailsService userDetailsService;

    @Override
    protected void doFilterInternal(@NonNull HttpServletRequest request,
                                    @NonNull HttpServletResponse response,
                                    @NonNull FilterChain filterChain) throws ServletException, IOException {

        final String authHeader = request.getHeader("Authorization");

        // Si no hay token, dejamos pasar (Spring Security se encargará de bloquear si es ruta protegida)
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            filterChain.doFilter(request, response);
            return;
        }

        final String jwt = authHeader.substring(7);

        final io.jsonwebtoken.Claims claims;
        try {
            claims = jwtService.parse(jwt);
        } catch (io.jsonwebtoken.JwtException | IllegalArgumentException invalid) {
            filterChain.doFilter(request, response);
            return;
        }
        final String userEmail = claims.getSubject();

        // Si el email existe y no hay autenticación previa en el contexto
        if (userEmail != null && SecurityContextHolder.getContext().getAuthentication() == null) {
            UserDetails userDetails;
            try {
                userDetails = userDetailsService.loadAtVersion(userEmail, claims.get("rv") instanceof Integer v ? v : 0);
            } catch (UsernameNotFoundException ex) {
                filterChain.doFilter(request, response);
                return;
            }
            // Require a fresh login after any role change, including elevation.
            boolean owner = userDetails.getAuthorities().stream()
                    .anyMatch(a -> "ROLE_SUPERADMIN".equals(a.getAuthority()));
            Object issuedRole = claims.get("rol");
            boolean sameRole = owner ? "SUPERADMIN".equals(issuedRole)
                    : userDetails.getAuthorities().stream()
                        .anyMatch(a -> a.getAuthority().equals("ROLE_" + issuedRole));
            if (!userDetails.isEnabled() || !sameRole) {
                filterChain.doFilter(request, response);
                return;
            }

            UsernamePasswordAuthenticationToken authToken = new UsernamePasswordAuthenticationToken(
                    userDetails, null, userDetails.getAuthorities()
            );
            authToken.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));

            // Autenticamos al usuario en el contexto de Spring
            SecurityContextHolder.getContext().setAuthentication(authToken);
        }

        filterChain.doFilter(request, response);
    }
}
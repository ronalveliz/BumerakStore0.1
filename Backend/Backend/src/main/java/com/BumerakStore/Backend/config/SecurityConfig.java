package com.BumerakStore.Backend.config;

import com.BumerakStore.Backend.security.CustomUserDetailsService;
import com.BumerakStore.Backend.security.jwt.JwtAuthFilter;
import com.BumerakStore.Backend.service.DlocalGateway;
import java.net.URI;
import java.util.Arrays;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;
import org.springframework.core.env.Profiles;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;

@Configuration
@EnableMethodSecurity
@RequiredArgsConstructor
public class SecurityConfig {

    private final JwtAuthFilter jwtAuthFilter;
    private final CustomUserDetailsService userDetailsService;
    private final Environment environment;
    private final DlocalGateway paymentGateway;

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        boolean development = environment.acceptsProfiles(Profiles.of("dev & !prod"));
        List<String> origins = Arrays.stream(environment.getProperty("app.cors.allowed-origins", "").split(","))
                .map(String::strip)
                .filter(origin -> !origin.isEmpty())
                .map(origin -> validateOrigin(origin, development))
                .toList();
        CorsConfiguration corsConfig = new CorsConfiguration();
        corsConfig.setAllowedOrigins(origins);
        corsConfig.setAllowedMethods(List.of("GET", "POST", "PUT", "DELETE", "PATCH", "OPTIONS"));
        corsConfig.setAllowedHeaders(List.of("Authorization", "Content-Type", "Accept"));

        http
                .csrf(AbstractHttpConfigurer::disable)
                .cors(cors -> cors.configurationSource(request -> corsConfig))
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> {
                    auth.requestMatchers(HttpMethod.PUT, "/api/orders/*/pay").denyAll();
                    if (development) {
                        auth.requestMatchers("/v3/api-docs/**", "/v3/api-docs.yaml", "/swagger-ui/**", "/swagger-ui.html").permitAll()
                                .requestMatchers(HttpMethod.POST, "/api/orders/guest", "/api/orders/guest/pay").permitAll();
                    } else {
                        auth.requestMatchers("/v3/api-docs/**", "/v3/api-docs.yaml", "/swagger-ui/**", "/swagger-ui.html").denyAll()
                                .requestMatchers(HttpMethod.POST, "/api/orders/guest", "/api/orders/guest/pay").denyAll();
                        if (!paymentGateway.real()) {
                            auth.requestMatchers(HttpMethod.POST, "/api/orders/guest/checkout").denyAll();
                        }
                    }

                    auth
                        // 1. RUTAS PÚBLICAS
                        .requestMatchers(HttpMethod.POST, "/api/auth/register", "/api/auth/login", "/api/auth/recover").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/cart/guest/proforma").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/webhooks/whatsapp").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/webhooks/whatsapp").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/products/**").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/orders/guest/checkout").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/checkout/config").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/orders/guest/real-payment",
                                "/api/orders/guest/real-payment/status", "/api/webhooks/dlocal").permitAll()
                        .requestMatchers(HttpMethod.GET, "/files/**").permitAll()

                        // IMPORTANTE: Rutas de admin SIEMPRE primero y protegidas estrictamente
                        .requestMatchers("/api/admin/**").hasRole("ADMIN")

                        // Rutas específicas de la tienda (deben ir antes del comodín general)
                        .requestMatchers("/api/stores/pending").hasRole("ADMIN")
                        .requestMatchers("/api/stores/my-stores").authenticated()
                        .requestMatchers("/api/stores/request").authenticated()
                        .requestMatchers("/api/users/me").authenticated()
                        .requestMatchers(HttpMethod.PUT, "/api/stores/*/approve").hasRole("ADMIN")

                        // El comodín de tienda (va al final para no comerse a las anteriores)
                        .requestMatchers(HttpMethod.GET, "/api/stores/*", "/api/stores/public/*").permitAll()

                        // El resto de rutas
                        .requestMatchers("/api/stores/**").authenticated()
                        .requestMatchers(HttpMethod.POST, "/api/products/upload").hasAnyRole("ADMIN", "TIENDA", "EMPLEADO")
                        .anyRequest().authenticated();
                })
                .authenticationProvider(authenticationProvider())
                .addFilterBefore(jwtAuthFilter, UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }

    private static String validateOrigin(String origin, boolean development) {
        URI uri = URI.create(origin);
        if (uri.getHost() == null || !origin.equals(uri.getScheme() + "://" + uri.getRawAuthority())
                || uri.getRawUserInfo() != null || uri.getPort() > 65535
                || !("https".equals(uri.getScheme()) || (development && "http".equals(uri.getScheme())))) {
            throw new IllegalArgumentException("Invalid origin in APP_CORS_ALLOWED_ORIGINS");
        }
        return origin;
    }

    @Bean
    public DaoAuthenticationProvider authenticationProvider() {
        DaoAuthenticationProvider authProvider = new DaoAuthenticationProvider(userDetailsService);
        authProvider.setPasswordEncoder(passwordEncoder());
        return authProvider;
    }

    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration config) throws Exception {
        return config.getAuthenticationManager();
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}

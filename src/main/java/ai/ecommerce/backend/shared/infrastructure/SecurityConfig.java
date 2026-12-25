package ai.ecommerce.backend.shared.infrastructure;

import ai.ecommerce.backend.shared.domain.CurrentUser;
import jakarta.servlet.DispatcherType;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.security.GeneralSecurityException;
import java.security.KeyFactory;
import java.security.interfaces.RSAPublicKey;
import java.security.spec.X509EncodedKeySpec;
import java.util.Base64;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Users log in at the ecommerce Auth Service. This service only checks the token they got there.
 * No token means a guest, who gets public answers only. A fake or expired token is refused with 401.
 */
@Configuration
public class SecurityConfig {

    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        return http
                .csrf(AbstractHttpConfigurer::disable) // safe: the token comes in a header, not in a cookie
                .cors(Customizer.withDefaults())
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(requests -> requests
                        .dispatcherTypeMatchers(DispatcherType.ERROR).permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/chat").permitAll()
                        .requestMatchers("/actuator/health").permitAll()
                        .requestMatchers("/api/knowledge/**").hasRole("ADMIN")
                        .anyRequest().denyAll())
                .oauth2ResourceServer(server -> server.jwt(jwt -> jwt.jwtAuthenticationConverter(SecurityConfig::signIn)))
                .build();
    }

    /** The same RSA public key the other ecommerce services use to check tokens. */
    @Bean
    JwtDecoder jwtDecoder(@Value("${public_key}") String publicKey) throws GeneralSecurityException {
        X509EncodedKeySpec key = new X509EncodedKeySpec(Base64.getDecoder().decode(publicKey));
        return NimbusJwtDecoder.withPublicKey((RSAPublicKey) KeyFactory.getInstance("RSA").generatePublic(key)).build();
    }

    @Bean
    CorsConfigurationSource corsConfigurationSource(@Value("${allowed-origins}") List<String> allowedOrigins) {
        CorsConfiguration cors = new CorsConfiguration();
        cors.setAllowedOrigins(allowedOrigins);
        cors.setAllowedMethods(List.of("POST"));
        cors.setAllowedHeaders(List.of("*"));
        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/api/**", cors);
        return source;
    }

    /** From here on the application only works with {@link CurrentUser} and never with the token itself. */
    private static AbstractAuthenticationToken signIn(Jwt token) {
        List<String> claim = token.getClaimAsStringList("roles");
        // The Auth Service writes both "ROLE_ADMIN" and "ADMIN"
        Set<String> roles = claim == null ? Set.of()
                : claim.stream().map(role -> role.replaceFirst("^ROLE_", "")).collect(Collectors.toSet());
        CurrentUser user = new CurrentUser(id(token, "userId"), id(token, "sellerId"), roles);
        return UsernamePasswordAuthenticationToken.authenticated(user, null,
                roles.stream().map(role -> new SimpleGrantedAuthority("ROLE_" + role)).toList());
    }

    private static Long id(Jwt token, String claim) {
        return token.getClaim(claim) instanceof Number id ? id.longValue() : null;
    }
}

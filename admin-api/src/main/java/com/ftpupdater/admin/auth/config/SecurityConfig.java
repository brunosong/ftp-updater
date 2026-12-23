package com.ftpupdater.admin.auth.config;

import com.ftpupdater.admin.user.LoginCheck;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import java.util.Base64;
import java.util.List;

/**
 * 보안 설정.
 * - 이 서버의 모든 주소는 관리자 토큰(roles: ["ADMIN"])이 있어야 합니다. 토큰이 없으면 401, 관리자가 아니면 403.
 * - 토큰은 api 서버의 로그인이 만듭니다. 이 서버는 같은 비밀키로 서명을 확인만 합니다.
 * - 서버는 로그인 상태를 기억하지 않고(세션 없음), 매 요청마다 토큰으로 확인합니다.
 */
@Configuration
class SecurityConfig {

    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
            .csrf(AbstractHttpConfigurer::disable) // 브라우저 쿠키를 쓰지 않는 API라서 끕니다
            .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .cors(Customizer.withDefaults()) // 아래 corsConfigurationSource 를 씀
            .authorizeHttpRequests(auth -> auth
                .requestMatchers("/error").permitAll()
                .anyRequest().hasRole("ADMIN"))
            .oauth2ResourceServer(oauth2 -> oauth2.jwt(jwt -> jwt.jwtAuthenticationConverter(rolesFromToken())));
        return http.build();
    }

    /** 토큰의 roles 값(예: ["ADMIN"])을 스프링 보안의 권한(ROLE_ADMIN)으로 바꿉니다. */
    private static JwtAuthenticationConverter rolesFromToken() {
        JwtGrantedAuthoritiesConverter authorities = new JwtGrantedAuthoritiesConverter();
        authorities.setAuthoritiesClaimName("roles");
        authorities.setAuthorityPrefix("ROLE_");

        JwtAuthenticationConverter converter = new JwtAuthenticationConverter();
        converter.setJwtGrantedAuthoritiesConverter(authorities);
        return converter;
    }

    /** CORS: 관리자 페이지 주소(app.admin-page.allowed-origins)에서 오는 요청만 허락합니다. */
    @Bean
    CorsConfigurationSource corsConfigurationSource(AdminPageProperties properties) {
        CorsConfiguration config = new CorsConfiguration();
        config.setAllowedOrigins(properties.allowedOrigins());
        config.setAllowedMethods(List.of("GET", "POST"));
        config.setAllowedHeaders(List.of("Authorization", "Content-Type"));

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/api/**", config);
        return source;
    }

    /** 요청에 붙어 온 토큰을 검사하는 도구 (서명, 만료 시간, 발급자, 그리고 계정이 아직 살아 있는지) */
    @Bean
    JwtDecoder jwtDecoder(JwtProperties properties, LoginCheck loginCheck) {
        byte[] bytes = Base64.getDecoder().decode(properties.secret());
        if (bytes.length < 32) {
            throw new IllegalStateException("app.jwt.secret 은 Base64로 32바이트 이상이어야 합니다.");
        }
        SecretKey key = new SecretKeySpec(bytes, "HmacSHA256");

        NimbusJwtDecoder decoder = NimbusJwtDecoder.withSecretKey(key)
                .macAlgorithm(MacAlgorithm.HS256)
                .build();
        // 값싼 확인(만료·발급자)을 먼저 하고, DB 를 보는 확인은 마지막에 합니다. 서명은 그보다 먼저 확인됩니다.
        OAuth2TokenValidator<Jwt> expiryAndIssuer = JwtValidators.createDefaultWithIssuer(properties.issuer());
        decoder.setJwtValidator(new DelegatingOAuth2TokenValidator<>(expiryAndIssuer, new LoginStillValidValidator(loginCheck)));
        return decoder;
    }
}

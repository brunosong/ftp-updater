package com.ftpupdater.api.auth.adapter.out.idp;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.ftpupdater.api.auth.application.port.in.IdpLoginCommand;
import com.ftpupdater.api.auth.application.port.in.IdpLoginFailedException;
import com.ftpupdater.api.auth.application.port.in.IdpLoginUseCase.IdpLoginPage;
import com.ftpupdater.api.auth.application.port.in.IdpUnavailableException;
import com.ftpupdater.api.auth.application.port.out.IdentityProvider;
import com.ftpupdater.api.user.IdpUser;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.security.oauth2.jwt.BadJwtException;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.net.http.HttpClient;
import java.time.Duration;

/**
 * [출력 어댑터] 표준 방식(OIDC)의 IdP 에 물어봅니다. (docs/로그인 방식.md 4장)
 *   1) 교환권을 내고 신분증(id_token)과 access 토큰을 받습니다.
 *   2) 신분증이 진짜이고, 우리 프로그램에 준 것이고, 이번 로그인의 것인지 확인합니다.
 *   3) access 토큰으로 이름과 이메일을 물어봅니다. 두 토큰은 여기서 버립니다.
 *
 * 교환권, 비밀 난수, 토큰은 로그에 남기지 않습니다.
 */
@Component
class OidcIdentityProvider implements IdentityProvider {

    private static final Logger log = LoggerFactory.getLogger(OidcIdentityProvider.class);

    /** IdP 가 답하지 않을 때 기다리는 최대 시간 (요청 하나마다) */
    private static final Duration TIMEOUT = Duration.ofSeconds(5);

    private final IdpProperties properties;
    private final RestClient restClient;

    /**
     * 안내 문서와 신분증 검사 도구. 처음 로그인할 때 만들어 계속 씁니다.
     * 서버가 켜질 때 만들지 않는 이유: IdP 가 꺼져 있어도 이미 로그인한 사람은 계속 쓸 수 있어야 해서
     */
    private volatile Connection connection;

    OidcIdentityProvider(IdpProperties properties) {
        this.properties = properties;
        HttpClient httpClient = HttpClient.newBuilder().connectTimeout(TIMEOUT).build();
        JdkClientHttpRequestFactory requestFactory = new JdkClientHttpRequestFactory(httpClient);
        requestFactory.setReadTimeout(TIMEOUT);
        this.restClient = RestClient.builder().requestFactory(requestFactory).build();
    }

    @Override
    public IdpLoginPage getLoginPage() {
        Discovery discovery = connect().discovery();
        return new IdpLoginPage(discovery.authorizationEndpoint(), discovery.endSessionEndpoint(), properties.clientId());
    }

    @Override
    public IdpUser identify(IdpLoginCommand command) {
        Connection idp = connect();
        Tokens tokens = exchange(idp.discovery(), command);
        Jwt idToken = verifyIdToken(idp.idTokenDecoder(), tokens.idToken(), command.nonce());
        UserInfo userInfo = readUserInfo(idp.discovery(), tokens.accessToken());

        if (!idToken.getSubject().equals(userInfo.sub())) {
            log.warn("IdP 로그인 실패 - 신분증과 사용자 정보의 고유번호가 다름");
            throw new IdpLoginFailedException();
        }
        return new IdpUser(properties.issuer(), userInfo.sub(), userInfo.name(), userInfo.email());
    }

    private Connection connect() {
        Connection ready = connection;
        if (ready != null) {
            return ready;
        }
        if (properties.issuer().isBlank()) {
            log.error("IdP 주소가 설정되지 않음 (app.idp.issuer)");
            throw new IdpUnavailableException();
        }

        Discovery discovery;
        try {
            discovery = restClient.get()
                    .uri(properties.issuer() + "/.well-known/openid-configuration")
                    .retrieve()
                    .body(Discovery.class);
        } catch (RestClientException e) {
            throw unavailable("안내 문서 읽기", e);
        }

        NimbusJwtDecoder idTokenDecoder = NimbusJwtDecoder.withJwkSetUri(discovery.jwksUri()).build();
        // 만료 시각과 발급자 확인. 서명은 도구가 먼저 확인하고, 대상과 nonce 는 verifyIdToken 이 확인합니다.
        idTokenDecoder.setJwtValidator(JwtValidators.createDefaultWithIssuer(properties.issuer()));

        // 동시에 처음 로그인한 사람들이 각자 만들어도 내용이 같아서 괜찮습니다.
        connection = new Connection(discovery, idTokenDecoder);
        return connection;
    }

    private Tokens exchange(Discovery discovery, IdpLoginCommand command) {
        MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
        form.add("grant_type", "authorization_code");
        form.add("code", command.code());
        form.add("code_verifier", command.codeVerifier());
        form.add("redirect_uri", command.redirectUri());
        form.add("client_id", properties.clientId());
        form.add("client_secret", properties.clientSecret());

        try {
            return restClient.post()
                    .uri(discovery.tokenEndpoint())
                    .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                    .body(form)
                    .retrieve()
                    .body(Tokens.class);
        } catch (HttpClientErrorException.BadRequest e) {
            log.warn("IdP 로그인 실패 - 교환권이 맞지 않음 (이미 썼거나, 만료됐거나, 다른 로그인의 것)");
            throw new IdpLoginFailedException();
        } catch (RestClientException e) {
            // 401 이면 우리 번호나 시크릿 키 설정이 틀린 것이라 사용자가 다시 해도 소용없습니다.
            throw unavailable("교환", e);
        }
    }

    private Jwt verifyIdToken(NimbusJwtDecoder decoder, String idToken, String nonce) {
        Jwt jwt;
        try {
            jwt = decoder.decode(idToken);
        } catch (BadJwtException e) {
            log.warn("IdP 로그인 실패 - 신분증이 맞지 않음: {}", e.getMessage());
            throw new IdpLoginFailedException();
        } catch (JwtException e) {
            throw unavailable("공개키 읽기", e);
        }

        if (!jwt.getAudience().contains(properties.clientId())) {
            log.warn("IdP 로그인 실패 - 다른 프로그램에 준 신분증");
            throw new IdpLoginFailedException();
        }
        if (!nonce.equals(jwt.getClaimAsString("nonce"))) {
            log.warn("IdP 로그인 실패 - 다른 로그인의 신분증 (nonce 가 다름)");
            throw new IdpLoginFailedException();
        }
        return jwt;
    }

    private UserInfo readUserInfo(Discovery discovery, String accessToken) {
        try {
            return restClient.get()
                    .uri(discovery.userinfoEndpoint())
                    .headers(headers -> headers.setBearerAuth(accessToken))
                    .retrieve()
                    .body(UserInfo.class);
        } catch (RestClientException e) {
            throw unavailable("사용자 정보 읽기", e);
        }
    }

    private static IdpUnavailableException unavailable(String step, Exception e) {
        log.error("IdP 를 쓸 수 없음 - {}: {}", step, e.getMessage());
        return new IdpUnavailableException();
    }

    private record Connection(Discovery discovery, NimbusJwtDecoder idTokenDecoder) {
    }

    /** IdP 의 안내 문서 (/.well-known/openid-configuration) 중 우리가 쓰는 것 */
    private record Discovery(
            @JsonProperty("authorization_endpoint") String authorizationEndpoint,
            @JsonProperty("token_endpoint") String tokenEndpoint,
            @JsonProperty("userinfo_endpoint") String userinfoEndpoint,
            @JsonProperty("end_session_endpoint") String endSessionEndpoint,
            @JsonProperty("jwks_uri") String jwksUri) {
    }

    private record Tokens(
            @JsonProperty("id_token") String idToken,
            @JsonProperty("access_token") String accessToken) {
    }

    private record UserInfo(String sub, String name, String email) {
    }
}

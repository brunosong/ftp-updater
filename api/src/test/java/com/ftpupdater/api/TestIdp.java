package com.ftpupdater.api;

import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.RSASSASigner;
import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jose.jwk.gen.RSAKeyGenerator;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;

/**
 * 테스트용 가짜 IdP(로그인 서버). 안내 문서, 공개키, 교환, 사용자 정보 주소만 있습니다.
 * 교환권은 "good-code" 만 받고, 누구라고 답할지와 신분증(id_token)의 내용은 테스트가 정합니다.
 */
class TestIdp {

    static final String CLIENT_ID = "ftpupdater-test";
    static final String NONCE = "nonce-1";

    private final HttpServer server;
    private final RSAKey realKey = newKey();
    private final RSAKey otherKey = newKey();

    // 누구라고 답할지
    String subject;
    String name;
    String email;

    // 신분증의 내용. reset() 하면 올바른 값
    String issuer;
    String audience;
    String nonce;
    Instant expiresAt;
    boolean signedByOther;

    TestIdp() {
        try {
            server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
        server.createContext("/.well-known/openid-configuration", exchange -> answer(exchange, 200, """
                {"issuer":"%1$s","authorization_endpoint":"%1$s/auth","token_endpoint":"%1$s/token",
                 "userinfo_endpoint":"%1$s/userinfo","end_session_endpoint":"%1$s/logout","jwks_uri":"%1$s/jwks"}
                """.formatted(address())));
        server.createContext("/jwks", exchange -> answer(exchange, 200, new JWKSet(realKey.toPublicJWK()).toString()));
        server.createContext("/token", this::exchangeCode);
        server.createContext("/userinfo", exchange -> answer(exchange, 200, """
                {"sub":"%s","name":"%s","email":"%s"}""".formatted(subject, name, email)));
        server.start();
        reset();
    }

    String address() {
        return "http://127.0.0.1:" + server.getAddress().getPort();
    }

    void loginAs(String subject, String name, String email) {
        this.subject = subject;
        this.name = name;
        this.email = email;
    }

    void reset() {
        issuer = address();
        audience = CLIENT_ID;
        nonce = NONCE;
        expiresAt = Instant.now().plusSeconds(60);
        signedByOther = false;
    }

    private void exchangeCode(HttpExchange exchange) throws IOException {
        String form = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
        boolean accepted = form.contains("code=good-code") && form.contains("code_verifier=verifier-1")
                && form.contains("client_id=" + CLIENT_ID) && form.contains("client_secret=test-secret");
        if (!accepted) {
            answer(exchange, 400, "{\"error\":\"invalid_grant\"}");
            return;
        }
        answer(exchange, 200, "{\"id_token\":\"" + createIdToken() + "\",\"access_token\":\"access-1\",\"token_type\":\"Bearer\"}");
    }

    private String createIdToken() {
        JWTClaimsSet claims = new JWTClaimsSet.Builder()
                .issuer(issuer).audience(audience).subject(subject).claim("nonce", nonce)
                .issueTime(Date.from(Instant.now().minusSeconds(3600))).expirationTime(Date.from(expiresAt))
                .build();
        // 위조한 신분증도 진짜 열쇠의 번호(kid)를 달고 옵니다.
        SignedJWT jwt = new SignedJWT(new JWSHeader.Builder(JWSAlgorithm.RS256).keyID(realKey.getKeyID()).build(), claims);
        try {
            jwt.sign(new RSASSASigner(signedByOther ? otherKey : realKey));
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
        return jwt.serialize();
    }

    private static RSAKey newKey() {
        try {
            return new RSAKeyGenerator(2048).keyIDFromThumbprint(true).generate();
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    private static void answer(HttpExchange exchange, int status, String json) throws IOException {
        byte[] body = json.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "application/json");
        exchange.sendResponseHeaders(status, body.length);
        exchange.getResponseBody().write(body);
        exchange.close();
    }
}

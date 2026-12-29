package com.ftpupdater.api.event.adapter.out.http;

import org.springframework.stereotype.Component;

import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.util.Base64;

/**
 * 암호화해서 저장한 헤더 값(인증 키)을 풉니다.
 *
 * 저장된 모양: Base64( 임의 값 12바이트 + AES-GCM 으로 암호화한 글자 ). 암호화는 관리자 서버가 합니다.
 * 암호화 키는 DB 가 아니라 환경변수에만 있어서, DB 만 새어 나가면 인증 키를 알 수 없습니다.
 */
@Component
class HeaderSecretReader {

    private static final int IV_LENGTH = 12;
    private static final int TAG_BITS = 128;

    private final EventProperties properties;

    HeaderSecretReader(EventProperties properties) {
        this.properties = properties;
    }

    /** @throws IllegalStateException 키가 없거나 맞지 않음. 메시지에 값은 넣지 않습니다. */
    String decrypt(String encrypted) {
        if (properties.secretKey() == null || properties.secretKey().isBlank()) {
            throw new IllegalStateException("암호화 키(app.event.secret-key)가 설정되지 않음");
        }
        try {
            byte[] bytes = Base64.getDecoder().decode(encrypted);
            SecretKeySpec key = new SecretKeySpec(Base64.getDecoder().decode(properties.secretKey()), "AES");
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.DECRYPT_MODE, key, new GCMParameterSpec(TAG_BITS, bytes, 0, IV_LENGTH));
            byte[] text = cipher.doFinal(bytes, IV_LENGTH, bytes.length - IV_LENGTH);
            return new String(text, StandardCharsets.UTF_8);
        } catch (GeneralSecurityException | IllegalArgumentException e) {
            throw new IllegalStateException("인증 키를 풀지 못함 (암호화 키가 바뀌었는지 확인)");
        }
    }
}

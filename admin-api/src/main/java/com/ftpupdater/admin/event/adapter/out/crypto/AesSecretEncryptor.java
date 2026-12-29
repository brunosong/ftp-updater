package com.ftpupdater.admin.event.adapter.out.crypto;

import com.ftpupdater.admin.event.application.port.out.SecretEncryptor;
import org.springframework.stereotype.Component;

import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.SecureRandom;
import java.util.Base64;

/**
 * [출력 어댑터] 인증 키를 AES-GCM 으로 암호화합니다.
 *
 * 저장하는 모양: Base64( 임의 값 12바이트 + 암호화한 글자 ). api 서버의 HeaderSecretReader 가 이 모양으로 풉니다.
 * 임의 값은 저장할 때마다 새로 만듭니다. 그래서 같은 인증 키를 두 번 저장해도 다른 글자가 됩니다.
 */
@Component
class AesSecretEncryptor implements SecretEncryptor {

    private static final int IV_LENGTH = 12;
    private static final int TAG_BITS = 128;

    private final EventSecretProperties properties;
    private final SecureRandom random = new SecureRandom();

    AesSecretEncryptor(EventSecretProperties properties) {
        this.properties = properties;
    }

    @Override
    public boolean isReady() {
        return properties.secretKey() != null && !properties.secretKey().isBlank();
    }

    @Override
    public String encrypt(String text) {
        byte[] iv = new byte[IV_LENGTH];
        random.nextBytes(iv);
        try {
            SecretKeySpec key = new SecretKeySpec(Base64.getDecoder().decode(properties.secretKey()), "AES");
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.ENCRYPT_MODE, key, new GCMParameterSpec(TAG_BITS, iv));
            byte[] encrypted = cipher.doFinal(text.getBytes(StandardCharsets.UTF_8));

            byte[] saved = new byte[IV_LENGTH + encrypted.length];
            System.arraycopy(iv, 0, saved, 0, IV_LENGTH);
            System.arraycopy(encrypted, 0, saved, IV_LENGTH, encrypted.length);
            return Base64.getEncoder().encodeToString(saved);
        } catch (GeneralSecurityException | IllegalArgumentException e) {
            throw new IllegalStateException("암호화하지 못함. app.event.secret-key 가 32바이트를 Base64 로 적은 값인지 확인하세요."); // 값은 넣지 않음
        }
    }
}

package com.ftpupdater.admin.event.application.port.out;

/** [출력 포트] 인증 키를 저장하기 전에 암호화합니다. 푸는 일은 api 서버만 합니다. */
public interface SecretEncryptor {

    /** 암호화 키가 이 서버에 설정되어 있는지 */
    boolean isReady();

    String encrypt(String text);
}

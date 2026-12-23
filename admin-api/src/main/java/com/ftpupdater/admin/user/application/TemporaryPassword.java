package com.ftpupdater.admin.user.application;

import java.security.SecureRandom;

/**
 * 임시 비밀번호 만들기. 사람이 정하면 "1234" 같은 것을 돌려쓰게 되므로 서버가 무작위로 만듭니다.
 */
final class TemporaryPassword {

    private static final int LENGTH = 14;

    /** 전화나 메모로 전할 때 헷갈리는 글자(0 O o 1 l I)는 뺐습니다. */
    private static final String LETTERS = "ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnpqrstuvwxyz23456789";

    private static final SecureRandom RANDOM = new SecureRandom(); // 추측할 수 없는 난수 (Random 은 안 됨)

    private TemporaryPassword() {
    }

    static String create() {
        StringBuilder password = new StringBuilder();
        for (int i = 0; i < LENGTH; i++) {
            password.append(LETTERS.charAt(RANDOM.nextInt(LETTERS.length())));
        }
        return password.toString();
    }
}

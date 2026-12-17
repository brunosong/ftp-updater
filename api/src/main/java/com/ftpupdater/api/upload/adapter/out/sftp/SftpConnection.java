package com.ftpupdater.api.upload.adapter.out.sftp;

import org.apache.sshd.client.session.ClientSession;
import org.apache.sshd.sftp.client.SftpClient;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;

/**
 * SFTP 접속 하나. SSH 접속(session)과 그 위에 연 SFTP(sftp)를 한 묶음으로 다룹니다.
 * SftpConnectionPool 이 만들고, 빌려주고, 닫습니다.
 */
class SftpConnection {

    private static final Logger log = LoggerFactory.getLogger(SftpConnection.class);

    private final ClientSession session;
    private final SftpClient sftp;

    SftpConnection(ClientSession session, SftpClient sftp) {
        this.session = session;
        this.sftp = sftp;
    }

    /** 파일 작업에 쓰는 SFTP */
    SftpClient sftp() {
        return sftp;
    }

    /**
     * 아직 쓸 수 있는 접속인지 확인합니다.
     * 오래 놀던 접속은 NAS 나 공유기가 몰래 끊었을 수 있어서, 서버에 가벼운 질문(stat ".")을 한 번 해 봅니다.
     */
    boolean isAlive() {
        if (!session.isOpen() || !sftp.isOpen()) {
            return false;
        }
        try {
            sftp.stat(".");
            return true;
        } catch (IOException e) {
            return false;
        }
    }

    /** 접속을 닫습니다. 닫다가 실패해도 로그만 남깁니다. (이미 끊긴 접속일 수 있음) */
    void close() {
        try {
            sftp.close();
        } catch (IOException e) {
            log.debug("SFTP 를 닫다가 오류 (무시): {}", e.getMessage());
        }
        try {
            session.close();
        } catch (IOException e) {
            log.debug("SSH 접속을 닫다가 오류 (무시): {}", e.getMessage());
        }
    }
}

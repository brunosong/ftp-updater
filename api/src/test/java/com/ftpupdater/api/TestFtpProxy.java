package com.ftpupdater.api;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;

/**
 * 테스트용 FTP 중계기. API 서버와 진짜 FTP 서버 사이에서 명령과 답을 한 줄씩 전달합니다.
 * 파일 내용이 가는 접속은 중계하지 않고 진짜 FTP 서버로 바로 갑니다.
 *
 * 실제로는 가끔만 나는 사고를 언제나 나게 만들어서 시험합니다. (Behavior)
 */
class TestFtpProxy {

    enum Behavior {
        /** 그대로 전달 */
        NORMAL,
        /** 파일은 FTP 서버에 다 들어갔는데 "완료(226)" 답이 오지 않고 접속이 끊김 */
        LOSE_DONE_REPLY,
        /** 올리기 명령(STOR)을 FTP 서버에 전달하지 않고 425 로 거절 */
        REFUSE_UPLOAD
    }

    private final ServerSocket listener;
    private final int realPort;
    private volatile Behavior behavior = Behavior.NORMAL;

    private TestFtpProxy(ServerSocket listener, int realPort) {
        this.listener = listener;
        this.realPort = realPort;
    }

    static TestFtpProxy start(int realPort) throws IOException {
        ServerSocket listener = new ServerSocket(0, 50, InetAddress.getByName("127.0.0.1")); // 0 = 빈 포트 아무거나
        TestFtpProxy proxy = new TestFtpProxy(listener, realPort);
        Thread.ofVirtual().start(proxy::acceptAll);
        return proxy;
    }

    int port() {
        return listener.getLocalPort();
    }

    void behave(Behavior newBehavior) {
        behavior = newBehavior;
    }

    void stop() throws IOException {
        listener.close();
    }

    private void acceptAll() {
        while (!listener.isClosed()) {
            try {
                Socket client = listener.accept();
                Socket server = new Socket("127.0.0.1", realPort);
                Thread.ofVirtual().start(() -> forwardCommands(client, server));
                Thread.ofVirtual().start(() -> forwardReplies(server, client));
            } catch (IOException e) {
                return; // 중계기를 멈춤
            }
        }
    }

    /** API 서버 → FTP 서버 */
    private void forwardCommands(Socket client, Socket server) {
        try (client; server) {
            BufferedReader commands = reader(client);
            String command;
            while ((command = commands.readLine()) != null) {
                if (behavior == Behavior.REFUSE_UPLOAD && command.startsWith("STOR ")) {
                    writeLine(client, "425 test refused");
                    continue;
                }
                writeLine(server, command);
            }
        } catch (IOException e) {
            // 한쪽이 끊김: 중계도 끝
        }
    }

    /** FTP 서버 → API 서버 */
    private void forwardReplies(Socket server, Socket client) {
        try (server; client) {
            BufferedReader replies = reader(server);
            String reply;
            while ((reply = replies.readLine()) != null) {
                if (behavior == Behavior.LOSE_DONE_REPLY && reply.startsWith("226")) {
                    return; // 답을 전하지 않고 접속을 끊음
                }
                writeLine(client, reply);
            }
        } catch (IOException e) {
            // 한쪽이 끊김: 중계도 끝
        }
    }

    private static BufferedReader reader(Socket socket) throws IOException {
        return new BufferedReader(new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
    }

    private static void writeLine(Socket socket, String line) throws IOException {
        OutputStream out = socket.getOutputStream();
        out.write((line + "\r\n").getBytes(StandardCharsets.UTF_8));
        out.flush();
    }
}

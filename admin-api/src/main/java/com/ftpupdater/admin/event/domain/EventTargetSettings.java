package com.ftpupdater.admin.event.domain;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * [도메인] 보낼 곳 하나의 설정: 언제, 어디로, 어떤 모양으로.
 *
 * @param folderPath    이 폴더와 그 아래에서 생긴 일만. 전체는 "/"
 * @param onNew         새로 올렸을 때 알리나 (넷 다 false 면 새 이벤트가 쌓이지 않음 = 더 쓰지 않는 곳)
 * @param httpMethod    POST, PUT, PATCH, DELETE
 * @param url           부를 주소. 빈칸({{파일이름}} 등)을 쓸 수 있음
 * @param bodyTemplate  빈칸이 있는 본문. bodyType 이 NONE 이면 null
 * @param maxConcurrent 이곳으로 동시에 보내는 수
 */
public record EventTargetSettings(String name, String folderPath,
                                  boolean onNew, boolean onOverwrite, boolean onMove, boolean onDelete,
                                  String httpMethod, String url, BodyType bodyType, String bodyTemplate,
                                  int maxConcurrent, List<EventHeader> headers) {

    public enum BodyType { NONE, JSON, FORM }

    /** 변경 기록에 적을 글. 무엇이 무엇으로 바뀌었는지 한 줄씩. 바뀐 것이 없으면 "" */
    public String describeChangesTo(EventTargetSettings after) {
        List<String> lines = new ArrayList<>();
        Map<String, String> before = asTexts();
        after.asTexts().forEach((label, text) -> {
            if (!text.equals(before.get(label))) {
                lines.add(label + ": " + before.get(label) + " → " + text);
            }
        });
        addHeaderChanges(after, lines);
        return String.join("\n", lines);
    }

    /** 만들 때의 변경 기록에 적을 글 */
    public String describe() {
        List<String> lines = new ArrayList<>();
        asTexts().forEach((label, text) -> lines.add(label + ": " + text));
        for (EventHeader header : headers) {
            lines.add("헤더 " + header.name() + " 있음 (값은 적지 않음)");
        }
        return String.join("\n", lines);
    }

    public EventHeader findHeader(String headerName) {
        for (EventHeader header : headers) {
            if (header.name().equals(headerName)) {
                return header;
            }
        }
        return null;
    }

    private Map<String, String> asTexts() {
        Map<String, String> texts = new LinkedHashMap<>(); // 넣은 순서대로 나옴
        texts.put("이름", name);
        texts.put("폴더", folderPath);
        texts.put("알릴 작업", actionsText());
        texts.put("주소", httpMethod + " " + url);
        texts.put("본문 종류", bodyType.name());
        texts.put("본문", bodyTemplate == null ? "없음" : bodyTemplate);
        texts.put("동시에 보내는 수", String.valueOf(maxConcurrent));
        return texts;
    }

    private String actionsText() {
        List<String> actions = new ArrayList<>();
        if (onNew) {
            actions.add("새로 올림");
        }
        if (onOverwrite) {
            actions.add("덮어씀");
        }
        if (onMove) {
            actions.add("옮김");
        }
        if (onDelete) {
            actions.add("삭제");
        }
        return actions.isEmpty() ? "없음" : String.join(", ", actions);
    }

    /** 헤더의 값은 비밀이 아니어도 적지 않습니다. 비밀 표시를 빠뜨린 인증 키가 기록에 영영 남지 않게 */
    private void addHeaderChanges(EventTargetSettings after, List<String> lines) {
        for (EventHeader header : after.headers) {
            EventHeader old = findHeader(header.name());
            if (old == null) {
                lines.add("헤더 " + header.name() + " 추가 (값은 적지 않음)");
            } else if (isChanged(old, header)) {
                lines.add("헤더 " + header.name() + " 바꿈 (값은 적지 않음)");
            }
        }
        for (EventHeader old : headers) {
            if (after.findHeader(old.name()) == null) {
                lines.add("헤더 " + old.name() + " 삭제");
            }
        }
    }

    private static boolean isChanged(EventHeader old, EventHeader header) {
        if (old.secret() != header.secret()) {
            return true;
        }
        return header.value() != null && !header.value().equals(old.value());
    }
}

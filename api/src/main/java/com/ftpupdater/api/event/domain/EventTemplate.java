package com.ftpupdater.api.event.domain;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 관리자가 적어 둔 주소와 본문의 빈칸({{파일이름}} 등)을 이벤트의 값으로 채웁니다.
 * 채우기만 합니다. 조건이나 계산은 없습니다.
 *
 * 값에 특별한 글자가 있어도 모양이 깨지지 않게 바꿔 넣습니다.
 *   예) 파일 이름이  회의 "최종".mp4  이면 JSON 에는  회의 \"최종\".mp4
 */
public final class EventTemplate {

    /** {{ 와 }} 사이의 이름 */
    private static final Pattern BLANK = Pattern.compile("\\{\\{([^{}]+)}}");

    private EventTemplate() {
    }

    /** JSON 본문의 따옴표 안에 넣을 때 */
    public static String fillJson(String template, WaitingEvent event) {
        return fill(template, event, true);
    }

    /** 주소나 폼(이름=값&이름=값) 본문에 넣을 때 */
    public static String fillUrlEncoded(String template, WaitingEvent event) {
        return fill(template, event, false);
    }

    /** 앞에서부터 한 번만 훑습니다. 그래서 파일 이름에 "{{크기}}" 라는 글자가 있어도 다시 채우지 않습니다. */
    private static String fill(String template, WaitingEvent event, boolean json) {
        Matcher matcher = BLANK.matcher(template);
        StringBuilder filled = new StringBuilder();
        while (matcher.find()) {
            String value = valueOf(matcher.group(1).trim(), event);
            String safeValue = json ? escapeJson(value) : URLEncoder.encode(value, StandardCharsets.UTF_8).replace("+", "%20");
            matcher.appendReplacement(filled, Matcher.quoteReplacement(safeValue));
        }
        matcher.appendTail(filled);
        return filled.toString();
    }

    private static String valueOf(String blankName, WaitingEvent event) {
        return switch (blankName) {
            case "이벤트번호" -> event.eventId();
            case "작업" -> event.action();
            case "폴더" -> event.folderPath();
            case "이전폴더" -> event.fromFolderPath() == null ? "" : event.fromFolderPath();
            case "파일이름" -> event.fileName();
            case "크기" -> String.valueOf(event.fileSize());
            case "올린사람" -> event.displayName();
            case "아이디" -> event.username();
            case "시각" -> event.recordedAt().toString(); // UTC (…Z)
            default -> throw new IllegalArgumentException("모르는 빈칸입니다: " + blankName);
        };
    }

    private static String escapeJson(String value) {
        StringBuilder escaped = new StringBuilder();
        for (char letter : value.toCharArray()) {
            if (letter == '"' || letter == '\\') {
                escaped.append('\\').append(letter);
            } else if (letter < 0x20) {
                escaped.append(String.format("\\u%04x", (int) letter)); // 줄바꿈, 탭 같은 보이지 않는 글자
            } else {
                escaped.append(letter);
            }
        }
        return escaped.toString();
    }
}

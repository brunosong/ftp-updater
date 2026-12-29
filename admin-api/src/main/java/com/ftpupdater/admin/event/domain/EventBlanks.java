package com.ftpupdater.admin.event.domain;

import java.util.Map;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 주소와 본문의 빈칸({{파일이름}} 등)이 맞게 적혔는지 봅니다. 실제로 채워서 보내는 일은 api 서버의 EventTemplate 이 합니다.
 * 빈칸을 더하거나 빼면 두 곳과 화면(admin/src/format.js 의 EVENT_BLANKS)을 함께 고쳐야 합니다.
 */
public final class EventBlanks {

    /** 쓸 수 있는 빈칸과 예시 값. 크기만 숫자라서 JSON 에서 따옴표 없이 쓸 수 있습니다. */
    private static final Map<String, String> EXAMPLES = Map.of(
            "이벤트번호", "example-id",
            "작업", "NEW",
            "폴더", "example-folder",
            "이전폴더", "",
            "파일이름", "example.mp4",
            "크기", "123",
            "올린사람", "example-name",
            "아이디", "example-user",
            "시각", "2026-01-01T00:00:00Z");

    private static final Pattern BLANK = Pattern.compile("\\{\\{([^{}]+)}}");

    private EventBlanks() {
    }

    /** 모르는 빈칸이 있으면 그 이름 */
    public static Optional<String> findUnknown(String template) {
        Matcher matcher = BLANK.matcher(template);
        while (matcher.find()) {
            if (!EXAMPLES.containsKey(matcher.group(1).trim())) {
                return Optional.of(matcher.group(1));
            }
        }
        return Optional.empty();
    }

    /** 예시 값으로 채운 글. 먼저 findUnknown 으로 모르는 빈칸이 없는지 확인해야 합니다. */
    public static String fillExamples(String template) {
        return BLANK.matcher(template).replaceAll(found -> EXAMPLES.get(found.group(1).trim()));
    }
}

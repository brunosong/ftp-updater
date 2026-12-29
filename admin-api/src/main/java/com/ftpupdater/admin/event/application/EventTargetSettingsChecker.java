package com.ftpupdater.admin.event.application;

import com.ftpupdater.admin.event.application.port.in.InvalidEventTargetException;
import com.ftpupdater.admin.event.domain.EventBlanks;
import com.ftpupdater.admin.event.domain.EventHeader;
import com.ftpupdater.admin.event.domain.EventTargetSettings;
import com.ftpupdater.admin.event.domain.EventTargetSettings.BodyType;
import org.springframework.stereotype.Component;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.json.JsonMapper;

import java.net.URI;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

/**
 * 저장하기 전에 설정이 말이 되는지 봅니다. 잘못된 채로 저장하면 이벤트가 하나도 나가지 못하고 쌓이기만 합니다.
 * 주소의 서버가 허용 목록에 있는지는 여기서 보지 않습니다. 실제로 부르는 api 서버가 보낼 때마다 확인합니다. (시험 보내기로 알 수 있음)
 */
@Component
class EventTargetSettingsChecker {

    /** 자바의 HTTP 도구가 직접 채우는 헤더라서 우리가 정할 수 없는 것들. X-Event-Id 는 api 서버가 늘 붙입니다. */
    private static final Set<String> RESERVED_HEADERS =
            Set.of("host", "content-length", "connection", "expect", "upgrade", "x-event-id");

    private final JsonMapper jsonMapper = new JsonMapper();

    /** @throws InvalidEventTargetException 화면에 그대로 보여줄 이유가 들어 있음 */
    void check(EventTargetSettings settings) {
        checkUrl(settings.url());
        checkBody(settings);
        checkHeaders(settings);
    }

    private static void checkUrl(String url) {
        checkBlanks("주소", url);
        URI uri;
        try {
            uri = URI.create(EventBlanks.fillExamples(url));
        } catch (IllegalArgumentException e) {
            throw new InvalidEventTargetException("주소의 모양이 올바르지 않습니다. 빈칸 말고 한글이나 공백은 쓸 수 없습니다.");
        }
        boolean isHttp = "http".equalsIgnoreCase(uri.getScheme()) || "https".equalsIgnoreCase(uri.getScheme());
        if (!isHttp || uri.getHost() == null) {
            throw new InvalidEventTargetException("주소는 https://서버이름/경로 모양이어야 합니다.");
        }
    }

    private void checkBody(EventTargetSettings settings) {
        if (settings.bodyType() == BodyType.NONE) {
            return;
        }
        String template = settings.bodyTemplate();
        if (template == null || template.isBlank()) {
            throw new InvalidEventTargetException("본문을 적어 주세요. 보낼 것이 없으면 본문 종류를 '없음'으로 고르세요.");
        }
        checkBlanks("본문", template);
        if (settings.bodyType() == BodyType.JSON) {
            checkJson(EventBlanks.fillExamples(template));
        }
    }

    private void checkJson(String filled) {
        try {
            jsonMapper.readTree(filled);
        } catch (JacksonException e) {
            throw new InvalidEventTargetException("본문이 올바른 JSON 이 아닙니다. " + e.getLocation().getLineNr()
                    + "번째 줄 근처를 확인하세요. 빈칸은 {{크기}} 말고는 따옴표 안에 넣어야 합니다.");
        }
    }

    private static void checkBlanks(String place, String template) {
        EventBlanks.findUnknown(template).ifPresent(name -> {
            throw new InvalidEventTargetException(place + "에 모르는 빈칸이 있습니다: {{" + name + "}}");
        });
    }

    private static void checkHeaders(EventTargetSettings settings) {
        Set<String> names = new HashSet<>();
        for (EventHeader header : settings.headers()) {
            String name = header.name().toLowerCase(Locale.ROOT); // 헤더 이름은 큰 글자와 작은 글자를 구별하지 않음
            if (RESERVED_HEADERS.contains(name)) {
                throw new InvalidEventTargetException("직접 정할 수 없는 헤더입니다: " + header.name());
            }
            if (!names.add(name)) {
                throw new InvalidEventTargetException("같은 헤더가 두 번 있습니다: " + header.name());
            }
        }
    }
}

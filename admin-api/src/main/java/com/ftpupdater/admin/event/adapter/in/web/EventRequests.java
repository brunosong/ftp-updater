package com.ftpupdater.admin.event.adapter.in.web;

import com.ftpupdater.admin.common.request.FolderPathRule;
import com.ftpupdater.admin.event.domain.EventHeader;
import com.ftpupdater.admin.event.domain.EventTargetSettings;
import com.ftpupdater.admin.event.domain.EventTargetSettings.BodyType;
import com.ftpupdater.admin.event.domain.UnsentKind;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/**
 * 이벤트 API 의 요청 본문(JSON)들. 여기서는 길이와 글자만 보고, 빈칸과 JSON 이 맞는지는 EventTargetSettingsChecker 가 봅니다.
 */
final class EventRequests {

    private EventRequests() {
    }

    record Settings(
            @NotBlank(message = "이름을 입력하세요.")
            @Size(max = 50, message = "이름은 50자까지입니다.")
            String name,
            @NotNull(message = "폴더 경로를 입력하세요.")
            @Size(max = 500, message = "폴더 경로는 500자까지입니다.")
            @Pattern(regexp = FolderPathRule.PATTERN, message = FolderPathRule.MESSAGE)
            String folderPath,
            boolean onNew, boolean onOverwrite, boolean onMove, boolean onDelete,
            @NotNull(message = "보내는 방식을 고르세요.")
            @Pattern(regexp = "POST|PUT|PATCH|DELETE", message = "보내는 방식은 POST, PUT, PATCH, DELETE 중 하나입니다.")
            String httpMethod,
            @NotBlank(message = "주소를 입력하세요.")
            @Size(max = 1000, message = "주소는 1000자까지입니다.")
            String url,
            @NotNull(message = "본문 종류를 고르세요.") BodyType bodyType,
            @Size(max = 20000, message = "본문은 20,000자까지입니다.") String bodyTemplate,
            @Min(value = 1, message = "동시에 보내는 수는 1~500 입니다.")
            @Max(value = 500, message = "동시에 보내는 수는 1~500 입니다.")
            int maxConcurrent,
            @NotNull(message = "헤더가 필요합니다. (없으면 빈 목록)")
            @Size(max = 20, message = "헤더는 20개까지입니다.")
            List<@Valid @NotNull Header> headers) {

        EventTargetSettings toSettings() {
            List<EventHeader> eventHeaders = new ArrayList<>();
            for (Header header : headers) {
                eventHeaders.add(new EventHeader(header.name(), header.value(), header.secret()));
            }
            String body = bodyType == BodyType.NONE ? null : bodyTemplate;
            return new EventTargetSettings(name.strip(), folderPath, onNew, onOverwrite, onMove, onDelete,
                    httpMethod, url.strip(), bodyType, body, maxConcurrent, eventHeaders);
        }
    }

    /** value 가 null 이면 저장된 비밀 값을 그대로 둔다는 뜻 */
    record Header(
            @NotNull(message = "헤더 이름을 입력하세요.")
            @Pattern(regexp = "[A-Za-z0-9-]{1,100}", message = "헤더 이름은 영문, 숫자, - 로 100자까지입니다.")
            String name,
            @Pattern(regexp = "[\\x20-\\x7E]{1,2000}", message = "헤더 값은 영문, 숫자, 기호로 2,000자까지입니다. (한글 안 됨)")
            String value,
            boolean secret) {
    }

    /** updatedAt: 화면이 보고 있던 값. 그사이 다른 관리자가 고쳤는지 봅니다. */
    record Update(@NotNull @Valid Settings settings, @NotNull(message = "updatedAt 이 필요합니다.") Instant updatedAt) {
    }

    record EventIds(
            @NotEmpty(message = "이벤트를 고르세요.")
            @Size(max = 1000, message = "한 번에 1,000건까지 고를 수 있습니다.")
            List<@NotNull Long> eventIds) {
    }

    record DiscardAll(@NotNull(message = "kind(WAITING 또는 STOPPED)가 필요합니다.") UnsentKind kind) {
    }
}

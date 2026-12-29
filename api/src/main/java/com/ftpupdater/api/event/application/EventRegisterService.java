package com.ftpupdater.api.event.application;

import com.ftpupdater.api.event.application.port.out.LoadEventTargetPort;
import com.ftpupdater.api.event.application.port.out.SaveEventPort;
import com.ftpupdater.api.event.domain.EventTarget;
import com.ftpupdater.api.event.domain.NewEvent;
import com.ftpupdater.api.record.FileRecord;
import com.ftpupdater.api.record.FileRecordListener;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * [유스케이스 구현] 기록이 남을 때마다, 알려야 할 곳마다 이벤트를 한 줄씩 등록합니다.
 *
 * 여기서 바로 보내지 않습니다. 받는 쪽이 느리거나 꺼져 있으면 파일 올리기까지 느려지거나 실패하기 때문입니다.
 * 적어 두기만 하면 워커가 따로 보냅니다. (docs/이벤트 표 설계.md)
 *
 * 기록과 같은 트랜잭션이라 "기록은 있는데 이벤트는 빠진" 상태가 생기지 않습니다.
 */
@Service
class EventRegisterService implements FileRecordListener {

    private final LoadEventTargetPort loadEventTargetPort;
    private final SaveEventPort saveEventPort;

    EventRegisterService(LoadEventTargetPort loadEventTargetPort, SaveEventPort saveEventPort) {
        this.loadEventTargetPort = loadEventTargetPort;
        this.saveEventPort = saveEventPort;
    }

    @Override
    public void afterSaved(List<FileRecord> records) {
        List<EventTarget> targets = loadEventTargetPort.findAll();
        List<NewEvent> events = new ArrayList<>();
        for (FileRecord record : records) {
            for (EventTarget target : targets) {
                if (target.wants(record)) {
                    events.add(new NewEvent(UUID.randomUUID().toString(), target.id(), record));
                }
            }
        }
        if (!events.isEmpty()) {
            saveEventPort.saveAll(events);
        }
    }
}

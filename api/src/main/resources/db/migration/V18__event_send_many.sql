-- ─────────────────────────────────────────────────────────────
-- V18: 이벤트를 알림 서비스처럼 한꺼번에 많이 보내기
--
-- 방금 만든 표라 비어 있어서 CONCURRENTLY 없이 만들어도 서비스가 멈추지 않습니다.
-- ─────────────────────────────────────────────────────────────

-- 한 곳으로 동시에 보내는 수: 기본 2 → 100, 최대 20 → 500
-- 초당 300건을 목표로 함. 받는 쪽이 0.3초쯤 걸려 답하면 동시에 100건이 필요함
ALTER TABLE event_target ALTER COLUMN max_concurrent SET DEFAULT 100;
ALTER TABLE event_target DROP CONSTRAINT ck_event_target_concurrent;
ALTER TABLE event_target ADD CONSTRAINT ck_event_target_concurrent CHECK (max_concurrent BETWEEN 1 AND 500);

-- "이곳으로 지금 보내는 중인 것이 몇 건인가". 가져갈 때마다 셈
-- 받는 쪽이 오래 꺼져 있으면 기다리는 이벤트가 아주 많이 쌓이는데, 그 사이를 뒤지지 않게 따로 둠
CREATE INDEX idx_event_waiting_sending ON event_waiting (target_id, next_attempt_at) WHERE status = 'SENDING';

-- "같은 파일의 앞선 이벤트가 남아 있나"를 찾는 방법을 바꿈
-- 전: (보낼 곳, 폴더, 이름) 인덱스. 표가 거의 빌 때의 통계로 DB 가 엉뚱한 인덱스를 골라, 1ms 면 될 일이 몇 초씩 걸렸음
-- 뒤: 경로를 짧은 값(해시)으로 만들어 그 칸만 인덱스로. 해시가 우연히 같으면 잠깐 기다릴 뿐 잘못 보내지는 않음
DROP INDEX idx_event_waiting_file;
DROP INDEX idx_event_waiting_from;
ALTER TABLE event_waiting ADD COLUMN path_key uuid
    GENERATED ALWAYS AS (md5(folder_path || '/' || file_name)::uuid) STORED;
ALTER TABLE event_waiting ADD COLUMN from_path_key uuid
    GENERATED ALWAYS AS (md5(from_folder_path || '/' || file_name)::uuid) STORED;   -- 옮긴 것이 아니면 NULL
CREATE INDEX idx_event_waiting_path ON event_waiting (path_key);
CREATE INDEX idx_event_waiting_from_path ON event_waiting (from_path_key) WHERE from_path_key IS NOT NULL;

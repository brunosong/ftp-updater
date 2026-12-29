-- ─────────────────────────────────────────────────────────────
-- V15: 직접 올리기의 "마무리 중" 상태
--
-- 전: 완료 요청이 오면 줄을 먼저 지우고 → 진짜 자리로 옮김 → 목록, 기록
--     옮긴 뒤 기록하기 전에 서버가 꺼지면, 파일은 바뀌었는데 누가 올렸는지 알 수 없었음
-- 뒤: 줄을 "마무리 중"으로 바꾸고 → 진짜 자리로 옮김 → (한 트랜잭션) 목록 + 기록 + 줄 지우기
--     중간에 끊기면 줄이 남고, 서버가 저장소를 보고 이어서 끝냄 (docs/올리기 마무리 방식.md)
--
-- 지금 올리는 중인 것만 있는 작은 표라 바꾸는 동안 서비스가 멈추지 않습니다.
-- ─────────────────────────────────────────────────────────────

-- 마무리를 시작한 시각. NULL 이면 아직 앱이 올리는 중
ALTER TABLE pending_upload ADD COLUMN finishing_at timestamp(6) with time zone;

-- 기록에 넣을 값. 마무리를 시작할 때 채움 (나중에 이어서 할 때는 요청한 사람의 정보가 없으므로)
ALTER TABLE pending_upload ADD COLUMN display_name   varchar(50);
ALTER TABLE pending_upload ADD COLUMN client_ip      varchar(45);
ALTER TABLE pending_upload ADD COLUMN client_version varchar(50);
ALTER TABLE pending_upload ADD COLUMN action         varchar(20);   -- NEW, OVERWRITE

-- 멈춘 것 찾기: "마무리를 시작한 지 오래된 것 100개씩" (올리는 중인 줄은 인덱스에 안 들어감)
CREATE INDEX idx_pending_upload_finishing_at ON pending_upload (finishing_at) WHERE finishing_at IS NOT NULL;

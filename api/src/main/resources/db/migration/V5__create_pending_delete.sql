-- ─────────────────────────────────────────────────────────────
-- V5: "지우는 중" 요청 표
--
-- 왜: 저장소에서 파일을 지운 뒤 기록을 남기기 전에 서버가 꺼지거나 DB 가 끊기면,
--     파일은 없어졌는데 누가 지웠는지 기록이 없습니다. 그래서 지우기 "전에" 먼저 여기에 적습니다.
--
-- 흐름: 이 표에 한 줄 → 저장소에서 지움 → (한 트랜잭션) 목록에서 뺌 + 기록(file_record) + 이 줄을 지움
--       중간에 끊기면 줄이 남고, 서버가 1분마다 남은 줄을 보고 마무리합니다.
--
-- 기록에 필요한 것을 모두 담아 둡니다. 나중에 마무리할 때 요청한 사람의 정보가 없기 때문입니다.
-- 잠깐 쓰는 표라 1억 줄 표가 아닙니다. (지금 지우는 중이거나 마무리를 기다리는 것만 있음)
-- 새 표라서 비어 있으므로 인덱스를 CONCURRENTLY 없이 만들어도 서비스가 멈추지 않습니다.
-- ─────────────────────────────────────────────────────────────

CREATE TABLE pending_delete (
    delete_id      varchar(36)  NOT NULL PRIMARY KEY,   -- 지우기 번호 (UUID)
    username       varchar(50)  NOT NULL,               -- 지우는 사람
    display_name   varchar(50)  NOT NULL,
    folder_path    varchar(500) NOT NULL,
    file_name      varchar(255) NOT NULL,
    file_size      bigint       NOT NULL,
    client_ip      varchar(45),
    client_version varchar(50),
    requested_at   timestamp(6) with time zone NOT NULL  -- 지우겠다고 한 시각 (서버 시각)
);

-- 마무리할 것 찾기: "requested_at 이 5분보다 오래된 것을 100개씩"
CREATE INDEX idx_pending_delete_requested_at ON pending_delete (requested_at);

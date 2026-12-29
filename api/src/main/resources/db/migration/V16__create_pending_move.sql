-- ─────────────────────────────────────────────────────────────
-- V16: "옮기는 중" 요청 표
--
-- 왜: 저장소에서 옮긴 뒤 기록을 남기기 전에 서버가 꺼지면, 파일은 새 자리에 있는데
--     목록은 옛 자리이고 누가 옮겼는지 기록이 없습니다. 그래서 옮기기 "전에" 먼저 여기에 적습니다.
--
-- 흐름: 이 표에 한 줄 → 저장소에서 옮김 → (한 트랜잭션) 목록 + 기록(file_record) + 이 줄을 지움
--       중간에 끊기면 줄이 남고, 서버가 파일이 어느 자리에 있는지 보고 마무리합니다. (docs/옮기기 방식.md)
--
-- 잠깐 쓰는 표라 1억 줄 표가 아닙니다. (지금 옮기는 중이거나 마무리를 기다리는 것만 있음)
-- ─────────────────────────────────────────────────────────────

CREATE TABLE pending_move (
    move_id            varchar(36)  NOT NULL PRIMARY KEY,   -- 작업 번호 (UUID). 남길 기록의 move_id 와 같음
    username           varchar(50)  NOT NULL,               -- 옮기는 사람
    display_name       varchar(50)  NOT NULL,
    is_folder          boolean      NOT NULL,               -- 폴더 통째로면 true
    folder_path        varchar(500) NOT NULL,               -- 원래 있던 폴더 (폴더를 옮기면 그 위 폴더)
    name               varchar(255) NOT NULL,               -- 옮기는 파일 또는 폴더의 이름
    target_folder_path varchar(500) NOT NULL,               -- 옮겨 갈 폴더
    file_size          bigint       NOT NULL,               -- 파일 크기 (폴더면 0)
    client_ip          varchar(45),
    client_version     varchar(50),
    requested_at       timestamp(6) with time zone NOT NULL -- 옮기겠다고 한 시각 (서버 시각)
);

-- 마무리할 것 찾기: "requested_at 이 오래된 것을 100개씩"
CREATE INDEX idx_pending_move_requested_at ON pending_move (requested_at);

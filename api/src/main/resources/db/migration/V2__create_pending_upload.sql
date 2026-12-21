-- ─────────────────────────────────────────────────────────────
-- V2: 직접 올리기(S3 허가증 주소)의 "올리는 중" 요청 표
--
-- 흐름: 올리기 시작(주소 발급) → 이 표에 한 줄 → 앱이 저장소에 직접 올림 → 완료 요청
--       → 서버가 저장소에서 확인하고 진짜 자리로 옮김 → 기록(file_record) → 이 줄을 지움
--
-- 기록(file_record)이 아니라 잠깐 쓰는 표입니다. 완료되거나 기한이 지나면 지웁니다.
-- 그래서 1억 줄 표가 아닙니다. (지금 올리는 중인 것만 있음)
-- 새 표라서 비어 있으므로 인덱스를 CONCURRENTLY 없이 만들어도 서비스가 멈추지 않습니다.
-- ─────────────────────────────────────────────────────────────

CREATE TABLE pending_upload (
    upload_id    varchar(36)  NOT NULL PRIMARY KEY,   -- 업로드 번호 (UUID). 저장소의 받는 자리 이름에도 씀
    username     varchar(50)  NOT NULL,               -- 시작한 사람 (완료도 이 사람만 할 수 있음)
    folder_path  varchar(500) NOT NULL,               -- 올릴 폴더
    file_name    varchar(255) NOT NULL,               -- 올릴 파일 이름
    file_size    bigint       NOT NULL,               -- 앱이 알려 준 크기 (저장소에 올라온 크기와 맞아야 완료)
    requested_at timestamp(6) with time zone NOT NULL,
    expires_at   timestamp(6) with time zone NOT NULL  -- 이 시각까지 완료하지 않으면 정리함
);

-- 기한 지난 요청 정리: "expires_at 이 지금보다 앞인 것 100개씩"
CREATE INDEX idx_pending_upload_expires_at ON pending_upload (expires_at);

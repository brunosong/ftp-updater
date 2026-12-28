-- ─────────────────────────────────────────────────────────────
-- V14: 앱이 업체 FTP 로 직접 올리기의 "올리는 중" 요청 표
--
-- 흐름: 시작 → 이 표에 한 줄 (보내기 전 저장소 상태도 함께) → 앱이 업체 FTP 로 직접 올림 → 완료 요청
--       → 서버가 저장소를 보고 정말 바뀌었는지 확인 → 기록(file_record) → 이 줄을 지움
--
-- S3 직접 올리기(pending_upload)와 표를 나눈 이유:
--   S3 는 "받는 자리"에 올려서 완료하지 않으면 지우면 그만이지만,
--   FTP 는 진짜 자리에 바로 올라갑니다. 완료를 못 알렸어도 파일은 바뀌었을 수 있어서, 버리지 않고 확인해서 기록해야 합니다.
--   그래서 기록에 넣을 값(이름, IP, 버전)과 보내기 전 상태를 함께 적어 둡니다.
--
-- 지금 올리는 중인 것만 있는 작은 표입니다. (1억 줄 표가 아님)
-- ─────────────────────────────────────────────────────────────

CREATE TABLE pending_ftp_upload (
    upload_id       varchar(36)  NOT NULL PRIMARY KEY,  -- 올리기 번호 (UUID)
    username        varchar(50)  NOT NULL,              -- 시작한 사람 (토큰에서). 완료도 이 사람만
    display_name    varchar(50)  NOT NULL,
    client_ip       varchar(45),
    client_version  varchar(50),
    folder_path     varchar(500) NOT NULL,
    file_name       varchar(255) NOT NULL,
    file_size       bigint       NOT NULL,              -- 앱이 알려 준 크기
    before_size     bigint,                             -- 보내기 전 저장소 상태. 파일이 없었으면 셋 다 NULL
    before_tag      varchar(200),
    before_modified timestamp(6) with time zone,
    requested_at    timestamp(6) with time zone NOT NULL,
    expires_at      timestamp(6) with time zone NOT NULL
);

-- 기록을 남긴 뒤 "같은 파일을 올리는 중인 다른 요청"을 찾을 때
CREATE INDEX idx_pending_ftp_upload_file ON pending_ftp_upload (folder_path, file_name);

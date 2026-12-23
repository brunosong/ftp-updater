-- ─────────────────────────────────────────────────────────────
-- V9: 접속 고르기 (일반 / 트랜스코딩)
--
-- 업체는 FTP 로 올린 파일만 트랜스코딩(동영상 변환)을 해 줍니다. 그래서 올리는 길이 둘이고, 사용자가 고릅니다.
--   NORMAL      일반. 저장소로 바로 (변환 안 됨)
--   TRANSCODING 트랜스코딩. 서버를 거쳐 업체 FTP 로 (변환 됨)
-- 어느 길로 올려도 파일은 같은 저장 공간에 있습니다. 그래서 폴더·파일 목록은 나누지 않습니다.
-- ─────────────────────────────────────────────────────────────

-- 그룹마다 어느 접속으로 올릴 수 있는지. 그 그룹에 허용한 폴더에만 적용됩니다.
-- 이미 있는 그룹은 업무가 끊기지 않게 둘 다 허용. 뒤에 만드는 그룹은 서버가 값을 정해서 넣으므로 기본값은 지웁니다.
ALTER TABLE user_group ADD COLUMN allow_normal      boolean NOT NULL DEFAULT true;
ALTER TABLE user_group ADD COLUMN allow_transcoding boolean NOT NULL DEFAULT true;
ALTER TABLE user_group ALTER COLUMN allow_normal DROP DEFAULT;
ALTER TABLE user_group ALTER COLUMN allow_transcoding DROP DEFAULT;

-- 접속을 바꾼 기록(CHANGE_UPLOAD_MODE)에만 들어가는 값
ALTER TABLE permission_change_record ADD COLUMN allow_normal      boolean;
ALTER TABLE permission_change_record ADD COLUMN allow_transcoding boolean;

-- 어느 접속으로 올렸는지. 올리기(NEW, OVERWRITE)에만 있고, V9 전의 기록은 알 수 없어서 비워 둡니다. (지어내지 않음)
-- 기본값 없는 칸을 더하는 것이라 1억 줄이어도 줄을 고쳐 쓰지 않고 바로 끝납니다. 모든 달 파티션에 함께 생깁니다.
ALTER TABLE file_record ADD COLUMN upload_mode varchar(20);

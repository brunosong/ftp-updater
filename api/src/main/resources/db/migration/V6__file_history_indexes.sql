-- ─────────────────────────────────────────────────────────────
-- V6: "파일 하나의 이력"을 기간 없이 최신 것부터 볼 수 있게 인덱스 바꾸기
--
-- 예전 인덱스 (folder_path, file_name) 는 파일은 바로 찾지만 시각 순서가 없습니다.
-- 백만 번 내려받은 파일이면 백만 줄을 다 읽고 정렬해야 최신 100개를 알 수 있습니다.
-- 끝에 recorded_at 을 붙이면 최신 것부터 100개만 읽고 멈춥니다.
--
-- CONCURRENTLY 를 쓰지 않은 이유: 아직 운영 전이라 기록이 거의 없어서 금방 끝납니다.
--   (운영 중에는 이렇게 하면 안 됩니다. 파티션 표는 부모에 CONCURRENTLY 를 쓸 수 없어서,
--    달 파티션마다 CONCURRENTLY 로 만든 뒤 부모 인덱스에 붙여야 합니다)
-- ─────────────────────────────────────────────────────────────

-- 이 자리(폴더 + 이름)의 파일에 한 일. 앞 두 칸이 같아서 예전 인덱스가 하던 일도 그대로 합니다.
CREATE INDEX idx_file_record_file_time ON file_record (folder_path, file_name, recorded_at);
DROP INDEX idx_file_record_folder_file;

-- 이 자리에서 다른 폴더로 옮겨 나간 것 (옮김 줄에만 만드는 작은 인덱스)
CREATE INDEX idx_file_record_moved_from_file ON file_record (from_folder_path, file_name, recorded_at)
    WHERE action = 'MOVE';

-- ─────────────────────────────────────────────────────────────
-- V13: 폴더 목록을 파일 수와 상관없이 빠르게
--
-- 1) file_count: 폴더 바로 안의 파일 수를 미리 세어 둠.
--    전에는 폴더를 열 때마다 파일 표에서 셌습니다. (200만 개 폴더 하나에 0.1초, 동시에 20명이면 0.5초)
--    파일을 넣고 빼고 옮길 때 서버가 같은 트랜잭션에서 더하고 뺍니다. 맨 위("/")는 이 표에 줄이 없어서 세지 않습니다.
--
-- 2) name: 폴더 이름 (경로의 마지막 칸). 하위 폴더를 이름순으로 나눠서 가져올 때 씁니다.
--    path 에서 저절로 만들어지는 칸이라 서버가 넣거나 고치지 않습니다.
--    (parent_path, path) 로 인덱스를 만들지 않은 이유: 둘 다 500자라서 한글로 깊은 폴더면
--    인덱스 한 줄의 최대 크기(약 2,700바이트)를 넘어 폴더를 넣을 때 오류가 날 수 있습니다.
--
-- 적용할 때 예전 서버는 모두 꺼야 합니다. 예전 서버로 올린 파일은 file_count 에 더해지지 않습니다.
-- (어긋나도 일주일에 한 번 도는 다시 세기가 맞춥니다)
-- CONCURRENTLY 를 쓰지 않은 이유: 아직 운영 전이라 폴더가 거의 없어서 금방 끝납니다.
-- ─────────────────────────────────────────────────────────────

ALTER TABLE stored_folder ADD COLUMN file_count bigint NOT NULL DEFAULT 0;

UPDATE stored_folder f SET file_count = c.file_count
FROM (SELECT folder_path, count(*) AS file_count FROM stored_file GROUP BY folder_path) c
WHERE c.folder_path = f.path;

ALTER TABLE stored_folder ADD COLUMN name varchar(500) GENERATED ALWAYS AS (substring(path from '[^/]*$')) STORED;

-- "이 폴더 바로 아래 폴더를 이름순으로 200개". 앞 칸이 같아서 예전 인덱스가 하던 일도 그대로 합니다.
CREATE INDEX idx_stored_folder_parent_name ON stored_folder (parent_path, name);
DROP INDEX idx_stored_folder_parent;

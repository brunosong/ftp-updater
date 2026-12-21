-- ─────────────────────────────────────────────────────────────
-- V4: 저장소 점검을 폴더 하나만 할 수 있게
--
-- folder_path 가 비어 있으면 저장소 전체, 있으면 그 폴더 바로 안(파일과 하위 폴더 이름)만 봅니다.
-- 데스크톱 프로그램에서 폴더에 들어가 [이 폴더 불러오기]를 누르면 이 폴더 점검이 생깁니다.
--
-- "끝나지 않은 작업은 하나만" 을 "같은 범위(전체 / 폴더마다)에 하나만" 으로 바꿉니다.
--   전체 대사는 운영 규모에서 하루 넘게 걸릴 수 있어서, 그동안에도 폴더 하나는 불러올 수 있어야 합니다.
-- storage_scan 은 작업마다 한 줄인 작은 표라 칸 더하기·인덱스 다시 만들기가 금방 끝납니다.
-- ─────────────────────────────────────────────────────────────

ALTER TABLE storage_scan ADD COLUMN folder_path varchar(500);   -- 비어 있으면 저장소 전체

DROP INDEX uk_storage_scan_one_unfinished;

-- 전체는 '' 로, 폴더는 그 경로로 묶어서 "같은 범위에 끝나지 않은 작업은 하나만"
CREATE UNIQUE INDEX uk_storage_scan_one_unfinished ON storage_scan ((coalesce(folder_path, '')))
    WHERE status IN ('WAITING', 'RUNNING');

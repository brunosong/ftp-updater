-- 변경 기록을 화면마다 자기 종류만 보여주려고 만드는 인덱스. (사용자 그룹 화면 / 폴더 권한 화면)
-- 한 종류가 드물 때 그 종류 100건을 찾으려고 표를 끝까지 훑지 않게, 종류마다 조건이 붙은 인덱스를 둡니다.
-- 조건은 admin-api 의 PermissionChangePersistenceAdapter 가 쓰는 SQL 과 글자까지 같아야 인덱스를 탑니다.
-- 관리자가 권한을 바꿀 때만 한 줄이라 아직 작은 표입니다. 그래서 CONCURRENTLY 없이 만듭니다.
CREATE INDEX idx_permission_change_record_kind_group ON permission_change_record (id DESC)
    WHERE action IN ('CREATE_GROUP', 'DELETE_GROUP', 'ADD_MEMBER', 'REMOVE_MEMBER');

CREATE INDEX idx_permission_change_record_kind_folder ON permission_change_record (id DESC)
    WHERE action IN ('ALLOW_FOLDER', 'CHANGE_FOLDER', 'DISALLOW_FOLDER', 'CHANGE_UPLOAD_MODE');

-- 그룹 이름 바꾸기의 기록: group_name 에는 바꾸기 전 이름, new_group_name 에는 바꾼 뒤 이름. 이름을 바꿀 때만 채웁니다.
ALTER TABLE permission_change_record ADD COLUMN new_group_name varchar(50);

-- 사용자 그룹의 변경 기록에 RENAME_GROUP 도 나오게 인덱스의 조건을 바꿉니다. (조건은 고칠 수 없어서 다시 만듦)
-- 조건은 admin-api 의 PermissionChangePersistenceAdapter 가 쓰는 SQL 과 글자까지 같아야 합니다.
DROP INDEX idx_permission_change_record_kind_group;
CREATE INDEX idx_permission_change_record_kind_group ON permission_change_record (id DESC)
    WHERE action IN ('CREATE_GROUP', 'RENAME_GROUP', 'DELETE_GROUP', 'ADD_MEMBER', 'REMOVE_MEMBER');

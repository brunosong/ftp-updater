-- 데이터 볼륨이 비어 있을 때(맨 처음 켤 때) 한 번만 실행됩니다. 계정과 DB 만 만듭니다.
-- 표는 API 서버가 켜질 때 Flyway 가 만듭니다.

-- 개발용. 비밀번호는 dev/.env 에서 읽음
\getenv dev_password FTPUPDATER_DB_PASSWORD
CREATE ROLE ftpupdater LOGIN PASSWORD :'dev_password';
CREATE DATABASE ftpupdater OWNER ftpupdater ENCODING 'UTF8' TEMPLATE template0;

-- 테스트 전용. test 는 application-test.yaml 과 같은 가짜 값
CREATE ROLE ftpupdater_test LOGIN PASSWORD 'test';
CREATE DATABASE ftpupdater_test OWNER ftpupdater_test ENCODING 'UTF8' TEMPLATE template0;

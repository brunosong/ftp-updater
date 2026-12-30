-- ─────────────────────────────────────────────────────────────
-- V19: IdP(로그인 서버)로 로그인하기
--
-- 1) idp_issuer, idp_subject
--    어느 IdP 의 몇 번 사람인지. 로그인한 사람은 이 둘로 찾습니다. (이메일은 바뀌거나 다른 사람이 다시 쓸 수 있음)
--    고유번호는 그 IdP 안에서만 하나뿐이라 IdP 주소와 함께 둡니다.
--    예전 방식(아이디·비밀번호)의 계정은 둘 다 비어 있습니다.
-- 2) password_hash 를 비울 수 있게
--    IdP 로 들어온 사람의 비밀번호는 우리 쪽에 없습니다.
-- ─────────────────────────────────────────────────────────────

ALTER TABLE app_user ADD COLUMN idp_issuer  varchar(255);
ALTER TABLE app_user ADD COLUMN idp_subject varchar(255);
ALTER TABLE app_user ADD CONSTRAINT uk_app_user_idp UNIQUE (idp_issuer, idp_subject);

ALTER TABLE app_user ALTER COLUMN password_hash DROP NOT NULL;

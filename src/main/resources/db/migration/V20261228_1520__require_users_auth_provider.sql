-- 일반 가입자는 auth_provider를 LOCAL로 저장한다.
UPDATE users SET auth_provider = 'LOCAL' WHERE auth_provider IS NULL;

ALTER TABLE users
    ALTER COLUMN auth_provider SET NOT NULL,
    ADD CONSTRAINT ck_users_auth_provider CHECK (auth_provider IN ('LOCAL', 'KAKAO', 'GOOGLE'));

COMMENT ON COLUMN users.auth_provider IS '인증 제공자: LOCAL(이메일 가입), KAKAO, GOOGLE';

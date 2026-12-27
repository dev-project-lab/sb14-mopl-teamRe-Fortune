-- MOPL 첫 스키마 (PostgreSQL 15)
--
-- 공통 규칙
--   * 모든 테이블의 PK는 id UUID 하나다. 값(UUIDv7)은 애플리케이션이 만들고 DB 기본값은 없다.
--   * created_at과 updated_at도 애플리케이션이 채우고 DB 기본값은 없다.
--   * ON DELETE를 적지 않은 FK는 자식이 남아 있으면 부모 삭제를 막는다.
--   * 제약 이름은 pk_, fk_, uq_, ck_ 뒤에 테이블과 컬럼을 붙인다.
--     다른 테이블을 가리키는 컬럼은 _id를 빼고 적는다. (user_id → user)
--     여러 컬럼을 비교하는 CHECK는 컬럼 대신 규칙을 적는다. (ck_follows_not_self)
--   * COMMENT는 '이름: 설명' 형식이다. 이름만으로 충분하면 이름만 적는다.
--
-- 이 파일을 만들 때 정하지 않아 넣지 않은 것
--   * 목록 조회용 인덱스
--   * 콘텐츠의 외부 출처 정보 (수집 배치가 같은 콘텐츠를 알아보는 값)
--   정해지면 새 마이그레이션 파일로 추가한다.


-- ---------------------------------------------------------------------------
-- 회원 · 인증
-- ---------------------------------------------------------------------------

CREATE TABLE users (
    id                       UUID         NOT NULL,
    name                     VARCHAR(100) NOT NULL,
    email                    VARCHAR(255) NOT NULL,
    role                     VARCHAR(20)  NOT NULL DEFAULT 'USER',
    password_hash            VARCHAR(255),
    locked                   BOOLEAN      NOT NULL DEFAULT false,
    auth_provider            VARCHAR(20),
    provider_id              VARCHAR(255),
    profile_image_key        VARCHAR(500),
    temp_password_hash       VARCHAR(255),
    temp_password_expires_at TIMESTAMPTZ,
    created_at               TIMESTAMPTZ  NOT NULL,
    updated_at               TIMESTAMPTZ  NOT NULL,

    CONSTRAINT pk_users PRIMARY KEY (id),
    CONSTRAINT uq_users_email UNIQUE (email),
    -- 둘 중 하나라도 NULL이면 중복으로 보지 않는다. 소셜 로그인을 쓰지 않는 회원은 여러 명이어도 된다.
    CONSTRAINT uq_users_auth_provider_provider_id UNIQUE (auth_provider, provider_id),
    CONSTRAINT ck_users_role CHECK (role IN ('USER', 'ADMIN'))
);

COMMENT ON TABLE users IS '회원: 서비스 계정';
COMMENT ON COLUMN users.id IS '회원 ID: UUIDv7';
COMMENT ON COLUMN users.name IS '이름';
COMMENT ON COLUMN users.email IS '이메일: 로그인할 때 쓰며 중복될 수 없다';
COMMENT ON COLUMN users.role IS '역할: USER(일반 회원), ADMIN(관리자)';
COMMENT ON COLUMN users.password_hash IS '비밀번호 해시';
COMMENT ON COLUMN users.locked IS '잠금 여부: true면 잠긴 계정';
COMMENT ON COLUMN users.auth_provider IS '인증 제공자: 소셜 로그인 서비스 구분';
COMMENT ON COLUMN users.provider_id IS '제공자 회원 ID: 인증 제공자가 준 회원 식별자. 제공자와 묶어 중복될 수 없다';
COMMENT ON COLUMN users.profile_image_key IS '프로필 이미지 키: 이미지 저장소의 파일 키. URL이 아니다';
COMMENT ON COLUMN users.temp_password_hash IS '임시 비밀번호 해시';
COMMENT ON COLUMN users.temp_password_expires_at IS '임시 비밀번호 만료 일시';
COMMENT ON COLUMN users.created_at IS '생성 일시';
COMMENT ON COLUMN users.updated_at IS '수정 일시';


CREATE TABLE auth_sessions (
    id                 UUID         NOT NULL,
    user_id            UUID         NOT NULL,
    session_id         VARCHAR(100) NOT NULL,
    refresh_token_hash VARCHAR(255) NOT NULL,
    expires_at         TIMESTAMPTZ  NOT NULL,
    created_at         TIMESTAMPTZ  NOT NULL,
    updated_at         TIMESTAMPTZ  NOT NULL,

    CONSTRAINT pk_auth_sessions PRIMARY KEY (id),
    CONSTRAINT uq_auth_sessions_user UNIQUE (user_id),
    CONSTRAINT uq_auth_sessions_session_id UNIQUE (session_id),
    CONSTRAINT fk_auth_sessions_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE
);

COMMENT ON TABLE auth_sessions IS '인증 세션: 회원의 현재 로그인 상태. 회원마다 하나만 둔다';
COMMENT ON COLUMN auth_sessions.id IS '인증 세션 ID: UUIDv7';
COMMENT ON COLUMN auth_sessions.user_id IS '회원 ID: 로그인한 회원';
COMMENT ON COLUMN auth_sessions.session_id IS '세션 식별자: 요청이 현재 로그인 세션에서 왔는지 확인하는 값';
COMMENT ON COLUMN auth_sessions.refresh_token_hash IS '리프레시 토큰 해시';
COMMENT ON COLUMN auth_sessions.expires_at IS '만료 일시';
COMMENT ON COLUMN auth_sessions.created_at IS '생성 일시';
COMMENT ON COLUMN auth_sessions.updated_at IS '수정 일시';


CREATE TABLE history_sessions (
    id         UUID         NOT NULL,
    user_id    UUID         NOT NULL,
    ip_address VARCHAR(45),
    platform   VARCHAR(255),
    created_at TIMESTAMPTZ  NOT NULL,
    updated_at TIMESTAMPTZ  NOT NULL,

    CONSTRAINT pk_history_sessions PRIMARY KEY (id),
    CONSTRAINT fk_history_sessions_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE
);

COMMENT ON TABLE history_sessions IS '세션 이력: 리프레시 토큰이 일치하지 않은 요청을 남기는 보안 기록. API로 제공하지 않는다';
COMMENT ON COLUMN history_sessions.id IS '세션 이력 ID: UUIDv7';
COMMENT ON COLUMN history_sessions.user_id IS '회원 ID: 기록 대상 회원';
COMMENT ON COLUMN history_sessions.ip_address IS '접속 IP 주소';
COMMENT ON COLUMN history_sessions.platform IS '접속 플랫폼';
COMMENT ON COLUMN history_sessions.created_at IS '생성 일시';
COMMENT ON COLUMN history_sessions.updated_at IS '수정 일시';


-- ---------------------------------------------------------------------------
-- 콘텐츠 · 리뷰
-- ---------------------------------------------------------------------------

CREATE TABLE contents (
    id             UUID           NOT NULL,
    type           VARCHAR(20)    NOT NULL,
    title          VARCHAR(255)   NOT NULL,
    description    TEXT           NOT NULL,
    thumbnail_key  VARCHAR(500),
    rating_sum     NUMERIC(12, 2) NOT NULL DEFAULT 0,
    review_count   INTEGER        NOT NULL DEFAULT 0,
    average_rating NUMERIC(3, 2)  NOT NULL DEFAULT 0,
    watcher_count  BIGINT         NOT NULL DEFAULT 0,
    created_at     TIMESTAMPTZ    NOT NULL,
    updated_at     TIMESTAMPTZ    NOT NULL,

    CONSTRAINT pk_contents PRIMARY KEY (id),
    CONSTRAINT ck_contents_type CHECK (type IN ('movie', 'tvSeries', 'sport')),
    CONSTRAINT ck_contents_rating_sum CHECK (rating_sum >= 0),
    CONSTRAINT ck_contents_review_count CHECK (review_count >= 0),
    CONSTRAINT ck_contents_average_rating CHECK (average_rating >= 0 AND average_rating <= 5),
    CONSTRAINT ck_contents_watcher_count CHECK (watcher_count >= 0)
);

COMMENT ON TABLE contents IS '콘텐츠: 영화, TV 시리즈, 스포츠';
COMMENT ON COLUMN contents.id IS '콘텐츠 ID: UUIDv7';
COMMENT ON COLUMN contents.type IS '콘텐츠 종류: movie(영화), tvSeries(TV 시리즈), sport(스포츠)';
COMMENT ON COLUMN contents.title IS '제목';
COMMENT ON COLUMN contents.description IS '줄거리';
COMMENT ON COLUMN contents.thumbnail_key IS '썸네일 이미지 키: 이미지 저장소의 파일 키. URL이 아니다';
COMMENT ON COLUMN contents.rating_sum IS '평점 합계: 리뷰 평점을 모두 더한 값';
COMMENT ON COLUMN contents.review_count IS '리뷰 수';
COMMENT ON COLUMN contents.average_rating IS '평균 평점: 평점순 정렬에 쓴다. 리뷰가 없으면 0';
COMMENT ON COLUMN contents.watcher_count IS '시청자 수: 지금 시청 중인 회원 수. 입장하거나 퇴장할 때마다 바로 반영한다';
COMMENT ON COLUMN contents.created_at IS '생성 일시';
COMMENT ON COLUMN contents.updated_at IS '수정 일시';


CREATE TABLE content_tags (
    id         UUID        NOT NULL,
    content_id UUID        NOT NULL,
    tag_name   VARCHAR(50) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,

    CONSTRAINT pk_content_tags PRIMARY KEY (id),
    CONSTRAINT uq_content_tags_content_tag_name UNIQUE (content_id, tag_name),
    CONSTRAINT fk_content_tags_content FOREIGN KEY (content_id) REFERENCES contents (id) ON DELETE CASCADE
);

COMMENT ON TABLE content_tags IS '콘텐츠 태그: 콘텐츠에 붙은 태그. 태그 하나가 한 행이다';
COMMENT ON COLUMN content_tags.id IS '콘텐츠 태그 ID: UUIDv7';
COMMENT ON COLUMN content_tags.content_id IS '콘텐츠 ID: 태그가 붙은 콘텐츠';
COMMENT ON COLUMN content_tags.tag_name IS '태그 이름: 같은 콘텐츠 안에서 중복될 수 없다';
COMMENT ON COLUMN content_tags.created_at IS '생성 일시';
COMMENT ON COLUMN content_tags.updated_at IS '수정 일시';


CREATE TABLE reviews (
    id         UUID          NOT NULL,
    user_id    UUID          NOT NULL,
    content_id UUID          NOT NULL,
    text       TEXT          NOT NULL,
    rating     NUMERIC(2, 1) NOT NULL,
    created_at TIMESTAMPTZ   NOT NULL,
    updated_at TIMESTAMPTZ   NOT NULL,

    CONSTRAINT pk_reviews PRIMARY KEY (id),
    CONSTRAINT uq_reviews_user_content UNIQUE (user_id, content_id),
    CONSTRAINT ck_reviews_rating CHECK (rating >= 0 AND rating <= 5),
    CONSTRAINT fk_reviews_user FOREIGN KEY (user_id) REFERENCES users (id),
    CONSTRAINT fk_reviews_content FOREIGN KEY (content_id) REFERENCES contents (id) ON DELETE CASCADE
);

COMMENT ON TABLE reviews IS '리뷰: 콘텐츠에 남긴 평점과 글. 회원은 콘텐츠마다 하나만 쓸 수 있다';
COMMENT ON COLUMN reviews.id IS '리뷰 ID: UUIDv7';
COMMENT ON COLUMN reviews.user_id IS '회원 ID: 리뷰를 쓴 회원';
COMMENT ON COLUMN reviews.content_id IS '콘텐츠 ID: 리뷰 대상 콘텐츠';
COMMENT ON COLUMN reviews.text IS '리뷰 내용';
COMMENT ON COLUMN reviews.rating IS '평점: 0.0부터 5.0까지, 소수 첫째 자리까지';
COMMENT ON COLUMN reviews.created_at IS '생성 일시';
COMMENT ON COLUMN reviews.updated_at IS '수정 일시';


-- ---------------------------------------------------------------------------
-- 플레이리스트 · 구독 · 팔로우
-- ---------------------------------------------------------------------------

CREATE TABLE playlists (
    id               UUID         NOT NULL,
    owner_id         UUID         NOT NULL,
    title            VARCHAR(100) NOT NULL,
    description      TEXT         NOT NULL,
    subscriber_count BIGINT       NOT NULL DEFAULT 0,
    created_at       TIMESTAMPTZ  NOT NULL,
    updated_at       TIMESTAMPTZ  NOT NULL,

    CONSTRAINT pk_playlists PRIMARY KEY (id),
    CONSTRAINT ck_playlists_subscriber_count CHECK (subscriber_count >= 0),
    CONSTRAINT fk_playlists_owner FOREIGN KEY (owner_id) REFERENCES users (id)
);

COMMENT ON TABLE playlists IS '플레이리스트: 회원이 만든 콘텐츠 모음';
COMMENT ON COLUMN playlists.id IS '플레이리스트 ID: UUIDv7';
COMMENT ON COLUMN playlists.owner_id IS '소유자 ID: 플레이리스트를 만든 회원';
COMMENT ON COLUMN playlists.title IS '제목: 같은 제목을 여러 번 쓸 수 있다';
COMMENT ON COLUMN playlists.description IS '설명';
COMMENT ON COLUMN playlists.subscriber_count IS '구독자 수';
COMMENT ON COLUMN playlists.created_at IS '생성 일시';
COMMENT ON COLUMN playlists.updated_at IS '수정 일시';


CREATE TABLE playlist_contents (
    id          UUID        NOT NULL,
    content_id  UUID        NOT NULL,
    playlist_id UUID        NOT NULL,
    created_at  TIMESTAMPTZ NOT NULL,
    updated_at  TIMESTAMPTZ NOT NULL,

    CONSTRAINT pk_playlist_contents PRIMARY KEY (id),
    CONSTRAINT uq_playlist_contents_playlist_content UNIQUE (playlist_id, content_id),
    CONSTRAINT fk_playlist_contents_content FOREIGN KEY (content_id) REFERENCES contents (id) ON DELETE CASCADE,
    CONSTRAINT fk_playlist_contents_playlist FOREIGN KEY (playlist_id) REFERENCES playlists (id) ON DELETE CASCADE
);

COMMENT ON TABLE playlist_contents IS '플레이리스트 콘텐츠: 플레이리스트에 담긴 콘텐츠. 같은 콘텐츠는 한 번만 담을 수 있다';
COMMENT ON COLUMN playlist_contents.id IS '플레이리스트 콘텐츠 ID: UUIDv7';
COMMENT ON COLUMN playlist_contents.content_id IS '콘텐츠 ID: 담긴 콘텐츠';
COMMENT ON COLUMN playlist_contents.playlist_id IS '플레이리스트 ID: 콘텐츠를 담은 플레이리스트';
COMMENT ON COLUMN playlist_contents.created_at IS '생성 일시: 콘텐츠를 담은 시각';
COMMENT ON COLUMN playlist_contents.updated_at IS '수정 일시';


CREATE TABLE subscriptions (
    id          UUID        NOT NULL,
    user_id     UUID        NOT NULL,
    playlist_id UUID        NOT NULL,
    created_at  TIMESTAMPTZ NOT NULL,
    updated_at  TIMESTAMPTZ NOT NULL,

    CONSTRAINT pk_subscriptions PRIMARY KEY (id),
    CONSTRAINT uq_subscriptions_user_playlist UNIQUE (user_id, playlist_id),
    CONSTRAINT fk_subscriptions_user FOREIGN KEY (user_id) REFERENCES users (id),
    CONSTRAINT fk_subscriptions_playlist FOREIGN KEY (playlist_id) REFERENCES playlists (id) ON DELETE CASCADE
);

COMMENT ON TABLE subscriptions IS '구독: 회원이 구독하는 플레이리스트. 같은 플레이리스트는 한 번만 구독할 수 있다';
COMMENT ON COLUMN subscriptions.id IS '구독 ID: UUIDv7';
COMMENT ON COLUMN subscriptions.user_id IS '회원 ID: 구독한 회원';
COMMENT ON COLUMN subscriptions.playlist_id IS '플레이리스트 ID: 구독 대상 플레이리스트';
COMMENT ON COLUMN subscriptions.created_at IS '생성 일시: 구독한 시각';
COMMENT ON COLUMN subscriptions.updated_at IS '수정 일시';


CREATE TABLE follows (
    id          UUID        NOT NULL,
    followee_id UUID        NOT NULL,
    follower_id UUID        NOT NULL,
    created_at  TIMESTAMPTZ NOT NULL,
    updated_at  TIMESTAMPTZ NOT NULL,

    CONSTRAINT pk_follows PRIMARY KEY (id),
    CONSTRAINT uq_follows_follower_followee UNIQUE (follower_id, followee_id),
    CONSTRAINT ck_follows_not_self CHECK (follower_id <> followee_id),
    CONSTRAINT fk_follows_followee FOREIGN KEY (followee_id) REFERENCES users (id),
    CONSTRAINT fk_follows_follower FOREIGN KEY (follower_id) REFERENCES users (id)
);

COMMENT ON TABLE follows IS '팔로우: 회원 사이의 팔로우 관계. 자기 자신은 팔로우할 수 없다';
COMMENT ON COLUMN follows.id IS '팔로우 ID: UUIDv7';
COMMENT ON COLUMN follows.followee_id IS '팔로이 ID: 팔로우를 받는 회원';
COMMENT ON COLUMN follows.follower_id IS '팔로워 ID: 팔로우를 누른 회원';
COMMENT ON COLUMN follows.created_at IS '생성 일시: 팔로우한 시각';
COMMENT ON COLUMN follows.updated_at IS '수정 일시';


-- ---------------------------------------------------------------------------
-- 대화 · 메시지
-- ---------------------------------------------------------------------------

-- last_message_id의 FK는 direct_messages를 만든 뒤에 추가한다. 두 테이블이 서로를 가리킨다.
CREATE TABLE conversations (
    id              UUID        NOT NULL,
    pair_key        VARCHAR(80) NOT NULL,
    last_message_id UUID,
    created_at      TIMESTAMPTZ NOT NULL,
    updated_at      TIMESTAMPTZ NOT NULL,

    CONSTRAINT pk_conversations PRIMARY KEY (id),
    CONSTRAINT uq_conversations_pair_key UNIQUE (pair_key)
);

COMMENT ON TABLE conversations IS '대화방: 두 회원의 1:1 대화방';
COMMENT ON COLUMN conversations.id IS '대화방 ID: UUIDv7';
COMMENT ON COLUMN conversations.pair_key IS '참여자 키: 두 회원 ID를 작은 값:큰 값 순서로 이은 값. 같은 두 사람의 방이 하나만 생기게 한다';
COMMENT ON COLUMN conversations.last_message_id IS '마지막 메시지 ID: 대화 목록에 보여 줄 최신 메시지. 첫 메시지 전에는 비어 있다';
COMMENT ON COLUMN conversations.created_at IS '생성 일시';
COMMENT ON COLUMN conversations.updated_at IS '수정 일시';


CREATE TABLE user_conversations (
    id              UUID        NOT NULL,
    user_id         UUID        NOT NULL,
    conversation_id UUID        NOT NULL,
    has_unread      BOOLEAN     NOT NULL DEFAULT false,
    created_at      TIMESTAMPTZ NOT NULL,
    updated_at      TIMESTAMPTZ NOT NULL,

    CONSTRAINT pk_user_conversations PRIMARY KEY (id),
    CONSTRAINT uq_user_conversations_user_conversation UNIQUE (user_id, conversation_id),
    CONSTRAINT fk_user_conversations_user FOREIGN KEY (user_id) REFERENCES users (id),
    CONSTRAINT fk_user_conversations_conversation FOREIGN KEY (conversation_id) REFERENCES conversations (id) ON DELETE CASCADE
);

COMMENT ON TABLE user_conversations IS '대화방 참여자: 대화방에 참여한 회원과 읽음 상태';
COMMENT ON COLUMN user_conversations.id IS '대화방 참여자 ID: UUIDv7';
COMMENT ON COLUMN user_conversations.user_id IS '회원 ID: 참여한 회원';
COMMENT ON COLUMN user_conversations.conversation_id IS '대화방 ID: 참여한 대화방';
COMMENT ON COLUMN user_conversations.has_unread IS '안 읽은 메시지 여부: true면 읽지 않은 메시지가 있다. 최신 메시지를 읽었을 때만 false로 바꾼다';
COMMENT ON COLUMN user_conversations.created_at IS '생성 일시';
COMMENT ON COLUMN user_conversations.updated_at IS '수정 일시';


CREATE TABLE direct_messages (
    id              UUID        NOT NULL,
    conversation_id UUID        NOT NULL,
    sender_id       UUID        NOT NULL,
    receiver_id     UUID        NOT NULL,
    content         TEXT        NOT NULL,
    created_at      TIMESTAMPTZ NOT NULL,
    updated_at      TIMESTAMPTZ NOT NULL,

    CONSTRAINT pk_direct_messages PRIMARY KEY (id),
    CONSTRAINT fk_direct_messages_conversation FOREIGN KEY (conversation_id) REFERENCES conversations (id) ON DELETE CASCADE,
    CONSTRAINT fk_direct_messages_sender FOREIGN KEY (sender_id) REFERENCES users (id),
    CONSTRAINT fk_direct_messages_receiver FOREIGN KEY (receiver_id) REFERENCES users (id)
);

COMMENT ON TABLE direct_messages IS '다이렉트 메시지: 1:1 대화방에서 주고받은 메시지';
COMMENT ON COLUMN direct_messages.id IS '다이렉트 메시지 ID: UUIDv7';
COMMENT ON COLUMN direct_messages.conversation_id IS '대화방 ID: 메시지가 속한 대화방';
COMMENT ON COLUMN direct_messages.sender_id IS '보낸 회원 ID';
COMMENT ON COLUMN direct_messages.receiver_id IS '받는 회원 ID';
COMMENT ON COLUMN direct_messages.content IS '메시지 내용';
COMMENT ON COLUMN direct_messages.created_at IS '생성 일시: 메시지를 보낸 시각';
COMMENT ON COLUMN direct_messages.updated_at IS '수정 일시';

ALTER TABLE conversations
    ADD CONSTRAINT fk_conversations_last_message FOREIGN KEY (last_message_id) REFERENCES direct_messages (id) ON DELETE SET NULL;


-- ---------------------------------------------------------------------------
-- 알림 · 시청
-- ---------------------------------------------------------------------------

CREATE TABLE notifications (
    id          UUID         NOT NULL,
    receiver_id UUID         NOT NULL,
    title       VARCHAR(255) NOT NULL,
    content     TEXT         NOT NULL,
    level       VARCHAR(20)  NOT NULL,
    created_at  TIMESTAMPTZ  NOT NULL,
    updated_at  TIMESTAMPTZ  NOT NULL,

    CONSTRAINT pk_notifications PRIMARY KEY (id),
    CONSTRAINT ck_notifications_level CHECK (level IN ('INFO', 'WARNING', 'ERROR')),
    CONSTRAINT fk_notifications_receiver FOREIGN KEY (receiver_id) REFERENCES users (id)
);

COMMENT ON TABLE notifications IS '알림: 회원에게 보낸 알림';
COMMENT ON COLUMN notifications.id IS '알림 ID: UUIDv7';
COMMENT ON COLUMN notifications.receiver_id IS '받는 회원 ID';
COMMENT ON COLUMN notifications.title IS '제목';
COMMENT ON COLUMN notifications.content IS '내용';
COMMENT ON COLUMN notifications.level IS '알림 수준: INFO(정보), WARNING(경고), ERROR(오류)';
COMMENT ON COLUMN notifications.created_at IS '생성 일시';
COMMENT ON COLUMN notifications.updated_at IS '수정 일시';


CREATE TABLE watch_sessions (
    id         UUID        NOT NULL,
    user_id    UUID        NOT NULL,
    content_id UUID        NOT NULL,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,

    CONSTRAINT pk_watch_sessions PRIMARY KEY (id),
    CONSTRAINT uq_watch_sessions_user UNIQUE (user_id),
    CONSTRAINT fk_watch_sessions_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT fk_watch_sessions_content FOREIGN KEY (content_id) REFERENCES contents (id) ON DELETE CASCADE
);

COMMENT ON TABLE watch_sessions IS '시청 세션: 회원이 지금 보고 있는 콘텐츠. 회원마다 하나만 둔다';
COMMENT ON COLUMN watch_sessions.id IS '시청 세션 ID: UUIDv7';
COMMENT ON COLUMN watch_sessions.user_id IS '회원 ID: 시청 중인 회원';
COMMENT ON COLUMN watch_sessions.content_id IS '콘텐츠 ID: 시청 중인 콘텐츠';
COMMENT ON COLUMN watch_sessions.created_at IS '생성 일시: 시청을 시작한 시각';
COMMENT ON COLUMN watch_sessions.updated_at IS '수정 일시';

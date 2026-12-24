"use strict";
/* 유즈케이스 탭의 내용. 화면을 그리는 코드는 usecase.js에 있다.
   기준은 저장소의 develop이다. 코드가 바뀌면 이 파일만 고친다.

   ucs 한 건의 필드
     code      맡은 코드. 패키지 이름("user")이면 Controller, Facade, Service를 보여 주고, "/"가 있으면 그 파일 하나를 보여 준다
     api       공식 API 명세(openapi.json)에 있는 주소. "메서드 주소 | 덧붙일 말"
     web       API 명세에는 없고 제공받은 화면(FE)만 부르는 주소
     tables    읽거나 쓰는 테이블. 응답에 담는 값과 본문의 확인에 필요한 것까지, 다른 도메인 것도 넣는다
     state     frame 클래스만 있고 메서드가 없음 · none 맡을 클래스도 없음 · done 구현됨
     question  아직 정하지 않은 것, known 저장소에서 확인된 데까지
     notes     구현할 때 알아 둘 저장소의 사실
     diffs     유즈케이스에 적힌 규칙과 저장소가 다른 곳 */
const DATA = {
  checked: "2026년 12월 24일",
  repo: "https://github.com/dev-project-lab/sb14-mopl-teamRe-Fortune/blob/develop/",
  java: "src/main/java/com/sprint/mopl/",

  /* 패키지마다 클래스 이름 앞부분과 지금 있는 오류 코드 */
  packages: {
    auth: { cls: "Auth" },
    user: { cls: "User", errors: ["USER_NOT_FOUND"] },
    content: { cls: "Content", errors: ["CONTENT_NOT_FOUND"] },
    review: { cls: "Review", errors: ["REVIEW_NOT_FOUND"] },
    playlist: { cls: "Playlist", errors: ["PLAYLIST_NOT_FOUND"] },
    follow: { cls: "Follow", errors: ["FOLLOW_NOT_FOUND"] },
    conversation: { cls: "Conversation", errors: ["CONVERSATION_NOT_FOUND", "DIRECT_MESSAGE_NOT_FOUND"] },
    notification: { cls: "Notification", errors: ["NOTIFICATION_NOT_FOUND"] },
    watchsession: { cls: "WatchSession", errors: ["WATCH_SESSION_NOT_FOUND"] },
  },

  domains: [
    { key: "auth", name: "인증과 세션", desc: "가입, 로그인, 비밀번호 초기화, 요청 검증" },
    { key: "user", name: "회원 관리", desc: "관리자가 회원을 찾고 권한과 잠금을 바꿉니다" },
    { key: "content", name: "콘텐츠", desc: "회원은 조회하고, 관리자는 만들고 고치고 지웁니다" },
    { key: "review", name: "리뷰", desc: "콘텐츠마다 평점과 글을 하나씩 남깁니다" },
    { key: "follow", name: "팔로우", desc: "팔로우와 취소, 팔로우 여부, 팔로워 수" },
    { key: "playlist", name: "플레이리스트", desc: "플레이리스트를 만들고, 콘텐츠를 담고, 구독합니다" },
    { key: "conversation", name: "대화와 메시지", desc: "두 회원의 1:1 대화방과 메시지" },
    { key: "notification", name: "알림", desc: "알림을 만들어 보내고, 조회하고, 읽음 처리합니다" },
    { key: "watchsession", name: "시청 세션", desc: "누가 어떤 콘텐츠를 보고 있는지 알려 줍니다" },
  ],

  parts: {
    p1: { no: 1, name: "인증과 회원", domains: ["auth", "user"], scope: "인증과 세션(A01~A06, 관리자 계정 자동 생성, CSRF), 회원 관리(B01~B04)",
      tables: ["users", "auth_sessions", "history_sessions"], common: "common/security" },
    p2: { no: 2, name: "콘텐츠와 리뷰", domains: ["content", "review"], scope: "콘텐츠(C01~C05), 리뷰(R01~R04), 콘텐츠 수집 배치",
      tables: ["contents", "content_tags", "reviews"] },
    p3: { no: 3, name: "플레이리스트와 팔로우", domains: ["playlist", "follow"], scope: "플레이리스트와 구독(P01~P09), 팔로우(F01~F04)",
      tables: ["playlists", "playlist_contents", "subscriptions", "follows"], common: "common/dto" },
    p4: { no: 4, name: "대화, 알림, 시청", domains: ["conversation", "notification", "watchsession"], scope: "대화와 메시지(D01~D08), 알림(N01~N03), 시청 세션(S01~S02)",
      tables: ["conversations", "user_conversations", "direct_messages", "notifications", "watch_sessions"], common: "common/event, sse" },
  },

  externals: {
    oauth: { name: "소셜 인가 서버", sub: "Kakao · Google OAuth", repo: "연동 코드와 라이브러리가 아직 없습니다. .env.example에 구글과 카카오 키 자리만 주석으로 있습니다." },
    mail: { name: "이메일 서버", sub: "임시 비밀번호 발송", repo: "연동 코드와 라이브러리가 아직 없습니다. .env.example에 메일 서버 설정 자리만 주석으로 있습니다." },
    s3: { name: "AWS S3", sub: "썸네일 업로드 · URL", repo: "연동 코드와 라이브러리가 아직 없습니다. DB에는 이미지의 키(contents.thumbnail_key)만 저장합니다." },
    realtime: { name: "실시간 푸시 채널", sub: "WebSocket · SSE", repo: "SSE는 sse 패키지에 빈 틀이 있습니다. WebSocket은 코드도 라이브러리도 아직 없습니다." },
  },

  /* exists: 인터페이스가 저장소에 있는지. 없는 것은 점선으로 그린다. name은 있는 것만 실제 이름이고, 없는 것은 하는 일이다 */
  ports: {
    event: { name: "DomainEventPublisher", short: "Event", exists: true, part: "p4", home: "notification", role: "도메인 이벤트를 발행합니다. 받는 쪽은 커밋 뒤에 처리합니다.",
      files: ["common/event/DomainEventPublisher.java", "common/event/SpringDomainEventPublisher.java"], where: "common/event/",
      now: "SpringDomainEventPublisher가 구현합니다. 아직 부르는 코드는 없습니다." },
    image: { name: "이미지 저장", short: "이미지", exists: false, part: "p2", home: "content", role: "썸네일을 올리고, 저장한 키를 주소로 바꿉니다.", where: "content/application/port/out/",
      now: "폴더만 있고 인터페이스와 구현체가 없습니다. 이름도, 프로필 이미지까지 맡길지도 정하지 않았습니다." },
    mail: { name: "메일 발송", short: "메일", exists: false, part: "p1", home: "auth", role: "임시 비밀번호를 메일로 보냅니다.", where: "auth/application/port/out/",
      now: "인터페이스와 구현체가 없고, auth에는 port 폴더도 아직 없습니다. 이름도 정하지 않았습니다." },
    emitter: { name: "SSE 연결 보관", short: "SSE", exists: false, part: "p4", home: "notification", role: "접속한 사람의 SSE 연결(Emitter)을 보관합니다.", where: "sse/application/port/out/",
      now: "docs/architecture.md에 미구현으로 적혀 있습니다. 폴더만 있고 이름도 정하지 않았습니다." },
  },
  /* [유즈케이스, Port, 하는 일, 근거 종류, 근거]
     근거 종류: spec 유즈케이스에 적힘, arch docs/architecture.md에 적힘, infer 규칙에서 추정함(아직 팀이 정하지 않음) */
  portUses: [
    ["UC-A05", "mail", "임시 비밀번호를 메일로 보냄", "spec", "UC-A05 기본 흐름 2"],
    ["UC-A05", "event", "비밀번호가 바뀌면 기존 세션을 지우도록 auth에 알림", "infer", "로그인에서 auth가 user를 쓰면 user는 auth를 부를 수 없음(순환 금지 규칙)"],
    ["UC-B01", "event", "권한이 바뀐 것을 알림에 전달", "spec", "UC-N03 사후조건"],
    ["UC-B02", "event", "잠긴 회원의 세션을 지우도록 auth에 알림", "infer", "로그인에서 auth가 user를 쓰면 user는 auth를 부를 수 없음(순환 금지 규칙)"],
    ["UC-C02", "image", "썸네일 업로드", "spec", "UC-C02 비즈니스 로직 3"],
    ["UC-C03", "image", "이미지 키를 접근 주소로 바꿈", "spec", "UC-C03 비즈니스 로직 2"],
    ["UC-C05", "image", "새 썸네일이 있을 때만 업로드", "spec", "UC-C05 비즈니스 로직 3"],
    ["UC-F01", "event", "FollowCreatedEvent 발행", "arch", "이벤트 표의 예시"],
    ["UC-P04", "event", "구독 이벤트 발행", "spec", "UC-P04 비즈니스 로직 3"],
    ["UC-P08", "event", "콘텐츠가 담긴 것을 구독자 알림에 전달", "spec", "UC-N03 사후조건"],
    ["UC-D06", "event", "DirectMessageCreatedEvent 발행", "arch", "SSE 흐름도"],
    ["UC-D06", "emitter", "받는 사람의 SSE 연결을 찾아 보냄", "arch", "SSE 흐름도"],
    ["UC-N03", "event", "NotificationCreatedEvent 발행", "arch", "SSE 흐름도"],
    ["UC-N03", "emitter", "접속한 사람의 SSE 연결을 찾아 보냄", "arch", "SSE 흐름도"],
  ],

  /* when: 이 조건에서만 부르는 «include». 없으면 늘 부른다 */
  relations: [
    { id: "rel-a05-a02", from: "UC-A05", to: "UC-A02-1", type: "include", label: "임시 비밀번호 로그인", evidence: "UC-A05 기본 흐름 3. 화면도 임시 비밀번호로 로그인 API를 부릅니다." },
    { id: "rel-b03-c04", from: "UC-B03", to: "UC-C04", type: "include", label: "콘텐츠 삭제 위임", when: "지울 대상이 콘텐츠일 때만", evidence: "UC-B03 비즈니스 로직 2. 전용 주소가 없어 DELETE /api/contents/{contentId}를 씁니다." },
    { id: "rel-b03-r03", from: "UC-B03", to: "UC-R03", type: "include", label: "리뷰 삭제 위임", when: "지울 대상이 리뷰일 때만", evidence: "UC-B03 비즈니스 로직 2. 전용 주소가 없어 DELETE /api/reviews/{reviewId}를 씁니다. 관리자에게 허용할지는 확인이 필요합니다." },
    { id: "rel-b03-p06", from: "UC-B03", to: "UC-P06", type: "include", label: "플리 삭제 위임", when: "지울 대상이 플레이리스트일 때만", evidence: "UC-B03 비즈니스 로직 2. 전용 주소가 없어 DELETE /api/playlists/{playlistId}를 씁니다. 관리자에게 허용할지는 확인이 필요합니다." },
    { id: "rel-p03-p08", from: "UC-P03", to: "UC-P08", type: "include", label: "생성 후 콘텐츠 추가", evidence: "UC-P03 기본 흐름 3-3. 화면은 만든 뒤 콘텐츠 추가 API를 이어서 부릅니다." },
    { id: "rel-p08-p01", from: "UC-P08", to: "UC-P01", type: "include", label: "소유자 플리 조회", evidence: "UC-P08 비고. 화면은 추가 창을 열 때 ownerIdEqual로 내 플레이리스트를 조회합니다." },
    { id: "rel-d02-d07", from: "UC-D02", to: "UC-D07", type: "extend", label: "대화방 없을 시(404)", evidence: "UC-D07 예외 2b. 화면은 404를 받으면 대화방 생성 API를 부릅니다." },
    { id: "rel-d04-d05", from: "UC-D04", to: "UC-D05", type: "include", label: "메시지 목록 표시", evidence: "UC-D04 기본 흐름 2: '해당 대화방의 상대방 정보와 메시지 목록이 표시된다.'" },
    { id: "rel-d04-d03", from: "UC-D04", to: "UC-D03", type: "include", label: "진입 시 읽음 처리", when: "마지막 메시지가 있을 때만", evidence: "UC-D03 기본 흐름 2~3. 화면은 대화방을 연 뒤 마지막 메시지 ID로 읽음 처리 API를 부릅니다. 메시지가 없는 새 방에서는 부르지 않습니다." },
    { id: "rel-d06-d08", from: "UC-D06", to: "UC-D08", type: "extend", label: "미열람 수신자 시", evidence: "UC-D06 비즈니스 로직 2~3: 받는 사람이 대화방을 보고 있지 않으면 SSE로 알림을 보냅니다." },
    { id: "rel-f01-n03", from: "UC-N03", to: "UC-F01", type: "extend", label: "팔로우 알림", evidence: "docs/architecture.md 이벤트 표. follow는 FollowCreatedEvent만 발행하고 notification이 받습니다." },
    { id: "rel-p04-n03", from: "UC-N03", to: "UC-P04", type: "extend", label: "구독 알림", evidence: "UC-P04 비즈니스 로직 3. 구독 이벤트 레코드는 아직 없습니다." },
    { id: "rel-n03-b01", from: "UC-N03", to: "UC-B01", type: "extend", label: "권한 변경 알림", evidence: "UC-N03 사후조건: 권한이 변경된 사용자에게 보냅니다. 권한 변경 이벤트 레코드는 아직 없습니다." },
    { id: "rel-n03-p08", from: "UC-N03", to: "UC-P08", type: "extend", label: "구독자 전체 알림", evidence: "UC-N03 사후조건: 해당 플레이리스트의 구독자 전체에게 보냅니다. 콘텐츠 추가 이벤트 레코드는 아직 없습니다." },
    { id: "rel-n03-d06", from: "UC-N03", to: "UC-D06", type: "extend", label: "DM 수신 알림", evidence: "UC-N03 사후조건. SSE 전송은 DirectMessageCreatedEvent를 받은 sse가 바로 합니다. 알림 저장 여부는 확인이 필요합니다." },
  ],

  /* 아직 정하지 않은 질문. 글은 첫 번째 유즈케이스의 question을 쓴다. known은 확인된 내용을 가져올 유즈케이스.
     한 유즈케이스에 질문이 둘이면 두 번째는 ask와 found로 여기에 적는다 */
  questions: [
    { ucs: ["UC-A03-2"] },
    { ucs: ["ADMIN-SEED", "CSRF"], known: ["ADMIN-SEED", "CSRF"] },
    { ucs: ["UC-B01"] },
    { ucs: ["UC-B03", "UC-R03", "UC-P06"] },
    { ucs: ["UC-C04"] },
    { ucs: ["UC-D06", "UC-N03"] },
    { ucs: ["UC-D08"] },
    { ucs: ["UC-N03"], ask: "팔로워에게 알릴 ‘팔로우한 사용자의 주요 활동’은 무엇인가?",
      found: "UC-N03에는 활동한 사용자의 팔로워 전체에게 보낸다고만 적혀 있습니다. 리뷰 작성인지 플레이리스트 생성인지는 저장소에 없어서 관계선도 긋지 않았습니다." },
  ],
  /* 저장소에서 답을 찾은 질문 */
  answered: [
    { ucs: ["UC-C04"], question: "콘텐츠 삭제 시 플레이리스트 자체와 포함 관계 중 무엇을 삭제하는가?",
      answer: "포함 관계만 지웁니다. 콘텐츠를 지우면 DB가 playlist_contents의 행을 함께 지우고 플레이리스트는 남깁니다. 리뷰, 태그, 시청 세션도 함께 지워집니다.", src: ["src/main/resources/db/migration/V20261223_0900__init.sql", "ON DELETE CASCADE"] },
    { ucs: ["UC-F02"], question: "취소 로직에 ‘저장’이 적혀 있다. 이미 취소된 요청을 반복하면 관계가 다시 생기는가?",
      answer: "다시 생기지 않습니다. 팔로우는 POST /api/follows, 취소는 DELETE /api/follows/{followId}로 주소가 나뉘어 있습니다. 그래서 명세의 ‘저장’을 ‘삭제’로 고쳤습니다.", src: ["src/test/resources/contract/openapi.json", "DELETE /api/follows/{followId}"] },
    { ucs: ["UC-R02"], question: "리뷰 1개의 범위는 사용자와 콘텐츠의 조합인가? 카운트 2 이상 오류가 다른 작성자에게도 적용되는가?",
      answer: "사용자와 콘텐츠의 조합입니다. 회원은 콘텐츠마다 하나만 쓸 수 있고, 다른 회원의 리뷰 수는 상관없습니다.", src: ["src/main/resources/db/migration/V20261223_0900__init.sql", "uq_reviews_user_content"] },
  ],

  /* 유즈케이스에는 있지만 저장소에 없는 것 */
  missing: [
    { uc: "UC-A03-2", text: "소셜 로그인 코드와 라이브러리가 없습니다. API 명세에도 주소가 없고, 화면만 /oauth2/authorization/google과 kakao를 부릅니다.", src: ["build.gradle", "소셜 로그인 자리만 주석"] },
    { uc: "UC-A06", text: "세션과 JWT를 검증하는 코드가 없습니다. 지금은 모든 요청을 통과시킵니다.", src: ["src/main/java/com/sprint/mopl/common/security/SecurityConfig.java", "anyRequest().permitAll()"] },
    { uc: "ADMIN-SEED", text: "첫 관리자 계정을 만드는 코드와 SQL이 없습니다.", src: ["src/main/resources/db/migration/V20261223_0900__init.sql", "users.role"] },
    { uc: "CSRF", text: "토큰을 받는 주소는 API 명세에 있습니다. 서버는 CSRF 검사를 꺼 두었습니다.", src: ["src/main/java/com/sprint/mopl/common/security/SecurityConfig.java", "csrf(AbstractHttpConfigurer::disable)"] },
    { uc: "UC-B03", text: "관리자 전용 삭제 주소가 API 명세에 없습니다. 대상 도메인의 삭제 주소를 함께 씁니다.", src: ["src/test/resources/contract/openapi.json", "DELETE 주소 세 개"] },
    { uc: "UC-D08", text: "WebSocket 코드와 라이브러리가 없습니다. API 명세에도 주소가 없고, 화면만 /ws로 연결합니다.", src: ["build.gradle", "WebSocket 자리만 주석"] },
  ],

  /* 저장소에는 있지만 유즈케이스에 없는 것 */
  extra: [
    { domain: "user", name: "회원 한 명 조회 (프로필)", api: ["GET /api/users/{userId}"], found: "API 명세와 화면에 있습니다. F03, F04, S01이 말하는 프로필 화면이 부릅니다.", src: "src/test/resources/contract/openapi.json" },
    { domain: "user", name: "프로필 수정 (이름, 이미지)", api: ["PATCH /api/users/{userId}"], found: "API 명세와 화면에 있습니다. 프로필 이미지(users.profile_image_key)를 무엇으로 저장할지는 정하지 않았습니다. 썸네일과 같은 Port를 쓰려면 content가 아니라 common에 둬야 합니다.", src: "src/test/resources/contract/openapi.json" },
    { domain: "watchsession", name: "같이 보기 입장, 퇴장, 실시간 채팅", web: ["/sub/contents/{contentId}/watch", "/sub/contents/{contentId}/chat", "/pub/contents/{contentId}/chat"], found: "화면만 부릅니다. API 명세와 서버 코드에는 없습니다.", src: "src/main/resources/static/assets/index-JUo-k3gq.js" },
    { domain: "content", name: "콘텐츠 수집 배치", found: "Spring Batch 라이브러리만 있습니다. 배치 코드와 외부 출처를 담을 컬럼은 아직 없습니다.", src: "build.gradle" },
  ],

  ucs: [
    /* ---------- 인증과 세션 ---------- */
    { id: "UC-A01", domain: "auth", title: "회원가입", shortLines: ["회원가입"], actors: ["guest"],
      code: ["user"], api: ["POST /api/users"], tables: ["users"], state: "frame",
      notes: ["주소가 /api/users라서 auth가 아니라 user 패키지가 맡습니다.", "화면은 이름 2자 이상, 비밀번호 8자 이상만 통과시킵니다. 서버의 정규식은 아직 없습니다."],
      sections: {
        "기본 흐름": `1. 회원가입을 클릭한다.
2. 이메일, 이름, 비밀번호를 입력한다.
3. 회원가입이 완료되고 로그인 화면으로 이동한다.`,
        "비즈니스 로직": `1. 이메일 중복 여부 및 정규식 검증을 진행한다.
2. 비밀번호 정규식 검증을 진행한다.
3. 비밀번호는 해시값으로 저장한다. (users.password_hash)
4. 권한은 일반 사용자(USER)로 저장한다.`,
        "예외·대안 흐름": `2a. 이미 가입된 이메일인 경우(소셜 계정 포함): 409를 응답한다.
2b. 이메일 형식이 맞지 않는 경우: 400을 응답한다.
2c. 비밀번호 형식이 맞지 않는 경우: 400을 응답한다.` } },
    { id: "UC-A02-1", domain: "auth", title: "로그인 (로컬)", shortLines: ["로그인 (로컬)"], actors: ["member"],
      code: ["auth"], api: ["POST /api/auth/sign-in | form 형식, 이메일은 username 필드"], tables: ["users", "auth_sessions", "history_sessions"], state: "frame",
      notes: ["auth에는 Entity와 Repository가 아직 없습니다. 테이블은 있습니다.", "JWT 라이브러리는 아직 build.gradle에 없습니다."],
      sections: {
        "기본 흐름": `1. 이메일과 비밀번호를 검증한다.
2. 잠금 처리되어 있는지 확인한다.
3. 기존 세션이 있는지 확인하고, 새 세션을 저장(있으면 갱신)한다.
4. JWT(액세스·리프레시 토큰)를 발급한다.
5. 로그인이 완료되고 메인 페이지로 이동된다.`,
        "비즈니스 로직": `1. 비밀번호는 해시값으로 비교한다.
2. 로그인 성공 시마다 새 세션 ID를 발급한다. (기존 ID 재사용 금지)
3. auth_sessions 테이블에 데이터를 적재한다.
4. 리프레시 토큰 불일치 시 history_sessions에 기록하고 auth_sessions에서 삭제한다.

- history_sessions: user_id(FK), ip_address, platform, created_at
- auth_sessions: user_id(회원마다 한 행), session_id, refresh_token_hash, expires_at`,
        "예외·대안 흐름": `1a. 이메일·비밀번호 검증 성공: 다음 흐름으로 간다.
1b. 이메일·비밀번호 검증 실패: 401 Unauthorized가 발생한다.
2a. 잠금 처리되어 있을 경우: 로그인 불가로 401 Unauthorized가 발생한다.
3a. 기존 세션이 없을 경우: auth_sessions에 새로 저장한다.
3b. 세션 ID 불일치(다른 곳에서 로그인): auth_sessions의 session_id를 갱신한다.`,
        "사후조건·비즈니스 규칙": `1. 회원 1명당 유효한 세션은 1개다.
2. 다른 곳에 로그인된 세션은 강제 로그아웃된다.` } },
    { id: "UC-A03-2", domain: "auth", title: "회원가입, 로그인 (소셜)", shortLines: ["회원가입 · 로그인", "(소셜 OAuth)"], actors: ["guest", "member"], externals: ["oauth"],
      code: [], web: ["/oauth2/authorization/google", "/oauth2/authorization/kakao"], tables: ["users", "auth_sessions"], state: "none",
      question: "소셜 로그인 로직이 ‘로그인 정보가’에서 끝난다. 같은 이메일의 기존 계정이 있으면 어떻게 처리하는가?",
      known: "users.email은 중복될 수 없습니다(uq_users_email). 그래서 같은 이메일로 계정을 하나 더 만들 수는 없습니다. 기존 계정에 연결할지, 가입을 막을지는 정해지지 않았습니다.",
      notes: ["소셜 로그인 라이브러리가 아직 build.gradle에 없습니다.", "제공자와 제공자 회원 ID는 users.auth_provider, users.provider_id에 저장합니다."],
      sections: {
        "기본 흐름": `1. 카카오 또는 구글로 시작하기를 클릭한다.
2. 카카오 또는 구글 화면에서 로그인한다.
3. 정보 제공에 동의한다.
4. 로그인이 완료된다.`,
        "비즈니스 로직": `1. 선택한 소셜(카카오·구글)의 인가 서버로 리다이렉트한다.
2. 로그인 정보가 … (여기까지만 적혀 있음)` } },
    { id: "UC-A04", domain: "auth", title: "로그아웃", shortLines: ["로그아웃"], actors: ["member"],
      code: ["auth"], api: ["POST /api/auth/sign-out"], tables: ["auth_sessions"], state: "frame",
      sections: {
        "기본 흐름": `1. 회원이 로그아웃을 요청한다.
2. auth_sessions에서 세션 행을 삭제한다.
3. 로그인 화면으로 이동한다.`,
        "비즈니스 로직": `1. 요청의 세션 ID가 존재하면 제거한다.
2. 리프레시 토큰 쿠키(REFRESH_TOKEN)를 만료시켜 내려준다.`,
        "예외·대안 흐름": `2a. 세션이 존재하지 않을 경우: 쿠키만 만료시키고 성공으로 응답한다.`,
        "사후조건·비즈니스 규칙": `1. 로그아웃한 세션의 액세스·리프레시 토큰은 더 이상 사용할 수 없다.
2. 액세스 토큰은 프론트 메모리에 있어 프론트에서 제거한다.` } },
    { id: "UC-A05", domain: "auth", title: "비밀번호 초기화", shortLines: ["비밀번호 초기화"], actors: ["member"], externals: ["mail"],
      code: ["auth", "user"], api: ["POST /api/auth/reset-password | 임시 비밀번호 발급", "PATCH /api/users/{userId}/password | 새 비밀번호로 변경"], tables: ["users", "auth_sessions"], state: "frame",
      notes: ["발급은 auth, 변경은 user 패키지가 맡습니다.", "화면은 임시 비밀번호 입력 시간을 3분으로 셉니다. 서버의 만료 시간은 아직 저장소에 없습니다.", "로그인에서 auth가 user를 쓰면 user는 auth를 직접 부를 수 없습니다(순환 금지). 세션 제거는 이벤트로 알립니다."],
      sections: {
        "기본 흐름": `1. 회원이 비밀번호 찾기를 클릭하고 이메일을 입력한다.
2. 시스템이 임시 비밀번호를 이메일로 보낸다.
3. 회원이 임시 비밀번호로 로그인한다.
4. 비밀번호 변경 화면으로 이동된다.
5. 회원이 새 비밀번호와 새 비밀번호 확인을 입력한다.
6. 비밀번호가 변경되고 로그인 페이지로 이동된다.`,
        "비즈니스 로직": `1. 무작위 임시 비밀번호를 만들어 만료 시간과 함께 저장한다. (users.temp_password_hash, temp_password_expires_at)
2. 만료 시간을 확인하여 임시 비밀번호로 로그인 또는 초기화를 진행한다.
3. 새 비밀번호로 변경하면 위 두 컬럼을 NULL 처리한다.
4. 비밀번호를 변경하면 기존 세션은 제거한다.

- 모든 비밀번호는 해시값으로 저장한다.`,
        "예외·대안 흐름": `1a. 계정이 없는 경우: 404를 응답하고 임시 비밀번호를 발급하지 않는다.
1b. 소셜 계정인 경우: 404를 응답하고 임시 비밀번호를 발급하지 않는다.
3a. 임시 비밀번호가 만료된 경우: 401을 응답한다. 다시 발급받아야 한다.
3b. 임시 비밀번호가 일치하지 않는 경우: 401을 응답한다.
5a. 새 비밀번호와 새 비밀번호 확인이 다른 경우: 화면에서 막는다. (서버는 password 하나만 받는다)`,
        "사후조건·비즈니스 규칙": `1. 임시 비밀번호는 만료 시간 전까지만 사용할 수 있다.
2. 비밀번호를 변경하기 전까지는 기존 비밀번호로도 로그인할 수 있다.
3. 기존 비밀번호와 신규 비밀번호가 일치한다면 변경이 불가능하다.` } },
    { id: "UC-A06", domain: "auth", title: "API 호출", shortLines: ["API 호출", "(1단계 세션·JWT 검증)"], actors: ["member"],
      code: ["auth", "common/security/SecurityConfig.java"], api: ["POST /api/auth/refresh | 토큰 재발급, REFRESH_TOKEN 쿠키"], tables: ["users", "auth_sessions", "history_sessions"], state: "none",
      notes: ["SecurityConfig가 지금은 모든 요청을 통과시킵니다. 세션과 JWT를 검증하는 코드가 아직 없습니다."],
      sections: {
        "기본 흐름": `1. 세션 ID 검증한다.
2. JWT를 검증한다.
3. 요청 API를 호출한다.`,
        "예외·대안 흐름": `1a. 세션 아이디 불일치 시 강제 로그아웃한다.

2a. 액세스 토큰 서명 검증 성공: 다음 흐름으로 간다.
2b. 액세스 토큰 서명 검증 실패: 401 Unauthorized가 발생한다.
2c. 액세스 토큰 만료 전일 경우: 그냥 통과한다.
2d. 액세스 토큰 만료 후일 경우: 401을 응답한다. 화면이 POST /api/auth/refresh를 부르면 리프레시 토큰의 서명을 확인하고, 해시로 바꿔 auth_sessions의 refresh_token_hash와 비교한다.
2e. 리프레시 토큰이 일치할 경우: 리프레시 토큰 및 액세스 토큰 재발급
2f. 리프레시 토큰이 불일치할 경우: auth_sessions에서 삭제하고 history_sessions에 추가한다.`,
        "비고": `모든 API 호출 시 1단계 검증 과정` } },
    { id: "ADMIN-SEED", noId: true, domain: "auth", title: "관리자 계정 자동 생성", shortLines: ["관리자 계정 자동 생성", "(제목만 있음)"], actors: ["system"], titleOnly: true,
      code: [], tables: ["users"], state: "none",
      question: "관리자 계정 자동 생성과 CSRF의 적용 조건, 담당자, 완료 기준은 무엇인가?",
      known: "관리자는 users.role이 ADMIN인 회원입니다. 첫 관리자를 만드는 코드와 SQL은 없습니다.",
      sections: { "비고": `제목만 정해져 있다. 상세 흐름, 담당자, 완료 기준은 구현 전에 합의해야 한다.` } },
    { id: "CSRF", noId: true, domain: "auth", title: "CSRF", shortLines: ["CSRF", "(제목만 있음)"], actors: ["system"], titleOnly: true,
      code: ["common/security/SecurityConfig.java"], api: ["GET /api/auth/csrf-token"], tables: [], state: "none",
      question: "관리자 계정 자동 생성과 CSRF의 적용 조건, 담당자, 완료 기준은 무엇인가?",
      known: "토큰을 받는 주소가 API 명세에 있습니다. 화면은 XSRF-TOKEN 쿠키 값을 GET이 아닌 요청의 X-XSRF-TOKEN 헤더에 넣습니다. 서버는 지금 CSRF 검사를 꺼 두었습니다.",
      notes: ["SecurityConfig에서 CSRF 검사를 껐습니다(csrf(AbstractHttpConfigurer::disable))."],
      sections: { "비고": `제목만 정해져 있다. 적용 조건, 담당자, 완료 기준은 구현 전에 합의해야 한다.` } },

    /* ---------- 회원 관리 ---------- */
    { id: "UC-B01", domain: "user", title: "권한 변경", shortLines: ["권한 변경"], actors: ["admin"], adminOnly: true,
      code: ["user"], api: ["PATCH /api/users/{userId}/role"], tables: ["users", "auth_sessions"], state: "frame",
      question: "권한 변경 단계의 ‘ID를 호출하여 삭제’는 어떤 데이터를 가리키는가?",
      known: "세션은 auth_sessions에 회원마다 한 행만 있습니다. 이 행을 지우라는 뜻인지는 저장소에 적혀 있지 않습니다.",
      notes: ["로그인에서 auth가 user를 쓰면 user는 auth를 직접 부를 수 없습니다(순환 금지). 강제 로그아웃은 이벤트로 알립니다.", "권한 변경 이벤트 레코드는 아직 없습니다. user에는 UserCreatedEvent만 있습니다."],
      sections: {
        "기본 흐름": `1. 관리자가 사용자의 권한을 변경한다.
2. 해당 사용자는 강제 로그아웃된다.
3. 로그인 창으로 이동한다.`,
        "비즈니스 로직": `1. 로그인한 사용자가 관리자가 맞는지 확인한다.
2. ID를 호출하여 삭제한다.`,
        "예외·대안 흐름": `1a. 관리자가 아닌 경우: 403을 응답한다.` } },
    { id: "UC-B02", domain: "user", title: "계정 잠금·해제", shortLines: ["계정 잠금 · 해제"], actors: ["admin"], adminOnly: true,
      code: ["user"], api: ["PATCH /api/users/{userId}/locked"], tables: ["users", "auth_sessions"], state: "frame",
      notes: ["로그인에서 auth가 user를 쓰면 user는 auth를 직접 부를 수 없습니다(순환 금지). 세션 제거는 이벤트로 알립니다.", "변경 요청은 locked로 받고, 성공 응답에는 본문이 없습니다.", "회원 조회 응답(UserDto)은 명세에 속성이 locked, 필수 항목이 isLocked로 다르게 적혀 있습니다. 화면은 locked를 읽습니다. 목록 검색과 정렬은 isLocked입니다."],
      sections: {
        "기본 흐름": `1. 관리자가 사용자의 계정을 잠그거나 해제한다.
2. 잠근 경우 해당 사용자는 강제 로그아웃되고 로그인 창으로 이동한다.`,
        "비즈니스 로직": `1. 로그인한 사용자가 관리자가 맞는지 확인한다.
2. 계정의 잠금 상태(users.locked)를 변경한다.
3. 잠금인 경우 해당 사용자의 세션을 제거한다.`,
        "예외·대안 흐름": `1a. 관리자가 아닌 경우: 403을 응답한다.` } },
    { id: "UC-B03", domain: "user", title: "회원 콘텐츠 삭제", shortLines: ["회원 콘텐츠 삭제"], actors: ["admin"], adminOnly: true,
      code: ["content", "playlist", "review"], api: ["DELETE /api/contents/{contentId} | 콘텐츠를 지울 때", "DELETE /api/playlists/{playlistId} | 플레이리스트를 지울 때", "DELETE /api/reviews/{reviewId} | 리뷰를 지울 때"], tables: ["contents", "content_tags", "reviews", "playlists", "playlist_contents", "subscriptions", "watch_sessions"], state: "frame",
      question: "관리자가 다른 회원의 리뷰와 플레이리스트도 지울 수 있는가? UC-B03은 지운다고 하고, UC-R03과 UC-P06은 본인만 지울 수 있다고 한다.",
      known: "관리자 전용 삭제 주소는 API 명세에 없습니다. 화면도 관리자에게 콘텐츠 삭제 버튼만 보여 주고, 리뷰와 플레이리스트의 삭제 버튼은 쓴 사람에게만 보여 줍니다.",
      sections: {
        "기본 흐름": `1. 관리자가 회원이 작성한 콘텐츠를 삭제한다.`,
        "비즈니스 로직": `1. 로그인한 사용자가 관리자가 맞는지 확인한다.
2. 삭제 대상(콘텐츠, 플레이리스트, 리뷰)에 맞는 삭제 유즈케이스 하나를 실행한다.`,
        "예외·대안 흐름": `1a. 관리자가 아닌 경우: 403을 응답한다.` } },
    { id: "UC-B04", domain: "user", title: "회원 관리", shortLines: ["회원 관리", "(목록·검색·정렬)"], actors: ["admin"], adminOnly: true,
      code: ["user"], api: ["GET /api/users | 검색 emailLike, roleEqual, isLocked. 정렬 name, email, createdAt, isLocked, role"], tables: ["users"], state: "frame",
      sections: {
        "기본 흐름": `1. 관리자가 회원 목록을 조회한다.
2. 이메일, 권한, 잠금 상태로 검색하거나 정렬한다.`,
        "비즈니스 로직": `1. 로그인한 사용자가 관리자가 맞는지 확인한다.
2. 조건에 맞는 회원을 조회한다.`,
        "사후조건·비즈니스 규칙": `1. 비밀번호는 응답에 포함하지 않는다.` } },

    /* ---------- 콘텐츠 ---------- */
    { id: "UC-C01", domain: "content", title: "콘텐츠 조회", shortLines: ["콘텐츠 조회"], actors: ["member", "admin"],
      code: ["content"], api: ["GET /api/contents | 검색 keywordLike, typeEqual, tagsIn. 정렬 createdAt, watcherCount, rate"], tables: ["contents", "content_tags"], state: "frame",
      notes: ["목록용 인덱스는 아직 없습니다. 정해지면 새 마이그레이션으로 추가합니다."],
      sections: {
        "기본 흐름": `1. 인증된 사용자가 콘텐츠 목록을 조회한다.
2. 검색어, 카테고리, 필터, 정렬 기준을 선택한다.
3. 스크롤하면 다음 페이지를 이어서 조회한다.`,
        "비즈니스 로직": `1. 검색어, 카테고리, 필터 조건에 모두 맞는 콘텐츠를 정렬 기준에 따라 조회한다.
2. 마지막으로 조회한 콘텐츠의 다음부터 이어서 조회한다. (커서 페이지네이션)
3. 다음 페이지가 있는지를 Boolean(hasNext)으로 함께 응답한다.`,
        "예외·대안 흐름": `2a. 조건에 맞는 콘텐츠가 없는 경우: 빈 목록을 응답한다.
3a. 다음 페이지가 없는 경우: 더 이상 조회하지 않는다.` } },
    { id: "UC-C02", domain: "content", title: "콘텐츠 생성", shortLines: ["콘텐츠 생성"], actors: ["admin"], adminOnly: true, externals: ["s3"],
      code: ["content"], api: ["POST /api/contents | multipart, request와 thumbnail"], tables: ["contents", "content_tags"], state: "frame",
      notes: ["API 명세에서 thumbnail은 선택값입니다. 화면은 등록할 때 반드시 고르게 합니다."],
      sections: {
        "기본 흐름": `1. 콘텐츠 생성을 클릭한다.
2. 콘텐츠 정보를 입력한다.
3. 콘텐츠가 생성되고 목록에 표시된다.`,
        "비즈니스 로직": `1. 로그인한 사용자가 관리자가 맞는지 확인한다.
2. 필수 입력값을 검증한다.
3. 썸네일 이미지를 S3에 업로드한다.
4. 이미지 키(contents.thumbnail_key)와 검증된 입력값을 DB에 저장한다.`,
        "예외·대안 흐름": `1a. 관리자가 아닌 경우: 403을 응답한다.
2a. 필수 값이 없거나 형식에 맞지 않으면 400을 응답한다.
3a. 썸네일 이미지 업로드 실패 시 500을 응답한다.` } },
    { id: "UC-C03", domain: "content", title: "콘텐츠 단건 조회", shortLines: ["콘텐츠 단건 조회"], actors: ["member", "admin"], externals: ["s3"],
      code: ["content"], api: ["GET /api/contents/{contentId}"], tables: ["contents", "content_tags"], state: "frame",
      sections: {
        "기본 흐름": `1. 콘텐츠를 클릭한다.
2. 콘텐츠 상세 정보가 표시된다.`,
        "비즈니스 로직": `1. 콘텐츠 ID로 상세 정보를 조회한다.
2. 저장된 이미지 키(thumbnail_key)를 S3 접근 주소(thumbnailUrl)로 변환한다.` } },
    { id: "UC-C04", domain: "content", title: "콘텐츠 삭제", shortLines: ["콘텐츠 삭제"], actors: ["admin"], adminOnly: true,
      code: ["content"], api: ["DELETE /api/contents/{contentId}"], tables: ["contents", "content_tags", "reviews", "playlist_contents", "watch_sessions"], state: "frame",
      question: "콘텐츠를 삭제할 때 시청 중인 사용자의 화면은 어떻게 처리하는가?",
      known: "DB에서는 정해졌습니다. 콘텐츠를 지우면 시청 세션 행도 함께 지워집니다. 보고 있던 사람에게 알릴지, 어디로 보낼지는 정해지지 않았습니다.",
      sections: {
        "기본 흐름": `1. 콘텐츠 삭제를 클릭한다.`,
        "비즈니스 로직": `1. 로그인한 사용자가 관리자가 맞는지 확인한다.
2. 콘텐츠와 연관된 데이터를 함께 삭제한다. (리뷰, 태그, 플레이리스트에 담긴 기록, 시청 세션)
3. 플레이리스트 자체는 남긴다.` } },
    { id: "UC-C05", domain: "content", title: "콘텐츠 수정", shortLines: ["콘텐츠 수정"], actors: ["admin"], adminOnly: true, externals: ["s3"],
      code: ["content"], api: ["PATCH /api/contents/{contentId} | multipart, thumbnail은 바꿀 때만"], tables: ["contents", "content_tags"], state: "frame",
      diffs: [{ said: "API 명세: 요청 형식이 application/json", repo: "화면은 항상 multipart로 보냅니다. 서버도 multipart로 받아야 하고, 계약 검사에서는 빼 두었습니다.", src: ["src/test/java/com/sprint/mopl/contract/ApiContract.java", "ApiContract.EXCLUDED"] }],
      sections: {
        "기본 흐름": `1. 콘텐츠 수정을 클릭한다.
2. 콘텐츠 수정 정보를 입력한다.
3. 콘텐츠가 수정되고 목록에 표시된다.`,
        "비즈니스 로직": `1. 로그인한 사용자가 관리자가 맞는지 확인한다.
2. 필수 입력값을 검증한다.
3. 새 썸네일 파일이 있으면 S3에 업로드하고 이미지 키(contents.thumbnail_key)를 바꾼다. 없으면 기존 이미지를 그대로 둔다.
4. 검증된 입력값을 DB에 저장한다.`,
        "예외·대안 흐름": `1a. 관리자가 아닌 경우: 403을 응답한다.
2a. 필수 값이 없거나 형식에 맞지 않으면 400을 응답한다.
3a. 썸네일 이미지 업로드 실패 시 500을 응답한다.` } },

    /* ---------- 팔로우 ---------- */
    { id: "UC-F01", domain: "follow", title: "팔로우 요청", shortLines: ["팔로우 요청"], actors: ["member", "admin"],
      code: ["follow", "follow/domain/FollowCreatedEvent.java"], api: ["POST /api/follows"], tables: ["follows", "users"], state: "frame",
      notes: ["FollowCreatedEvent에는 아직 이벤트 ID와 시각만 있습니다. 누가 누구를 팔로우했는지 담을 필드가 필요합니다."],
      diffs: [{ said: "비즈니스 로직 2: 중복 검증은 따로 필요하지 않음", repo: "같은 사람을 두 번 팔로우하면 DB가 막습니다. 그대로 두면 사용자에게 500이 나가므로, 서버에서 먼저 확인하는 처리를 넣어야 합니다.", src: ["src/main/resources/db/migration/V20261223_0900__init.sql", "uq_follows_follower_followee"] }],
      sections: {
        "기본 흐름": `1. 사용자가 대상 사용자 프로필에서 팔로우를 클릭한다.
2. 팔로우가 완료된다.
3. 팔로우 시 대상자에게 알림이 전송된다.`,
        "비즈니스 로직": `1. 로그인 사용자와 대상 사용자를 검증한다. (존재 여부, 자기 자신 여부)
2. 팔로우 정보를 저장한다. (검증 로직은 따로 필요하지 않음, 토글 형식)
3. FollowCreatedEvent를 발행한다. 알림은 notification이 받아서 만든다.`,
        "예외·대안 흐름": `1a. 대상 사용자가 존재하지 않는 경우: 404를 응답한다.
1b. 자기 자신을 팔로우하려는 경우: 400을 응답한다.
3a. 알림 생성에 실패한 경우: 팔로우는 그대로 유지한다.` } },
    { id: "UC-F02", domain: "follow", title: "팔로우 취소", shortLines: ["팔로우 취소"], actors: ["member", "admin"],
      code: ["follow"], api: ["DELETE /api/follows/{followId}"], tables: ["follows"], state: "frame",
      sections: {
        "기본 흐름": `1. 사용자가 대상 사용자 프로필에서 팔로잉을 클릭한다.
2. 팔로우가 취소된다.`,
        "비즈니스 로직": `1. 로그인 사용자와 팔로우 정보(followId)를 검증한다. (존재 여부)
2. 팔로우 정보를 삭제한다.`,
        "사후조건·비즈니스 규칙": `1. 알림은 생성되지 않는다.` } },
    { id: "UC-F03", domain: "follow", title: "내가 특정 사용자를 팔로우하는지 확인", shortLines: ["특정 사용자", "팔로우 여부 확인"], actors: ["member", "admin"],
      code: ["follow"], api: ["GET /api/follows/followed-by-me | followeeId"], tables: ["follows", "users"], state: "frame",
      sections: {
        "기본 흐름": `1. 사용자가 대상 사용자의 프로필에 들어간다.
2. 팔로우 여부에 따라 팔로우 또는 팔로잉 버튼이 표시된다.`,
        "비즈니스 로직": `1. 로그인 사용자가 대상 사용자를 팔로우 중인지 조회한다.`,
        "예외·대안 흐름": `1a. 대상 사용자가 존재하지 않는 경우: 404를 응답한다.
2a. 팔로우 중이 아닌 경우: 404를 응답한다. (프론트 설계상 404로 응답)` } },
    { id: "UC-F04", domain: "follow", title: "사용자 팔로워 수 조회", shortLines: ["사용자 팔로워 수", "조회"], actors: ["member", "admin"],
      code: ["follow"], api: ["GET /api/follows/count | followeeId"], tables: ["follows", "users"], state: "frame",
      sections: {
        "기본 흐름": `1. 사용자가 대상 사용자의 프로필에 들어간다.
2. 대상 사용자의 팔로워 수가 표시된다.`,
        "비즈니스 로직": `1. 대상 사용자를 팔로우하는 사용자 수를 조회한다.`,
        "예외·대안 흐름": `1a. 대상 사용자가 존재하지 않는 경우: 404를 응답한다.

- 팔로우가 없으면 0을 응답한다.` } },

    /* ---------- 리뷰 ---------- */
    { id: "UC-R01", domain: "review", title: "리뷰 조회", shortLines: ["리뷰 조회"], actors: ["member", "admin"],
      code: ["review"], api: ["GET /api/reviews | 검색 contentId. 정렬 createdAt, rating"], tables: ["reviews", "users"], state: "frame",
      notes: ["화면은 최신순으로만 조회합니다. API 명세는 평점순(rating)도 받습니다."],
      sections: {
        "기본 흐름": `1. 사용자가 콘텐츠 같이보기 및 콘텐츠 상세에서 평점을 누른다.
2. 해당 콘텐츠의 리뷰 목록이 표시된다.
3. 리뷰 목록을 스크롤할 수 있다. (커서 페이지네이션)`,
        "비즈니스 로직": `1. 생성일 기준으로 내림차순 정렬되어 보여진다.
2. 리뷰 작성자 정보를 조인해서 가져온다.`,
        "예외·대안 흐름": `1. 서버 오류로 이미지가 깨지면 정적 이미지를 제공한다.` } },
    { id: "UC-R02", domain: "review", title: "리뷰 생성", shortLines: ["리뷰 생성"], actors: ["member", "admin"],
      code: ["review"], api: ["POST /api/reviews"], tables: ["reviews", "contents", "users"], state: "frame",
      notes: ["평점 집계는 contents에 있습니다. content의 port/in에 평점을 고치는 인터페이스를 새로 만들어 부릅니다.", "평균은 소수 둘째 자리까지 저장하고(contents.average_rating), 화면은 첫째 자리까지 보여 줍니다."],
      diffs: [{ said: "비즈니스 로직 1: 평점은 정수 1~5", repo: "DB는 0.0~5.0을 소수 첫째 자리까지 받습니다. 화면은 별 1~5개를 정수로 보냅니다. 정수만 받으려면 서버에서 막아야 합니다.", src: ["src/main/resources/db/migration/V20261223_0900__init.sql", "ck_reviews_rating"] }],
      sections: {
        "기본 흐름": `1. 사용자가 콘텐츠 같이보기 및 콘텐츠 상세에서 평점을 누른다.
2. 평점과 리뷰 내용을 입력하고 등록한다.
3. 리뷰가 등록되고 리뷰 목록에 표시된다.`,
        "비즈니스 로직": `1. 평점은 정수값으로 1~5값을 고정으로 넣어야 하고 리뷰 내용은 없으면 안 된다.
2. 리뷰는 콘텐츠마다 1개만 작성할 수 있다. (회원과 콘텐츠의 조합)
3. 콘텐츠의 리뷰 수(review_count)와 평점 합계(rating_sum)가 반영된다.

- 리뷰 평균은 소수점 둘째 자리를 반올림하여 반영한다.`,
        "예외·대안 흐름": `2a. 콘텐츠가 존재하지 않는 경우: 404를 응답한다.
2b. 평점이 1 미만 5 초과이면 400을 응답한다.
2c. 같은 콘텐츠에 이미 리뷰를 쓴 경우: 400을 응답한다.` } },
    { id: "UC-R03", domain: "review", title: "리뷰 삭제", shortLines: ["리뷰 삭제"], actors: ["member", "admin"],
      code: ["review"], api: ["DELETE /api/reviews/{reviewId}"], tables: ["reviews", "contents"], state: "frame",
      question: "관리자가 다른 회원의 리뷰도 지울 수 있는가? 여기서는 본인만 지울 수 있다고 하고, UC-B03은 관리자가 지운다고 한다.",
      known: "화면은 리뷰를 쓴 사람에게만 삭제 버튼을 보여 줍니다.",
      sections: {
        "기본 흐름": `1. 사용자는 리뷰 목록에서 자기 댓글에 대한 옵션을 누른다.
2. 삭제 버튼을 누르면 리뷰가 삭제된다.`,
        "비즈니스 로직": `1. 사용자가 작성한 리뷰인지 검증한다.
2. 콘텐츠의 리뷰 수(review_count)와 평점 합계(rating_sum)가 반영된다.
3. 리뷰 삭제는 자기 자신만 가능하다.`,
        "예외·대안 흐름": `2a. 리뷰가 존재하지 않는 경우: 404를 응답한다.
2b. 리뷰 작성자가 다를 경우: 403을 응답한다.` } },
    { id: "UC-R04", domain: "review", title: "리뷰 수정", shortLines: ["리뷰 수정"], actors: ["member", "admin"],
      code: ["review"], api: ["PATCH /api/reviews/{reviewId}"], tables: ["reviews", "contents", "users"], state: "frame",
      notes: ["API 명세에서 text와 rating은 둘 다 선택값입니다."],
      diffs: [{ said: "비즈니스 로직 2: 평점은 정수 1~5", repo: "UC-R02와 같습니다. DB는 0.0~5.0을 소수 첫째 자리까지 받습니다.", src: ["src/main/resources/db/migration/V20261223_0900__init.sql", "ck_reviews_rating"] }],
      sections: {
        "기본 흐름": `1. 사용자는 리뷰 목록에서 자기 댓글에 대한 옵션을 누른다.
2. 수정 버튼을 누른다.
3. 평점과 리뷰 내용을 수정한다.`,
        "비즈니스 로직": `1. 사용자가 작성한 리뷰인지 검증한다.
2. 평점은 정수값으로 1~5값을 고정으로 넣어야 하고 리뷰 내용은 없으면 안 된다.
3. 콘텐츠의 평점 합계(rating_sum)와 평균이 반영된다.

- 리뷰 평균은 소수점 둘째 자리를 반올림하여 반영한다.`,
        "예외·대안 흐름": `2a. 리뷰가 존재하지 않는 경우: 404를 응답한다.
2b. 리뷰 작성자가 다를 경우: 403을 응답한다.` } },

    /* ---------- 플레이리스트 ---------- */
    { id: "UC-P01", domain: "playlist", title: "플레이리스트 조회", shortLines: ["플레이리스트 조회"], actors: ["member", "admin"],
      code: ["playlist"], api: ["GET /api/playlists | 검색 keywordLike, ownerIdEqual, subscriberIdEqual. 정렬 updatedAt, subscribeCount"], tables: ["playlists", "playlist_contents", "subscriptions", "contents", "content_tags", "users"], state: "frame",
      sections: {
        "기본 흐름": `1. 사용자가 플레이리스트 메뉴를 클릭한다.
2. 사용자가 정렬 기준을 선택하거나 검색어를 입력하면 그 값을 기준으로 정렬되어 보여진다.
3. 스크롤하면 다음 페이지를 이어서 조회한다.`,
        "비즈니스 로직": `1. 플레이리스트 전체 조회 (limit, sortBy, sortDirection, keywordLike)
2. 프로필 소유자의 플레이리스트 조회 (limit, updatedAt, DESCENDING, ownerIdEqual)
3. 프로필의 구독 중인 플레이리스트 목록 (limit, updatedAt, DESCENDING, subscriberIdEqual)`,
        "비고": `플레이리스트 추가 버튼을 눌렀을 때 소유자의 플레이리스트 조회(2)가 발생한다.` } },
    { id: "UC-P02", domain: "playlist", title: "플레이리스트 단건 조회", shortLines: ["플레이리스트", "단건 조회"], actors: ["member", "admin"],
      code: ["playlist"], api: ["GET /api/playlists/{playlistId}"], tables: ["playlists", "playlist_contents", "subscriptions", "contents", "content_tags", "users"], state: "frame",
      notes: ["응답에는 내가 구독 중인지(subscribedByMe)와 구독자 수(subscriberCount)도 들어갑니다."],
      sections: {
        "기본 흐름": `1. 사용자가 목록에서 플레이리스트를 클릭한다.
2. 플레이리스트 소유자 정보와 플레이리스트 정보와 콘텐츠 목록을 확인할 수 있다.`,
        "비즈니스 로직": `1. 플레이리스트 ID를 통해 정보가 조회된다.
2. 플레이리스트 정보(소유자 정보, 콘텐츠 정보)를 조회한다.`,
        "예외·대안 흐름": `1a. 플레이리스트가 존재하지 않는 경우: 404를 응답한다.` } },
    { id: "UC-P03", domain: "playlist", title: "플레이리스트 생성", shortLines: ["플레이리스트 생성"], actors: ["member", "admin"],
      code: ["playlist"], api: ["POST /api/playlists"], tables: ["playlists", "users"], state: "frame",
      diffs: [{ said: "규칙: 제목 20글자, 설명 500글자까지", repo: "DB는 제목 100자까지 받고 설명은 길이 제한이 없습니다. 화면도 글자 수를 막지 않습니다. 서버 검증으로 지켜야 합니다.", src: ["src/main/resources/db/migration/V20261223_0900__init.sql", "playlists.title, playlists.description"] }],
      sections: {
        "기본 흐름": `1. 사용자가 콘텐츠를 클릭하여 상세 보기로 들어간다.
2. 플레이리스트에 추가를 클릭한다.
3-1. 새 플레이리스트를 클릭한다.
3-2. 제목과 설명을 입력한다.
3-3. 새로 생성된 플레이리스트에 콘텐츠가 추가된다.`,
        "비즈니스 로직": `1. 플레이리스트 제목은 중복이 가능하다.`,
        "사후조건·비즈니스 규칙": `1. 플레이리스트 제목은 20글자까지만 허용한다.
2. 플레이리스트 설명은 500글자까지만 허용한다.` } },
    { id: "UC-P04", domain: "playlist", title: "구독 (토글)", shortLines: ["구독 (토글)"], actors: ["member", "admin"],
      code: ["playlist"], api: ["POST /api/playlists/{playlistId}/subscription"], tables: ["subscriptions", "playlists"], state: "frame",
      notes: ["구독 이벤트 레코드는 아직 없습니다. playlist에는 PlaylistCreatedEvent만 있습니다.", "같은 플레이리스트를 두 번 구독하면 DB가 막습니다(uq_subscriptions_user_playlist).", "구독자 수는 playlists.subscriber_count에 따로 저장합니다."],
      sections: {
        "기본 흐름": `1. 사용자가 플레이리스트를 클릭하여 상세 화면으로 들어간다.
2. 구독을 클릭한다.
3. 구독이 완료되고 구독 중으로 버튼이 바뀐다.`,
        "비즈니스 로직": `1. 자신이 소유한 플레이리스트가 아닌지 확인한다.
2. 구독 정보(구독자, 플레이리스트)를 저장한다.
3. 구독 이벤트를 발행한다. 알림은 notification이 받아서 만든다.`,
        "예외·대안 흐름": `1a. 자신의 플레이리스트를 구독하려는 경우: 400을 응답한다.
2a. 플레이리스트가 존재하지 않는 경우: 404를 응답한다.` } },
    { id: "UC-P05", domain: "playlist", title: "구독 취소 (토글)", shortLines: ["구독 취소 (토글)"], actors: ["member", "admin"],
      code: ["playlist"], api: ["DELETE /api/playlists/{playlistId}/subscription"], tables: ["subscriptions", "playlists"], state: "frame",
      sections: {
        "기본 흐름": `1. 사용자가 플레이리스트를 클릭하여 상세 화면으로 들어간다.
2. 구독 중을 클릭한다.
3. 구독이 취소되고 버튼이 구독으로 바뀐다.`,
        "비즈니스 로직": `1. 플레이리스트 구독 정보가 존재하는지 확인한다.
2. 구독 정보를 삭제한다.`,
        "예외·대안 흐름": `1a. 구독 정보가 존재하지 않는 경우: 404를 응답한다.` } },
    { id: "UC-P06", domain: "playlist", title: "플레이리스트 삭제", shortLines: ["플레이리스트 삭제"], actors: ["member", "admin"],
      code: ["playlist"], api: ["DELETE /api/playlists/{playlistId}"], tables: ["playlists", "subscriptions", "playlist_contents"], state: "frame",
      question: "관리자가 다른 회원의 플레이리스트도 지울 수 있는가? 여기서는 소유자 본인만 지울 수 있다고 하고, UC-B03은 관리자가 지운다고 한다.",
      known: "화면은 플레이리스트를 만든 사람에게만 삭제 버튼을 보여 줍니다.",
      notes: ["플레이리스트를 지우면 DB가 구독 정보와 담긴 기록을 함께 지웁니다(ON DELETE CASCADE)."],
      sections: {
        "기본 흐름": `1. 사용자가 플레이리스트를 클릭하여 상세 화면으로 들어간다.
2. 삭제를 클릭한다.
3. 플레이리스트가 삭제되고 목록 화면으로 이동한다.`,
        "비즈니스 로직": `1. 소유자 본인인지 확인한다.
2. 플레이리스트의 구독 정보(subscriptions)를 삭제한다.
3. 플레이리스트에 담긴 콘텐츠 연결 정보(playlist_contents)를 삭제한다.
4. 플레이리스트를 삭제한다.`,
        "예외·대안 흐름": `1a. 소유자 본인이 아닌 경우: 403을 응답한다.
2a. 플레이리스트가 존재하지 않는 경우: 404를 응답한다.` } },
    { id: "UC-P07", domain: "playlist", title: "플레이리스트 수정", shortLines: ["플레이리스트 수정"], actors: ["member", "admin"],
      code: ["playlist"], api: ["PATCH /api/playlists/{playlistId}"], tables: ["playlists", "playlist_contents", "subscriptions", "contents", "content_tags", "users"], state: "frame",
      notes: ["API 명세에서 title과 description은 둘 다 선택값입니다."],
      sections: {
        "기본 흐름": `1. 사용자가 플레이리스트를 클릭하여 상세 화면으로 들어간다.
2. 수정을 클릭하고 제목과 설명을 변경한다.
3. 변경된 플레이리스트 정보가 표시된다.`,
        "비즈니스 로직": `1. 소유자 본인인지 확인한다.`,
        "예외·대안 흐름": `1a. 소유자 본인이 아닌 경우: 403을 응답한다.
1b. 플레이리스트가 존재하지 않는 경우: 404를 응답한다.
2a. 제목 또는 설명이 비어 있거나 공백만 있는 경우: 400을 응답한다.` } },
    { id: "UC-P08", domain: "playlist", title: "플레이리스트 콘텐츠 추가", shortLines: ["플레이리스트", "콘텐츠 추가"], actors: ["member", "admin"],
      code: ["playlist"], api: ["POST /api/playlists/{playlistId}/contents/{contentId}"], tables: ["playlist_contents", "playlists"], state: "frame",
      notes: ["콘텐츠 추가 이벤트 레코드는 아직 없습니다.", "같은 콘텐츠는 DB가 두 번 담지 못하게 막습니다(uq_playlist_contents_playlist_content)."],
      sections: {
        "기본 흐름": `1. 사용자가 콘텐츠를 클릭하여 상세 화면으로 들어간다.
2. 플레이리스트에 추가를 클릭한다.
3. 추가할 플레이리스트를 선택한다.
4. 선택한 플레이리스트에 콘텐츠가 추가된다.`,
        "비즈니스 로직": `1. 로그인 사용자가 소유한 플레이리스트 목록을 조회한다.
2. 플레이리스트와 콘텐츠의 연결 정보(playlist_contents)를 저장한다.`,
        "예외·대안 흐름": `1a. 소유자 본인이 아닌 경우: 403을 응답한다.
2a. 이미 담긴 콘텐츠인 경우: 409를 응답한다.`,
        "비고": `플레이리스트 추가 버튼을 눌렀을 때 소유자의 플레이리스트 조회(2)가 발생한다.` } },
    { id: "UC-P09", domain: "playlist", title: "플레이리스트 콘텐츠 삭제", shortLines: ["플레이리스트", "콘텐츠 삭제"], actors: ["member", "admin"],
      code: ["playlist"], api: ["DELETE /api/playlists/{playlistId}/contents/{contentId}"], tables: ["playlist_contents", "playlists"], state: "frame",
      sections: {
        "기본 흐름": `1. 사용자가 자신의 플레이리스트를 클릭하여 상세 화면으로 들어간다.
2. 담긴 콘텐츠에서 x 표시를 클릭한다.
3. 플레이리스트에서 콘텐츠가 제거된다.`,
        "비즈니스 로직": `1. 소유자 본인인지 확인한다.
2. 플레이리스트에 담긴 콘텐츠인지 확인한다.
3. 플레이리스트와 콘텐츠의 연결 정보(playlist_contents)를 삭제한다.`,
        "예외·대안 흐름": `1a. 소유자 본인이 아닌 경우: 403을 응답한다.
2a. 플레이리스트가 존재하지 않는 경우: 404를 응답한다.
2b. 플레이리스트에 담겨 있지 않은 콘텐츠인 경우: 404를 응답한다.` } },

    /* ---------- 대화와 메시지 ---------- */
    { id: "UC-D01", domain: "conversation", title: "메시지 목록 조회 (전체 대화방 목록)", shortLines: ["메시지 목록 조회", "(전체 대화방 목록)"], actors: ["member", "admin"],
      code: ["conversation"], api: ["GET /api/conversations | 검색 keywordLike. 정렬 createdAt"], tables: ["conversations", "user_conversations", "direct_messages", "users"], state: "frame",
      sections: {
        "기본 흐름": `1. 메시지를 클릭한다.
2. 대화방 목록들을 표시한다. (커서 페이지네이션)`,
        "비즈니스 로직": `1. 본인이 참여한 대화방 목록들만 뜬다.
2. keyword 및 대화방 생성 순으로 목록들을 표시한다.
3. 읽지 않은 내용들이 있어도 최상단으로 옮기진 않는다.
4. 읽음 여부(hasUnread)와 상대 정보(with) 및 마지막 내용(lastestMessage)을 포함해서 반환한다.`,
        "예외·대안 흐름": `1a. 해당 대화방의 관계자가 아닌 경우: 403을 응답한다.` } },
    { id: "UC-D02", domain: "conversation", title: "메시지방 생성", shortLines: ["메시지방 생성"], actors: ["member", "admin"],
      code: ["conversation"], api: ["POST /api/conversations"], tables: ["conversations", "user_conversations", "users"], state: "frame",
      notes: ["같은 두 사람의 방은 DB가 하나만 허용합니다(uq_conversations_pair_key).", "lastestMessage는 API 명세의 철자 그대로입니다. 고치면 화면이 읽지 못합니다."],
      diffs: [{ said: "예외 3a: 메시지 500자 초과는 400", repo: "방을 만드는 요청에는 상대 ID(withUserId)만 있어 검사할 메시지가 없습니다. 그래서 이 규칙은 메시지를 보내는 UC-D08로 옮겼습니다.", src: ["src/test/resources/contract/openapi.json", "ConversationCreateRequest"] }],
      sections: {
        "기본 흐름": `1. 사용자가 상대방의 프로필에서 메시지 보내기를 클릭한다.
2. 기존 대화방이 없으면 대화방이 생성된다.
3. 생성된 대화방으로 이동한다.`,
        "비즈니스 로직": `1. 이미 생성된 대화방인지 확인한다.
2. 대화방을 생성하고, 나와 상대방을 참여자로 저장한다.
3. 상대방 정보와 lastestMessage(null)를 담아 응답한다.`,
        "비고": `추가 과제: 밴한 사람에게 메시지를 못 보내도록 한다.
화면은 lastestMessage를 목록에 보여 주고, 대화방에 들어갈 때 그 ID로 읽음 처리를 한다.` } },
    { id: "UC-D03", domain: "conversation", title: "메시지 읽음 처리", shortLines: ["메시지 읽음 처리"], actors: ["member", "admin"],
      code: ["conversation"], api: ["POST /api/conversations/{conversationId}/direct-messages/{directMessageId}/read"], tables: ["user_conversations", "conversations"], state: "frame",
      notes: ["최신 메시지를 읽었을 때만 읽음으로 바꿉니다(user_conversations.has_unread의 설명)."],
      sections: {
        "기본 흐름": `1. 읽지 않은 메시지가 있으면 대화방에 붉은 원이 표시된다.
2. 사용자가 대화방을 클릭하여 들어간다.
3. 메시지가 읽음 처리되고 붉은 원이 사라진다.`,
        "비즈니스 로직": `1. 새로운 메시지가 오면 받는 사람의 대화방 정보를 읽지 않음(has_unread = true)으로 표기한다.
2. 사용자가 대화방을 클릭하면 대화방 참여자인지 확인한다.
3. 로그인 사용자의 대화방 정보를 읽음(has_unread = false)으로 변경한다.` } },
    { id: "UC-D04", domain: "conversation", title: "대화방 정보 조회", shortLines: ["대화방 정보 조회"], actors: ["member", "admin"],
      code: ["conversation"], api: ["GET /api/conversations/{conversationId}"], tables: ["conversations", "user_conversations", "direct_messages", "users"], state: "frame",
      notes: ["화면은 마지막 메시지(lastestMessage)가 있을 때만 읽음 처리(UC-D03)를 부릅니다. 새 방에서는 null이라 부르지 않습니다."],
      sections: {
        "기본 흐름": `1. 사용자가 메시지 탭에서 특정 대화방을 클릭한다.
2. 해당 대화방의 상대방 정보와 메시지 목록이 표시된다.
3. 위로 스크롤하면 이전 메시지가 이어서 표시된다.`,
        "비즈니스 로직": `1. 대화방이 열리면 대화 세션이 시작된다.
2. 대화 상대 유저의 프로필 정보(with)를 채운다. (lastestMessage, hasUnread도 함께 반환한다)` } },
    { id: "UC-D05", domain: "conversation", title: "메시지 목록 조회 (대화방 내부)", shortLines: ["메시지 목록 조회", "(대화방 내부)"], actors: ["member", "admin"],
      code: ["conversation"], api: ["GET /api/conversations/{conversationId}/direct-messages | 정렬 createdAt"], tables: ["direct_messages", "user_conversations", "users"], state: "frame",
      sections: {
        "기본 흐름": `1. 사용자가 메시지 탭에서 특정 대화방을 클릭한다.
2. 해당 대화방의 모든 메시지 목록들이 나온다. (커서 페이지네이션)`,
        "비즈니스 로직": `1. 대화방 참여자인지 확인한다.
2. 대화방의 메시지를 최신순으로 페이지 단위로 조회한다. (커서 페이지네이션)
3. 메시지마다 보낸 사람(sender)과 받는 사람(receiver) 정보를 함께 응답한다.` } },
    { id: "UC-D06", domain: "conversation", title: "DM 알림 발행 (SSE)", shortLines: ["DM 알림 발행 (SSE)"], actors: ["member", "admin"], externals: ["realtime"],
      code: ["conversation", "conversation/domain/DirectMessageCreatedEvent.java", "sse/adapter/in/event/SseEventListener.java", "sse/application/service/SseService.java"], api: ["GET /api/sse | 이벤트 이름 direct-messages"], tables: ["direct_messages", "user_conversations", "users"], state: "frame",
      question: "대화방을 보고 있는 수신자에게 SSE를 보내지 않을 때 알림 저장도 생략하는가?",
      known: "conversation이 DirectMessageCreatedEvent를 발행하면 sse가 바로 받아 보냅니다(docs/architecture.md). 이때 notifications에도 저장할지는 저장소에 적혀 있지 않습니다.",
      notes: ["DirectMessageCreatedEvent에는 아직 이벤트 ID와 시각만 있습니다. 보낸 사람과 내용을 담을 필드가 필요합니다."],
      sections: {
        "기본 흐름": `1. 사용자가 상대방에게 메시지를 보낸다.
2. 상대방에게 새 메시지 알림이 전송된다.
3. 상대방 화면에 알림이 표시된다.`,
        "비즈니스 로직": `1. 메시지가 저장되면 받는 사람을 확인한다.
2. 받는 사람이 해당 대화방을 보고 있는지 확인한다.
3. 보고 있지 않으면 보낸 사람과 메시지 내용을 담아 SSE로 알림을 보낸다.` } },
    { id: "UC-D07", domain: "conversation", title: "특정 사용자와의 메시지 조회", shortLines: ["특정 사용자와의", "메시지 조회"], actors: ["member", "admin"],
      code: ["conversation"], api: ["GET /api/conversations/with | userId"], tables: ["conversations", "user_conversations", "direct_messages", "users"], state: "frame",
      sections: {
        "기본 흐름": `1. 사용자가 상대방의 프로필에서 메시지 보내기를 클릭한다.
2. 상대방과의 기존 대화방이 있는지 확인한다.
3. 기존 대화방으로 이동한다.`,
        "비즈니스 로직": `1. 로그인 사용자와 상대방이 함께 속한 대화방이 있는지 확인한다.
2. 대화방이 있으면 대화방 정보를 응답한다.`,
        "예외·대안 흐름": `2a. 상대방이 존재하지 않는 경우: 404를 응답한다.
2b. 대화방이 없는 경우: 404를 응답하고, 메시지방 생성(UC-D02)을 진행한다.` } },
    { id: "UC-D08", domain: "conversation", title: "WebSocket (실시간 메시지)", shortLines: ["WebSocket", "(실시간 메시지)"], actors: ["member", "admin"], externals: ["realtime"],
      code: ["conversation"], web: ["/ws", "/pub/conversations/{conversationId}/direct-messages", "/sub/conversations/{conversationId}/direct-messages"], tables: ["direct_messages", "conversations", "user_conversations", "users"], state: "none",
      question: "메시지가 500자를 넘으면 보낸 사람에게 어떻게 알리는가?",
      known: "DB(direct_messages.content)와 화면은 길이를 제한하지 않습니다. WebSocket으로 보내므로 400 같은 응답 코드가 없고, 화면에도 오류를 받아 보여 주는 곳이 없습니다.",
      notes: ["화면은 SockJS로 /ws에 연결하고 STOMP로 주고받습니다. WebSocket 라이브러리는 아직 build.gradle에 없습니다."],
      sections: {
        "기본 흐름": `1. 사용자가 대화방에서 메시지를 입력하고 전송한다.
2. 나와 상대방의 대화방에 메시지가 실시간으로 표시된다.`,
        "예외·대안 흐름": `1a. 메시지 길이 제한 500자 초과 시: 받지 않는다. (UC-D02에서 옮김. 알리는 방법은 확인 필요)` } },

    /* ---------- 알림 ---------- */
    { id: "UC-N01", domain: "notification", title: "로그인한 사용자 알림 조회", shortLines: ["로그인한 사용자", "알림 조회"], actors: ["member", "admin"],
      code: ["notification"], api: ["GET /api/notifications | 정렬 createdAt"], tables: ["notifications"], state: "frame",
      sections: {
        "기본 흐름": `1. 사용자가 종 아이콘을 클릭하여 알림 팝업창을 연다.
2. 나에게 온 알림 목록이 최신순으로 표시된다.
3. 스크롤하면 다음 알림이 이어서 표시된다.`,
        "비즈니스 로직": `1. 로그인 사용자가 받은 알림을 생성일 기준 내림차순(최신순)으로 조회한다.
2. 생성일과 알림 ID를 기준으로 다음 알림을 이어서 조회한다. (커서 페이지네이션)`,
        "예외·대안 흐름": `2a. 받은 알림이 없는 경우: 빈 목록을 응답한다.` } },
    { id: "UC-N02", domain: "notification", title: "알림 읽음 처리", shortLines: ["알림 읽음 처리"], actors: ["member", "admin"],
      code: ["notification"], api: ["DELETE /api/notifications/{notificationId}"], tables: ["notifications"], state: "frame",
      notes: ["읽음 상태를 저장하는 컬럼은 없습니다. 읽으면 행을 지웁니다."],
      sections: {
        "기본 흐름": `1. 사용자가 알림 팝업창에서 알림을 클릭한다.
2. 알림이 읽음 처리되고 목록에서 사라진다.`,
        "비즈니스 로직": `1. 본인이 받은 알림인지 확인한다.
2. 알림을 삭제한다.`,
        "예외·대안 흐름": `1a. 알림이 존재하지 않는 경우: 404를 응답한다.
1b. 본인이 받은 알림이 아닌 경우: 403을 응답한다.` } },
    { id: "UC-N03", domain: "notification", title: "알림 전송 (SSE)", shortLines: ["알림 전송 (SSE)"], actors: ["member", "admin"], externals: ["realtime"],
      code: ["notification/adapter/in/event/NotificationEventListener.java", "notification/application/service/NotificationService.java", "sse/adapter/in/web/SseController.java", "sse/adapter/in/event/SseEventListener.java", "sse/application/service/SseService.java"],
      api: ["GET /api/sse | 이벤트 이름 notifications"], tables: ["notifications", "subscriptions", "follows"], state: "frame",
      question: "대화방을 보고 있는 수신자에게 SSE를 보내지 않을 때 알림 저장도 생략하는가? (UC-D06 연계)",
      known: "conversation이 DirectMessageCreatedEvent를 발행하면 sse가 바로 받아 보냅니다(docs/architecture.md). 이때 notifications에도 저장할지는 저장소에 적혀 있지 않습니다.",
      notes: ["커밋 뒤에 실행되는 리스너에서 저장하려면 부르는 메서드에 REQUIRES_NEW 트랜잭션이 필요합니다.", "여섯 가지 알림 중 이벤트 레코드가 있는 것은 팔로우와 DM 수신입니다. ReviewCreatedEvent처럼 다른 도메인의 레코드도 있지만, 알림에 쓰기로 정한 것은 아닙니다."],
      sections: {
        "기본 흐름": `1. 팔로우, DM ... 알림이 필요한 일이 발생한다.
2. 받는 사람의 화면에 알림이 실시간으로 표시된다.`,
        "비즈니스 로직": `1. 알림 종류에 따라 받는 사람을 정한다.
2. 받는 사람마다 알림을 저장한다.
3. NotificationCreatedEvent를 발행하고, sse가 접속 중인 사람에게 SSE로 알림을 전송한다.`,
        "사후조건·비즈니스 규칙": `알림 종류와 받는 사람은 다음과 같다.
- 권한 변경: 권한이 변경된 사용자
- 내 플레이리스트 구독: 플레이리스트 소유자
- 구독 중인 플레이리스트에 콘텐츠 추가: 해당 플레이리스트의 구독자 전체
- 팔로우한 사용자의 주요 활동: 활동한 사용자의 팔로워 전체
- 팔로우: 팔로우 대상
- DM 수신: 메시지를 받는 사람
알림 발행에 실패해도 원래 작업은 취소되지 않는다.` } },

    /* ---------- 시청 세션 ---------- */
    { id: "UC-S01", domain: "watchsession", title: "특정 사용자의 시청 세션 조회 (프로필 안에서 확인)", shortLines: ["특정 사용자 시청 세션", "(프로필 내 확인)"], actors: ["member", "admin"],
      code: ["watchsession"], api: ["GET /api/users/{watcherId}/watching-sessions"], tables: ["watch_sessions", "contents", "content_tags", "users"], state: "frame",
      notes: ["API 명세에는 성공 응답이 200만 있습니다. 시청 중이 아닐 때 204로 답하기로 해서 계약 검사에서 빼 두었습니다(ApiContract.EXCLUDED)."],
      sections: {
        "기본 흐름": `1. 사용자가 특정 사용자의 프로필 화면으로 들어간다.
2. 특정 사용자가 현재 시청 중이라면 콘텐츠 타이틀을 보여준다.`,
        "비즈니스 로직": `1. 특정 사용자의 현재 시청 세션을 조회한다.
2. 시청 중이면 시청 중인 콘텐츠 정보를 함께 응답한다.`,
        "예외·대안 흐름": `1a. 사용자가 존재하지 않는 경우: 404를 응답한다.
2a. 시청 중이 아닌 경우: 204를 응답하고, 화면에 콘텐츠 타이틀을 표시하지 않는다.`,
        "사후조건·비즈니스 규칙": `시청 세션은 watch_sessions 테이블에 회원마다 한 행만 저장한다.` } },
    { id: "UC-S02", domain: "watchsession", title: "특정 콘텐츠의 시청 세션 목록 조회 (콘텐츠 같이보기)", shortLines: ["특정 콘텐츠 시청 세션", "(콘텐츠 같이보기)"], actors: ["member", "admin"],
      code: ["watchsession"], api: ["GET /api/contents/{contentId}/watching-sessions | 검색 watcherNameLike. 정렬 createdAt"], tables: ["watch_sessions", "contents", "content_tags", "users"], state: "frame",
      notes: ["지금 보는 사람 수는 contents.watcher_count에도 저장합니다. 입장하거나 퇴장할 때마다 반영합니다."],
      sections: {
        "기본 흐름": `1. 사용자가 콘텐츠 같이보기 화면으로 들어간다.
2. 현재 같이 보고 있는 시청자 수와 시청자 목록이 표시된다.
3. 스크롤하면 다음 시청자가 이어서 표시된다.`,
        "비즈니스 로직": `1. 해당 콘텐츠의 현재 시청 세션 목록을 조회한다. (커서 페이지네이션)
2. 시청자 정보(이름, 프로필 이미지)와 콘텐츠 정보, 전체 시청자 수(totalCount)를 함께 응답한다.`,
        "예외·대안 흐름": `1a. 콘텐츠가 존재하지 않는 경우: 404를 응답한다.
1b. 다음 시청자가 없는 경우: 더 이상 조회하지 않는다.
2b. 시청 중인 사용자가 없는 경우: 빈 목록과 시청자 수 0을 응답한다.` } },
  ],
};

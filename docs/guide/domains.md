---
title: 도메인 한눈에 보기
---
# 도메인 한눈에 보기

기능은 도메인 9개로 나뉘고, 테이블마다 주인 도메인이 하나씩 있습니다. 내 테이블은 내가 직접 다루고, 남의 테이블은 그 도메인에 부탁합니다.
{: .lead}

| 도메인 | 맡는 일 | 테이블 |
| --- | --- | --- |
| `user` | 회원가입, 회원 조회, 권한과 잠금, 비밀번호 변경 | `users` |
| `auth` | 로그인, 로그아웃, 토큰, 임시 비밀번호 | `auth_sessions`, `history_sessions` |
| `content` | 콘텐츠, 태그, 평점 합계와 시청자 수 | `contents`, `content_tags` |
| `review` | 평점과 리뷰 글 | `reviews` |
| `playlist` | 플레이리스트, 담긴 콘텐츠, 구독 | `playlists`, `playlist_contents`, `subscriptions` |
| `follow` | 팔로우와 팔로워 수 | `follows` |
| `conversation` | 1:1 대화방과 메시지 | `conversations`, `user_conversations`, `direct_messages` |
| `watchsession` | 지금 보고 있는 콘텐츠 | `watch_sessions` |
| `notification` | 알림 저장과 조회 | `notifications` |

기능마다 자세한 규칙은 [유즈케이스](../usecase/)에, 컬럼은 [ERD](../erd/)에 있습니다.

## 누가 누구를 부르나요

**위에서 아래로만 부릅니다.** 아래에서 위로 알릴 일은 이벤트로 보냅니다.

<style>
.dm { padding: 16px; border-radius: 12px; background: var(--bg); font-size: 14px; line-height: 1.5; }
.dm > div { padding: 12px 14px; border: 1px solid var(--line-2); border-radius: 10px; background: var(--surface); } .dm > div > span { display: block; margin-bottom: 8px; color: var(--ink-2); }
.dm ul, .prose .dm ul { display: flex; flex-wrap: wrap; gap: 8px; margin: 0; padding: 0; list-style: none; } .prose .dm li { margin: 0; padding: 4px 12px; border: 1px solid var(--line-2); border-radius: 8px; background: var(--ground); font: 700 14px/1.6 var(--mono); }
.dm p { display: flex; justify-content: space-between; gap: 12px; margin: 0; padding: 8px 14px; color: var(--ink-3); font-size: 13.5px; }
</style>
<figure class="shot">
<div class="dm">
<div><span>소식을 받아 알려 주는 곳</span><ul><li>sse</li><li>notification</li></ul></div>
<p><span>↓ 직접 부름</span><span>↑ 이벤트로 알림</span></p>
<div><span>기능을 맡은 도메인</span><ul><li>auth</li><li>review</li><li>playlist</li><li>follow</li><li>conversation</li><li>watchsession</li></ul></div>
<p><span>↓ 직접 부름</span><span>↑ 이벤트로 알림</span></p>
<div><span>여러 도메인이 찾는 곳</span><ul><li>content</li><li>user</li></ul></div>
</div>
<figcaption>그림: 유즈케이스를 기준으로 정리한 방향입니다. 실제로 부르는 코드는 아직 없습니다.</figcaption>
</figure>

`sse`는 도메인이 아니라 화면에 실시간으로 보내는 도구입니다. 테이블이 없습니다.

| 부르는 도메인 | `user`에서 | `content`에서 |
| --- | --- | --- |
| `review` | 작성자 이름 | 평점 합계 **고치기** |
| `playlist` | 소유자 이름 | 담긴 콘텐츠 정보 |
| `watchsession` | 시청자 이름 | 콘텐츠 정보, 시청자 수 **고치기** |
| `follow`, `conversation` | 상대방 정보 | |
| `auth` | 로그인할 회원 | |

`notification`은 알림을 받을 사람을 찾으려고 `playlist`의 구독자와 `follow`의 팔로워도 읽습니다.

읽거나 고치는 방법은 [포트와 어댑터](ports.html)에, 이벤트를 보내는 방법은 [공통 코드와 이벤트](common.html#이벤트로-알리기)에 있습니다.

## 자주 틀리는 것

| 이런 일이 생기면 | 이렇게 고칩니다 |
| --- | --- |
| `user`가 `auth`를 불렀더니 빌드가 실패한다 | `auth`가 이미 `user`를 부르므로 서로 물고 돕니다. 계정을 잠갔을 때 로그인을 끊는 일은 이벤트로 `auth`에 알립니다 |
| 다른 테이블이 필요해 그 Repository를 불렀더니 빌드가 실패한다 | 그 도메인의 `Reader`를 부릅니다 |

<details markdown="1">
<summary>주소와 도메인이 다른 API</summary>

주소만 보면 다른 도메인으로 착각하기 쉽습니다.

| 주소 | 맡는 도메인 |
| --- | --- |
| `POST /api/users` (회원가입) | `user`. `auth`가 아닙니다 |
| `GET /api/users/{watcherId}/watching-sessions` | `watchsession` |
| `GET /api/contents/{contentId}/watching-sessions` | `watchsession` |
</details>

<details markdown="1">
<summary>콘텐츠를 지우면 리뷰는 누가 지우나요?</summary>

DB가 함께 지웁니다. `content`가 다른 도메인에 부탁하지 않습니다. `contents`의 행을 지우면 그 콘텐츠의 태그, 리뷰, 플레이리스트에 담긴 기록, 시청 세션이 사라지도록 SQL에 `ON DELETE CASCADE`가 적혀 있습니다.
</details>

다음은 [패키지 구조와 계층 규칙](where.html)입니다.

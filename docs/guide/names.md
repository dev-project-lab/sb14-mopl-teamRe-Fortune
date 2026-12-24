---
title: 이름 짓기
---
# 이름 짓기

도메인 이름 뒤에 역할을 붙입니다. `Review`에 `Facade`를 붙여 `ReviewFacade`가 됩니다.
{: .lead}

| 역할 | 이름 |
| --- | --- |
| API 설명, 요청 받기 | `ReviewApi`, `ReviewController` |
| 흐름 조합, 규칙과 저장 | `ReviewFacade`, `ReviewService` |
| 다른 도메인에 여는 창구 | `ReviewReader`, `ReviewWriter` |
| 요청 값 | `ReviewCreateRequest`, `ReviewSearchRequest` |
| Facade와 Service가 받는 값 | `ReviewCreateCommand`, `ReviewSearchQuery` |
| 응답 값 | `ReviewDto` |
| 에러 코드, 이벤트 | `ReviewErrorCode`, `ReviewCreatedEvent` |

도메인마다 이 이름의 파일이 대부분 이미 있습니다. 새로 만들 때만 같은 방식으로 짓습니다.

## 빌드가 막는 이름

IntelliJ가 고쳐 주지 않으므로 직접 바꿉니다.

| 이렇게 바꿉니다 | 이유 |
| --- | --- |
| `UserProfileDTO` → `UserProfileDto` | 대문자는 두 개까지만 이어 씁니다 |
| `getUUID()` → `getUuid()` | 메서드 이름도 같습니다 |
| `DMController` → `DmController` | 다음 단어의 첫 글자까지 세면 대문자가 세 개입니다 |
| `이메일이_겹치면_실패()` → `duplicateEmailFails()` | 메서드는 영문으로 짓고, 한글 설명은 `@DisplayName`에 적습니다 |
| `int n` → `int count` | 두 글자부터 씁니다. `for`문의 `i`는 괜찮습니다 |

{% include shot.html src="img/names-fail.png" size="1280x618" alt="UserProfileDTO와 한글 메서드 이름이 Checkstyle에 걸린 터미널 출력" caption="실제로 실행한 출력입니다. 긴 경로는 ...로 줄였습니다." pins="39.9,47.2;50.4,76.7" %}

1. `UserProfileDTO.java`의 5번째 줄, 15번째 글자입니다. `list-uppercase-abbr`는 대문자를 길게 이었다는 뜻입니다.
2. `UserServiceTest.java`의 8번째 줄입니다. `method-lower-camelcase`는 메서드 이름이 영문 소문자로 시작하지 않는다는 뜻입니다.

## 팀이 정한 이름

빌드가 검사하지 않는 약속입니다. 리뷰할 때 봅니다.

- **조회 메서드:** 없으면 예외를 던지면 `getUser`, 없을 수도 있으면 `findUser`입니다. `findUser`는 `Optional`이나 빈 목록을 돌려줍니다.
- **이벤트:** 이미 일어난 일이므로 `FollowCreatedEvent`처럼 과거형으로 짓습니다.
- **Entity와 테이블:** Entity는 단수 `Playlist`, 테이블은 복수 `playlists`입니다.
- **컬럼:** 소문자와 밑줄을 씁니다. 다른 테이블을 가리키면 `_id`, 시각이면 `_at`으로 끝냅니다. 예: `followee_id`, `created_at`

FE와 주고받는 필드 이름은 어색해도 공식 명세를 그대로 따릅니다. 대화방의 `lastestMessage`가 그런 예입니다.

다음은 [포맷](format.html)입니다.

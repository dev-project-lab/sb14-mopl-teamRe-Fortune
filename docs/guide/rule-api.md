---
title: API 명세 맞추기
---
# API 명세 맞추기

주소, 필드 이름, 타입은 공식 명세를 그대로 따릅니다. 다르면 `build` 검사가 실패해 머지할 수 없습니다.
{: .lead}

FE와 약속한 명세는 [공식 Swagger](https://project.sb.sprint.learn.codeit.kr/sb/mopl/api/swagger-ui/index.html)에서 봅니다. 내 API를 펼쳐 주소, 필드 이름, 타입을 그대로 따라 씁니다. 거기서 직접 호출해 보려면 맨 위 `Servers`를 `localhost`가 아닌 주소로 바꿉니다. 빌드는 같은 내용을 담은 `src/test/resources/contract/openapi.json`과 비교합니다.

## 빌드가 막는 것

| 막히는 것 | 이렇게 |
| --- | --- |
| 명세에 없는 주소, 빠지거나 이름이 다른 필드 | 어색해도 명세의 이름을 그대로 씁니다. 예: `lastestMessage` |
| 다른 타입, 명세에 없는 성공 상태 코드 | 명세에 적힌 것으로 바꿉니다 |
| 선택 값을 필수로 받음 | 그 값에서 `@NotNull`이나 `@NotBlank`를 뺍니다 |

응답에 필드를 더 넣는 것은 막지 않습니다.

## 명세와 다르게 만드는 API 2개

명세가 실제 FE와 달라 빌드도 비교하지 않으니 테스트를 직접 씁니다.

| API | 명세와 다른 점 |
| --- | --- |
| 콘텐츠 수정 `PATCH /api/contents/{contentId}` | JSON이 아니라 `multipart/form-data`로 받습니다 |
| 시청 세션 조회 `GET /api/users/{watcherId}/watching-sessions` | 시청 중이 아니면 `204`로 답합니다 |

## 만들다가 막히면

| 하려는 일 | 볼 글 |
| --- | --- |
| Controller와 요청 값을 코드로 보기 | [API 만들기](api.html) |
| 규칙 확인하고 예외 던지기 | [Service와 예외 처리](logic.html) |
| Entity를 응답으로 바꾸기 | [Mapper](mapper.html) |

다음은 [DB 스키마 변경](rule-db.html)입니다.

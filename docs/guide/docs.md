---
title: 개발 문서
---
# 개발 문서 쓰기

코드만 봐서는 알 수 없는 이유와 약속을 남깁니다. 쓰는 곳은 이슈, PR, ADR 세 곳이고 모두 양식이 있습니다.
{: .lead}

## 언제 무엇을 쓰나요

| 이럴 때 | 쓰는 곳 | 적는 것 |
| --- | --- | --- |
| 작업을 시작할 때 | [이슈](#이슈) | 왜 하는지, 할 일, 완료 조건 |
| 고민 끝에 방법을 골랐을 때 | [ADR](#adr) | 비교한 방법과 고른 이유 |
| PR을 올릴 때 | [PR 본문](#pr-본문) | 달라진 동작과 직접 확인한 것 |

API 문서와 ERD는 따로 쓰지 않습니다. `UserApi` 같은 파일에 적은 설명은 Swagger에 나옵니다. 보는 방법은 [API 만들기](api.html)에 있습니다. SQL의 `COMMENT`는 [ERD](../erd/)에 나옵니다.

## 이슈

완료 조건은 **됐는지 안 됐는지 바로 확인할 수 있는 문장**으로 적습니다. 그대로 테스트의 `@DisplayName`으로 옮길 수 있으면 잘 쓴 것입니다.

| 확인하기 어려운 문장 | 확인할 수 있는 문장 |
| --- | --- |
| 리뷰 등록이 잘 된다 | 새 리뷰는 최신순 목록의 맨 위에 보인다 |
| 평점을 검증한다 | 평점이 1보다 작거나 5보다 크면 400을 응답한다 |
| 중복을 처리한다 | 같은 회원이 같은 콘텐츠에 리뷰를 또 쓰면 400을 응답한다 |

규칙은 [유즈케이스](../usecase/)에서 찾습니다. 이슈를 여는 방법은 [이슈와 브랜치](branch.html)에 있습니다.

## PR 본문

바뀐 파일 목록이 아니라 **달라진 동작**을 적습니다. 파일은 `Files changed` 탭에서 볼 수 있기 때문입니다.

{% include shot.html src="img/docs-pr.png" size="1268x1420" alt="관련 이슈, 왜 필요한가요, 바뀐 내용, 직접 확인한 것이 차례로 적힌 PR 본문" caption="실제 PR #15의 본문입니다." pins="28,17.6;22.5,33.8;29,67.2" %}

1. 지금 무엇이 불편한지와 무엇을 하려는지 적습니다.
2. 앱을 쓰거나 개발하는 사람에게 무엇이 달라지는지 적습니다.
3. 화면이나 실제 요청으로 직접 해 본 것만 적습니다. 빌드와 테스트가 통과했다는 말은 뺍니다.

| 칸 | 이렇게 적습니다 |
| --- | --- |
| 관련 이슈 | 다 끝났으면 `Closes #12`, 일이 남았으면 `Refs #12`, 이슈가 없으면 `없음` |
| 바뀐 내용 | 유즈케이스의 규칙이 달라졌으면 `규칙 변경 (R02): 전 → 후, 이유`도 적습니다. FE와 약속한 API가 달라졌을 때도 전과 후, 이유를 적습니다 |
| 테스트한 내용 | 규칙, 권한, 예외처럼 리뷰할 때 알아야 할 테스트만 7개 정도까지 고릅니다. 없으면 칸을 지웁니다 |
| 직접 확인한 것 | 없으면 `없음` |
| 리뷰할 때 봐 주세요 | 확신이 없는 곳, 머지한 뒤 팀원이 할 일을 적습니다 |

### 흐름도는 필요할 때만

여러 도메인, 외부 연동, 실시간, 인증이 들어간 PR에 붙이면 리뷰하기 쉽습니다. 아래는 [Service와 예외 처리](logic.html)에 있는 리뷰 등록 코드를 옮긴 것입니다. 이 글을 PR 본문에 그대로 붙이면 GitHub가 그림으로 바꿔 줍니다.

````md
```mermaid
sequenceDiagram
    actor FE
    participant C as ReviewController
    participant F as ReviewFacade
    participant U as UserReader
    participant R as ContentRatingUpdater
    participant S as ReviewService
    FE->>C: POST /api/reviews
    C->>F: create(command)
    F->>U: getSummary(userId)
    U-->>F: author
    F->>R: addRating(contentId, rating)
    F->>S: create(command, author)
    S-->>F: ReviewDto
    F-->>C: ReviewDto
    C-->>FE: 201
```
````
{: data-name="PR 본문"}

{% include shot.html src="img/docs-flow.png" size="2000x944" alt="FE의 요청이 ReviewController와 ReviewFacade를 거쳐 UserReader, ContentRatingUpdater, ReviewService를 차례로 부르는 흐름도" caption="위의 글을 Mermaid로 그린 모습입니다. 리뷰 등록은 아직 만들기 전이라 예시입니다." %}

실선은 부르는 것, 점선은 돌려주는 것입니다. 이름과 순서는 내 코드에서 그대로 옮깁니다.

## ADR

ADR은 **왜 이 방법을 골랐는지** 남기는 짧은 문서입니다. 세 가지에 모두 해당할 때만 씁니다.

1. 나중에 되돌리기 어렵다.
2. 이유를 모르는 사람이 코드를 보면 “왜 이렇게 했지?” 하고 의아해한다.
3. 쓸 만한 방법이 둘 이상 있었고, 비교해서 하나를 골랐다.

하나라도 아니면 PR 본문의 “바뀐 내용”에 한 줄로 적습니다. 양식과 번호 붙이는 법은 [ADR 쓰는 법](../adr/#write)에 있습니다.

## 저장소의 문서 고치기

`docs/`의 내용이 실제와 달라졌다면 아래 파일을 고쳐 PR을 올립니다. `develop`에 머지하면 이 사이트에 자동으로 반영됩니다.

| 달라진 것 | 고칠 파일 |
| --- | --- |
| 폴더 구조, 계층 규칙 | `docs/architecture.md` |
| ADR과 흐름도 양식 | `docs/design.md` |
| IntelliJ와 Checkstyle 설정 | `docs/checkstyle-local-setup.md` |
| 로그와 지표 도구 | `docs/monitoring-logging.md` |
| 머지 규칙, CI, 배포 | `docs/operations.md` |
| 이 개발 가이드 | `docs/guide/` |

저장소와 사이트는 누구나 볼 수 있습니다. 사람은 GitHub 아이디로 적고, 실명과 이메일, 비밀번호는 적지 않습니다.

<details markdown="1"><summary>개발 가이드에 새 글을 넣으려면</summary>

`docs/guide/`에 `.md` 파일을 만들고 맨 위에 제목을 적습니다.

```md
---
title: 새 글 제목
---
# 새 글 제목
```

그다음 `docs/_data/menu.yml`에 제목과 주소를 한 줄 추가하면 개발 가이드 메뉴에 나타납니다.

</details>

SQL, ADR, PR 본문은 Claude Code가 초안을 써 줄 수 있습니다. 다음은 [Claude 스킬](skills.html)입니다.

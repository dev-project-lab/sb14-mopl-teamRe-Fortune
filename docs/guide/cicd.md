---
title: CI/CD 흐름
---
# CI/CD는 이렇게 돌아갑니다

PR을 올리면 빌드와 테스트가 자동으로 돌고, 필수 검사를 통과해야 머지할 수 있습니다. 서버에 자동으로 배포하는 단계는 **아직 없습니다.**
{: .lead}

**CI**는 코드를 합칠 때마다 자동으로 검사하는 일이고, **CD**는 검사한 코드를 자동으로 내보내는 일입니다. 우리는 GitHub Actions로 합니다. 지금 자동으로 내보내는 것은 이 문서 사이트와 실행 파일(JAR)입니다.

## 전체 흐름

<style>
.prose .cd { margin-top: 14px; padding: 14px; border-radius: 12px; background: var(--bg); list-style: none; }
.prose .cd > li { position: relative; display: grid; grid-template-columns: 168px minmax(0, 1fr); gap: 6px 18px; margin: 0; padding: 14px 16px; border: 1px solid var(--line-2); border-radius: 10px; background: var(--surface); }
.prose .cd > li + li { margin-top: 24px; } .cd > li + li::before { content: ""; position: absolute; left: 26px; top: -19px; width: 7px; height: 7px; border: solid var(--ink-3); border-width: 0 2px 2px 0; transform: rotate(45deg); }
.cd h3 { display: flex; align-items: center; gap: 8px; } .prose .cd h3 { margin: 0; font-size: 16px; } .cd .at { margin: 2px 0 0; font-size: 13.5px; line-height: 1.5; color: var(--ink-3); }
.prose .cd ul { display: flex; flex-wrap: wrap; gap: 6px; margin: 0; padding: 0; list-style: none; } .prose .cd ul li { margin: 0; padding: 3px 10px; border: 1px solid var(--line-2); border-radius: 7px; font-size: 14px; line-height: 1.55; color: var(--ink-2); }
.prose .cd ul li.must { border-color: var(--new); color: var(--new); font-weight: 650; } .cd .then { margin: 8px 0 0; font-size: 14px; line-height: 1.55; color: var(--ink-2); } .prose .cd > li.no { border-style: dashed; background: none; }
.cd-key { display: flex; flex-wrap: wrap; gap: 4px 18px; font-size: 14px; color: var(--ink-3); } .cd-key span::before { content: ""; display: inline-block; width: 16px; height: 11px; margin-right: 7px; border: 1px solid var(--line-2); border-radius: 3px; } .cd-key span:first-child::before { border-color: var(--new); }
@media (max-width: 640px) { .prose .cd { padding: 10px; } .prose .cd > li { grid-template-columns: minmax(0, 1fr); padding: 12px; } }
</style>

<ol class="cd">
<li><div><h3><span class="z-no">1</span>커밋</h3><p class="at">내 컴퓨터</p></div><div><ul><li>코드 모양</li><li>커밋 메시지</li></ul><p class="then">틀리면 커밋이 취소됩니다.</p></div></li>
<li><div><h3><span class="z-no">2</span>develop으로 PR</h3><p class="at">push할 때마다 다시</p></div><div><ul><li class="must">build</li><li class="must">commit-lint</li><li class="must">branch-name-check</li><li>docs</li><li>adr-check</li><li>issue-notice</li><li>CodeRabbit 리뷰</li></ul><p class="then">최신 develop에서 필수 검사 세 개를 통과해야 머지할 수 있습니다.</p></div></li>
<li><div><h3><span class="z-no">3</span>develop에 머지</h3><p class="at">자동</p></div><div><ul><li>build 한 번 더</li><li>문서 사이트와 ERD 배포</li></ul><p class="then">이 사이트가 몇 분 안에 새 내용으로 바뀝니다.</p></div></li>
<li><div><h3><span class="z-no">4</span>main으로 PR</h3><p class="at">develop에서만</p></div><div><ul><li class="must">build</li><li class="must">main-only-from-develop</li></ul><p class="then">다른 브랜치에서 열면 막힙니다.</p></div></li>
<li><div><h3><span class="z-no">5</span>main에 머지</h3><p class="at">자동</p></div><div><ul><li>build 한 번 더</li><li>JAR 만들어 보관</li></ul><p class="then">실행 파일을 14일 동안 내려받을 수 있습니다.</p></div></li>
<li class="no"><div><h3><span class="z-no">6</span>서버 배포</h3><p class="at">아직 없음</p></div><div><p class="then" style="margin:0">배포할 서버와 방법을 정한 뒤 연결합니다. 정할 것은 <a href="../operations.html#배포-준비">저장소 운영</a>에 있습니다.</p></div></li>
</ol>

<p class="cd-key"><span>통과해야 머지되는 필수 검사</span><span>머지를 막지 않는 일</span></p>

## PR에서 도는 검사

| 검사 | 하는 일 |
| --- | --- |
| `build` | 앱을 빌드하고 테스트한 뒤 실제로 켜 봅니다 |
| `commit-lint` | PR에 든 [커밋 메시지](commit.html)를 모두 봅니다 |
| `branch-name-check` | [브랜치 이름](branch.html)을 봅니다 |
| `docs` | SQL로 [ERD](../erd/)를 그리고 이 사이트가 만들어지는지 봅니다 |
| `adr-check` | [ADR](../adr/) 문서의 빈칸과 번호를 봅니다 |
| `issue-notice` | PR을 처음 열 때 이슈가 연결되지 않았으면 댓글로 알려 줍니다 |
| `codecov/patch` | 새로 쓴 코드 중 테스트가 지나간 비율을 보여 줍니다 |
| CodeRabbit | AI가 코드에 의견을 남깁니다. 문서와 Draft PR은 보지 않습니다 |

`docs`는 실패해도 머지는 되지만, 그대로 머지하면 사이트가 새로 배포되지 않습니다. 고친 뒤 머지합니다.

## build 안에서 하는 일

가장 중요한 검사입니다. 보통 2분 안팎이 걸립니다.

1. **바뀐 파일을 봅니다.** 문서만 바뀌었으면 3번부터 건너뛰고 통과합니다.
2. **SQL과 ADR 번호를 봅니다.** `develop`으로 가는 PR에서 머지된 SQL을 고쳤거나, 새 SQL의 이름이나 순서가 틀렸거나, 이미 있는 테이블에 기본값 없는 NOT NULL 컬럼을 더했거나, ADR 번호가 겹치면 바로 실패합니다.
3. **빌드하고 테스트합니다.** 컴파일, 코드 모양, [계층 규칙](where.html), [API 명세](api.html), SQL과 Entity가 맞는지를 한꺼번에 봅니다.
4. **앱을 켜 봅니다.** DB와 Redis를 띄우고, 빌드한 JAR이 정상으로 켜지는지 봅니다.
5. **PR에 댓글을 답니다.** 테스트 결과와 커버리지를 알려 줍니다. 커버리지는 낮아도 막지 않습니다.

3번과 같은 검사를 PR 전에 내 컴퓨터에서 할 수 있습니다. Docker를 켜고 실행합니다.

```sh
./gradlew clean build
```

## 검사마다 정확히 막는 것

이름을 누르면 막는 것이 모두 나옵니다. 실패 화면에 보이는 이름과 문구를 그대로 적었습니다.

### build

<details markdown="1"><summary>코드 모양 (Checkstyle)</summary>

`src/main`과 `src/test`의 Java 파일을 모두 봅니다. 하나라도 어기면 실패합니다. 대부분은 [IntelliJ가 고쳐 줍니다](format.html).

| 묶음 | 막는 것 |
| --- | --- |
| 이름 | 길게 이은 대문자 `UserDTO` (`list-uppercase-abbr`)<br>대문자가 든 패키지 (`package-lowercase`)<br>소문자로 시작하는 클래스 (`class-interface-lower-camelcase`)<br>한글이 들었거나 대문자로 시작하는 메서드, 한 글자 메서드 (`method-lower-camelcase`)<br>한글이나 밑줄이 들었거나 대문자로 시작하는 변수 (`var-lower-camelcase`)<br>메서드 안의 한 글자 변수. `for`문의 `i`는 괜찮습니다 (`avoid-1-char-var`) |
| import | `import java.util.*` (`avoid-star-import`)<br>순서나 묶음 사이 빈 줄이 틀린 것 (`import-grouping`)<br>여러 줄로 나눈 package와 import (`1-line-package-import`) |
| 선언 | 한 파일에 바깥 클래스 두 개 (`1-top-level-class`)<br>`static public`처럼 뒤바뀐 순서 (`modifier-order`)<br>한 줄에 몰아 쓴 어노테이션 (`newline-after-annotation`)<br>한 줄에 문장 두 개 (`1-state-per-line`)<br>`int count, total;` (`1-var-per-declaration`)<br>`String args[]` (`array-square-after-type`)<br>`10l`. `10L`로 씁니다 (`long-value-suffix`)<br>`\n` 대신 쓴 `\u000a` (`special-escape`) |
| 중괄호 | 중괄호 없는 `if`, `for`, `while` (`need-braces`)<br>다음 줄에 쓴 여는 중괄호, 다른 코드와 붙은 닫는 중괄호 (`braces-knr-style`)<br>`}`와 다른 줄에 쓴 `else`, `catch`, `finally` (`sub-flow-after-brace`) |
| 줄 | 180자를 넘는 줄 (`line-length-180`)<br>줄 끝 빈칸 (`no-trailing-spaces`)<br>Windows 줄바꿈 CRLF (`newline-lf`)<br>줄바꿈 없이 끝나는 파일 (`NewlineAtEndOfFile`)<br>빈 줄 없이 붙은 메서드 (`blankline-between-methods`)<br>줄을 나눌 때 쉼표를 다음 줄로, 점이나 연산자를 앞줄 끝으로 보낸 것 (`line-wrapping-position`) |
| 들여쓰기 | 탭 문자 (`indentation-space`)<br>4칸 단위가 아닌 들여쓰기 (`Indentation`) |
| 빈칸 | 중괄호, 연산자, 콜론 앞뒤나 `if`, 쉼표 뒤에 빈칸이 없는 것 (`space-…`)<br>`save ()`, `! flag`, `( int)`처럼 필요 없는 빈칸 (`no-space-…`)<br>`List <String>` (`generic-whitespace`) |

</details>

<details markdown="1"><summary>계층 규칙 (ArchitectureTest)</summary>

[패키지 구조와 계층 규칙](where.html)에 나온 규칙입니다. 테스트 리포트에는 왼쪽 이름으로 나옵니다.

| 규칙 이름 | 막는 것 |
| --- | --- |
| `CONTROLLER_CALLS_FACADE_ONLY` | Controller가 Service를 직접 씀. `SseController`만 예외 |
| `FACADE_DOES_NOT_CALL_FACADE` | Facade가 다른 Facade를 씀 |
| `SERVICE_DOES_NOT_CALL_SERVICE` | Service가 다른 Service를 씀 |
| `SERVICE_STAYS_IN_ITS_DOMAIN` | 다른 도메인의 Service를 씀 |
| `REPOSITORY_STAYS_IN_ITS_DOMAIN` | 다른 도메인의 Repository를 씀 |
| `DOMAINS_ARE_FREE_OF_CYCLES` | `user → auth → user`처럼 도메인이 서로 물고 돔 |
| `COMMON_DOES_NOT_KNOW_DOMAINS` | `common`이 도메인 코드를 씀 |
| `SERVICE_DOES_NOT_RETURN_ENTITY` | Service가 Entity를 돌려줌. `List`나 `Optional`에 담아도 막음. `private` 메서드는 괜찮음 |
| `EVENT_DOES_NOT_HOLD_ENTITY` | 이벤트에 Entity를 담음 |
| `SERVICE_IS_READ_ONLY_BY_DEFAULT` | Repository를 쓰는 Service 클래스에 `@Transactional(readOnly = true)`가 없음 |

</details>

<details markdown="1"><summary>API 명세 (ApiContractTest)</summary>

만든 API를 [공식 명세](api.html)와 비교합니다. 아직 만들지 않은 API는 보지 않습니다.

| 막는 것 | 실패 문구 |
| --- | --- |
| 명세에 없는 주소나 메서드 | `공식 명세에 없는 주소입니다` |
| 빠지거나 이름이 다른 쿼리와 필드 | `빠졌습니다 (명세에 없는 이름: locked)` |
| 다른 타입 | `타입이 … 이어야 하는데 … 입니다` |
| 문자열의 다른 형식. 예: 날짜 자리에 UUID | `형식이 … 이어야 하는데 … 입니다` |
| 맞지 않는 enum 값. 요청은 명세의 값을 다 받아야 하고, 응답은 명세에 없는 값을 보내면 안 됨 | `값이 … 이어야 하는데 … 입니다` |
| 명세에서 선택인 값을 필수로 받음 | `FE 가 보내지 않을 수 있어 필수로 받으면 안 됩니다` |
| JSON과 multipart처럼 본문을 받는 방식이 다름 | `FE 는 … 로 보내는데 … 로 받습니다` |
| 명세에 없는 성공 코드. 본문이 없는 API의 204는 괜찮음 | `명세에 없는 상태 코드 201 입니다` |
| 응답 본문이 없음 | `본문이 없습니다` |

콘텐츠 수정과 시청 세션 조회는 명세가 실제와 달라 비교하지 않습니다. 직접 테스트합니다.

</details>

<details markdown="1"><summary>SQL과 Entity, 앱 실행 (MoplApplicationTests, EntityColumnTest)</summary>

빈 DB에 SQL을 모두 실행하고 앱을 켜 봅니다. 고치는 법은 [DB 바꾸기](db.html#앱이-안-켜진다면)에 있습니다.

- 문법이 틀렸거나 실행되지 않는 SQL
- 버전(`V날짜_시각`)이 같은 SQL 파일 두 개
- Entity에는 있는데 DB에 없는 테이블과 컬럼
- Entity와 타입이 다른 컬럼
- SQL의 CHECK에 없는 enum 값
- `@Column`에 적은 길이, 자릿수, `nullable = false`가 SQL과 다른 것. 적지 않은 것은 넘어갑니다
- 이름이 틀린 SQL 파일. 예: 설명 앞의 밑줄이 하나
- 빠진 설정이나 Bean처럼 앱이 켜지지 않는 모든 이유

</details>

<details markdown="1"><summary>SQL 순서와 ADR 번호 (pr-check.sh)</summary>

`develop`으로 가는 PR을 최신 `develop`과 비교합니다. 문서만 바뀐 PR에서도 봅니다. 고치는 법은 [DB 바꾸기](db.html#sql-순서가-틀렸다면)에 있습니다.

| 막는 것 | 실패 문구 |
| --- | --- |
| 머지된 SQL을 고치거나, 지우거나, 이름을 바꿈 | `develop에 있는 SQL을 고치거나 지웠습니다` |
| 틀린 이름. 예: 설명 앞의 밑줄이 하나 | `SQL 이름은 V연월일_시분__영문_설명.sql 이어야 합니다` |
| 지금보다 늦은 시각 | `SQL의 시각이 미래입니다` |
| `develop`의 마지막 SQL과 같거나 이른 시각 | `develop의 마지막 SQL(…)보다 뒤여야 합니다` |
| 이미 있는 테이블에 `ADD COLUMN`으로 더한 기본값 없는 NOT NULL 컬럼. 흔한 모양만 잡습니다 | `기본값 없는 NOT NULL 컬럼을 더하면 데이터가 있는 DB에서 앱이 켜지지 않습니다` |
| `develop`에 이미 있는 ADR 번호 | `develop에 이미 있는 ADR 번호입니다` |

PR을 올리기 전에 `sh scripts/pr-check.sh`로 먼저 볼 수 있습니다.

</details>

<details markdown="1"><summary>JAR 켜 보기 (스모크 테스트)</summary>

빌드한 `mopl.jar`를 진짜 DB, Redis와 함께 켭니다. 1분 남짓 안에 켜지지 않거나 `/actuator/health`가 `UP`이 아니면 막고, 원인과 로그 끝부분을 실행 기록에 보여 줍니다. 테스트에서는 되는데 실제로는 켜지지 않는 문제를 잡습니다.

</details>

컴파일 오류와 **실패한 테스트**도 모두 막습니다. 도메인 테스트를 새로 쓰면 따로 설정하지 않아도 여기에 들어갑니다.

### 나머지 검사

<details markdown="1"><summary>commit-lint</summary>

PR에 든 커밋의 첫 줄을 하나씩 봅니다. 내 컴퓨터의 `commit-msg` 훅과 같은 파일로 검사합니다. `Merge`와 `Revert`로 시작하면 넘어갑니다.

| 막히는 메시지 | 이유 |
| --- | --- |
| `feat: 리뷰 등록` | 이모지가 없습니다. 훅이 켜져 있으면 자동으로 붙습니다 |
| `✨ feat: 리뷰 등록` | 이모지 뒤에 빈칸이 있습니다 |
| `🚀feat: 리뷰 등록` | 이모지는 `✨`, `🐛`, `♻️`, `🧪`, `📝`, `🔧`만 됩니다 |
| `✨feat:리뷰 등록` | 콜론 뒤에 빈칸이 없습니다 |
| `✨Feat: 리뷰 등록`, `✨feature: 리뷰 등록` | 타입은 `feat`, `fix`, `refactor`, `test`, `docs`, `chore`만 됩니다 |
| `✨feat(리뷰): 등록` | 괄호에는 영문 소문자, 숫자, `-`만 됩니다 |
| `fixup! ✨feat: 리뷰 등록` | 커밋할 때는 통과하지만 PR에서는 막힙니다. 올리기 전에 합칩니다 |

</details>

<details markdown="1"><summary>branch-name-check, main-only-from-develop</summary>

| 검사 | 막는 것 |
| --- | --- |
| `branch-name-check` | `타입/번호-제목`이 아닌 이름. 예: `feature/12-리뷰`, `feat/리뷰`, `feat/12` |
| `main-only-from-develop` | 이 저장소의 `develop`이 아닌 곳에서 `main`으로 연 PR |

</details>

<details markdown="1"><summary>adr-check (실패해도 머지는 됩니다)</summary>

- 빈칸이 있거나 검토한 후보가 하나뿐인 ADR
- `adr-도메인-번호-주제.md`가 아닌 파일 이름, 패키지에 없는 도메인
- 한 PR 안에서 겹친 ADR 번호. `develop`과 겹친 번호는 `build`가 막습니다
- 커밋에 적었는데 문서가 없는 ADR 번호

PR을 올리기 전에 `node scripts/adr-check.mjs`로 먼저 볼 수 있습니다. 적은 내용이 사실인지는 리뷰에서 봅니다.

</details>

<details markdown="1"><summary>docs (실패해도 머지는 됩니다)</summary>

- 한글 `COMMENT`가 없는 테이블과 컬럼: `COMMENT가 없습니다: users.nickname`
- 실행되지 않는 SQL, 버전이 같은 SQL
- 문법이 틀려 사이트를 만들 수 없는 문서

</details>

### 검사가 잡지 못하는 것

모두 통과해도 아래는 틀릴 수 있습니다. 리뷰할 때 사람이 봅니다.

- UNIQUE, FK, 인덱스, 범위를 정한 CHECK가 SQL과 Entity에서 다른 것
- 데이터가 있는 DB에서만 실패하는 SQL. 검사는 빈 DB에서 합니다. `ADD COLUMN`에 기본값 없이 NOT NULL을 적은 흔한 모양만 막습니다
- 아직 머지되지 않은 다른 브랜치와 겹친 ADR 번호
- 응답 값의 내용과 실제로 나가는 상태 코드. API 테스트를 써야 잡힙니다
- `application`에서 `Request`를 import한 것, Facade가 자기 Repository를 부른 것
- 권한 확인, 동시에 들어온 요청, 테스트가 빠진 규칙

## 돌아가는 모습 보기

PR의 검사는 PR 화면의 `Checks` 탭에서, 머지한 뒤의 실행은 [Actions](https://github.com/dev-project-lab/sb14-mopl-teamRe-Fortune/actions)에서 봅니다.

{% include shot.html src="img/cicd-run.png" size="1616x372" alt="docs, deploy, notify-failure가 선으로 이어진 실행 화면. docs와 deploy는 초록색 체크, notify-failure는 건너뜀" caption="develop에 머지한 뒤 문서 사이트를 배포한 실제 실행입니다." pins="15.5,69.5;47,69.5;82,69.5" %}

1. `docs`가 사이트를 만듭니다.
2. `deploy`가 만든 사이트를 배포합니다.
3. `notify-failure`는 실패했을 때만 알리므로 평소에는 건너뜁니다.

검사가 실패했을 때 고치는 법은 [PR과 머지](pr.html#검사가-실패했다면)에 있습니다.

<details markdown="1"><summary>main에서 만든 JAR 내려받기</summary>

GitHub에 로그인하고 [main 빌드 목록](https://github.com/dev-project-lab/sb14-mopl-teamRe-Fortune/actions/workflows/build.yml?query=branch%3Amain+event%3Apush)에서 실행을 엽니다. 화면 아래 `Artifacts`에서 `mopl-커밋SHA`를 받습니다. 14일이 지나면 사라집니다.

</details>

<details markdown="1"><summary>CI/CD를 바꾸려면 어느 파일을 고치나요?</summary>

모두 `.github/workflows/`에 있습니다.

| 파일 | 맡은 일 |
| --- | --- |
| `build.yml` | `build` 검사와 JAR 보관 |
| `docs.yml` | `docs` 검사와 사이트 배포 |
| `pr-convention.yml` | `commit-lint`, `adr-check`, `issue-notice` |
| `branch-name-check.yml` | `branch-name-check` |
| `main-pr-guard.yml` | `main-only-from-develop` |

**필수 검사의 이름은 바꾸지 않습니다.** GitHub 설정이 이 이름으로 통과했는지 확인하므로, 이름이 달라지면 모든 PR이 기다리는 상태로 멈춥니다.

`auto-create-issue-branch.yml`은 이슈가 `In progress`가 되면 브랜치를 만듭니다. Discord로 PR을 알리는 `discord-notify.yml`은 지금 꺼져 있습니다.

</details>

자동화 전체를 한눈에 보려면 [자동화](../automation/)를 봅니다. 다음은 [도메인 한눈에 보기](domains.html)입니다.

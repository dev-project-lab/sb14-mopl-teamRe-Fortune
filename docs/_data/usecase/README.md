# 유즈케이스 데이터

[유즈케이스 탭](https://dev-project-lab.github.io/sb14-mopl-teamRe-Fortune/usecase/)에 나오는 내용입니다. 내용은 내 도메인의 파일에서 고칩니다. 다른 파일도 고쳐야 하는 때는 [맨 아래](#다른-파일도-고칠-때)에 있습니다.

| 파일 | 내용 |
| --- | --- |
| `auth.yml`, `user.yml` 등 9개 | 도메인마다의 유즈케이스 |
| `relations.yml` | 유즈케이스끼리의 관계, Port를 쓰는 곳, 아직 정하지 않은 질문과 답을 찾은 질문, 유즈케이스와 저장소 중 한쪽에만 있는 것 |
| `common.yml` | 도메인과 파트 목록, 패키지, 외부 시스템, Port |

## 유즈케이스를 새로 만들 때

```bash
node scripts/usecase-add.mjs 도메인 "제목" "메서드 주소"
```

도메인은 `review`, 메서드와 주소는 `POST /api/reviews`처럼 적습니다. 주소는 API 명세(`src/test/resources/contract/openapi.json`)에 있는 것만 쓸 수 있고, 명세에 없으면 빼고 만듭니다. 뺀 주소는 제공받은 화면이 부르면 `web`에, 아니면 `notes`에 적습니다. 번호와 필드가 채워진 틀이 그 도메인의 파일 맨 아래에 생깁니다. "채우기"로 적힌 곳을 쓰고, 구현을 마쳤으면 `state`를 `done`으로 고칩니다. 회원이 아닌 액터는 `--actor admin`처럼 뒤에 붙입니다. 그림의 자리는 자동으로 정해집니다.

## 유즈케이스의 필드

| 필드 | 뜻 |
| --- | --- |
| `code` | 맡은 코드. 패키지 이름(`user`)이면 Controller, Facade, Service를 보여 주고, `/`가 있으면 그 파일 하나를 보여 준다 |
| `api` | 공식 API 명세(`openapi.json`)에 있는 주소. `메서드 주소 \| 덧붙일 말` |
| `web` | API 명세에는 없고 제공받은 화면(FE)만 부르는 주소 |
| `tables` | 읽거나 쓰는 테이블. 응답에 담는 값과 확인에 필요한 것까지, 다른 도메인 것도 넣는다 |
| `state` | `frame` 클래스는 있고, 아직 다 구현하지 않음(일부만 구현한 때도), `none` 맡을 클래스도 없음, `done` 구현됨 |
| `question` | 아직 정하지 않은 것. `known`은 저장소에서 확인된 데까지 |
| `notes` | 구현할 때 알아 둘 저장소의 사실 |
| `diffs` | 유즈케이스에 적힌 규칙과 저장소가 다른 곳 |
| `sections` | 기본 흐름, 비즈니스 로직, 예외 같은 본문. 여러 줄은 `\|-` 아래에 들여 쓴다 |

값에 `: `나 ` #`이 들어가면 큰따옴표로 감쌉니다. `[ ]` 안의 값은 `{ }`나 쉼표가 들어갈 때도 감쌉니다. 예: `api: ["DELETE /api/follows/{followId}"]`. `|-` 아래의 여러 줄은 감싸지 않아도 됩니다.

지울 것이 `notes`, `diffs`의 전부이면 빈 목록을 남기지 않고 필드째 지웁니다.

## 다른 파일도 고칠 때

| 하는 일 | 함께 고칠 곳 |
| --- | --- |
| `question`을 더하거나 지울 때 | `relations.yml`의 `questions`. 여러 번호가 묶여 있으면 그 번호만 뺀다. 화면에는 묶음의 첫 번호의 질문만 나오므로, 남은 번호의 질문이 서로 다르면 `- ucs: [번호]`로 한 줄씩 나눈다. `question`을 지웠는데 그 번호의 다른 질문이 `ask`로 남아 있으면, `ask`와 `found`를 유즈케이스의 `question`과 `known`으로 옮긴다 |
| 관계를 더하거나 지울 때, 대상을 바꿀 때 | `docs/usecase/usecase.js`의 `layoutDomains`(전체 그림)와 `layoutParts`(파트별 그림)에 있는 선 둘 다 |
| 그 도메인에 처음 나오는 액터를 적을 때 | `usecase.js`의 같은 두 곳에 액터의 선(`assoc`) |
| 유즈케이스를 지우거나 `id`를 바꿀 때 | 그 `id`를 쓰는 `relations.yml`과 `docs/usecase/usecase.js` |
| `port/out`에 인터페이스를 만들 때 | `common.yml`의 `ports`에 `exists: true`와 `files`. 쓰는 유즈케이스는 `relations.yml`의 `portUses` |

고친 뒤 `node scripts/usecase-check.mjs`를 실행하면 빠뜨린 곳을 대부분 알려 줍니다. Docker가 켜져 있어야 하고, PR의 `docs` 검사도 같은 것을 봅니다. 관계의 대상만 바꾸고 선을 그대로 둔 것과 `portUses`에 적지 않은 것은 알려 주지 못하니 직접 확인합니다.

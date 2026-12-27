---
title: Claude 스킬
---
# Claude 스킬 쓰기

코드를 다 쓴 뒤 `/pr-ready`를 입력하면 SQL, ADR, PR 본문을 준비하고 유즈케이스가 코드와 맞는지 대조해 보여 줍니다. 검사도 대신 실행하므로 명령을 따로 칠 필요가 없습니다. 승인하기 전에는 아무것도 올리지 않습니다.
{: .lead}

스킬은 Claude Code에게 우리 팀의 작업 순서를 알려 주는 파일입니다. 저장소에 들어 있어 따로 설치하지 않습니다. Claude Code를 쓰지 않는다면 이 글은 건너뛰어도 됩니다.

## 준비하기

1. [Claude Code](https://code.claude.com/docs/en/setup)를 설치합니다.
2. [GitHub CLI](https://cli.github.com/)를 설치하고 `gh auth login`으로 로그인합니다. PR을 올리고 이슈에 체크할 때 씁니다.
3. [앱 실행하기](run.html)에서 준비한 JDK 17과 Docker를 씁니다. ADR과 SQL을 검사할 때 쓰는 [Node.js](https://nodejs.org/)도 설치합니다.
4. 프로젝트 폴더에서 Claude Code를 켭니다.

```sh
claude
```

## /pr-ready로 PR 올리기

**push하기 전에** 입력합니다. 이미 push한 커밋에는 스킬이 ADR 번호를 넣지 않습니다. 브랜치 이름의 번호로 이슈를 찾으므로 [작업 브랜치](branch.html)에서 실행합니다.

{% include shot.html src="img/skills-ready.png" size="1444x346" alt="입력 칸에 /pr-ready를 쓰자 PR을 올리기 전에 SQL, ADR, PR 본문을 차례로 준비한다는 설명이 나온 화면" caption="실제 Claude Code 화면입니다." pins="18,71.4;81,45.7" %}

1. `/pr-ready`를 끝까지 씁니다. `/pr`까지만 쓰면 PR만 올리는 다른 스킬이 실행됩니다.
2. `(project)`가 붙어 있으면 우리 저장소의 스킬입니다. 확인하고 Enter를 누릅니다.

그다음은 이렇게 진행됩니다.

1. **준비됐는지 봅니다.** `develop`에서 작업했거나 Docker가 꺼져 있으면 알려 주고 멈춥니다.
2. **할 일을 확인하고 질문에 답합니다.** SQL, ADR, 유즈케이스, PR 중 필요한 것과 건너뛸 것을 이유와 함께 보여 줍니다. 커밋하지 않은 변경이 있으면 커밋을 어떻게 나눌지도 제안합니다. 하나도 커밋하지 않았어도 됩니다. 어떤 방법들을 비교했는지처럼 코드로 알 수 없는 것은 여기서 한 번에 묻습니다. 유즈케이스와 코드가 다르면 어느 쪽이 맞는지도 묻습니다. 이슈의 완료 조건에 답이 있으면 묻지 않고 근거를 보여 줍니다. 코드가 틀렸으면 고칠 곳을 알리고 멈춥니다.
3. **만들고 검증합니다.** SQL과 ADR을 만들고 낡은 유즈케이스를 고친 뒤 `pr-check.sh`, `adr-check.mjs`, `./gradlew clean build`를 차례로 실행합니다. 유즈케이스를 고쳤으면 빌드 전에 `usecase-check.mjs`도 실행합니다. 문서만 바뀌었으면 빌드는 건너뜁니다. 빌드가 실패하면 원인을 알리고 멈추고, 통과하면 PR 본문을 씁니다.
4. **결과를 읽고 승인합니다.** SQL, ADR, PR 본문의 파일 주소와 요약, 유즈케이스의 전과 후, 검증 결과, 커밋할 것을 보여 주고 올려도 되는지 묻습니다. 고칠 곳은 말로 알려 주면 됩니다.
5. **한 번에 올립니다.** 관련 커밋 제목에 ADR 번호를 넣고, 커밋하고 push한 뒤 PR 주소를 알려 줍니다. 이슈에서 끝난 항목도 체크합니다.

도중에 Claude Code가 명령을 실행해도 되는지 물을 수 있습니다. PR을 올려도 되는지 묻는 것과는 다른 질문입니다.

## 하나만 필요할 때

| 하려는 일 | 입력 | 만들어 주는 것 |
| --- | --- | --- |
| Entity를 고쳤다 | `/migrate` | 필요한 [SQL 파일](db.html)과 확인 결과. 이미 맞으면 알리고 끝납니다 |
| 방법을 고른 이유를 남기고 싶다 | `/adr` | [ADR](docs.html#adr) 문서. 관련 커밋 제목에 ADR 번호도 넣습니다 |
| PR만 올리거나 본문을 고치고 싶다 | `/pr` | [PR](pr.html)과 이슈 체크 |
| 전부 한 번에 하고 싶다 | `/pr-ready` | 위 세 가지 중 필요한 것과 [유즈케이스](../usecase/) 수정, 추가 |

뒤에 하고 싶은 말을 붙여도 됩니다.

```text
/adr 리뷰 중복을 DB 제약으로 막기로 했어
```
{: data-name="Claude Code"}

`/pr-ready`는 직접 입력할 때만 실행됩니다. 나머지 셋은 “PR 올려 줘”처럼 말해도 Claude가 찾아서 쓸 수 있습니다. 이때는 `/pr`만 실행되어 SQL의 이름과 순서처럼 `pr-check.sh`가 보는 것만 확인합니다. SQL이 Entity와 맞는지와 전체 빌드는 확인하지 않으며, 확인하지 않은 것은 승인하기 전에 알려 줍니다.

## 승인하기 전에 볼 것

초안은 틀릴 수 있습니다. 올라간 내용은 PR을 올린 사람이 책임지므로 파일을 열어 아래는 꼭 읽어 봅니다. IntelliJ 터미널에서는 `Ctrl`(Mac은 `Cmd`)을 누른 채 파일 주소를 클릭하면 열립니다. 열기 어려우면 “전문 보여 줘”라고 합니다.

| 만든 것 | 확인할 것 |
| --- | --- |
| SQL | 지워지거나 이름이 바뀌는 컬럼이 있는지, UNIQUE, FK, 인덱스, 범위를 정한 CHECK가 맞는지, 데이터가 있어도 실행되는지. 빌드가 잡아 주지 못합니다 |
| ADR | 실제로 비교하지 않은 방법이 후보에 들어 있지 않은지, 고른 이유가 내가 말한 것과 같은지 |
| 유즈케이스 | 틀린 코드에 맞춰 규칙을 바꾸지 않았는지 |
| PR&nbsp;본문 | “직접 확인한 것”에 해 보지 않은 일이 적혀 있지 않은지 |
| 이슈 | 체크할 항목이 정말 끝났는지, 일이 남았는데 `Closes`로 되어 있지 않은지 |
| 전체 | 실명, 이메일, 비밀번호가 없는지 |

## 안 될 때

<details markdown="1"><summary>스킬이 목록에 없어요</summary>

`/skills`를 입력하면 쓸 수 있는 스킬이 나옵니다. 우리 저장소의 스킬은 네 개입니다.

{% include shot.html src="img/skills-list.png" size="1444x610" alt="adr, migrate, pr, pr-ready 네 개가 project로 표시된 스킬 목록" caption="실제 Claude Code 화면입니다. 내가 따로 설치한 스킬이 있으면 함께 나옵니다." %}

1. 프로젝트 폴더에서 켰는지 봅니다. 아니면 그 폴더에서 다시 켭니다.
2. 폴더에 `.claude/skills/`가 있는지 봅니다. 없으면 브랜치가 오래된 것이니 최신 `develop`을 [내 브랜치에 가져옵니다](pr.html#최신-develop-가져오기).
3. 있는데도 다른 설명이 나오면 내 컴퓨터의 `~/.claude/skills/`에 같은 이름의 스킬이 있는지 봅니다. 그쪽이 먼저 쓰입니다.

</details>

<details markdown="1"><summary>Claude Code에 있는 /ship을 써도 되나요?</summary>

`/ship`은 Claude Code에 원래 들어 있는 명령이고 우리 스킬이 아닙니다. SQL과 ADR을 준비하지 않고, 우리 PR 양식을 보여 주며 묻는 단계 없이 push하고 PR을 엽니다. PR을 올릴 때는 `/pr-ready`를 씁니다.

</details>

<details markdown="1"><summary>이미 push했어요</summary>

그대로 `/pr-ready`를 써도 됩니다. 이미 올린 커밋의 제목에 ADR 번호를 넣지 않는 것만 다릅니다.

`/pr`만 쓴다면 `./gradlew clean build`가 통과하는지 먼저 확인합니다. `/pr`은 SQL을 만들거나 전체 빌드를 돌리지 않습니다.

PR이 이미 열려 있으면 새로 만들지 않고 본문을 고칩니다. 이때도 승인하면 아직 올리지 않은 커밋이 함께 push됩니다.

</details>

<details markdown="1"><summary>틀린 것을 나중에 알았어요</summary>

| 알게 된 때 | 이렇게 합니다 |
| --- | --- |
| 승인하기 전 | 틀린 곳을 말하면 고쳐서 다시 보여 줍니다. 그만두면 만든 SQL과 ADR 파일이 남으니 `git status`로 보고 지웁니다 |
| 커밋하고 push하기 전 | `git reset --soft 시작커밋`을 실행합니다. 커밋만 풀리고 파일은 남습니다. 시작 커밋은 스킬이 알려 주고 `git reflog`에서도 찾을 수 있습니다 |
| push한 뒤 | 고친 것을 새 커밋으로 올립니다. PR 본문과 이슈의 체크는 GitHub에서 고칩니다. 본문 위의 `edited`를 누르면 예전 글이 나옵니다 |
| 머지한 뒤 | SQL은 그대로 두고 바로잡는 [SQL을 새로 추가](db.html)합니다. ADR은 사실이 틀렸으면 고치고, 결정이 바뀌었으면 새로 씁니다 |
| `develop`에서 작업했을 때 | `git switch -c feat/12-리뷰-등록`으로 옮기고 `git branch -f develop origin/develop`으로 `develop`을 되돌립니다 |

</details>

<details markdown="1"><summary>스킬이 하는 일을 바꾸고 싶어요</summary>

`.claude/skills/스킬이름/SKILL.md`가 스킬의 내용입니다. 팀 모두에게 적용되므로 고친 뒤 PR로 올려 함께 정합니다.

</details>

스킬마다 무엇을 읽고 무엇을 묻는지는 [자동화의 Claude 스킬](../automation/#skills)에 있습니다. 다음은 [패키지 구조와 계층 규칙](where.html)입니다.

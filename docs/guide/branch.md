---
title: 이슈와 브랜치
---
# 이슈와 브랜치

이슈를 열고 카드를 `In progress`로 옮기면 브랜치가 자동으로 생깁니다. 그 브랜치를 받아 작업합니다.
{: .lead}

<style>
.name-map { padding: 16px 18px; border: 1px solid var(--line); border-radius: 12px; background: var(--sunken); } .name-map div { display: flex; flex-wrap: wrap; align-items: center; gap: 4px; font: 600 15px/1.6 var(--mono); } .name-map div + div { margin-top: 12px; } .name-map small { flex: 0 0 56px; font: 600 13px var(--sans); color: var(--ink-3); }
.name-map b { padding: 1px 8px; border-radius: 6px; font-weight: 650; color: var(--c); background: color-mix(in oklab, var(--c) 13%, var(--surface)); } .name-map .t { --c: var(--new); } .name-map .n { --c: var(--opt); } .name-map .s { --c: var(--ok); }
</style>

```sh
git fetch origin
git switch feat/12-리뷰-등록
```

## 이슈 열기

{% include shot.html src="img/branch-issue.png" size="1432x478" alt="이슈 목록 오른쪽 위에 New issue 단추가 있고, 이슈 제목 아래에 저장소 이름과 번호 #9가 보이는 화면" caption="이 저장소의 이슈 목록입니다. 작성자 줄은 뺐습니다." pins="83.4,11.5;47,84.5" %}

1. [이슈 목록](https://github.com/dev-project-lab/sb14-mopl-teamRe-Fortune/issues)에서 `New issue`를 누르고 양식을 고릅니다. 제목 앞에 `[feat]` 같은 타입이 들어 있으니 뒤에 할 일을 적습니다.
2. 이슈를 열면 번호가 생깁니다. 이 번호를 브랜치 이름에 넣습니다.

본문은 다른 사람이 읽고 끝났는지 판단할 수 있을 만큼만 적습니다. 완료 조건을 쓰는 법은 [개발 문서](docs.html#이슈)에 있습니다.

{% include shot.html src="img/branch-body.png" size="1172x670" alt="작업 목적과 작업 내용, 제외할 것을 적은 이슈 본문" caption="실제 이슈 #9의 본문입니다." pins="25,8.7;25,54.6;44,92.5" %}

1. 무엇이 문제이고 왜 하는지
2. 할 일. 하나씩 체크할 수 있게 나눕니다
3. 이번에 하지 않을 일

기능(`feat`)과 버그(`fix`) 이슈에는 유즈케이스 번호도 적습니다. 번호는 [유즈케이스](../usecase/)에서 찾습니다.

## 브랜치 받기

1. 작업을 시작할 때 [프로젝트 보드](https://github.com/orgs/dev-project-lab/projects/4)에서 이슈 카드를 `In progress`로 옮깁니다. 이슈 화면에서 상태를 바꿔도 됩니다.
2. 잠시 뒤 최신 `develop`에서 만든 브랜치가 생기고, 받는 명령이 이슈에 댓글로 달립니다.
3. 댓글의 명령을 터미널에 붙여 넣습니다.

이슈에 이미 브랜치가 있으면 새로 만들지 않습니다.

## 브랜치 이름과 직접 만들기

이름은 `타입/이슈번호-제목`입니다. 이슈 제목에서 옮기면서 빈칸과 가운뎃점(`·`)은 `-`로 바꿉니다. 콜론이나 물음표 같은 기호는 Git이 받지 않으니 뺍니다. 예) `API: 500 오류` → `API-500-오류`

<div class="name-map"><div><small>이슈</small><b class="t">[feat]</b><b class="s">리뷰 등록</b><b class="n">#12</b></div><div><small>브랜치</small><b class="t">feat</b>/<b class="n">12</b>-<b class="s">리뷰-등록</b></div></div>

{% include shot.html src="img/branch-terminal.png" size="1280x616" alt="브랜치를 만들고 처음 push하는 터미널" caption="실제로 실행한 출력입니다. 저장소 주소 등은 ...로 줄였습니다." pins="68.8,25.4;40.5,69.9" %}

1. 직접 만들 때는 항상 최신 `develop`에서 만듭니다. `git fetch origin` 뒤에 `git switch -c feat/12-리뷰-등록 origin/develop`을 실행합니다.
2. 처음 올릴 때는 `git push -u origin HEAD`를 씁니다. 다음부터는 `git push`만 하면 됩니다.

처음부터 `git push`만 치면 오류와 함께 `git push origin HEAD:develop`을 권하는데, 따라 하지 않습니다. `develop`에 바로 올리라는 뜻입니다.

## 이름이 틀리면

형식이 다르면 PR의 `branch-name-check` 검사에서 막힙니다. 아래는 모두 `feat/12-리뷰-등록`으로 고칩니다.

| 막히는 이름 | 이유 |
| --- | --- |
| `feature/12-리뷰-등록` | 타입은 `feat`, `fix`, `refactor`, `test`, `docs`, `chore`만 씁니다 |
| `feat/리뷰-등록` | 번호가 없습니다 |
| `feat/12` | 제목이 없습니다 |

이슈가 없는 작은 작업은 번호 자리에 `0`을 씁니다. 예) `docs/0-오타-수정`

PR을 올리기 전이라면 `git branch -m feat/12-리뷰-등록`으로 이름만 바꾸면 됩니다.

<details markdown="1"><summary>카드를 옮겼는데 브랜치가 안 생겨요</summary>

이슈에 달린 댓글을 먼저 봅니다. 제목이 `[feat] 리뷰 등록` 같은 형식이 아니면 만들지 않습니다. 제목을 고치고 카드를 `Todo`로 옮겼다가 다시 `In progress`로 옮깁니다.

댓글도 없으면 [Actions](https://github.com/dev-project-lab/sb14-mopl-teamRe-Fortune/actions/workflows/auto-create-issue-branch.yml)에서 실행 결과를 봅니다. 급하면 직접 만들어도 됩니다.

</details>

<details markdown="1"><summary>PR에 hidden characters라는 노란 안내가 나와요</summary>

브랜치 이름에 한글이 있으면 GitHub가 보여 주는 안내입니다. 그대로 두어도 됩니다.

</details>

다음은 [커밋](commit.html)입니다.

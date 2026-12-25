---
title: 이슈와 프로젝트 보드
---
# 이슈와 프로젝트 보드

할 일은 이슈로 만들고, 누가 무엇을 하는지는 프로젝트 보드에서 봅니다. 이슈마다 카드가 하나씩 있습니다. 상태는 작업을 시작할 때 한 번만 직접 바꾸고, 나머지는 자동으로 바뀝니다.
{: .lead}

<p><a class="btn" href="https://github.com/orgs/dev-project-lab/projects/4">프로젝트 보드 열기</a></p>

## 카드가 움직이는 순서

<style>
.prose .kb { display: grid; grid-template-columns: repeat(4, minmax(0, 1fr)); gap: 10px; padding: 14px; border-radius: 12px; background: var(--bg); list-style: none; font-size: 14px; line-height: 1.5; }
.prose .kb li { margin: 0; padding: 12px; border: 1px solid var(--line-2); border-radius: 10px; background: var(--surface); } .prose .kb li.me { border: 1.5px solid var(--new); }
.kb b { display: block; font: 700 15px/1.6 var(--mono); } .kb code { white-space: nowrap; } .kb p { margin: 4px 0 0; color: var(--ink-2); } .kb .by { margin-top: 10px; font-size: 13px; font-weight: 650; color: var(--ok); } .kb .me .by { color: var(--new); }
@media (max-width: 760px) { .prose .kb { grid-template-columns: minmax(0, 1fr); } }
</style>

<ol class="kb">
<li><b>Todo</b><p>이슈를 열면 카드가 생깁니다.</p><p class="by">자동</p></li>
<li class="me"><b>In progress</b><p>작업을 시작할 때 이슈 화면에서 바꿉니다. 브랜치가 만들어집니다.</p><p class="by">내가 바꾸기</p></li>
<li><b>In review</b><p>PR 본문에 <code class="nb">Closes #12</code>를 적으면 옮겨집니다.</p><p class="by">자동</p></li>
<li><b>Done</b><p>PR이 머지되어 이슈가 닫히면 옮겨집니다.</p><p class="by">자동</p></li>
</ol>

{% include shot.html src="img/project-kanban.png" size="2960x660" alt="Todo, In progress, In review, Done 네 칸에 이슈 카드가 놓인 칸반" caption="실제 보드의 칸반 탭입니다. 누르면 크게 보입니다." %}

보드에서는 카드를 끌지 않고 보기만 합니다. 실수로 옮겼다면 원래 자리로 되돌립니다. `Done`으로 옮겼다면 이슈도 닫혔는지 보고, 닫혔으면 다시 엽니다.

## 작업을 시작할 때 상태 바꾸기

맡은 이슈를 열고 오른쪽 `Projects`를 찾습니다.

<div style="max-width: 440px">
{% include shot.html src="img/project-status.png" size="624x256" alt="이슈 오른쪽 Projects 칸에 프로젝트 이름과 Status Todo가 보이는 화면" pins="70,75" %}
</div>

1. `Status`의 `Todo`를 누르고 `In progress`를 고릅니다.

잠시 뒤 브랜치가 만들어지고, 받는 명령이 이슈에 댓글로 달립니다. 그다음은 [이슈와 브랜치](branch.html)에 있습니다.

## 매일 스크럼에서 확인하기

매일 오전 9시 스크럼에서 각자 [보드](https://github.com/orgs/dev-project-lab/projects/4)의 "내 일" 탭을 열고 내 이슈의 상태가 맞는지 봅니다. 특히 끝나지 않은 일이 `Done`에 있는지 확인합니다. 다른 상태는 PR을 올리고 머지하면서 맞춰지지만 `Done`은 저절로 돌아오지 않습니다.

## 이슈를 열 때 채울 것

이슈를 연 뒤 오른쪽에서 채웁니다. 저절로 채워지지 않습니다.

{% include shot.html src="img/project-fields.png" size="2168x1730" alt="이슈 오른쪽에 Assignees, Fields의 날짜, Projects를 펼친 파트, Milestone이 차례로 보이는 화면" caption="실제 이슈 #36입니다." pins="69.3,15.8;69.3,51.3;69.3,85;69.3,91.9" %}

| 칸 | 넣는 값 | 비워 두면 |
| --- | --- | --- |
| 1. `Assignees` | 맡은 사람 | "내 일"에 보이지 않습니다 |
| 2. `Start date`, `Target date` | 시작하는 날과 끝낼 날 | 언제 하는 일인지 알 수 없습니다 |
| 3. `파트` | 파트 1~4. `Status` 옆 화살표를 눌러 펼치면 나옵니다 | 어느 파트의 일인지 알 수 없습니다 |
| 4. `Milestone` | 이 일이 들어갈 [마일스톤](https://github.com/dev-project-lab/sb14-mopl-teamRe-Fortune/milestones) | 어느 단계까지 할 일인지 알 수 없습니다 |

이슈를 쓰는 법은 [이슈와 브랜치](branch.html)에 있습니다.

## 어느 화면을 볼까요

보드 위쪽의 탭을 고릅니다.

{% include shot.html src="img/project-tabs.png" size="1200x164" alt="파트별 표, 칸반, Current iteration, 일정표, 내 일 탭이 나란히 있는 화면" pins="6.8,76;25.2,76;71.5,76;87.3,76" %}

1. **파트별 표**: 빠진 칸이 있는지 확인합니다.
2. **칸반**: 지금 누가 무엇을 하는지 봅니다.
3. **일정표**: 날짜 순서로 전체 일정을 봅니다.
4. **내 일**: 내가 맡은 이슈만 봅니다. 스크럼에서 이 탭을 확인합니다. GitHub에 로그인해야 나옵니다.

## 막힐 때

<details markdown="1"><summary>내 카드가 칸반에 안 보여요</summary>

칸반은 아직 시작하지 않은 마일스톤의 카드를 숨깁니다. "내 일"이나 "파트별 표"에서는 모두 보입니다.

</details>

<details markdown="1"><summary>In progress로 바꿨는데 브랜치가 안 생겨요</summary>

이슈 제목이 `[feat] 리뷰 등록` 같은 형식인지 봅니다. 고치는 순서는 [이슈와 브랜치](branch.html)에 있습니다.

</details>

<details markdown="1"><summary>PR을 올렸는데 카드가 그대로예요</summary>

PR 본문에 `Closes #12`처럼 이슈 번호가 있는지 봅니다. 없으면 본문에 적습니다. 카드를 직접 옮기지 않습니다.

`Refs #12`로 적었다면 그대로가 맞습니다. 이슈에 할 일이 남았다는 뜻이라 카드도 `In progress`에 남습니다. 마지막 PR에 `Closes #12`를 적으면 옮겨집니다.

</details>

다음은 [이슈와 브랜치](branch.html)입니다.

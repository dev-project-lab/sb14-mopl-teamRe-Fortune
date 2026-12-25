---
title: 개발 가이드
layout: guide
---
# MOPL 개발 가이드

지금 하려는 일을 고르세요. 처음 왔다면 앱부터 켜 봅니다.
{: .lead}

<style>
.home-go { display: grid; grid-template-columns: repeat(2, minmax(0, 1fr)); gap: 10px; }
.prose .home-go a { display: block; padding: 14px 18px; border: 1px solid var(--line-2); border-radius: 12px; color: var(--ink); text-decoration: none; transition: background .15s, border-color .15s; } .prose .home-go a:hover { background: var(--sunken); border-color: var(--new); }
.home-go span { display: block; font-size: 14px; font-weight: 500; color: var(--ink-3); } .home-go b { font-size: 18px; font-weight: 700; letter-spacing: -.02em; color: var(--new); }
.prose .home-flow { display: grid; grid-template-columns: repeat(5, minmax(0, 1fr)); gap: 0 15px; margin-top: 14px; padding: 14px; border-radius: 12px; background: var(--bg); list-style: none; font-size: 13.5px; line-height: 1.5; }
.prose .home-flow li { display: grid; grid-template-rows: subgrid; grid-row: span 2; gap: 0; margin: 0; }
.prose .home-flow a { position: relative; display: flex; flex-direction: column; gap: 6px; padding: 12px 9px; border: 1.5px solid color-mix(in oklab, var(--new) 45%, var(--line-2)); border-radius: 10px; background: var(--surface); color: var(--ink); font-weight: 500; text-decoration: none; } .prose .home-flow a:hover { border-color: var(--new); }
.home-flow li:not(:last-child) a::after { content: ""; position: absolute; top: 50%; right: -12.5px; width: 7px; height: 7px; border: solid var(--ink-3); border-width: 2px 2px 0 0; transform: translateY(-50%) rotate(45deg); }
.home-flow strong { display: flex; align-items: center; gap: 7px; font-size: 16px; }
.home-flow a > span { color: var(--ink-2); } .home-flow code { align-self: start; margin-top: auto; font-size: 12px; letter-spacing: -.02em; word-spacing: -.35em; } /* 고정폭 글꼴의 넓은 띄어쓰기를 줄여 예시를 한 줄에 넣는다 */
.prose .home-flow p { margin: 0; padding: 22px 9px 4px; position: relative; color: var(--ok); font-weight: 550; } .home-flow p::before { content: ""; position: absolute; left: 21px; top: 0; height: 18px; border-left: 1.5px dashed var(--ok); }
.home-key { display: flex; flex-wrap: wrap; gap: 4px 18px; font-size: 14px; color: var(--ink-3); } .home-key span::before { content: ""; display: inline-block; width: 10px; height: 10px; margin-right: 7px; border: 1.5px solid var(--new); border-radius: 3px; } .home-key span + span::before { height: 0; border: 0; border-top: 1.5px dashed var(--ok); vertical-align: 4px; width: 14px; }
@media (max-width: 760px) {
  .home-go, .prose .home-flow { grid-template-columns: minmax(0, 1fr); } .prose .home-flow { padding: 12px; } .prose .home-flow li { display: block; } .prose .home-flow li + li { margin-top: 26px; } .prose .home-flow p { padding: 8px 4px 0 24px; } .home-flow p::before { left: 6px; top: 19px; height: 0; width: 11px; border-left: 0; border-top: 1.5px dashed var(--ok); }
  .home-flow li:not(:last-child) a::after { display: none; } .home-flow li:not(:last-child) { position: relative; } .home-flow li:not(:last-child)::after { content: ""; position: absolute; left: 50%; bottom: -15px; width: 7px; height: 7px; border: solid var(--ink-3); border-width: 0 2px 2px 0; transform: rotate(45deg); }
}
</style>

<div class="home-go">
<a href="guide/run.html"><span>처음 왔다면</span><b>앱 실행하기</b></a>
<a href="guide/branch.html"><span>작업을 시작한다면</span><b>이슈와 브랜치</b></a>
<a href="guide/where.html"><span>코드를 쓴다면</span><b>패키지 구조와 계층 규칙</b></a>
<a href="guide/pr.html"><span>다 만들었다면</span><b>PR과 머지</b></a>
</div>

## 이슈부터 머지까지

작업 하나는 이 순서로 끝납니다. 칸을 누르면 방법이 나옵니다.

<ol class="home-flow">
<li><a href="guide/branch.html"><strong><span class="z-no">1</span>이슈</strong><span>무엇을 왜 하는지 적기</span><code>[feat] 리뷰 등록</code></a><p>라벨을 붙여 줍니다</p></li>
<li><a href="guide/branch.html"><strong><span class="z-no">2</span>브랜치</strong><span>이슈 상태를 바꿔 만들기</span><code>feat/12-리뷰-등록</code></a><p>브랜치를 만들고 받는 명령을 댓글로 알려 줍니다</p></li>
<li><a href="guide/commit.html"><strong><span class="z-no">3</span>커밋</strong><span>타입을 붙여 저장하기</span><code>feat: 리뷰 등록 구현</code></a><p>이모지를 붙이고 코드 모양을 검사합니다</p></li>
<li><a href="guide/pr.html"><strong><span class="z-no">4</span>PR</strong><span><code>develop</code>에 올리기</span><code>Closes #12</code></a><p>빌드와 테스트를 돌리고 결과를 댓글로 알려 줍니다</p></li>
<li><a href="guide/pr.html"><strong><span class="z-no">5</span>머지</strong><span>승인받고 합치기</span><code>Rebase and merge</code></a><p>이슈를 닫고 브랜치를 지웁니다</p></li>
</ol>

<p class="home-key"><span>내가 하는 일</span><span>자동으로 되는 일</span></p>

Claude Code를 쓴다면 4번은 [`/pr-ready`](guide/skills.html) 하나로 끝납니다. 검사를 돌리고, SQL과 ADR, PR 본문을 준비하고, 승인하면 PR을 올립니다.

자동으로 되는 일의 전체 순서는 [자동화](automation/)에 있습니다.

<details markdown="1"><summary>저장소의 원본 문서</summary>

저장소 `docs/` 폴더에 있는 문서입니다. 가이드보다 자세한 설명이 필요할 때 봅니다.

- [아키텍처 및 패키지 구조](architecture.html): 폴더 구조, 계층 규칙, 이벤트, 빌드가 막는 규칙
- [개발 문서 작성 가이드](design.html): ADR 양식과 PR 흐름도 양식
- [Checkstyle 로컬 적용 가이드](checkstyle-local-setup.html): IntelliJ와 플러그인 설정
- [로컬 모니터링·로깅 가이드](monitoring-logging.html): Kibana와 Grafana 설정
- [저장소 운영](operations.html): 머지 규칙, CI, DB 변경, 배포 준비

</details>

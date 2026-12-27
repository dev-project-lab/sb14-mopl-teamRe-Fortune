---
title: IntelliJ 설정
---
# IntelliJ 설정

프로젝트를 연 뒤 두 가지만 설정하면, 저장할 때마다 코드 모양이 팀 규칙에 맞춰집니다. 각자 한 번만 하면 됩니다.
{: .lead}

<style>
.idea { max-width: 640px; border: 1px solid var(--line-2); border-radius: 12px; overflow: hidden; background: var(--surface); font-size: 14px; line-height: 1.5; }
.idea-bar { padding: 7px 14px; font-weight: 650; color: var(--ink-2); background: var(--sunken); border-bottom: 1px solid var(--line); }
.idea-in { display: grid; grid-template-columns: 190px minmax(0, 1fr); } .idea-tree { padding: 12px 14px; border-right: 1px solid var(--line); background: var(--sunken); color: var(--ink-3); } .idea-tree div { padding: 2px 8px; } .idea-tree .s1 { padding-left: 22px; } .idea-tree .s2 { padding-left: 38px; }
.idea-tree .on { border-radius: 6px; color: var(--surface); background: var(--new); font-weight: 650; } .idea-body { display: grid; align-content: start; gap: 12px; padding: 16px 18px; color: var(--ink); }
.idea-row { display: flex; flex-wrap: wrap; align-items: center; gap: 8px; } .idea-box { padding: 3px 12px; border: 1px solid var(--line-2); border-radius: 6px; } .idea-pop { justify-self: start; border: 1px solid var(--line-2); border-radius: 8px; box-shadow: var(--shadow); } .idea-pop div { padding: 6px 14px; } .idea-pop div + div { border-top: 1px solid var(--line); }
.idea i { display: inline-grid; place-items: center; flex: none; width: 22px; height: 22px; border-radius: 50%; color: var(--surface); background: var(--p0); font: 700 12px/1 var(--mono); vertical-align: middle; } .idea-ck::before { content: "✓"; display: inline-grid; place-items: center; width: 18px; height: 18px; border-radius: 4px; color: var(--surface); background: var(--new); font: 700 12px/1 var(--mono); }
.idea-cap { font-size: 14px; color: var(--ink-3); } .prose .idea + .idea-cap { margin-top: 8px; }
@media (max-width: 560px) { .idea-in { grid-template-columns: minmax(0, 1fr); } .idea-tree { border-right: 0; border-bottom: 1px solid var(--line); } }
</style>

설정 창은 Mac에서 `⌘,`, Windows에서 `Ctrl+Alt+S`로 엽니다.

## 1. 팀 코드 스타일 가져오기

<div class="idea" role="img" aria-label="설정 창의 Editor, Code Style, Java에서 톱니바퀴를 눌러 Import Scheme을 고르는 그림"><div class="idea-bar">Settings</div><div class="idea-in"><div class="idea-tree"><div>Editor</div><div class="s1">Code Style</div><div class="s2 on">Java <i>1</i></div></div><div class="idea-body"><div class="idea-row">Scheme: <span class="idea-box">Default</span><span class="idea-box">⚙</span><i>2</i></div><div class="idea-pop"><div>Import Scheme</div><div>IntelliJ IDEA code style XML <i>3</i></div></div></div></div></div>
<p class="idea-cap">메뉴 위치를 보여 주는 그림입니다. 실제 화면과 조금 다를 수 있습니다.</p>

1. `Editor` → `Code Style` → `Java`로 갑니다.
2. `Scheme` 옆 톱니바퀴를 누릅니다.
3. `Import Scheme` → `IntelliJ IDEA code style XML`을 고르고, 저장소의 `config/checkstyle/intellij-formatter.xml`을 선택합니다.

## 2. 저장할 때 자동으로 정리하기

<div class="idea" role="img" aria-label="설정 창의 Tools, Actions on Save에서 Reformat code와 Optimize imports를 켜는 그림"><div class="idea-bar">Settings</div><div class="idea-in"><div class="idea-tree"><div>Tools</div><div class="s1 on">Actions on Save <i>1</i></div></div><div class="idea-body"><div class="idea-row"><span class="idea-ck"></span>Reformat code <span class="idea-box">Files: Java</span><i>2</i></div><div class="idea-row"><span class="idea-ck"></span>Optimize imports <i>3</i></div></div></div></div>
<p class="idea-cap">메뉴 위치를 보여 주는 그림입니다.</p>

1. `Tools` → `Actions on Save`로 갑니다.
2. `Reformat code`를 켭니다. 들여쓰기와 띄어쓰기를 맞춥니다.
3. `Optimize imports`를 켭니다. 안 쓰는 import를 지우고 순서를 맞춥니다.

이제 `⌘S`(Windows는 `Ctrl+S`)를 누르면 코드가 정리됩니다.

## 그래도 커밋이 막힐 때

| 이럴 때 | 고치는 법 |
| --- | --- |
| 저장해도 모양이 그대로일 때 | `google-java-format` 같은 다른 정리 플러그인을 끕니다. 규칙이 서로 달라 덮어씁니다 |
| `import java.util.*` 때문에 막힐 때 | 필요한 클래스만 하나씩 import합니다 |
| 이름이나 긴 줄 때문에 막힐 때 | 자동으로 고쳐지지 않습니다. 메시지에 나온 줄을 직접 고칩니다 |

커밋하지 않고 검사만 하려면 터미널에서 실행합니다.

```sh
./gradlew checkstyleMain checkstyleTest
```

<details markdown="1"><summary>코드를 쓰는 중에 바로 표시되게 하려면</summary>

`CheckStyle-IDEA` 플러그인을 설치하면 어긋난 곳에 밑줄이 생깁니다. 없어도 커밋할 때 검사하므로 꼭 필요하지는 않습니다.

1. `Tools` → `Checkstyle`에서 버전을 `12.3.0`으로 고릅니다. 저장소의 `build.gradle`과 같은 버전입니다.
2. `Configuration File`의 `+`를 눌러 `config/checkstyle/checkstyle-rules.xml`을 추가합니다.
3. `suppressionFile` 값에 `config/checkstyle/checkstyle-suppressions.xml`의 전체 경로를 넣고 `Active`를 켭니다.

자세한 순서는 [Checkstyle 로컬 적용 가이드](../checkstyle-local-setup.html)에 있습니다.

</details>

다음은 [이슈와 프로젝트 보드](project.html)입니다.

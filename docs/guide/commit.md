---
title: 커밋
---
# 커밋하기

타입, 콜론, 한 칸, 설명 순서로 씁니다. 앞에 붙는 이모지는 훅이 알아서 넣어 줍니다.
{: .lead}

```sh
git commit -m "feat: 리뷰 등록 구현"
```

{% include shot.html src="img/commit-ok.png" size="1280x390" alt="커밋이 성공한 터미널" caption="실제로 실행한 출력입니다." pins="92,40;82.5,63.6" %}

1. 먼저 코드 모양을 검사합니다.
2. 메시지 앞에 이모지를 붙이고 무엇을 바꿨는지 알려 줍니다.

## 타입 고르기

| 타입 | 이럴 때 |
| --- | --- |
| ✨&nbsp;feat | 새 기능을 추가할 때 |
| 🐛&nbsp;fix | 버그를 고칠 때 |
| ♻️&nbsp;refactor | 기능은 그대로 두고 구조나 성능을 고칠 때 |
| 🧪&nbsp;test | 테스트를 추가하거나 고칠 때 |
| 📝&nbsp;docs | 문서를 고칠 때 |
| 🔧&nbsp;chore | 빌드 설정, 라이브러리 등 나머지 |

## 커밋이 취소됐다면

마지막에 나온 `❌` 줄을 보면 둘 중 어느 쪽인지 알 수 있습니다.

### 메시지 형식이 틀렸을 때

{% include shot.html src="img/commit-message.png" size="1280x482" alt="콜론 뒤에 빈칸이 없어 커밋이 취소된 터미널" pins="56.7,61.4;55.8,75.4" %}

1. 막힌 메시지입니다. 여기서는 콜론 뒤에 빈칸이 없습니다.
2. 맞는 형식과 쓸 수 있는 타입입니다. 이모지는 쓰지 않아도 됩니다. 괄호는 관련 ADR이 있을 때만 씁니다.

메시지만 고쳐서 다시 커밋합니다. 아래는 모두 `feat: 리뷰 등록`으로 고칩니다.

| 막히는 메시지 | 이유 |
| --- | --- |
| `feat:리뷰 등록` | 콜론 뒤에 한 칸이 필요합니다 |
| `리뷰 등록` | 타입이 없습니다 |
| `Feat: 리뷰 등록` | 타입은 소문자로 씁니다 |

### 코드 모양이 틀렸을 때

{% include shot.html src="img/commit-style.png" size="1280x662" alt="Checkstyle 규칙 위반으로 커밋이 취소된 터미널" pins="97.2,30.8;59.6,78.4" %}

1. 파일 이름, 줄 번호, 어긴 규칙이 차례로 나옵니다. `ReviewScore.java` 3번째 줄에서 `import java.util.*`를 쓴 것이 문제입니다.
2. 커밋은 되지 않았습니다. 고치던 코드는 그대로 있습니다.

IntelliJ에서 그 파일을 열어 `Reformat Code`와 `Optimize Imports`를 실행하고, 고친 파일을 다시 `git add`한 뒤 커밋합니다. 저장할 때 자동으로 정리되게 하려면 [IntelliJ 설정](intellij.html)을 봅니다.

위쪽에 `[WARN]` 없이 `error:`만 있으면 컴파일 오류입니다. 그 줄부터 고칩니다.

`--no-verify`로 건너뛰어도 PR에서 막힙니다. 코드 모양은 `build`가, 이모지가 붙지 않은 메시지는 `commit-lint`가 막습니다.

<details markdown="1"><summary>이미 한 커밋의 메시지를 고치려면</summary>

마지막 커밋은 이렇게 고칩니다.

```sh
git commit --amend -m "feat: 리뷰 등록 구현"
```

더 앞의 커밋은 목록을 열어 고칩니다.

```sh
git fetch origin
git rebase -i origin/develop
```

1. 고칠 커밋 앞의 `pick`을 `reword`로 바꾸고 저장한 뒤 닫습니다.
2. 메시지 창이 열리면 첫 줄을 고치고 저장한 뒤 닫습니다.

이미 push했다면 `git push --force-with-lease`로 다시 올립니다. 내 작업 브랜치에서만 씁니다.

</details>

<details markdown="1"><summary>타입 뒤에 괄호가 있는 커밋은 뭔가요?</summary>

왜 그렇게 정했는지 남긴 문서([ADR](../adr/))의 번호입니다. 관련 문서가 있을 때만 적고, 평소에는 쓰지 않습니다. `feat(user):`처럼 다른 말을 넣으면 커밋은 되지만 PR의 `build`에서 막힙니다.

```text
♻️refactor(adr-review-01): 중복 검사를 DB 제약으로 변경
```
{: data-name="커밋 메시지"}

</details>

<details markdown="1"><summary>훅이 실행되지 않아요</summary>

훅은 Gradle을 처음 실행할 때 자동으로 켜집니다. 아래 명령을 실행했을 때 `.githooks`가 나와야 합니다.

```sh
git config --get core.hooksPath
```

아무것도 나오지 않으면 `git config --local core.hooksPath .githooks`를 실행합니다.

</details>

다음은 [PR과 머지](pr.html)입니다.

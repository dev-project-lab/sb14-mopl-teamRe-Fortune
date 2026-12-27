---
title: 포맷
---
# 포맷

들여쓰기와 import 순서는 외우지 않아도 됩니다. IntelliJ가 맞춰 주고, 어긋나면 커밋할 때 훅이 막습니다.
{: .lead}

처음 한 번만 [IntelliJ 설정](intellij.html)을 따라 합니다. 그다음부터는 저장할 때마다 맞춰집니다.

## 커밋이 막혔다면

{% include shot.html src="img/format-fail.png" size="1280x662" alt="git commit을 실행하자 import 순서와 중괄호가 걸려 커밋이 취소된 터미널 출력" caption="실제로 실행한 출력입니다. 긴 경로는 ...로 줄였습니다." pins="92.6,30.4" %}

1. 고칠 파일, 줄 번호, 어긴 규칙이 차례로 나옵니다. `UserFacade.java`의 6번째 줄이 `import-grouping`을 어겼습니다. 고치는 법은 아래 표에서 찾습니다.

| 대괄호 안의 이름 | 고치는 법 |
| --- | --- |
| `import-grouping`, `avoid-star-import` | import 정리: `⌃⌥O`, Windows는 `Ctrl+Alt+O` |
| `indentation-space`, `space-…`, `blankline-between-methods` | 코드 정리: `⌘⌥L`, Windows는 `Ctrl+Alt+L` |
| `need-braces` | 한 줄짜리 `if`에도 중괄호를 직접 붙입니다 |
| `line-length-180` | 한 줄이 180자를 넘습니다. 줄을 나눕니다 |
| `list-uppercase-abbr`, `…-camelcase` | [이름](names.html#빌드가-막는-이름)을 바꿉니다 |

고친 뒤 `git add`를 하고 다시 커밋합니다. 커밋하지 않고 검사만 하려면 이렇게 실행합니다.

```sh
./gradlew checkstyleMain checkstyleTest
```

## 직접 신경 쓸 것

IntelliJ가 고쳐 주지 않는 것입니다.

```java
// 안 됨
if (userId == null) return null;

// 이렇게
if (userId == null) {
    return null;
}
```

변수는 한 줄에 하나씩 선언합니다. `int count, total;`은 막힙니다.

<details markdown="1">
<summary>import 순서</summary>

아래 순서로 묶고, 묶음 사이에 빈 줄을 둡니다. 묶음 안에서는 알파벳순입니다.

1. `static`
2. `java`
3. `javax`
4. `org`
5. `net`
6. `com`
7. `jakarta`, `lombok` 같은 나머지
8. `com.sprint.mopl`
</details>

<details markdown="1">
<summary>메시지에 [WARN]이 없고 error만 있어요</summary>

포맷이 아니라 컴파일 오류입니다. 검사하기 전에 컴파일을 먼저 하는데, 이때 실패해도 훅은 "Checkstyle 규칙 위반"이라고 알려 줍니다. `error:`가 적힌 줄부터 고칩니다.
</details>

<details markdown="1">
<summary>어디에 정해져 있나요</summary>

| 파일 | 하는 일 |
| --- | --- |
| `config/checkstyle/checkstyle-rules.xml` | 검사하는 규칙. 하나라도 어기면 빌드가 실패합니다 |
| `config/checkstyle/intellij-formatter.xml` | IntelliJ가 코드를 정리할 때 쓰는 설정 |
| `.editorconfig` | 줄바꿈은 LF, 글자는 UTF-8, 들여쓰기는 Java 4칸, YAML 2칸 |
| `.githooks/pre-commit` | Java 파일을 커밋할 때 검사 실행. `./gradlew`를 한 번 실행하면 자동으로 켜집니다 |

`git commit --no-verify`로 훅을 건너뛰어도 PR의 `build` 검사에서 같은 이유로 막힙니다. 규칙을 바꾸고 싶으면 규칙 파일을 고치는 PR을 올려 팀과 정합니다.
</details>

다음은 [API 명세 맞추기](rule-api.html)입니다.

---
title: PR과 머지
---
# PR 올리고 머지하기

`develop`으로 PR을 열고 본문에 이슈 번호를 적습니다. 검사 3개를 통과하고 2명이 승인하면 머지합니다.
{: .lead}

```text
Closes #12
```
{: data-name="PR 본문"}

이렇게 적으면 머지할 때 이슈가 함께 닫힙니다. 일이 남았으면 `Refs #12`로 적습니다.

## PR 올리기

### Claude Code를 쓴다면

push하기 전에 `/pr-ready`를 입력합니다. 검사 명령을 따로 실행하지 않아도 됩니다. 스킬이 검사하고, 필요한 SQL과 ADR, PR 본문을 만들어 보여 줍니다. 승인하면 커밋하고 push한 뒤 PR까지 올립니다. 쓰는 순서는 [Claude 스킬](skills.html)에 있습니다.

`/pr`은 다른 스킬입니다. PR만 올리고 전체 빌드는 돌리지 않습니다.

### 직접 올린다면

1. Docker를 켜고 PR에서 할 검사를 미리 돌려 봅니다. 마지막 명령에는 [Node.js](https://nodejs.org/)가 필요하고, Windows에서는 Git Bash를 씁니다.

   ```sh
   ./gradlew clean build
   sh scripts/pr-check.sh
   node scripts/adr-check.mjs
   ```

2. `git push -u origin HEAD`로 브랜치를 올립니다.
3. [PR 목록](https://github.com/dev-project-lab/sb14-mopl-teamRe-Fortune/pulls)에서 `New pull request`를 누르고, 합칠 곳이 `develop`인지 확인합니다.
4. 제목은 `[feat] 리뷰 등록`처럼 쓰고, 본문은 양식의 빈칸을 채웁니다. 칸마다 적을 내용은 [개발 문서](docs.html#pr-본문)에 있습니다.

## 올린 뒤 볼 곳

{% include shot.html src="img/pr-header.png" size="1320x168" alt="Conversation, Commits, Checks, Files changed 탭이 나란히 있는 화면" caption="실제 PR #15의 제목 아래에 있는 탭입니다." pins="16.1,75;59.2,75;82.2,75" %}

1. **Conversation**: 테스트 결과와 리뷰가 댓글로 달립니다.
2. **Checks**: 검사가 통과했는지 봅니다.
3. **Files changed**: 바뀐 코드를 봅니다. 줄마다 의견을 남길 수 있습니다.

몇 분 뒤 이런 댓글이 달립니다. 코드를 다시 올리면 같은 댓글이 새 결과로 바뀝니다. 문서만 바꾼 PR에는 달리지 않습니다.

{% include shot.html src="img/pr-comment.png" size="1032x798" alt="Gradle 빌드, 스모크 테스트, 테스트 24개, Checkstyle이 모두 통과했다는 댓글" pins="80.4,56.4;80.4,82.2" %}

1. 실패한 테스트가 있으면 표 아래에 테스트 이름과 이유가 나옵니다.
2. 커버리지는 참고용이라 낮아도 머지를 막지 않습니다.

## 검사가 실패했다면

`Checks` 탭에서 빨간 `X`가 붙은 검사를 누르면 이 화면이 열립니다. 아래는 통과한 예입니다.

{% include shot.html src="img/pr-job.png" size="1800x1196" alt="build 검사의 단계가 순서대로 보이는 화면" caption="실제 PR #15의 build 검사입니다." pins="21.7,34.3;58.6,83.6" %}

1. 실패한 검사를 고릅니다.
2. 단계 중 빨간 `X`가 붙은 줄을 눌러 펼치면 이유가 나옵니다. GitHub에 로그인해야 보입니다.

| 검사 | 막혔을 때 고치는 법 |
| --- | --- |
| `build`{: style="white-space:nowrap"} | 위 댓글에서 실패한 테스트, Checkstyle, 스모크 테스트를 보고 고친 뒤 다시 push합니다. 컴파일 오류나 머지된 SQL을 고친 것처럼 댓글에 이유가 없으면 위 화면에서 빨간 `X` 단계를 펼쳐 봅니다 |
| `commit-lint`{: style="white-space:nowrap"} | 실행 기록에 나온 [커밋 메시지](commit.html)를 고치고 `git push --force-with-lease`로 올립니다 |
| `branch-name-check`{: style="white-space:nowrap"} | `git branch -m 맞는이름`으로 바꾸고 `git push -u origin HEAD`로 올린 뒤 PR을 새로 엽니다 |

이 셋을 모두 통과해야 머지할 수 있습니다. 검사마다 하는 일은 [CI/CD 흐름](cicd.html)에 있습니다.

## 리뷰하고 머지하기

코드 모양은 검사가 봅니다. 사람은 완료 조건, 실패하는 경우, 권한, 테스트를 봅니다. 아래는 검사가 잡지 못하므로 함께 봅니다.

- **승인:** 작성자를 뺀 2명에게 받습니다. GitHub가 막지 않으므로 머지하기 전에 직접 확인합니다.
- **이름:** [팀이 정한 이름](names.html#팀이-정한-이름)대로 씁니다. 없으면 예외를 던지는 조회는 `getUser`, 없을 수도 있으면 `findUser`입니다.
- **계층:** `application`에서 `Request`를 import하지 않고, Facade가 자기 Repository를 부르지 않습니다.
- **SQL:** UNIQUE, FK, 인덱스, 범위를 정한 CHECK가 Entity와 같은지, 데이터가 있는 DB에서도 실행되는지 봅니다.

리뷰에 달린 수정 제안을 `Commit suggestion`으로 받을 때는 **제목을 `🐛fix: 설명`으로 바꿉니다.** GitHub에서 만든 커밋에는 이모지가 자동으로 붙지 않아, 처음 적혀 있는 제목 그대로면 `commit-lint`가 막습니다.

머지는 `Rebase and merge`로 합니다. 다른 방식은 눌러도 되지 않습니다. 머지하면 작업 브랜치는 자동으로 지워집니다.

### 브랜치 최신으로 맞추기

검사를 통과한 뒤 다른 PR이 먼저 머지되면 `This branch is out-of-date with the base branch`가 나오고 머지할 수 없습니다. 최신 `develop`과 합쳐도 괜찮은지 다시 봐야 하기 때문입니다.

1. `Update branch` 옆 화살표를 누르고 `Update with rebase`를 고릅니다. 검사가 다시 돕니다.
2. 통과하면 머지합니다. 이미 받은 승인은 그대로 남습니다.
3. 이 브랜치에서 더 작업하려면 먼저 `git pull --rebase`로 내 컴퓨터에도 받습니다.

`build`에서 SQL 순서가 틀렸다고 나오면 [파일 이름의 시각을 바꿉니다](db.html#sql-순서가-틀렸다면).

<details markdown="1" id="최신-develop-가져오기"><summary>충돌이 나서 머지할 수 없어요, 최신 develop을 가져오고 싶어요</summary>

충돌은 다른 사람이 같은 곳을 먼저 고쳐 `develop`에 넣었을 때 납니다. 최신 `develop`만 가져올 때도 방법은 같습니다. 내 커밋을 최신 `develop` 뒤로 옮기면서 고칩니다. 커밋하지 않은 변경이 있으면 시작되지 않으니 먼저 커밋합니다.

```sh
git fetch origin
git rebase origin/develop
```

1. 충돌이 난 파일을 고치고 `git add 파일이름`을 실행합니다.
2. `git rebase --continue`를 실행합니다. 커밋 메시지 창이 열리면 그대로 저장하고 닫습니다. 충돌이 또 나오면 1번부터 다시 합니다.
3. 끝나면 `git push --force-with-lease`로 올립니다.

도중에 그만두려면 `git rebase --abort`를 실행합니다. GitHub의 `Resolve conflicts` 버튼은 쓰지 않습니다. 머지 커밋이 생겨 `Rebase and merge`가 다시 막힐 수 있습니다.

</details>

<details markdown="1"><summary>승인이 없는데도 머지 버튼이 눌려요</summary>

팀 규칙은 작성자를 뺀 2명의 승인입니다. 지금은 GitHub에서 승인 수를 확인하지 않게 해 두어 버튼이 눌립니다.

</details>

<details markdown="1"><summary>main에 올릴 때</summary>

`main`에는 `develop`에서만 PR을 열 수 있습니다. 본문에 포함된 이슈와 바뀐 내용을 적고, `Create a merge commit`으로 합칩니다.

</details>

다음은 [Claude 스킬](skills.html)입니다.

# 팀 작업 흐름

1. [이슈 양식](.github/ISSUE_TEMPLATE)에서 feat, fix, refactor, test, docs, chore 중 하나를 선택합니다. 제목은 `[feat] 리뷰 등록`처럼 쓰고 완료 조건과 제외 범위를 적습니다.
2. 팀원이 이슈를 열면 develop 기준의 작업 브랜치가 생성됩니다. GitHub Actions에서 실제 이름을 확인하고 아래 예시의 번호와 제목을 바꿉니다.
3. 기능과 버그는 실패 테스트를 먼저 작성하고 구현 후 필요한 리팩터링을 합니다. 외부 계약이 달라지면 [설계 문서](docs/design.md)도 갱신합니다.
4. `./gradlew clean build` 후 작업 브랜치를 푸시하고 develop 대상 PR을 작성합니다. `Refs #12`로 연결하고 검증 결과와 리뷰 요청을 남깁니다.
5. 리뷰어는 완료 조건, 실패 경로, 권한, 데이터 호환성, 테스트를 확인합니다. 기본 브랜치 main으로 올릴 때는 같은 저장소 develop에서 PR을 열고 닫을 이슈에 `Closes #12`를 적습니다.

```sh
git fetch origin
git switch --track origin/feat/12-리뷰-등록
# 자동 생성에 실패한 경우에만 위 switch 대신 실행
# git switch -c feat/12-리뷰-등록 origin/develop
```

## 커밋과 검증

첫 줄은 Gitmoji와 타입을 붙이고 선택적으로 소문자 영문, 숫자, 하이픈으로 범위를 표시합니다.

```text
🧪test(review): 중복 등록 실패 조건 추가
✨feat(review): 리뷰 등록 구현
♻️refactor(review): 중복 검사 분리
```

[README](README.md)의 Git 설정을 한 번 실행하면 커밋 전에 Checkstyle과 메시지를 검사합니다. 기존 훅 경로가 있다면 먼저 `git config --get core.hooksPath`로 확인하세요. IntelliJ 포매터는 [설정 파일](config/checkstyle/intellij-formatter.xml)을 가져옵니다. CI에서는 PR에 포함된 개별 커밋도 검사합니다.

테스트는 생성한 데이터만 정리합니다. 개발용 DB와 서버를 공유하므로 전체 스키마 삭제나 Redis FLUSHALL은 사용하지 않습니다.

## Claude Code 스킬

Claude Code를 쓴다면 PR을 올릴 때 `/ship`을 실행합니다. 필요한 SQL과 ADR, PR 본문을 준비해 보여 주고, 승인하면 한 번에 push합니다. 커밋 이름에 ADR 번호를 넣을 수 있도록 **push하기 전에** 실행합니다.

| 스킬 | 하는 일 |
| --- | --- |
| `/ship` | 아래 셋을 차례로 실행하고 한 번에 push |
| `/migrate` | 바뀐 Entity에 맞춰 SQL을 만들고 검증 |
| `/adr` | 커밋에서 ADR로 남길 후보를 찾고 문서를 작성 |
| `/pr` | PR 템플릿을 채워 올리고, 끝난 항목을 이슈에 체크 |

`gh auth login`으로 GitHub에 로그인하고 Docker를 켜 둬야 합니다. 스킬 내용은 `.claude/skills/`에 있습니다.

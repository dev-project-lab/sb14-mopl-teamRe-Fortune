# 저장소 운영

저장소를 관리하는 사람이 보는 문서입니다. 지금 걸려 있는 규칙, CI와 연결된 도구, DB 변경과 배포 준비를 다룹니다.

## 저장소 설정

GitHub의 Rulesets에 `protect-develop`과 `protect-main`이 있습니다. 관리자도 건너뛸 수 없습니다.

| 대상 | 필수 검사 | 머지 방식 |
| --- | --- | --- |
| develop | `branch-name-check`, `commit-lint`, `build` | Rebase |
| main | `main-only-from-develop`, `build` | Merge commit |

- 두 브랜치 모두 PR로만 들어갑니다. 강제 push와 브랜치 삭제는 막혀 있습니다.
- 팀은 작성자를 뺀 2명의 승인을 받기로 했습니다. 지금 설정은 0명이라 GitHub가 막지 않으므로, 승인을 받았는지 직접 확인하고 머지합니다.
- develop으로 가는 PR은 최신 `develop`에서 검사를 통과해야 합니다. 그사이 다른 PR이 머지됐으면 [브랜치를 최신으로 맞춥니다](guide/pr.html#브랜치-최신으로-맞추기). 먼저 머지된 SQL과 순서가 엇갈리는 일을 막습니다.
- `issue-notice`는 이슈 연결을 알려 줍니다. 필수가 아닙니다. ADR 문서의 빈칸과 번호는 `build`가 막습니다.
- 이슈가 `In progress`가 되면 워크플로가 브랜치를 만듭니다. 만드는 규칙은 [이슈와 브랜치](guide/branch.html)에 있습니다.

**저장소를 새로 만들 때**는 `scripts/setup-github.sh`로 `develop` 브랜치, 라벨, Ruleset을 만듭니다. 이미 있는 것은 고치지 않습니다.

1. 새 저장소에 `main`을 먼저 만들고 GitHub CLI로 로그인합니다.
2. 스크립트의 `repo`를 새 저장소로 바꿉니다. 지금은 이 저장소로 고정되어 있어, 그대로 실행하면 이 저장소에 만듭니다.
3. Ruleset 값도 고칩니다. 승인 1명에 관리자 예외가 있고 머지 방식을 정하지 않아 지금 설정과 다릅니다.
4. 옵션 없이 실행해 첫 줄의 저장소 이름과 빠진 것을 확인합니다.
5. 맞으면 관리자가 `--apply`를 붙여 실행합니다.

## CI와 외부 연동

- **빌드 생략([build.yml](https://github.com/dev-project-lab/sb14-mopl-teamRe-Fortune/blob/develop/.github/workflows/build.yml))**: PR에서 `docs/**`, `*.md`, 이슈와 PR 양식, `.coderabbit.yaml`, `discord-notify.yml`만 바뀌면 빌드를 건너뛰고 바로 통과합니다.
- **PR 품질 댓글([ci-report.mjs](https://github.com/dev-project-lab/sb14-mopl-teamRe-Fortune/blob/develop/scripts/ci-report.mjs))**: 테스트 결과, Checkstyle 위반, JaCoCo 커버리지를 댓글 하나에 모으고 새 커밋마다 고칩니다. 커버리지(권장 80%)는 참고용이라 낮아도 빌드를 막지 않습니다.
- **AI 코드 리뷰([.coderabbit.yaml](https://github.com/dev-project-lab/sb14-mopl-teamRe-Fortune/blob/develop/.coderabbit.yaml))**: CodeRabbit이 `develop`으로 가는 PR에 한국어로 의견을 남깁니다. 저장소에 [CodeRabbit GitHub App](https://github.com/apps/coderabbitai)이 설치되어 있어야 합니다.
- **Discord PR 알림([discord-notify.yml](https://github.com/dev-project-lab/sb14-mopl-teamRe-Fortune/blob/develop/.github/workflows/discord-notify.yml))**: 지금은 꺼 두었습니다. 켜면 PR을 열 때, 승인하거나 수정을 요청할 때, 머지할 때 알림을 보냅니다. Draft로 연 PR은 `Ready for review`로 바꿀 때 알립니다. 저장소 시크릿 `DISCORD_WEBHOOK_URL`이 없으면 오류 없이 건너뜁니다.

## DB 변경과 ERD

DB 구조를 바꾸려면 `src/main/resources/db/migration/`에 `V날짜_시각__설명.sql` 파일을 추가하고 Entity도 같은 PR에서 맞춥니다.

```sql
-- V20261226_1400__add_nickname.sql
ALTER TABLE users ADD COLUMN nickname VARCHAR(50);
COMMENT ON COLUMN users.nickname IS '별명';
```

- 모든 테이블과 컬럼에 `COMMENT`로 한글 설명을 적습니다. 빠지면 `docs` 검사가 실패합니다. ERD에는 `이름: 설명` 중 이름이 상자에 표시됩니다.
- ERD는 [docs.yml](https://github.com/dev-project-lab/sb14-mopl-teamRe-Fortune/blob/develop/.github/workflows/docs.yml)이 SQL로 만듭니다. PR에서는 실행 화면의 `erd-preview.html`로 확인하고, `develop`에 머지되면 [ERD 화면](https://dev-project-lab.github.io/sb14-mopl-teamRe-Fortune/erd/)에 배포됩니다.
- 새 테이블은 `미분류` 구역에 놓입니다. 옮기려면 `scripts/erd/erd-layout.json`의 원하는 구역에 테이블 이름을 추가합니다.
- 로컬에서 보려면 Docker를 켜고 `node scripts/erd/build.mjs`를 실행한 뒤 `build/erd/index.html`을 엽니다.

앱과 테스트는 시작할 때 아직 실행하지 않은 SQL을 Flyway로 실행하고, 테이블과 Entity를 비교합니다. SQL 파일 이름이 틀렸거나, 컬럼이 없거나, 타입이 다르면 시작하지 않습니다. enum 값과, Entity에 적은 NOT NULL, 길이, 자릿수는 `EntityColumnTest`가 비교합니다. UNIQUE, FK, 인덱스, 범위를 정한 CHECK는 잡지 못하므로 리뷰에서 직접 확인합니다.

**`develop`에 머지된 SQL은 고치거나 지우지 않습니다.** 이미 실행한 DB에서 앱이 켜지지 않기 때문에 CI가 막습니다. 바꿀 것이 있으면 새 SQL 파일을 추가합니다.

## 빌드와 실행 확인

`develop`과 `main`으로 가는 PR과 머지에서 [빌드 워크플로](https://github.com/dev-project-lab/sb14-mopl-teamRe-Fortune/blob/develop/.github/workflows/build.yml)가 돕니다. Actions 화면에서 직접 다시 돌릴 수도 있습니다. 로컬에서 똑같이 해 보려면 JDK 17과 `.env`를 준비하고 차례로 실행합니다.

```sh
docker compose up -d --wait postgres redis
./gradlew --no-daemon clean build
scripts/smoke-test.sh
```

`scripts/smoke-test.sh`는 빌드한 JAR을 18081 포트로 켜서 상태를 확인하고 끕니다. 실패하면 `build/smoke.log`를 봅니다. 다 봤으면 `docker compose down`으로 DB와 Redis를 끕니다.

## 배포 준비

`main` 빌드가 통과하면 Actions 실행 화면에 `mopl-커밋SHA` 이름으로 JAR과 SHA-256 체크섬을 14일 동안 보관합니다. 압축을 푼 폴더에서 `shasum -a 256 -c mopl.jar.sha256`으로 확인합니다.

### AWS에 배포

비용을 아끼려고 **테스트와 발표 기간에만 켭니다.** 켜 두면 `main`에 머지할 때마다 `build.yml`의 `deploy`가 이미지를 ECR에 올리고 ECS의 앱을 새 버전으로 바꿉니다. 꺼 두면 `deploy`를 건너뜁니다. 구성은 [인프라](infra/) 탭의 1차 MVP이고 코드는 `infra/`에 있습니다. Redis는 쓰는 기능이 생기면 `infra/main.tf`의 `redis`를 `true`로 바꿔 켭니다. 아직 쓰는 코드가 없는 S3도 만들지 않았습니다.

- 새 버전이 켜지지 않으면 ECS가 이전 버전으로 되돌리고 `deploy`가 빨간불이 됩니다. 로그는 CloudWatch의 `/ecs/mopl`에 있습니다.
- **되돌려도 DB는 그대로입니다.** 배포하는 동안에는 이전 버전과 새 버전이 함께 돌아가므로, 이전 버전도 돌아가는 SQL만 올립니다.
- 비밀 값은 Parameter Store의 `/mopl/prod/`에만 둡니다. 코드, GitHub, Terraform 상태 파일에는 없습니다.
- 도메인을 정하기 전이라 HTTP입니다. 주고받는 내용이 암호화되지 않으니 **실제로 쓰는 비밀번호로 가입하거나 로그인하지 않습니다.**

### AWS 켜고 끄기

AWS 계정을 관리하는 사람만 합니다. AWS CLI, Terraform 1.11 이상, `gh`가 필요합니다.

```sh
aws login --profile mopl
sh scripts/aws.sh on     # 만들 것을 보여 주고, yes를 적으면 만든 뒤 main을 배포한다
sh scripts/aws.sh off    # 지울 것을 보여 주고, yes를 적으면 모두 지운다. DB 내용과 로그도 사라진다
```

켤 때마다 서버 주소가 바뀝니다. 새 주소는 저장소 변수 `APP_URL`에 들어갑니다. `infra/`를 고쳤을 때도 `on`을 다시 실행합니다.

앱 설정(`app.tf`의 환경 변수, CPU, 메모리)을 바꾸면 다음 배포부터 적용됩니다.

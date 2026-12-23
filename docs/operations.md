# 저장소 운영

## 최초 설정

1. GitHub CLI로 로그인한 뒤 `scripts/setup-github.sh`를 실행해 누락된 `develop` 브랜치, 라벨, 브랜치 보호 Ruleset(`protect-develop`, `protect-main`)을 확인합니다. 관리자가 `scripts/setup-github.sh --apply`를 실행하면 없는 항목만 생성합니다.
2. 초기 설정 PR을 develop에 병합한 후 develop → main PR을 엽니다. 이슈 양식과 이슈 생성 워크플로는 기본 브랜치 main에 반영된 뒤 확인합니다. 기존 main의 자동 생성 작업은 별도 TOKEN을 참조합니다. 새 버전은 기본 GitHub 토큰과 contents 쓰기 권한을 사용합니다.
3. 팀원이 실제 작업 이슈를 열어 라벨과 브랜치 생성을 확인합니다. 자동 생성은 OWNER, MEMBER, COLLABORATOR에 한정합니다.
4. 브랜치 보호 Ruleset은 `develop`/`main` 모두 삭제·강제 푸시 금지, PR + 1명 승인, 아래 필수 검사 통과를 요구하며 저장소 관리자(Admin)에게 예외 권한이 부여됩니다.

| 대상 | 필수 검사 |
| --- | --- |
| develop | `branch-name-check`, `commit-lint`, `build` |
| main | `main-only-from-develop`, `build` |

`issue-notice`는 이슈 연결 안내용이며 필수 검사에서 제외합니다.

## CI · 품질 리포트 · 외부 연동

- **스마트 빌드([build.yml](../.github/workflows/build.yml))**: PR에서 `docs/**`, `*.md`, 이슈/PR 템플릿, `.coderabbit.yaml`, `discord-notify.yml`만 바뀐 경우 Docker·Gradle 빌드를 생략하고 즉시 통과 처리합니다.
- **PR 테스트·품질 댓글([ci-report.mjs](../scripts/ci-report.mjs))**: PR마다 JUnit 테스트 결과, Checkstyle 위반 내역, JaCoCo 라인/브랜치 커버리지를 하나의 댓글로 갱신합니다. 커버리지(권장 80%)는 참고용이며 빌드를 차단하지 않습니다.
- **AI 코드 리뷰([.coderabbit.yaml](../.coderabbit.yaml))**: `develop` 대상 PR에 한국어 자동 리뷰를 수행합니다. GitHub 저장소 관리자가 [CodeRabbit GitHub App](https://github.com/apps/coderabbitai)을 저장소에 설치하면 바로 동작합니다.
- **Discord 알림([discord-notify.yml](../.github/workflows/discord-notify.yml))**: PR 오픈(Draft 제외)·리뷰 승인/수정 요청·머지 시 Discord 채널로 알림을 보냅니다. GitHub 저장소 `Settings → Secrets and variables → Actions`에 `DISCORD_WEBHOOK_URL` 시크릿을 등록하면 활성화되며, 미등록 시 오류 없이 건너뜁니다.

## DB 변경과 ERD

DB 구조를 바꾸려면 `src/main/resources/db/migration/`에 `V날짜_시각__설명.sql` 파일을 추가하고 Entity도 같은 PR에서 맞춥니다.

```sql
-- V20261226_1400__add_nickname.sql
ALTER TABLE users ADD COLUMN nickname VARCHAR(50);
COMMENT ON COLUMN users.nickname IS '별명';
```

- 모든 테이블과 컬럼에 `COMMENT`로 한글 설명을 적습니다. 빠지면 `docs` 검사가 실패합니다. ERD에는 `이름: 설명` 중 이름이 상자에 표시됩니다.
- ERD는 [docs.yml](../.github/workflows/docs.yml)이 SQL로 만듭니다. PR에서는 실행 화면의 `erd-preview.html`로 확인하고, `develop`에 머지되면 [문서 사이트](https://dev-project-lab.github.io/sb14-mopl-teamRe-Fortune/erd/)에 배포됩니다.
- 새 테이블은 `미분류` 구역에 놓입니다. 옮기려면 `scripts/erd/erd-layout.json`의 원하는 구역에 테이블 이름을 추가합니다.
- 로컬에서 보려면 Docker를 켜고 `node scripts/erd/build.mjs`를 실행한 뒤 `build/erd/index.html`을 엽니다.

앱과 테스트는 시작할 때 아직 실행하지 않은 SQL을 Flyway로 실행하고, 테이블과 Entity를 비교합니다. 컬럼이 없거나 타입이 다르면 시작하지 않습니다. NOT NULL, 길이, UNIQUE, CHECK, FK가 다른 것은 잡지 못하므로 리뷰에서 직접 확인합니다.

**`develop`에 머지된 SQL은 고치거나 지우지 않습니다.** 이미 실행한 DB에서 앱이 켜지지 않기 때문에 CI가 막습니다. 바꿀 것이 있으면 새 SQL 파일을 추가합니다.

## 빌드와 인수 확인

두 브랜치 대상 PR과 push에서 [빌드 워크플로](../.github/workflows/build.yml)가 실행됩니다. Actions에서 수동 재실행도 가능합니다. 로컬에서 재현하려면 JDK 17을 설정한 뒤 아래 순서로 실행합니다.

```sh
docker compose up -d --wait --wait-timeout 90
./gradlew --no-daemon clean build
scripts/smoke-test.sh
docker compose down
```

마지막 기동 검사는 18081 포트에서 실행 JAR의 Actuator 상태를 확인하고 프로세스를 종료합니다. 실패하면 build/smoke.log를 확인합니다.

## 배포 준비

main push가 통과하면 Actions 실행 화면에 mopl-커밋SHA 이름으로 JAR과 SHA-256 체크섬을 14일 보관합니다. 압축 해제 후 해당 폴더에서 `shasum -a 256 -c mopl.jar.sha256`로 확인합니다.

서버 배포는 보류합니다. 팀에서 대상 인프라, 환경별 비밀값 주입, 승인 주체, DB 변경 순서, 상태 검사와 이전 버전 복구 기준을 결정한 뒤 배포 단계를 연결합니다.

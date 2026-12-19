# 저장소 운영

## 최초 설정

1. GitHub CLI로 로그인한 뒤 `scripts/setup-github.sh`를 실행해 누락된 develop과 라벨을 확인합니다. 관리자가 `scripts/setup-github.sh --apply`를 실행하면 없는 항목만 생성합니다.
2. 초기 설정 PR을 develop에 병합한 후 develop → main PR을 엽니다. 이슈 양식과 이슈 생성 워크플로는 기본 브랜치 main에 반영된 뒤 확인합니다. 기존 main의 자동 생성 작업은 별도 TOKEN을 참조합니다. 새 버전은 기본 GitHub 토큰과 contents 쓰기 권한을 사용합니다.
3. 팀원이 실제 작업 이슈를 열어 라벨과 브랜치 생성을 확인합니다. 자동 생성은 OWNER, MEMBER, COLLABORATOR에 한정합니다.
4. 아래 검사들이 실제로 실행된 후 Settings → Rules → Rulesets에서 대상 브랜치별로 PR 필수, 강제 푸시 및 삭제 제한을 검토합니다. 승인 인원과 예외 권한은 팀 합의 후 적용합니다.

| 대상 | 필수 검사 후보 |
| --- | --- |
| develop | branch-name-check, commit-lint, build |
| main | main-only-from-develop, build |

issue-notice는 이슈 연결 안내용입니다. 필수 검사에서 제외합니다.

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

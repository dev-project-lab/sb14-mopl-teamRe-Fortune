[![codecov](https://codecov.io/gh/dev-project-lab/sb14-mopl-teamRe-Fortune/graph/badge.svg?token=0OUTDMUAJY)](https://codecov.io/gh/dev-project-lab/sb14-mopl-teamRe-Fortune)

# MOPL 백엔드

Java 17 · Spring Boot 4.2 · Gradle Wrapper · PostgreSQL 15 · Redis 7

현재는 웹 앱 기동, 요청 로깅, 데이터 연결과 빌드를 검증할 수 있습니다. 도메인 기능은 아직 구현 전입니다.

## 처음 실행하기

JDK 17과 Docker Compose v2 이상을 준비합니다. 저장소 루트에서 실행하세요. Windows에서는 Git Bash를 사용할 수 있습니다.

```sh
java -version
docker compose version
cp .env.example .env
git config --local core.hooksPath .githooks
docker compose up -d --wait
./gradlew clean build
./gradlew bootRun --args='--spring.profiles.active=local'
```

`.env`에는 로컬 DB 계정이 들어 있습니다. 없으면 DB가 켜지지 않습니다. 값은 고치지 않아도 되고, Git에는 올라가지 않습니다.

앱을 켜면 `ADMIN_EMAIL`, `ADMIN_PASSWORD`로 첫 관리자(`ADMIN`) 계정을 만듭니다. 같은 이메일의 계정이 이미 있으면 만들지 않습니다.

- 두 값이 없거나, 이메일 형식이 아니거나, 비밀번호가 8자보다 짧으면 앱과 통합 테스트가 켜지지 않습니다.
- 전에 만든 `.env`가 있으면 `.env.example`의 두 줄을 옮겨 적습니다.
- 계정을 만든 뒤에 `ADMIN_PASSWORD`를 바꿔도 기존 계정의 비밀번호는 바뀌지 않습니다.

다른 터미널에서 `curl -fsS http://localhost:8080/actuator/health`를 실행해 `"status":"UP"`을 확인합니다. 앱은 Ctrl+C로 종료하고 DB와 Redis는 `
docker compose down`으로 중지합니다. PostgreSQL 데이터는 볼륨에 남습니다.

| 용도          | PostgreSQL                      | Redis               |
|-------------|---------------------------------|---------------------|
| local       | 127.0.0.1:15432 / mopl / public | 127.0.0.1:16379 / 0 |
| Gradle test | Testcontainers가 띄우는 별도 컨테이너 (랜덤 포트) | 별도 컨테이너 (랜덤 포트)   |

로컬 전용 계정은 [.env.example](.env.example)에 있습니다. `local` 프로필로 `bootRun`을 실행하면 `spring-boot-docker-compose`가 PostgreSQL·Redis
컨테이너를 자동으로 시작합니다(`start_only` 정책이라 앱 종료 시 컨테이너는 유지됩니다). 테스트(`./gradlew clean build`)는 Testcontainers로 테스트 전용 PostgreSQL·Redis
컨테이너를 따로 띄우므로 로컬 DB와 완전히 분리됩니다. `docker compose up`은 필요 없고 Docker만 켜져 있으면 됩니다. 컨테이너는 테스트가 끝나면 삭제됩니다.

외부 키(JWT, 소셜 로그인, 메일 등)나 포트 변경이 필요하면 `.env`를 고칩니다. 앱 기동 시 자동으로 읽힙니다. IDE에서 테스트를 직접 실행하면 `test` 프로필을 지정하세요. DB가 필요한 테스트는 `@Import(PostgresTestConfig.class)`를 붙여야 격리된 컨테이너에 연결됩니다.

## API를 직접 부를 때 (CSRF)

GET이 아닌 요청(POST, PATCH, DELETE)은 `XSRF-TOKEN` 쿠키 값을 `X-XSRF-TOKEN` 헤더에 넣어야 합니다. 없거나 다르면 403입니다.

- **화면, Swagger:** 자동으로 넣습니다.
- **curl, Postman:** 먼저 `GET /api/auth/csrf-token`으로 쿠키를 받고, 그 값을 헤더와 쿠키에 함께 보냅니다.

```sh
curl -s -c cookies.txt http://localhost:8080/api/auth/csrf-token
TOKEN=$(awk '$6=="XSRF-TOKEN"{print $7}' cookies.txt)
curl -b cookies.txt -c cookies.txt -H "X-XSRF-TOKEN: $TOKEN" \
  -d 'username=이메일' -d 'password=비밀번호' http://localhost:8080/api/auth/sign-in
# 로그인하면 토큰이 바뀌므로 다시 읽습니다
TOKEN=$(awk '$6=="XSRF-TOKEN"{print $7}' cookies.txt)
```

- **테스트:** MockMvc 요청에 `.with(csrf())`를 붙입니다(`SecurityMockMvcRequestPostProcessors.csrf`).

## 팀 작업

- [기여 가이드](CONTRIBUTING.md)에서 이슈, 커밋, PR 순서를 확인합니다.
- [개발 문서 작성 가이드](docs/design.md)에서 ADR과 PR 흐름도 양식을 복사합니다.
- [Checkstyle 로컬 적용 가이드](docs/checkstyle-local-setup.md)에서 IntelliJ 플러그인, 저장 시 자동 정리, hook 설정을 확인합니다.
- [로컬 모니터링·로깅 가이드](docs/monitoring-logging.md)에서 Grafana, Prometheus(모니터링)와 ELK(로깅)를 로컬에 띄우는 방법을 확인합니다. 두 스택은 기본으로 꺼져 있습니다.
- [ERD](https://dev-project-lab.github.io/sb14-mopl-teamRe-Fortune/erd/)에서 `develop` 기준 테이블 구조를 확인합니다. DB를 바꾸는 방법은 [저장소 운영 가이드](docs/operations.md#db-변경과-erd)에 있습니다.
- [저장소 운영 가이드](docs/operations.md)에서 초기 설정, 필수 검사 후보와 배포 전 논의 항목을 확인합니다.

## 실행이 막히면

- 포트 충돌은 `docker compose ps`와 기존 컨테이너를 확인합니다. DB와 Redis 포트를 바꾸면 local 설정도 함께 수정합니다. 테스트는 랜덤 포트를 쓰므로 영향이 없습니다.
- `Found non-empty schema(s) "public" but no schema history table` 오류는 Flyway를 쓰기 전에 만든 로컬 DB가 남아 있을 때 납니다. `docker compose down` 뒤에 `docker volume rm mopl_pgdata`로 로컬 DB를 비우고 다시 실행합니다. 로컬 DB의 데이터는 모두 지워집니다.
- DB 기동 오류는 `docker compose logs postgres redis`, 앱 오류는 `logs/app.log`에서 확인합니다. 로그 원문에 포함된 인증 정보나 개인정보를 공개 이슈에 올리지 마세요.
- 테스트가 `Could not find a valid Docker environment`로 실패하면 Docker Desktop이 켜져 있는지 확인합니다.
- 테스트 결과는 `build/reports/tests/test/index.html`, 스타일 위반은 `build/reports/checkstyle/`에서 확인합니다.

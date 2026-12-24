# 로컬 실행 (공통)

Spring 앱은 호스트(IntelliJ 또는 `bootRun`)에서 직접 실행하고, 나머지는 컨테이너로 띄웁니다. 로깅과 모니터링은 별도 스택입니다.

| 구분 | 스택 | compose 파일 | 보는 곳 |
|------|------|--------------|---------|
| 로깅 | Elasticsearch + Logstash + Kibana (ELK) | `compose.elk.yaml` | Kibana |
| 모니터링 | Prometheus + Grafana (+ postgres/redis exporter) | `compose.monitoring.yaml` | Grafana |

두 스택은 **기본으로 꺼져 있고** PostgreSQL·Redis만 뜹니다. 켜려면 `.env`에 아래 줄을 넣습니다. 하나만 켜려면 `elk` 또는 `monitoring`만 적습니다.

```sh
COMPOSE_PROFILES=elk,monitoring
```

`local` 프로필로 앱을 실행하면 `spring-boot-docker-compose`가 PostgreSQL·Redis와 `.env`에서 켠 스택을 자동으로 띄웁니다. 별도 명령은 필요 없습니다.

```sh
# 앱 실행 (IntelliJ에서 local 프로필로 실행해도 같다). 컨테이너도 함께 뜬다.
./gradlew bootRun --args='--spring.profiles.active=local'
```

`start_only` 정책이라 앱을 종료해도 컨테이너는 계속 켜져 있습니다. 끄거나 앱 없이 스택만 띄울 때는 직접 명령을 씁니다.

```sh
docker compose up -d --wait                       # 앱 없이 실행 (DB·Redis + .env 에서 켠 스택)
docker compose --profile '*' up -d --wait         # .env 와 상관없이 전체 실행
docker compose --profile '*' down                 # 전체 중지 (데이터 유지)
docker compose --profile '*' down -v              # 전체 중지 + 데이터 삭제
```

**알아 둘 점**

- **Docker Compose v2.20 이상**이 필요합니다(`include` 사용). `docker compose version`으로 확인하세요.
- **앱 기동은 ELK·모니터링을 기다리지 않습니다.** 두 스택의 서비스에는 `org.springframework.boot.ignore` 라벨이 붙어 있어서, `bootRun`이 컨테이너를 띄우기만 하고 healthy가 될 때까지 기다리지는 않습니다(기다리면 첫 실행 때 기본 제한 2분을 넘겨 앱 기동이 실패할 수 있습니다). 서비스 간 순서(예: Kibana는 Elasticsearch 이후)는 각 compose 파일의 `depends_on`과 healthcheck가 맡습니다.
- 모든 포트는 `127.0.0.1`에만 바인딩한 **로컬 전용 설정**입니다. 인증이 꺼져 있으므로 외부에 그대로 노출하지 마세요.

---

# 로깅 (ELK)

앱 로그를 Elasticsearch에 저장하고 Kibana에서 검색합니다.

| 서비스 | 주소 | 역할 |
|--------|------|------|
| Kibana | http://localhost:5601 | 로그 검색·시각화 |
| Elasticsearch | http://localhost:19200 | 로그 저장소 (API) |
| Logstash | (외부 포트 없음) | 로그 파일 읽기·파싱 |

## 로그가 흐르는 길

```
Spring 앱 ─ ./logs/app.log ─▶ Logstash ─▶ Elasticsearch ─▶ Kibana
```

logback이 쓰는 `logs/app.log`를 Logstash가 읽습니다. 스택트레이스처럼 여러 줄인 로그는 한 건으로 합치고, 시각·스레드·레벨·로거·요청 IP·사용자 ID·메서드·URL·메시지 필드로 나눠 `mopl-app-날짜` 인덱스에 저장합니다.

컨테이너(postgres, redis 등)의 로그는 수집하지 않습니다. 필요하면 `docker compose logs postgres redis`로 확인하세요.

## Kibana에서 로그 보기

처음 한 번만 데이터 뷰를 만듭니다.

1. Kibana → `Stack Management` → `Data Views` → `Create data view`
2. 이름과 패턴에 `mopl-app-*` 입력, 타임스탬프 필드는 `@timestamp` 선택
3. `Discover`에서 위 데이터 뷰를 선택

| 목적 | KQL 쿼리 |
|------|----------|
| ERROR만 | `level : "ERROR"` |
| 특정 문구 검색 | `log_message : "NullPointerException"` |
| 특정 API | `request_url : "/api/users*"` |
| 특정 사용자 | `requested_user_id : "1234"` |
| 파싱 실패한 로그 | `tags : "_grokparsefailure"` |

## 로그 보관 기간 (1일)

로컬 디스크를 지키려고 `mopl-app-*` 인덱스는 **생성 1일 뒤 자동 삭제**됩니다. `compose.elk.yaml`의 `elasticsearch-init` 서비스가 ELK 기동 때마다 한 번 실행되어(실행 후 종료), Elasticsearch에 삭제 정책(`mopl-1day`)과 이를 인덱스에 붙이는 템플릿을 등록합니다. 여러 번 실행해도 결과는 같습니다.

- Elasticsearch가 10분마다 정책을 검사하므로 삭제는 1일 뒤 약간의 시차를 두고 일어납니다.
- 보관 기간을 바꾸려면 `compose.elk.yaml`의 `"min_age":"1d"`를 수정하고 `docker compose --profile elk up -d elasticsearch-init`을 실행합니다.
- 앱 파일 로그(`logs/`)의 보관 기간은 `logback-spring.xml`의 `maxHistory`가 따로 정합니다.

## 로깅 설정 위치

| 파일 | 내용 |
|------|------|
| `compose.elk.yaml` | Elasticsearch, Logstash, Kibana 컨테이너 정의, 로그 보관 정책 등록(`elasticsearch-init`) |
| `observability/elk/logstash/pipeline.conf` | 로그 읽기·파싱 규칙 (logback 패턴과 맞아야 함) |

## 로깅 알아 둘 점

- **로그 파일 경로**: 앱의 `logging.file.path`(환경변수 `LOG_PATH`, 기본 `logs`)가 기준이고, Logstash 마운트도 같은 값을 읽습니다. 폴더를 바꾸려면 `.env`의 `LOG_PATH` 하나만 바꾸면 됩니다. 기본값을 쓸 때는 앱을 저장소 루트에서 실행해야 `./logs/app.log`가 Logstash 컨테이너에 마운트된 경로와 맞습니다. IntelliJ 실행 설정의 Working directory가 프로젝트 루트인지 확인하세요.
- **메모리**: ELK는 Elasticsearch(512MB)와 Logstash(256MB) 등 메모리를 사용량 높은편. 로그가 필요 없을 때는 `.env`의 `COMPOSE_PROFILES`에서 `elk`를 빼면 가볍게 쓸 수 있습니다. 이미 떠 있는 컨테이너는 `docker compose --profile elk stop elasticsearch logstash kibana`로 끕니다.
- **로그 로테이션**: logstash는 `sincedb`로 읽은 위치를 기억합니다. `docker compose --profile '*' down -v`로 볼륨을 지우면 `app.log`를 처음부터 다시 읽습니다.
- **SQL 바인딩 값**: `org.hibernate.orm.jdbc.bind`(쿼리에 들어간 값) 로그는 콘솔에만 출력하고 `app.log`에는 남기지 않아서 Kibana에서는 보이지 않습니다. 값에 이메일 같은 개인정보가 들어갈 수 있기 때문입니다. 실행되는 SQL 문장(`org.hibernate.SQL`)은 그대로 수집됩니다.
- **보안**: Elasticsearch와 Kibana는 인증/TLS를 꺼 둔 로컬 전용입니다. 로그에 IP와 사용자 ID가 들어 있으므로 외부에 노출하지 마세요.

---

# 모니터링 (Prometheus + Grafana)

앱과 DB·Redis의 지표(숫자)를 Prometheus가 모으고, Grafana 대시보드로 봅니다.

| 서비스 | 주소 | 역할 |
|--------|------|------|
| Grafana | http://localhost:3000 | 메트릭 대시보드 (로그인 없음, 로컬 전용) |
| Prometheus | http://localhost:9090 | 메트릭 저장·조회 |

Grafana를 열면 **MOPL Overview** 대시보드가 첫 화면으로 나옵니다.

## 메트릭이 흐르는 길

```
Spring 앱 (호스트) ─ /actuator/prometheus ─▶ Prometheus ─┐
postgres-exporter ───────────────────────▶ Prometheus ─┼─▶ Grafana
redis-exporter ──────────────────────────▶ Prometheus ─┘
```

앱의 `/actuator/prometheus`를 10초마다 수집합니다. 앱이 꺼져 있으면 Prometheus의 `mopl` target이 DOWN으로 보일 뿐 문제는 아닙니다. Postgres와 Redis는 Prometheus 형식으로 지표를 내보내지 못해서, 변환해 주는 exporter를 따로 둡니다.

## Grafana 설정 자동화 (`observability/grafana/`)

Grafana는 처음 띄우면 비어 있어서, 보통은 화면에서 데이터소스(Prometheus)를 연결하고 대시보드를 직접 만들어야 합니다. 컨테이너를 지우고 다시 만들거나 팀원이 처음 세팅할 때마다 이 작업을 반복해야 합니다.

`observability/grafana/`는 이 수동 작업을 **파일로 미리 써 두고, 컨테이너가 시작될 때 Grafana가 자동으로 읽게 하는 폴더**입니다. 그래서 앱을 실행해 컨테이너가 뜨면 누구나 같은 대시보드를 바로 볼 수 있습니다.

| 파일 | 자동으로 해 주는 일 |
|------|---------------------|
| `provisioning/datasources/datasources.yml` | Prometheus를 데이터소스로 연결 (직접 URL 입력 불필요) |
| `provisioning/dashboards/dashboards.yml` | `dashboards/` 폴더의 JSON을 대시보드로 자동 등록 |
| `dashboards/mopl-overview.json` | MOPL Overview 대시보드 본체 (패널과 쿼리 정의) |

이 폴더들은 `compose.monitoring.yaml`의 `volumes`로 Grafana 컨테이너에 연결되어 있고, 환경변수(`GF_DASHBOARDS_DEFAULT_HOME_DASHBOARD_PATH`)로 MOPL Overview를 첫 화면으로 지정합니다.

## MOPL Overview 대시보드

`mopl-overview.json`이 만드는 대시보드입니다. 최근 30분을 10초마다 새로고침해서 보여 주고, 모든 패널은 Prometheus 데이터를 씁니다.

| 패널 | 보여 주는 것 | 이렇게 읽습니다 |
|------|--------------|-----------------|
| 앱 상태 (UP=1) | Prometheus가 앱을 수집하는지 (`up`) | 1이면 정상, 0이면 앱이 꺼졌거나 수집 실패 |
| 요청 수 (req/s) | 초당 HTTP 요청 수, 상태 코드별 | 트래픽 규모와 4xx, 5xx 비율 확인 |
| 응답 시간 p95 | 요청의 95%가 이 시간 안에 끝남 | 갑자기 오르면 느려진 API가 있다는 신호 |
| API별 응답 시간 p95 (느린 순 5개) | 메서드·URI별 p95 중 느린 5개 (`/actuator` 제외) | 어떤 API가 느린지 바로 확인. 위 "응답 시간 p95"가 오를 때 원인 API를 찾는 용도 |
| 5xx 에러 (req/s) | 서버 오류 발생 빈도 | 0이 아니면 로그(Kibana)에서 원인 확인 |
| JVM Heap | 힙 메모리 사용량과 최대치 | used가 max에 계속 붙어 있으면 메모리 부족 의심 |
| CPU 사용률 | 앱 프로세스와 시스템 전체 CPU | 프로세스 값이 높으면 앱 부하, 시스템만 높으면 다른 프로그램 영향 |
| DB 커넥션 풀 (HikariCP) | 사용 중(active), 대기(idle), 기다리는 요청(pending) | pending이 0보다 크면 커넥션이 모자란 것 |
| PostgreSQL 연결 수 | DB가 보는 `mopl` 데이터베이스 연결 수 | 풀 설정과 실제 연결이 맞는지 확인 |
| Redis 연결 클라이언트 | Redis에 연결된 클라이언트 수 | 연결이 계속 늘기만 하면 누수 의심 |

- 앱 지표(PostgreSQL, Redis를 뺀 나머지)는 Spring Actuator가 내보내는 값이고, PostgreSQL과 Redis 패널은 exporter가 내보내는 값입니다.
- 응답 시간 p95는 `application-local.yaml`의 `percentiles-histogram` 설정이 있어야 계산됩니다. 이 설정을 지우면 패널이 비어 보입니다.
- API별 p95는 최근 1분간 요청이 있었던 API만 나오고, 요청이 없으면 비어 보입니다. 느린 순위는 시점마다 바뀌어서 선이 중간에 끊겨 보일 수 있습니다.
- 앱이 꺼져 있으면 앱 관련 패널은 비고, PostgreSQL과 Redis 패널만 값이 나옵니다.
- 대시보드는 Grafana 화면에서 수정해도 되지만(`allowUiUpdates`) 재시작하면 JSON 내용으로 되돌아갑니다. 팀에 공유하려면 JSON으로 내보내 `observability/grafana/dashboards/mopl-overview.json`에 덮어쓰세요.

## 모니터링 설정 위치

| 파일 | 내용 |
|------|------|
| `compose.monitoring.yaml` | Prometheus, Grafana, exporter 컨테이너 정의 |
| `observability/prometheus/prometheus.yml` | 수집 대상 |
| `observability/grafana/` | Grafana 데이터소스·대시보드 자동 등록 (위 "Grafana 설정 자동화" 참고) |
| `application-local.yaml` | `prometheus` 엔드포인트 노출, 응답 시간 히스토그램 |

## 모니터링 알아 둘 점

- **actuator 접근**: `SecurityConfig`가 `/actuator/health`, `/actuator/info`, `/actuator/prometheus`를 인증 없이 허용하므로 Prometheus는 별도 계정 없이 수집합니다.
- **보안**: Grafana는 로그인 없이 관리자 권한으로 열리고 Prometheus도 인증이 없는 로컬 전용 설정입니다. 외부에 노출하지 마세요.
- **Prometheus 설정 다시 읽기**: `--web.enable-lifecycle` 옵션을 켜 두어서 `prometheus.yml`을 고친 뒤 컨테이너 재시작 없이 `curl -X POST http://localhost:9090/-/reload`로 반영할 수 있습니다. 같은 옵션이 `/-/quit`(종료)도 열기 때문에 로컬 전용이며, dev·prod 서버에서는 빼야 합니다.

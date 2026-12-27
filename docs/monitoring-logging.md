# 로컬 모니터링·로깅 가이드

앱은 내 컴퓨터에서 바로 실행하고(IntelliJ 또는 `bootRun`), 나머지는 컨테이너로 띄웁니다. 로그와 지표는 도구가 다릅니다.

| 구분 | 도구 | compose 파일 | 보는 곳 |
|------|------|--------------|---------|
| 로그 | Elasticsearch, Logstash, Kibana (ELK) | `compose.elk.yaml` | Kibana |
| 지표 | Prometheus, Grafana, postgres/redis exporter | `compose.monitoring.yaml` | Grafana |

## 켜고 끄기

로그와 지표는 **기본으로 꺼져 있고** PostgreSQL과 Redis만 켜집니다. 메모리를 많이 쓰므로 필요할 때만 켭니다.

**1. DB와 Redis를 켭니다.**

```sh
docker compose up -d --wait postgres redis
```

**2. 앱을 켭니다.** IntelliJ에서 실행해도 같습니다.

```sh
./gradlew bootRun
```

**3. 필요하면 로그와 지표도 켭니다.** 앱을 켠 채로 다른 터미널에서 실행합니다.

```sh
docker compose --profile '*' up -d
```

하나만 켜려면 `'*'` 대신 `elk`나 `monitoring`을 적습니다.

저장된 로그가 하나도 없으면 이 명령이 `"elasticsearch-init" didn't complete successfully`로 끝나고 Logstash가 켜지지 않습니다. 앱을 켠 채로 아래 명령을 한 번 더 실행하면 로그가 쌓이기 시작합니다.

```sh
docker compose up -d --no-deps logstash
```

**끌 때** 실행합니다. 데이터는 남습니다. 앱을 꺼도 컨테이너는 계속 켜져 있습니다(`start_only` 설정).

```sh
docker compose --profile '*' down
```

**데이터까지 지울 때만** 아래 명령을 씁니다. 로컬 DB와 모아 둔 로그, 지표가 모두 지워지고 되돌릴 수 없습니다.

```sh
docker compose --profile '*' down -v
```
{: data-name="데이터 모두 삭제" data-st="block"}

**알아 둘 점**

- 앱을 켤 때마다 로그와 지표도 함께 켜려면 `.env`에 `COMPOSE_PROFILES=elk,monitoring`을 적습니다. 하나만 적어도 됩니다.
- `local` 프로필로 앱을 켜면 `spring-boot-docker-compose`가 PostgreSQL, Redis와 `.env`에서 켠 도구를 띄웁니다. 이미 켜져 있는 컨테이너가 하나라도 있으면 아무것도 띄우지 않습니다.
- `.env`에서 `elk`를 켠 새 PC에서 앱부터 켜면 위와 같은 `elasticsearch-init` 오류로 앱도 함께 멈춥니다. 한 번 더 실행하면 켜집니다.
- 앱은 로그와 지표 컨테이너가 준비될 때까지 기다리지 않습니다. 두 도구의 서비스에 `org.springframework.boot.ignore` 라벨이 붙어 있습니다.
- Docker Compose v2.20 이상이 필요합니다(`include` 사용). `docker compose version`으로 확인합니다.
- 모든 포트는 `127.0.0.1`에만 열린 **로컬 전용 설정**입니다. 로그인이 꺼져 있으므로 외부에 열지 않습니다.

## 로그 (ELK)

앱 로그를 Elasticsearch에 저장하고 Kibana에서 찾습니다.

| 서비스 | 주소 | 하는 일 |
|--------|------|------|
| Kibana | <http://localhost:5601> | 로그 검색 |
| Elasticsearch | <http://localhost:19200> | 로그 저장 (API) |
| Logstash | 외부 포트 없음 | 로그 파일을 읽어 칸별로 나누기 |

### 로그가 흐르는 길

```text
Spring 앱 ─ ./logs/app.log ─▶ Logstash ─▶ Elasticsearch ─▶ Kibana
```

Logstash가 `logs/app.log`를 읽습니다. 스택트레이스처럼 여러 줄인 로그는 한 건으로 합치고, 시각, 스레드, 레벨, 로거, 요청 IP, 사용자 ID, 메서드, URL, 메시지로 나눠 `mopl-app-날짜` 인덱스에 저장합니다. 사용자 ID는 값을 넣는 코드가 아직 없어 항상 `-`입니다.

PostgreSQL이나 Redis 같은 컨테이너의 로그는 모으지 않습니다. 필요하면 `docker compose logs postgres redis`로 봅니다.

### Kibana에서 로그 보기

처음 한 번만 데이터 뷰를 만듭니다.

1. Kibana에서 `Stack Management` → `Data Views` → `Create data view`를 엽니다.
2. 이름과 패턴에 `mopl-app-*`를 넣고, 타임스탬프 필드는 `@timestamp`를 고릅니다.
3. `Discover`에서 이 데이터 뷰를 고릅니다.

| 찾는 것 | 검색어 (KQL) |
|------|----------|
| 오류만 | `level : "ERROR"` |
| 특정 문구나 예외 | `log_message : *NullPointerException*` |
| 특정 API | `request_url : "/api/reviews"` |
| 나누지 못한 로그 | `tags : "_grokparsefailure"` |

### 로그 보관 기간

로그는 날짜별 묶음(`mopl-app-날짜` 인덱스)에 모입니다. 로컬 디스크를 지키려고 **묶음을 만든 지 하루가 지나면 묶음 전체를 지웁니다.** 그래서 쌓인 지 하루가 안 된 로그도 함께 지워질 수 있습니다. `compose.elk.yaml`의 `elasticsearch-init`이 컨테이너를 켤 때마다 한 번 돌면서 삭제 정책(`mopl-1day`)과, 정책을 인덱스에 붙이는 템플릿을 등록합니다. 여러 번 돌아도 결과는 같습니다.

- Elasticsearch가 10분마다 정책을 확인하므로 하루가 지난 뒤 조금 늦게 지워질 수 있습니다.
- 보관 기간을 바꾸려면 `compose.elk.yaml`의 `"min_age":"1d"`를 고치고 `docker compose up -d elasticsearch-init`을 실행합니다.
- `logs/` 폴더의 파일은 따로 7일 동안 보관합니다. `logback-spring.xml`의 `maxHistory`에서 정합니다.

### 설정 파일

| 파일 | 내용 |
|------|------|
| `compose.elk.yaml` | Elasticsearch, Logstash, Kibana 컨테이너와 로그 보관 정책 |
| `observability/elk/logstash/pipeline.conf` | 로그를 읽고 나누는 규칙. `logback-spring.xml`의 로그 모양과 맞아야 합니다 |

### 로그에서 알아 둘 점

- **로그 폴더**: 앱과 Logstash가 같은 `LOG_PATH`를 읽습니다(기본 `logs`). 바꾸려면 `.env`의 `LOG_PATH` 하나만 고칩니다. 기본값을 쓸 때는 앱을 저장소 맨 위 폴더에서 실행해야 합니다. IntelliJ 실행 설정의 `Working directory`가 프로젝트 폴더인지 확인합니다.
- **메모리**: ELK는 메모리를 많이 씁니다. Elasticsearch에 512MB, Logstash에 256MB를 힙으로 주고, Kibana도 따로 씁니다. 로그 화면이 필요 없으면 DB와 Redis만 켭니다.
- **읽은 위치**: Logstash는 어디까지 읽었는지 `sincedb`에 적어 둡니다. `docker compose --profile '*' down -v`로 볼륨을 지우면 `app.log`를 처음부터 다시 읽습니다.
- **SQL에 들어간 값**: `org.hibernate.orm.jdbc.bind` 로그는 콘솔에만 나오고 파일과 Kibana에는 없습니다. 이메일 같은 개인정보가 들어갈 수 있기 때문입니다. SQL 문장(`org.hibernate.SQL`)은 그대로 남습니다.
- **보안**: Elasticsearch와 Kibana는 로그인과 암호화를 꺼 둔 로컬 전용입니다. 로그에 IP가 들어 있으므로 외부에 열지 않습니다.

## 지표 (Prometheus + Grafana)

앱, DB, Redis의 숫자를 Prometheus가 모으고 Grafana 대시보드로 봅니다.

| 서비스 | 주소 | 하는 일 |
|--------|------|------|
| Grafana | <http://localhost:3000> | 대시보드 (로그인 없음, 로컬 전용) |
| Prometheus | <http://localhost:9090> | 지표를 모으고 조회 |

Grafana를 열면 **MOPL Overview** 대시보드가 첫 화면으로 나옵니다.

### 지표가 흐르는 길

```text
Spring 앱 (내 컴퓨터) ─ /actuator/prometheus ─▶ Prometheus ─┐
postgres-exporter ─────────────────────────▶ Prometheus ─┼─▶ Grafana
redis-exporter ────────────────────────────▶ Prometheus ─┘
```

앱의 `/actuator/prometheus`를 10초마다 읽습니다. 앱이 꺼져 있으면 Prometheus의 `mopl` 대상이 DOWN으로 보일 뿐 문제는 아닙니다. PostgreSQL과 Redis는 Prometheus가 읽을 수 있는 모양으로 지표를 내보내지 못해서, 바꿔 주는 exporter를 따로 둡니다.

### Grafana 설정 자동화

Grafana는 처음 켜면 비어 있어서, 보통은 화면에서 Prometheus를 연결하고 대시보드를 직접 만들어야 합니다. `observability/grafana/`에는 이 설정이 파일로 들어 있고 컨테이너가 켜질 때 Grafana가 읽습니다. 그래서 누구나 같은 대시보드를 바로 봅니다.

| 파일 | 자동으로 해 주는 일 |
|------|---------------------|
| `provisioning/datasources/datasources.yml` | Prometheus 연결 |
| `provisioning/dashboards/dashboards.yml` | `dashboards/` 폴더의 JSON을 대시보드로 등록 |
| `dashboards/mopl-overview.json` | MOPL Overview 대시보드의 그래프와 쿼리 |

첫 화면은 `compose.monitoring.yaml`의 `GF_DASHBOARDS_DEFAULT_HOME_DASHBOARD_PATH`에서 정합니다.

### MOPL Overview 읽는 법

최근 30분을 보여 주고 10초마다 새로 고칩니다.

| 그래프 | 보여 주는 것 | 이렇게 읽습니다 |
|------|--------------|-----------------|
| 앱 상태 (UP=1) | Prometheus가 앱을 읽고 있는지 | 0이면 앱이 꺼졌거나 읽지 못하는 것. 앱이 켜져 있으면 <http://localhost:9090/targets>에서 `mopl`의 오류를 봅니다 |
| 요청 수 (req/s) | 초당 요청 수. 상태 코드별 | 요청이 얼마나 오고 4xx, 5xx가 얼마나 섞였는지 봅니다 |
| 응답 시간 p95 | 요청의 95%가 이 시간 안에 끝남 | 갑자기 오르면 느려진 API가 있다는 뜻 |
| API별 응답 시간 p95 (느린 순 5개) | 가장 느린 API 다섯 개 (`/actuator` 제외) | 위의 p95가 올랐을 때 어떤 API인지 찾습니다 |
| 5xx 에러 (req/s) | 초당 서버 오류 수 | 0이 아니면 Kibana에서 원인을 찾습니다. 앱이 꺼져도 0으로 보입니다 |
| JVM Heap | 앱이 쓰는 메모리와 최대치 | used가 max에 계속 붙어 있으면 메모리가 모자란 것 |
| CPU 사용률 | 앱과 컴퓨터 전체의 CPU | 앱이 높으면 앱의 부하, 전체만 높으면 다른 프로그램 탓 |
| DB 커넥션 풀 (HikariCP) | 쓰는 연결, 쉬는 연결, 기다리는 요청 | pending이 0보다 크면 연결이 모자란 것 |
| PostgreSQL 연결 수 | DB가 보는 `mopl` 데이터베이스의 연결 수 | 커넥션 풀 설정과 맞는지 봅니다 |
| Redis 연결 클라이언트 | Redis에 연결된 클라이언트 수 | 계속 늘기만 하면 연결을 닫지 않는 곳이 있는 것 |

- 응답 시간 p95는 `application-local.yaml`의 `percentiles-histogram` 설정이 있어야 나옵니다. 지우면 그래프가 빕니다.
- API별 p95는 최근 1분 동안 요청이 온 API만 나옵니다. 순위가 계속 바뀌어서 선이 끊겨 보일 수 있습니다.
- 앱이 꺼지면 앱 상태와 5xx 에러는 0이 되고, 앱에서 읽던 다른 그래프는 선이 끊깁니다. PostgreSQL과 Redis 그래프는 그대로 나옵니다.
- 대시보드를 화면에서 고쳐도 Grafana를 다시 켜면 되돌아갑니다. 팀에 공유하려면 JSON으로 내보내 `observability/grafana/dashboards/mopl-overview.json`에 덮어씁니다.

### 설정 파일

| 파일 | 내용 |
|------|------|
| `compose.monitoring.yaml` | Prometheus, Grafana, exporter 컨테이너 |
| `observability/prometheus/prometheus.yml` | 지표를 읽을 대상 |
| `observability/grafana/` | Grafana 연결과 대시보드 |
| `application-local.yaml` | `prometheus` 주소 열기, 응답 시간 히스토그램 |

### 지표에서 알아 둘 점

- **주소 접근**: `SecurityConfig`가 `/actuator/health`, `/actuator/info`, `/actuator/prometheus`를 로그인 없이 허용해서 Prometheus가 계정 없이 읽습니다.
- **보안**: Grafana는 로그인 없이 관리자 권한으로 열리고 Prometheus에도 인증이 없습니다. 로컬에서만 씁니다.
- **Prometheus 설정 다시 읽기**: `prometheus.yml`을 고친 뒤 `curl -X POST http://localhost:9090/-/reload`를 실행하면 다시 켜지 않아도 반영됩니다. 이 기능을 켜는 `--web.enable-lifecycle` 옵션은 원격 종료(`/-/quit`)도 열기 때문에 서버에서는 빼야 합니다.

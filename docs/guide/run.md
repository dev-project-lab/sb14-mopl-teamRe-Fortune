---
title: 앱 실행하기
---
# 앱 실행하기

JDK 17과 Docker를 준비한 뒤 아래 명령을 차례로 실행합니다. Windows에서는 Git Bash를 씁니다.
{: .lead}

**처음 한 번만** 저장소를 받고 설정 파일을 복사합니다.

```sh
git clone https://github.com/dev-project-lab/sb14-mopl-teamRe-Fortune.git
cd sb14-mopl-teamRe-Fortune
cp .env.example .env
```

**켤 때마다** DB와 Redis를 켠 다음 앱을 켭니다.

```sh
docker compose up -d --wait postgres redis
./gradlew bootRun
```

{% include shot.html src="img/run-start.png" size="1280x752" alt="설정 파일 복사, DB와 Redis 실행, 앱 실행을 차례로 한 터미널" caption="실제로 실행한 출력입니다. 긴 부분은 ...로 줄였습니다." pins="34.6,14.7;63.6,20.8;30.6,50.9;94.7,87.2" %}

1. DB 계정이 든 `.env`를 만듭니다. 값은 고치지 않아도 됩니다. Git에는 올라가지 않습니다.
2. DB와 Redis를 켭니다. `Healthy`가 두 줄 나오면 됩니다.
3. 앱을 켭니다. 테이블은 앱이 켜지면서 만들어집니다.
4. `Started MoplApplication`이 나오면 성공입니다.

Gradle을 처음 실행하면 커밋 메시지와 코드 모양을 검사하는 훅도 함께 켜집니다. 따로 할 일은 없습니다.

## 켜졌는지 확인하기

브라우저에서 <http://localhost:8080/swagger-ui/index.html>을 엽니다.

{% include shot.html src="img/run-swagger.png" size="1800x840" alt="모두의 플리 API라는 제목이 보이는 Swagger 화면" caption="아직 만든 API가 없으면 목록 자리에 No operations defined in spec!이 나옵니다. 정상입니다." %}

- <http://localhost:8080/actuator/health>에 `"status":"UP"`이 보이면 앱, DB, Redis가 모두 정상입니다.
- <http://localhost:8080>에서는 서비스 화면이 열립니다.

앱은 `Ctrl+C`로, DB와 Redis는 `docker compose down`으로 끕니다. DB에 넣은 데이터는 남습니다.

## 막힐 때

나온 메시지를 찾아 그대로 따라 합니다.

| 메시지 | 고치는 법 |
| --- | --- |
| `JAVA_HOME is not set`, `Cannot find a Java installation` | JDK 17이 없습니다. [JDK 17](https://adoptium.net/temurin/releases/?version=17)을 설치하고 터미널을 새로 엽니다 |
| `container mopl-postgres exited (1)` | `.env`가 없습니다. `cp .env.example .env`를 실행하고 다시 켭니다 |
| `Port 8080 was already in use` | 이미 켜 둔 앱이 있습니다. 그 앱을 끄고 다시 켭니다 |
| `port is already allocated` | 다른 프로그램이 DB나 Redis 포트를 쓰고 있습니다. `docker ps`로 찾아서 끕니다 |
| `didn't complete` | `.env`에서 로그 도구(`elk`)를 켜고 앱을 처음 켰을 때 나옵니다. `./gradlew bootRun`을 한 번 더 실행합니다 |
| `Found non-empty schema(s) "public"` | 예전 방식으로 만든 로컬 DB가 남아 있습니다. 아래 방법으로 비웁니다 |
| `Schema validation`, `Migration checksum mismatch` | SQL과 Entity가 다르거나 이미 실행한 SQL이 바뀌었습니다. [DB 바꾸기](db.html#앱이-안-켜진다면)에서 메시지를 찾습니다 |

**로컬 DB를 비우면 데이터가 모두 지워집니다.** 지워도 되는지 확인한 뒤 실행하고, DB와 앱을 다시 켭니다.

```sh
docker compose down
docker volume rm mopl_pgdata
```
{: data-name="로컬 DB 삭제" data-st="block"}

<details markdown="1"><summary>DB에 직접 접속하려면</summary>

| | 주소 | 계정 |
| --- | --- | --- |
| PostgreSQL | `127.0.0.1:15432`, DB 이름 `mopl` | `.env`의 `DB_USERNAME`, `DB_PASSWORD` |
| Redis | `127.0.0.1:16379` | 없음 |

</details>

<details markdown="1"><summary>로그와 지표 도구까지 켜려면</summary>

Kibana와 Grafana는 기본으로 꺼져 있어 직접 켭니다.

```sh
docker compose --profile '*' up -d
```

보는 방법과 처음 켤 때 나는 오류는 [로그와 지표](logs.html)에 있습니다.

</details>

다음은 [IntelliJ 설정](intellij.html)입니다.

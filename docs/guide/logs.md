---
title: 로그와 지표
---
# 로그와 지표 보기

방금 난 오류는 앱을 켠 터미널이나 `logs/app.log`에서 먼저 봅니다. 지난 로그를 검색하려면 Kibana를, 느려진 곳을 찾으려면 Grafana를 엽니다.
{: .lead}

앱을 켠 채로 다른 터미널에서 실행합니다. 메모리를 2.5GB쯤 쓰니 필요할 때만 켭니다.

```sh
docker compose --profile '*' up -d
```

- **로그를 찾고 싶다면** Kibana: <http://localhost:5601/app/discover>
- **지표를 보고 싶다면** Grafana: <http://localhost:3000>

**`"elasticsearch-init" didn't complete successfully`가 나오면** 저장된 로그가 아직 하나도 없는 것입니다. 로그를 모으는 Logstash가 켜지지 않았으니 한 번 더 실행합니다.

```sh
docker compose up -d --no-deps logstash
```

## 로그 찾기

Kibana에 처음 들어왔다면 로그 묶음부터 등록합니다. 한 번만 하면 됩니다.

<details markdown="1"><summary>처음 한 번: 로그 묶음 등록하기</summary>

{% include shot.html src="img/logs-dataview.png" size="1240x480" alt="Kibana Discover 왼쪽 위에서 데이터 뷰 메뉴를 연 화면" pins="30.2,11.7;60,62" %}

1. 왼쪽 위 `All logs`를 누릅니다.
2. `Create a data view`를 누릅니다.

{% include shot.html src="img/logs-create.png" size="1500x928" alt="Create data view 화면에 mopl-app-*를 입력한 모습" pins="19.5,44.2;95.2,9.1;45.5,92.2" %}

1. `Index pattern`에 `mopl-app-*`를 입력합니다.
2. 초록색 안내가 나오면 로그를 찾은 것입니다. 나오지 않으면 앱을 켜고 잠시 기다립니다.
3. `Save data view to Kibana`를 누릅니다.

</details>

{% include shot.html src="img/logs-search.png" size="2120x1048" alt="Kibana에서 ERROR 로그만 검색한 결과" pins="46.5,5.8;86.5,11.6;29.8,63.6;9,76.3" %}

1. 검색어를 넣고 `Enter`를 누릅니다.
2. 찾을 시간을 고릅니다. 처음에는 최근 15분만 보입니다.
3. 화살표를 누르면 그 로그의 전체 내용이 열립니다.
4. 왼쪽 필드 이름에 마우스를 올리면 `+`가 나옵니다. 누르면 표에 열로 추가됩니다.

| 찾는 것 | 검색어 |
| --- | --- |
| 오류만 | `level : "ERROR"` |
| 특정 API | `request_url : "/api/reviews"` |
| 특정 예외 | `log_message : *NullPointerException*` |

예외 이름은 따옴표가 아니라 별표로 감쌉니다. 따옴표로 감싸면 찾지 못합니다.

## 지표 보기

Grafana는 로그인 없이 열리고, 첫 화면이 바로 앱 현황입니다.

{% include shot.html src="img/logs-grafana.png" size="2160x1324" alt="앱 상태, 요청 수, 응답 시간, 오류 수, DB 커넥션이 보이는 Grafana 화면" caption="시험 요청을 보내고 최근 5분만 본 화면입니다." pins="14.3,11.2;15.8,34.1;71,11.2;85,57.1" %}

1. **앱 상태**가 `0`이면 앱이 꺼졌거나 Prometheus가 앱을 읽지 못하는 것입니다. 앱이 켜져 있다면 <http://localhost:9090/targets>에서 `mopl`의 오류를 봅니다.
2. **5xx 에러**가 0이 아니면 서버 오류가 나고 있습니다. Kibana에서 `level : "ERROR"`로 찾습니다. 앱이 꺼져도 0이니 앱 상태부터 봅니다.
3. **응답 시간 p95**는 요청 100개 중 95개가 이 시간 안에 끝났다는 뜻입니다. 갑자기 오르면 맨 아래 **API별 응답 시간**에서 느린 API를 찾습니다.
4. **DB 커넥션 풀**의 `pending`이 0보다 크면 DB 연결이 모자란 것입니다.

## 안 보일 때

- **어제 로그가 없습니다.** Kibana는 날짜별 로그 묶음을 만든 지 하루가 지나면 묶음 전체를 지웁니다. 최근 7일 로그는 `logs/` 폴더에 파일로 남습니다.
- **새 로그가 안 들어옵니다.** 앱을 저장소 맨 위 폴더에서 켰는지 확인합니다. 다른 폴더에서 켜면 로그 파일이 다른 곳에 생깁니다.

다 봤으면 `docker compose --profile '*' down`으로 모두 끕니다. 설정을 바꾸는 방법은 [로컬 모니터링·로깅 가이드](../monitoring-logging.html)에 있습니다.

---
title: 포트와 어댑터
---
# 포트와 어댑터

포트는 "이 일을 해 주세요"만 적은 인터페이스이고, 어댑터는 바깥과 실제로 연결하는 코드입니다. `port/in`은 남이 나를 부르는 창구, `port/out`은 내가 바깥 서비스를 부르는 창구입니다.
{: .lead}

<figure class="shot">
<div class="fl">
<p><code>port/in</code> 다른 도메인이 나를 부를 때</p>
<div><small>review</small><b>ReviewFacade</b><span>작성자 이름이 필요합니다</span></div><i data-t="부름"></i>
<div class="on"><small>user/application/port/in</small><b>UserReader</b><span>열어 둔 창구</span></div><i class="back" data-t="구현"></i>
<div><small>user/application/service</small><b>UserService</b><span>실제로 조회합니다</span></div>
<p><code>port/out</code> 내가 바깥 서비스를 부를 때</p>
<div><small>content/application/<wbr>service</small><b>ContentFacade</b><span>썸네일을 올려야 합니다</span></div><i data-t="부름"></i>
<div class="on"><small>content/application/<wbr>port/out</small><b>ImageStoragePort</b><span>필요한 일만 적은 창구</span></div><i class="back" data-t="구현"></i>
<div><small>content/adapter/out</small><b>S3ImageStorage</b><span>S3에 실제로 올립니다</span></div>
</div>
<figcaption>그림: 부르는 쪽은 가운데의 인터페이스만 압니다. 그래서 오른쪽이 바뀌어도 왼쪽은 고치지 않습니다.</figcaption>
</figure>

| 이름 | 하는 일 | 두는 곳 |
| --- | --- | --- |
| 들어오는 어댑터 | HTTP 요청이나 이벤트를 받습니다. `Controller`, `EventListener` | `adapter/in` |
| 들어오는 포트 | 다른 도메인에 열어 둔 인터페이스입니다. `UserReader` | `application/port/in` |
| 나가는 포트 | 바깥에 부탁할 일을 적은 인터페이스입니다 | `application/port/out` |
| 나가는 어댑터 | 나가는 포트를 구현합니다. S3, 메일 등 | `adapter/out` |

`Controller`는 포트를 거치지 않고 자기 `Facade`를 바로 부릅니다.

아래 코드는 저장소에 아직 없는 예시입니다. S3 부분은 가짜 구현으로 바꿔 실행해 봤습니다.

## port/in: 다른 도메인에 열어 주기

파일은 도메인마다 빈 틀로 있습니다(`auth`만 없습니다). 남이 필요한 메서드를 적고, 내 Service가 구현합니다.

```java
public interface UserReader {

    UserSummary getSummary(UUID userId); // 없으면 404

    Map<UUID, UserSummary> getSummaries(Set<UUID> userIds); // 목록 화면용
}
```

| 무엇을 열까요 | 어디에 적나요 |
| --- | --- |
| 단건 조회, 검색 | `UserReader` |
| 기본 생성, 수정, 삭제 | `UserWriter` |
| 그 밖에 남이 내 데이터를 고치는 일 | 기능 이름으로 새로 만듭니다. 예: `ContentRatingUpdater` |

```java
public interface ContentRatingUpdater {

    void addRating(UUID contentId, BigDecimal rating);
}
```

- Entity 대신 `UserSummary` 같은 record를 돌려줍니다.
- 고치는 창구는 id와 필요한 값만 받습니다. 조회와 저장은 주인 도메인이 합니다.
- 남의 `port/in`에 메서드가 없으면 그 도메인 담당자에게 부탁합니다.

## port/out: 바깥 서비스 부르기

포트에는 **우리가 필요한 일**만 적습니다. S3라는 말이나 S3 라이브러리의 타입이 보이면 잘못 나눈 것입니다.

```java
public interface ImageStoragePort { // 이름은 예시

    String upload(MultipartFile file); // 저장한 키를 돌려준다

    void delete(String key);
}
```

```java
@Component
public class S3ImageStorage implements ImageStoragePort { // S3를 아는 코드는 여기뿐
```

이렇게 나누면 테스트에서는 S3 없이 가짜 구현으로 바꿔 끼울 수 있습니다.

### 저장소에 이미 있는 예

이벤트 발행이 같은 방식입니다. 모든 도메인이 쓰므로 `common/event`에 함께 있습니다.

```java
public interface DomainEventPublisher {
    void publish(DomainEvent event);
}
```

지금은 `SpringDomainEventPublisher`가 구현합니다. 나중에 Kafka로 바꿔도 Service 코드는 그대로입니다.

## 언제 만드나요

| 상황 | `port/out` |
| --- | --- |
| S3, 메일, 외부 API처럼 우리 앱 밖을 부른다 | 만듭니다 |
| 저장 방법을 나중에 바꿀 계획이 있다 | 만듭니다 |
| DB에서 읽고 쓴다 | 만들지 않습니다. Repository를 바로 씁니다 |
| 같은 도메인 안에서만 쓰는 계산이나 규칙 | 만들지 않습니다. Service나 Entity에 둡니다 |

컨벤션에서 포트로 나누기로 한 곳은 여섯 곳입니다. 저장소에는 이벤트 발행과 이미지 저장(로컬 폴더)이 있고, 나머지는 기능을 만들 때 추가합니다.

| 하는 일 | 처음 | 나중 |
| --- | --- | --- |
| 이벤트 발행 | Spring 이벤트 | Kafka |
| 로그인 세션 저장 | PostgreSQL | Redis |
| 시청 세션 저장 | PostgreSQL | Redis |
| 이미지 저장 | 가짜 저장소 | S3 |
| 메일 발송 | 콘솔에 출력 | 실제 메일 서버 |
| 외부 콘텐츠 가져오기 | TMDB, TheSportsDB | 그대로 |

SSE 연결을 보관하는 곳도 `sse`의 `port/out`에 두기로 했습니다.

<details markdown="1">
<summary>Repository는 왜 포트로 나누지 않나요?</summary>

원칙대로라면 Repository 인터페이스도 `port/out`에 두어야 합니다. 하지만 JPA는 구현체를 Spring이 만들어 주고, QueryDSL은 다른 것으로 바꿀 일이 없습니다. 파일만 늘어나므로 `adapter/out/persistence`에 두고 Service가 바로 씁니다.

`application`이 `adapter`의 코드를 import해도 되는 것은 이 Repository뿐입니다.
</details>

다음은 [API 만들기](api.html)입니다.

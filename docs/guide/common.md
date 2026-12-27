---
title: 공통 코드와 이벤트
---
# 공통 코드와 이벤트

여러 도메인이 쓰는 코드는 `common` 폴더에 이미 있습니다. 비슷한 것을 새로 만들지 않고 가져다 씁니다. 다른 도메인에 "이런 일이 있었다"고 알릴 때는 이벤트를 씁니다.
{: .lead}

## 이미 있는 것

| 이럴 때 | 이것을 씁니다 |
| --- | --- |
| Entity를 만든다 | `BaseEntity`를 상속합니다. id와 만든 시각, 고친 시각이 들어 있습니다. [Entity 만들기](entity.html) |
| 목록을 돌려준다 | `CursorResponse<ReviewDto>`로 감쌉니다. [Repository와 QueryDSL](repository.html#목록-조회-querydsl) |
| 응답에 회원 정보를 넣는다 | `UserSummary` |
| 응답에 콘텐츠 정보를 넣는다 | `ContentSummary` |
| 콘텐츠 종류를 받거나 돌려준다 | `ContentType`. JSON의 `tvSeries`와 자바의 `TV_SERIES`를 알아서 바꿉니다 |
| 잘못된 상황을 알린다 | `MoplException`과 내 도메인의 `ErrorCode`. [Service와 예외 처리](logic.html#예외-던지기) |
| Mapper를 만든다 | `GlobalMapperConfig`를 붙입니다. [Mapper](mapper.html) |
| 다른 도메인에 알린다 | `DomainEvent`와 `DomainEventPublisher`. 아래에서 설명합니다 |

`common`은 도메인을 import할 수 없습니다. 어기면 빌드가 실패합니다. 한 도메인만 쓰는 코드는 그 도메인에 둡니다.

## 이벤트로 알리기

팔로우하면 알림이 생기는 예시입니다. `follow`는 "팔로우가 생겼다"고만 알리고, 알림은 `notification`이 만듭니다.

<figure class="shot">
<div class="fl">
<div><small>보내는 쪽</small><b>FollowService</b><span>1. 팔로우를 저장합니다</span><span>2. 이벤트를 발행합니다</span></div><i data-t="커밋 뒤"></i>
<div class="on"><small>FollowCreatedEvent</small><b>있었던 일</b><span>누가 누구를 팔로우했는지</span></div><i data-t="받음"></i>
<div><small>받는 쪽</small><b>NotificationEvent<wbr>Listener</b><span>3. 리스너가 Service를 부릅니다</span><span>4. 알림을 저장합니다</span></div>
</div>
<figcaption>그림: 발행하면 바로 가지 않고, 팔로우가 DB에 확실히 저장된 뒤에 갑니다.</figcaption>
</figure>

직접 부를 때와 다른 점은 이렇습니다.

| 실제로 실행해 보면 | 팔로우 | 알림 |
| --- | --- | --- |
| 모두 성공 | 저장됨 | 저장됨 |
| 알림을 만들다 실패 | **저장됨**. 사용자는 성공 응답을 받습니다 | 없음. 로그에 `ERROR`가 남습니다 |
| 발행한 뒤 팔로우가 실패 | 취소됨 | **보내지 않음** |

함께 취소되어야 하는 일에는 쓰지 않습니다. 리뷰와 평점처럼 꼭 함께 저장할 것은 [Facade에서 묶습니다](tx.html).

### 1. 이벤트에 값 담기

보내는 도메인의 `domain`에 둡니다. 도메인마다 `CreatedEvent`가 빈 틀로 있으니(`auth`와 `watchsession` 제외) 필요한 값만 더합니다.

```java
public record FollowCreatedEvent(
    UUID eventId,
    Instant occurredAt,
    UUID followeeId,
    String followerName
) implements DomainEvent {

    public static FollowCreatedEvent of(UUID followeeId, String followerName) {
        return new FollowCreatedEvent(
            UUID.randomUUID(), Instant.now(), followeeId, followerName);
    }
}
```

- 이름은 이미 일어난 일이므로 과거형으로 짓습니다.
- Entity를 담으면 빌드가 실패합니다. id와 이름처럼 받는 쪽이 쓸 값만 담습니다.

### 2. 저장하고 발행하기

```java
// FollowService
private final DomainEventPublisher eventPublisher;

@Transactional // 꼭 있어야 한다
public FollowDto create(FollowCreateCommand command, UserSummary follower) {
    Follow follow = followRepository.save(
        Follow.create(command.followeeId(), command.followerId()));
    eventPublisher.publish(
        FollowCreatedEvent.of(follow.getFolloweeId(), follower.name()));
    return followMapper.toDto(follow);
}
```

### 3. 받아서 넘기기

받는 도메인의 `adapter/in/event`에 둡니다. 여기서는 넘기기만 하고 규칙은 쓰지 않습니다.

```java
@Component
@RequiredArgsConstructor
public class NotificationEventListener {

    private final NotificationService notificationService;

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onFollowCreated(FollowCreatedEvent event) {
        notificationService.createFollowNotification(
            event.followeeId(), event.followerName());
    }
}
```

내 도메인만 쓰면 Service를, 다른 도메인도 필요하면 Facade를 부릅니다.

### 4. 새 트랜잭션에서 저장하기

앞의 트랜잭션은 이미 끝났습니다. `REQUIRES_NEW`로 새로 엽니다.

```java
// NotificationService
@Transactional(propagation = Propagation.REQUIRES_NEW)
public void createFollowNotification(UUID receiverId, String followerName) {
    notificationRepository.save(Notification.create(
        receiverId, "새 팔로워", followerName + "님이 팔로우했습니다."));
}
```

## 자주 틀리는 것

| 이런 일이 생기면 | 이유와 고치는 법 |
| --- | --- |
| 발행했는데 리스너가 실행되지 않는다 | 트랜잭션 밖에서 발행했습니다. 오류 없이 사라집니다. `@Transactional`이 붙은 Service 메서드에서 발행합니다 |
| 알림은 왔는데 팔로우가 저장되지 않았다 | 메서드에 `@Transactional`을 빠뜨려 클래스의 읽기 전용이 적용됐습니다. 메서드에 붙입니다 |
| 리스너는 실행됐는데 알림이 저장되지 않는다 | `REQUIRES_NEW`가 빠졌습니다. 이때도 오류가 나지 않습니다 |
| 테스트에서만 리스너가 실행되지 않는다 | 테스트의 `@Transactional`이 저장을 되돌리기 때문입니다. [테스트](test.html)의 "자주 만나는 문제"를 봅니다 |

<details markdown="1">
<summary>우리 기능에 필요한 이벤트</summary>

[유즈케이스](../usecase/)에서 이벤트가 필요한 곳입니다.

| 일어난 일 | 이벤트 | 받는 곳 |
| --- | --- | --- |
| 팔로우 | `FollowCreatedEvent` | `notification` |
| 메시지 전송 | `DirectMessageCreatedEvent` | `sse` |
| 알림 저장 | `NotificationCreatedEvent` | `sse` |
| 플레이리스트 구독 | 새로 만듭니다 | `notification` |
| 구독한 플레이리스트에 콘텐츠 추가 | 새로 만듭니다 | `notification` |
| 권한 변경 | 새로 만듭니다 | `notification`, `auth` |
| 계정 잠금, 비밀번호 변경 | 새로 만듭니다 | `auth` |

`auth`는 이벤트를 받아 그 회원의 로그인을 끊습니다. 만들기 전에 받는 쪽 담당자와 담을 값을 정합니다. 쓰지 않는 `CreatedEvent`는 기능을 다 만든 뒤 지웁니다.
</details>

<details markdown="1">
<summary>리스너가 오래 걸리면 응답도 늦어지나요?</summary>

네. 지금은 리스너가 요청을 처리하던 흐름에서 이어서 실행되므로, 리스너가 끝나야 응답이 나갑니다. 따로 실행하는 설정(`@Async`)은 저장소에 아직 없습니다.
</details>

다음은 [Entity 만들기](entity.html)입니다.

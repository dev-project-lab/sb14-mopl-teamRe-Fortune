---
title: 트랜잭션과 동시 요청
---
# 트랜잭션과 동시 요청

함께 저장되거나 함께 취소되어야 하는 일은 `@Transactional` 하나로 묶습니다. 되돌릴 수 없는 S3와 메일은 밖에서 하고, 동시에 온 요청은 DB가 막게 합니다.
{: .lead}

아래 코드와 결과는 실제로 실행해 확인한 것입니다. 저장소에는 아직 없습니다.

## 어디에 붙이나요

| 위치 | 붙이는 것 |
| --- | --- |
| Service 클래스 | `@Transactional(readOnly = true)`. Repository를 쓰는데 빠지면 빌드가 실패합니다 |
| 저장하거나 고치는 Service 메서드 | `@Transactional` |
| 두 도메인에 함께 쓰는 Facade 메서드 | `@Transactional` |
| S3나 메일을 부르는 Facade 메서드 | 붙이지 않습니다 |

Facade에 붙이면 안에서 부르는 Service들이 **한 트랜잭션**에 들어갑니다. 리뷰를 저장하다 실패하면 먼저 올린 평점도 취소됩니다. 코드는 [Service와 예외 처리](logic.html)의 `ReviewFacade`에 있습니다.

## S3와 메일은 밖에서

DB는 실패하면 되돌아가지만, 이미 올린 파일은 남습니다. 올리는 동안 DB 연결을 붙잡고 있는 것도 문제입니다. 그래서 **먼저 올리고, 저장에 실패하면 지웁니다.**

```java
// ContentFacade: @Transactional을 붙이지 않는다
public ContentDto create(ContentCreateCommand command, MultipartFile thumbnail) {
    String key = imageStoragePort.upload(thumbnail);  // 1. 먼저 올린다
    try {
        return contentService.create(command, key);   // 2. 여기만 트랜잭션
    } catch (RuntimeException exception) {
        deleteQuietly(key);                           // 3. 실패하면 지운다
        throw exception;
    }
}

private void deleteQuietly(String key) {
    try {
        imageStoragePort.delete(key);
    } catch (RuntimeException exception) { // 원래 예외를 가리지 않는다
        log.error("썸네일을 지우지 못했습니다. key={}", key, exception);
    }
}
```

명세에서 썸네일은 선택값입니다. 파일이 없으면 올리기와 지우기를 건너뛰도록 확인을 넣습니다.

메일은 되돌릴 수 없으므로 DB에 저장한 **뒤에** 보냅니다.

## 동시 요청 1: 숫자 더하기

평점 합계, 구독자 수, 시청자 수처럼 여럿이 함께 바꾸는 숫자는 **읽어서 더하지 않고 DB에 더하라고 시킵니다.**

같은 콘텐츠에 평점 20개를 동시에 넣어 본 결과입니다.

| 방법 | 남은 리뷰 수 |
| --- | --- |
| Entity를 읽어서 1을 더하고 저장 | **2** (실행할 때마다 다릅니다) |
| 아래처럼 UPDATE로 더하기 | **20** |

여러 요청이 같은 값을 읽고 각자 1을 더해 덮어쓰기 때문입니다. 오류도 나지 않아 알아채기 어렵습니다.

```java
// ContentRepository
@Modifying(flushAutomatically = true, clearAutomatically = true)
@Query("""
    update Content c
       set c.ratingSum = c.ratingSum + :rating,
           c.reviewCount = c.reviewCount + 1,
           c.averageRating = round((c.ratingSum + :rating) / (c.reviewCount + 1), 2)
     where c.id = :contentId
    """)
int addRating(@Param("contentId") UUID contentId, @Param("rating") BigDecimal rating);
```

```java
// ContentService
@Override
@Transactional
public void addRating(UUID contentId, BigDecimal rating) {
    int updated = contentRepository.addRating(contentId, rating);
    if (updated == 0) { // 바뀐 행이 없으면 없는 콘텐츠다
        throw new MoplException(
            ContentErrorCode.CONTENT_NOT_FOUND, Map.of("contentId", contentId));
    }
}
```

- 돌려받는 `int`는 바뀐 행 수입니다. 0이면 조건에 맞는 행이 없었다는 뜻입니다.
- `@Modifying`의 두 옵션은 미뤄 둔 저장을 먼저 보내고, 예전 값을 들고 있는 Entity를 비웁니다. 빼지 않습니다.
- 이 방법은 `updatedAt`을 바꾸지 않습니다. 바꿔야 하면 `set`에 함께 적습니다.

## 동시 요청 2: 중복 막기

`existsBy`로 먼저 확인해도, 단추를 빠르게 두 번 누르면 두 요청이 모두 확인을 통과할 수 있습니다. 마지막은 DB의 `UNIQUE`가 막습니다.

| 단계 | 하는 일 |
| --- | --- |
| Service에서 `existsBy`로 확인 | 대부분을 걸러 이유를 알려 줍니다 |
| DB의 `UNIQUE` | 동시에 온 나머지를 막습니다. 데이터는 안전하지만 응답은 500입니다 |

회원과 콘텐츠의 조합처럼 하나만 있어야 하는 값에는 이미 `UNIQUE`가 걸려 있습니다. [ERD](../erd/)에서 확인합니다.

<details markdown="1">
<summary>동시에 온 요청에도 500 대신 이유를 알려 주려면</summary>

`saveAndFlush`로 바로 저장해 보고, 그 `UNIQUE`에 걸렸을 때만 바꿔 던집니다.

```java
try {
    review = reviewRepository.saveAndFlush(review);
} catch (DataIntegrityViolationException exception) {
    if (isDuplicate(exception)) {
        throw new MoplException(ReviewErrorCode.REVIEW_ALREADY_EXISTS,
            Map.of("contentId", contentId), exception);
    }
    throw exception; // 다른 제약에 걸린 것은 우리 버그다
}
```

```java
private boolean isDuplicate(DataIntegrityViolationException exception) {
    // org.hibernate.exception.ConstraintViolationException
    return exception.getCause() instanceof ConstraintViolationException violation
        && "uq_reviews_user_content".equals(violation.getConstraintName());
}
```

`DataIntegrityViolationException`은 `NOT NULL`이나 `FK`에 걸려도 나옵니다. 제약 이름을 보지 않으면 다른 버그까지 "이미 작성했습니다"로 나갑니다.

예외를 바꿔 던져도 트랜잭션은 취소됩니다. 이 메서드 안에서 다른 저장을 이어서 하지 않습니다.
</details>

## 자주 틀리는 것

| 이런 일이 생기면 | 이렇게 고칩니다 |
| --- | --- |
| 오류가 없는데 DB에 저장되지 않는다 | 메서드에 `@Transactional`이 없어 클래스의 읽기 전용이 적용됐습니다. 메서드에 붙입니다 |
| `@Transactional`을 붙였는데도 그렇다 | 같은 클래스의 다른 메서드가 부르면 적용되지 않습니다. 밖에서 처음 불리는 메서드에 붙입니다 |
| `UnexpectedRollbackException`이 난다 | Service가 던진 예외를 Facade가 `catch`로 삼켰습니다. 이미 취소하기로 한 트랜잭션이므로 잡지 말고 그대로 던집니다 |

다음은 [공통 코드와 이벤트](common.html)입니다.

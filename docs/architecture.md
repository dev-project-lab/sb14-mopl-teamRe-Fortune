# 아키텍처 및 패키지 구조

도메인별로 패키지를 나누고, 각 도메인 안은 헥사고날(포트와 어댑터) 구조를 따릅니다.

## 전체 구조

```text
com.sprint.mopl
├── common                  # 모든 도메인이 함께 쓰는 코드
│   ├── config              # JPA, QueryDSL, Swagger, MapStruct, MVC 설정
│   ├── dto                 # 공통 응답 (CursorResponse, UserSummary 등)
│   ├── entity              # BaseEntity (UUID id, createdAt, updatedAt)
│   ├── event               # DomainEvent, DomainEventPublisher, SpringDomainEventPublisher
│   ├── exception           # ErrorCode, MoplException, GlobalExceptionHandler
│   ├── logging
│   └── security
└── {domain}                # content, conversation, directmessage, follow,
    │                       # notification, playlist, review, users
    ├── adapter
    │   ├── in
    │   │   ├── web         # {Domain}Api, {Domain}Controller
    │   │   │   └── dto     # {Domain}CreateRequest, UpdateRequest, SearchRequest
    │   │   └── event       # {Domain}EventListener
    │   └── out             # 외부 연동 구현체 (port/out 구현)
    │       └── persistence # DB 접근. 예외로 인터페이스와 구현체를 함께 둠
    │                       # {Domain}Repository, QueryRepository, QueryRepositoryImpl
    ├── application
    │   ├── dto             # {Domain}CreateCommand, UpdateCommand, SearchQuery, Dto
    │   ├── mapper          # {Domain}Mapper
    │   ├── port
    │   │   ├── in          # {Domain}Reader, {Domain}Writer
    │   │   └── out         # 외부 연동 인터페이스 (파일 저장, 메일 등, DB 제외). 구현체는 adapter/out
    │   └── service         # {Domain}Facade, {Domain}Service
    └── domain              # {Domain}, {Domain}ErrorCode, {Domain}CreatedEvent
```

## 호출 흐름

```text
HTTP 요청             Controller    → Facade → Service (implements Reader, Writer)
이벤트 (자기 도메인만)    EventListener → Service
이벤트 (타 도메인 사용)   EventListener → Facade → Service, 타 도메인의 port/in
```

- `Facade` 에서 다른 도메인이 필요하면 그 도메인의 `port/in` 인터페이스를 사용합니다.
- 의존 방향은 `adapter → application → domain` 입니다.
- `application` 은 `adapter` 의 클래스(Request, Controller 등)를 import 하지 않는 것을 원칙으로 합니다.
  - 영속성 Repository 만 예외입니다([영속성 코드 위치](#영속성-코드-위치-adapteroutpersistence) 참고).

## 계층별 역할

| 계층            | 역할                                                                 |
|---------------|--------------------------------------------------------------------|
| `adapter`     | 외부와의 연결. `in` 은 요청(HTTP, 이벤트)을 받고, `out` 은 DB, 파일 저장 등 외부 기술을 호출 |
| `application` | 유스케이스 처리. `Facade` 가 흐름을 조합하고 `Service` 가 자기 도메인을 처리                 |
| `domain`      | Entity 와 도메인 규칙, 에러 코드, 이벤트 정의. 다른 계층을 알지 못함                         |

## DTO 규칙

모두 `record` 로 작성합니다.

| 이름                                       | 위치                   | 용도            |
|------------------------------------------|----------------------|---------------|
| `{Domain}{Action}Request`                | `adapter/in/web/dto` | HTTP 요청       |
| `{Domain}CreateCommand`, `UpdateCommand` | `application/dto`    | 변경 유스케이스 입력   |
| `{Domain}SearchQuery`                    | `application/dto`    | 검색 유스케이스 입력   |
| `{Domain}Dto`                            | `application/dto`    | 유스케이스의 최종 반환값 |

- Entity → Dto 변환은 `application` 에 있는 `Mapper` 가 맡습니다.
- Request → Command 변환은 `Request` 에 `toCommand()` 를 두는 방식을 권장합니다. 검색은 `toQuery()` 를 둡니다.

## 인바운드 포트 (port/in)

- `{Domain}Reader`: 기본 조회(단건 조회, 검색)
- `{Domain}Writer`: 기본 생성, 수정, 삭제
- `{Domain}Service` 가 두 인터페이스를 기본으로 구현합니다.
- 다른 도메인이 이 도메인의 데이터를 변경해야 할 때는 `port/in` 에 기능별 인터페이스를 따로 만들고, `{Domain}Service` 에서 구현합니다.
    - 호출하는 쪽은 대상의 `id` 와 필요한 값만 넘깁니다.
    - 조회, 변경, 저장은 해당 도메인의 `Service` 가 처리합니다.
    - 다른 도메인의 `Repository` 를 직접 사용하지 않습니다.
    - 예: 리뷰가 등록되면 `ContentRatingUpdater` 로 콘텐츠 평점을 갱신

## 이벤트

| 구분      | 위치                          | 예시                          |
|---------|-----------------------------|-----------------------------|
| 이벤트 레코드 | **발행하는** 도메인의 `domain`      | `follow` 의 `FollowCreatedEvent` |
| 리스너     | **받는** 도메인의 `adapter/in/event` | `notification` 의 `NotificationEventListener` |

- 이벤트는 `DomainEvent` 를 구현한 `record` 로 만들고, Entity 대신 `id` 등 필요한 값만 담습니다.
- 발행은 `DomainEventPublisher` 로 하며, `@Transactional` 안에서 호출합니다.
- 리스너는 이벤트를 받아 넘기기만 하고 직접 로직을 처리하지 않습니다. 호출 대상은 다음 기준으로 정합니다.

| 처리에 필요한 도메인  | 호출 대상             |
|--------------|-------------------|
| 자기 도메인만      | `{Domain}Service` |
| 타 도메인도 함께 사용 | `{Domain}Facade`  |

- `@TransactionalEventListener(phase = AFTER_COMMIT)` 에서 데이터를 저장할 때는 호출되는 메서드에 `@Transactional(propagation = Propagation.REQUIRES_NEW)` 를 붙입니다. 기존 트랜잭션이 이미 끝난 뒤라 붙이지 않으면 저장되지 않을 수 있습니다.

## 예외 처리

- 도메인별 에러는 `{Domain}ErrorCode` enum 에 정의합니다. `common.exception.ErrorCode` 를 구현합니다.
- 별도의 예외 클래스는 만들지 않고 `MoplException` 을 그대로 던집니다. 응답 변환은 `GlobalExceptionHandler` 가 처리합니다.

```java
throw new MoplException(UsersErrorCode.USER_NOT_FOUND);
throw new MoplException(UsersErrorCode.USER_NOT_FOUND, Map.of("userId", userId));
```

## 참고사항

### Repository 위치

원칙대로라면 Repository 인터페이스는 `application/port/out` 에 둬야 하지만, 작업 편의성을 위해 구현체와 함께 `adapter/out/persistence` 에 두고 `Service` 가 직접 사용합니다.
JPA 는 Spring Data 가 구현체를 만들어 주고, QueryDSL 은 다른 구현체로 바꿀 일이 없기 때문입니다.

### 사용하지 않는 파일 정리

모든 도메인을 같은 틀로 일괄 생성했기 때문에 필요 없는 파일이 있을 수 있습니다. **기능 구현을 마치면 사용하지 않는 패키지와 파일은 삭제합니다.**

- 예: 수정 기능이 없는 도메인의 `UpdateRequest`, `UpdateCommand`
- `Reader`, `Writer` 를 지우면 `Service` 의 `implements` 에서도 제거합니다.
- `QueryRepository(Impl)` 를 지우면 `Repository` 의 `extends` 에서도 제거합니다.
- `.gitkeep` 은 해당 폴더에 첫 파일을 추가할 때 삭제합니다.
- 삭제 후 `./gradlew compileJava` 로 확인합니다.

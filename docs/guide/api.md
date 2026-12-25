---
title: API 만들기
---
# API 만들기

설명과 검증은 `UserApi`에, 주소와 연결은 `UserController`에 적습니다. 주소나 필드 이름이 공식 명세와 다르면 빌드가 실패합니다.
{: .lead}

도메인 API는 아직 만들기 전입니다. 아래 회원가입 코드는 실제로 실행해 본 예시이고, 저장소에는 없습니다.

## 1. 공식 명세에서 이름 보기

공식 명세는 FE와 약속한 API 45개의 목록입니다. 설명과 함께 보려면 [공식 Swagger](https://project.sb.sprint.learn.codeit.kr/sb/mopl/api/swagger-ui/index.html)를 엽니다. 주소마다 주고받는 필드 이름, 타입, 상태 코드가 적혀 있습니다. 이미 저장소의 `src/test/resources/contract/openapi.json`에 있으니 새로 만들지 않고 **보고 따라 쓰기만** 합니다.

IntelliJ에서 파일을 열고 내 주소를 검색합니다. 회원가입은 `"/api/users"`로 찾으면 이렇게 나옵니다. 길어서 줄인 곳은 `...`입니다.

```json
"/api/users": {
  "post": {
    "requestBody": { ... "$ref": "#/components/schemas/UserCreateRequest" ... },
    "responses": {
      "201": { ... "$ref": "#/components/schemas/UserDto" ... },
```
{: data-name="openapi.json"}

`$ref`의 마지막 이름이 주고받는 값입니다. 그 이름인 `"UserCreateRequest"`를 다시 검색하면 필드가 나옵니다.

```json
"UserCreateRequest": {
  "type": "object",
  "properties": {
    "name": { "type": "string" },
    "email": { "type": "string" },
    "password": { "type": "string" }
  },
  "required": ["email", "name", "password"]
}
```
{: data-name="openapi.json"}

아래 2번의 코드는 이 필드 세 개를 그대로 옮긴 것입니다. 내 기능의 주소를 모르면 [유즈케이스](../usecase/)에서 기능을 눌러 봅니다.

## 2. 요청 값을 받는 record 채우기

형식 검증은 여기에만 붙이고, `toCommand()`로 바꿔 넘깁니다.

```java
public record UserCreateRequest(
    @NotBlank String name,
    @NotBlank @Email String email,
    @NotBlank String password
) {
    public UserCreateCommand toCommand() {
        return new UserCreateCommand(name, email, password);
    }
}
```

값은 `UserCreateRequest` → `UserCreateCommand` → `UserDto` 순서로 바뀝니다. `Request`는 Controller를 넘어가지 않습니다.

## 3. 설명과 연결을 나눠 적기

```java
@Tag(name = "사용자 관리", description = "사용자 API")
public interface UserApi {

    @Operation(summary = "회원가입")
    @SecurityRequirements // 로그인 없이 부르는 API에만 붙인다
    @ApiResponse(responseCode = "201", description = "회원가입 성공")
    @ApiResponse(responseCode = "409", description = "이미 가입한 이메일",
        content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    UserDto create(@Valid UserCreateRequest request);
}
```

```java
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/users")
public class UserController implements UserApi {

    private final UserFacade userFacade;

    @Override
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public UserDto create(@RequestBody UserCreateRequest request) {
        return userFacade.create(request.toCommand());
    }
}
```

## 4. Swagger에서 확인하기

앱을 켜고 <http://localhost:8080/swagger-ui/index.html>을 엽니다.

{% include shot.html src="img/api-list.png" size="1560x484" alt="Swagger의 사용자 관리 묶음. 목록 조회와 상세 조회에는 자물쇠가 있고 회원가입에는 없다" caption="예시 API 세 개를 띄운 Swagger 화면" pins="31,12;86.5,36;86.5,81.5" %}

1. `@Tag`의 이름입니다. 공식 명세에 맞춰 이미 적혀 있으니 바꾸지 않습니다.
2. 자물쇠는 로그인이 필요하다는 표시입니다. 모든 API에 자동으로 붙습니다.
3. `@SecurityRequirements`를 붙인 API는 자물쇠가 사라집니다.

400과 500 응답도 자동으로 나옵니다. `UserApi`에는 성공 응답과 그 API에서만 나는 오류를 적습니다.

## 명세와 다르면

`ApiContractTest`가 실패합니다. 검색 조건 `isLocked`를 `locked`로 잘못 적었을 때의 화면입니다.

{% include shot.html src="img/api-contract.png" size="1860x300" alt="GET /api/users 쿼리 isLocked: 빠졌습니다 (명세에 없는 이름: locked)" caption="테스트 리포트의 Failure details" pins="88.9,48" %}

1. 어떤 API의 무엇이 다른지 나옵니다. `locked`를 `isLocked`로 고치면 통과합니다.

## 자주 틀리는 것

| 이런 일이 생기면 | 이렇게 고칩니다 |
| --- | --- |
| 올바른 요청인데 500이 난다 | `@Valid`와 `@Min` 같은 검증을 `UserApi`에 모읍니다. `UserController`와 나눠 적으면 생기는 오류입니다 |
| Swagger에 검색 조건이 `request` 하나로 보인다 | `UserApi`의 검색 조건 앞에 `@ParameterObject`를 붙입니다. 빠지면 계약 검사도 실패합니다 |
| 선택 값인데 필수라며 계약 검사가 실패한다 | 그 값에서 `@NotNull`이나 `@NotBlank`를 뺍니다 |

<details markdown="1">
<summary>목록 조회와 커서 페이지</summary>

검색 조건은 `UserSearchRequest` 하나로 받습니다. `UserApi`에는 이렇게 적습니다.

```java
CursorResponse<UserDto> search(
    @Valid @ParameterObject UserSearchRequest request);
```

응답은 `CursorResponse`를 그대로 씁니다. FE는 응답의 `nextCursor`와 `nextIdAfter`를 다음 요청의 `cursor`와 `idAfter`로 보냅니다.

쿼리와 응답을 만드는 코드는 [Repository와 QueryDSL](repository.html#목록-조회-querydsl)에 있습니다.

- 명세에서 `cursor`와 `idAfter`는 둘 다 선택 값입니다. `null`인지 보지 않고 비교하면 500이 나갑니다.
- `limit`보다 하나 더 나오면 `hasNext`는 `true`입니다. 더 가져온 하나는 응답에서 뺍니다.
- `totalCount`는 커서를 빼고 검색 조건만으로 센 개수입니다.
- 커서가 이상한 값이면 `Instant.parse`가 실패해 500이 나갑니다. 400으로 답하도록 [예외](logic.html#예외-던지기)로 바꿉니다.
</details>

<details markdown="1">
<summary>계약 검사가 보는 것과 보지 않는 것</summary>

| 막습니다 | 막지 않습니다 |
| --- | --- |
| 명세에 없는 주소 | 아직 만들지 않은 API |
| 빠지거나 이름이 다른 쿼리와 필드 | 응답에 더 넣은 필드 |
| 다른 타입, 다른 본문 형식 | 값의 내용과 실제 응답 코드 |
| 명세에 없는 성공 상태 코드 | 본문이 없는 API의 200을 204로 바꾼 것 |

명세가 실제 FE와 다른 API 두 개는 검사하지 않습니다. 콘텐츠 수정(`PATCH /api/contents/{contentId}`)과 시청 세션 조회(`GET /api/users/{watcherId}/watching-sessions`)입니다. 이유는 `ApiContract.java`의 `EXCLUDED`에 적혀 있습니다.
</details>

<details markdown="1">
<summary>자물쇠가 있는데 로그인 없이도 불러져요</summary>

지금은 정상입니다. 인증을 만들기 전이라 `SecurityConfig`가 모든 요청을 허용합니다. 자물쇠는 Swagger에 보이는 표시일 뿐입니다.
</details>

다음은 [Service와 예외 처리](logic.html)입니다.

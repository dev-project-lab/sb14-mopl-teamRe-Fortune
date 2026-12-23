package com.sprint.mopl.contract;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import tools.jackson.databind.node.ArrayNode;
import tools.jackson.databind.node.ObjectNode;

/**
 * 비교 도구가 실제로 차이를 잡는지 확인한다. API 가 아직 없을 때도 검사가 살아 있음을 보장한다.
 */
class ApiContractComparisonTest {

    private ObjectNode contract;
    private ObjectNode actual;

    @BeforeEach
    void setUp() throws IOException {
        contract = ApiContract.load();
        actual = ApiContract.load();
    }

    @Test
    @DisplayName("명세와 똑같으면 통과한다")
    void sameSpecPasses() {
        assertThat(ApiContract.compare(contract, actual)).isEmpty();
    }

    @Test
    @DisplayName("아직 만들지 않은 API는 검사하지 않는다")
    void missingApiPasses() {
        ((ObjectNode) actual.path("paths")).remove("/api/follows");

        assertThat(ApiContract.compare(contract, actual)).isEmpty();
    }

    @Test
    @DisplayName("응답 필드 이름이 다르면 잡는다")
    void renamedResponseFieldFails() {
        ObjectNode fields = objectAt("/components/schemas/ConversationDto/properties");
        fields.set("latestMessage", fields.remove("lastestMessage"));

        assertThat(ApiContract.compare(contract, actual))
            .contains("GET /api/conversations/{} 응답 lastestMessage: 빠졌습니다 (명세에 없는 이름: latestMessage)");
    }

    @Test
    @DisplayName("타입이 다르면 잡는다")
    void changedTypeFails() {
        objectAt("/components/schemas/ReviewDto/properties/rating").put("type", "string");

        assertThat(ApiContract.compare(contract, actual))
            .contains("POST /api/reviews 응답 rating: 타입이 number 이어야 하는데 string 입니다");
    }

    @Test
    @DisplayName("주소가 명세에 없으면 잡는다")
    void unknownPathFails() {
        ObjectNode paths = objectAt("/paths");
        paths.set("/api/follow", paths.remove("/api/follows"));

        assertThat(ApiContract.compare(contract, actual))
            .containsExactly("POST /api/follow: 공식 명세에 없는 주소입니다");
    }

    @Test
    @DisplayName("주소의 /api 를 잘못 적어도 잡는다")
    void wrongPrefixFails() {
        ObjectNode paths = objectAt("/paths");
        paths.set("/ap1/follows", paths.remove("/api/follows"));

        assertThat(ApiContract.compare(contract, actual))
            .containsExactly("POST /ap1/follows: 공식 명세에 없는 주소입니다");
    }

    @Test
    @DisplayName("본문이 없는 API가 본문을 필수로 받으면 잡는다")
    void unexpectedRequiredBodyFails() {
        objectAt("/paths/~1api~1auth~1sign-out/post").putObject("requestBody").put("required", true);

        assertThat(ApiContract.compare(contract, actual)).containsExactly(
            "POST /api/auth/sign-out 요청: FE 는 본문을 보내지 않으므로 필수로 받으면 안 됩니다");
    }

    @Test
    @DisplayName("성공 상태 코드가 명세에 없으면 잡는다")
    void unknownStatusFails() {
        ObjectNode responses = objectAt("/paths/~1api~1conversations/post/responses");
        responses.set("201", responses.remove("200"));

        assertThat(ApiContract.compare(contract, actual))
            .containsExactly("POST /api/conversations 응답: 명세에 없는 상태 코드 201 입니다 (명세: [200])");
    }

    @Test
    @DisplayName("본문이 없는 삭제는 200 대신 204를 써도 된다")
    void noContentDeletePasses() {
        ObjectNode responses = objectAt("/paths/~1api~1reviews~1{reviewId}/delete/responses");
        responses.set("204", responses.remove("200"));

        assertThat(ApiContract.compare(contract, actual)).isEmpty();
    }

    @Test
    @DisplayName("선택 값을 필수로 받으면 잡는다")
    void stricterRequestFails() {
        ((ArrayNode) objectAt("/components/schemas/PlaylistUpdateRequest").putArray("required")).add("title");

        assertThat(ApiContract.compare(contract, actual)).containsExactly(
            "PATCH /api/playlists/{} 요청 title: FE 가 보내지 않을 수 있어 필수로 받으면 안 됩니다");
    }

    @Test
    @DisplayName("요청 본문 형식이 다르면 잡는다")
    void changedRequestFormatFails() {
        ObjectNode body = objectAt("/paths/~1api~1contents/post/requestBody/content");
        body.set("application/json", body.remove("multipart/form-data"));

        assertThat(ApiContract.compare(contract, actual)).containsExactly(
            "POST /api/contents 요청: FE 는 multipart/form-data 로 보내는데 [application/json] 로 받습니다");
    }

    @Test
    @DisplayName("명세와 실제가 다른 API는 검사하지 않는다")
    void excludedApiPasses() {
        ObjectNode body = objectAt("/paths/~1api~1contents~1{contentId}/patch/requestBody/content");
        body.set("multipart/form-data", body.remove("application/json"));
        ObjectNode responses = objectAt("/paths/~1api~1users~1{watcherId}~1watching-sessions/get/responses");
        responses.set("204", responses.remove("200"));

        assertThat(ApiContract.compare(contract, actual)).isEmpty();
    }

    private ObjectNode objectAt(String pointer) {
        return (ObjectNode) actual.at(pointer);
    }
}

package com.sprint.mopl.contract;

import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ObjectNode;

/**
 * 공식 API 명세(src/test/resources/contract/openapi.json)와 우리 앱이 만든 명세를 비교한다.
 *
 * <p>FE 가 깨지는 차이만 찾는다. 아직 만들지 않은 API 와 응답에 더 넣은 필드는 문제 삼지 않는다.
 */
final class ApiContract {

    private static final Set<String> METHODS = Set.of("get", "post", "put", "patch", "delete");
    private static final String MULTIPART = "multipart/form-data";

    private final JsonNode contract;
    private final JsonNode actual;
    private final List<String> violations = new ArrayList<>();

    private ApiContract(JsonNode contract, JsonNode actual) {
        this.contract = contract;
        this.actual = actual;
    }

    static List<String> compare(JsonNode contract, JsonNode actual) {
        ApiContract comparison = new ApiContract(contract, actual);
        comparison.compareOperations();
        return comparison.violations;
    }

    static ObjectNode load() throws IOException {
        try (InputStream json = ApiContract.class.getResourceAsStream("/contract/openapi.json")) {
            ObjectNode contract = (ObjectNode) JsonMapper.shared().readTree(json);
            applyFrontendFacts(contract);
            return contract;
        }
    }

    // 공식 명세가 실제 FE 와 다르거나 FE 가 더 넓게 받는 곳. 명세 파일은 그대로 두고 여기서만 바로잡는다
    private static void applyFrontendFacts(ObjectNode contract) {
        // 콘텐츠 수정: 명세는 application/json 이지만 FE 는 항상 multipart 로 보낸다
        ObjectNode updateBody = (ObjectNode) contract.at("/paths/~1api~1contents~1{contentId}/patch/requestBody/content");
        updateBody.set(MULTIPART, updateBody.remove("application/json"));

        // 시청 중인 콘텐츠가 없을 때: 204 도 FE 에서 정상 동작한다
        ((ObjectNode) contract.at("/paths/~1api~1users~1{watcherId}~1watching-sessions/get/responses")).putObject("204");
    }

    private void compareOperations() {
        Map<String, JsonNode> expected = operations(contract);
        operations(actual).forEach((name, operation) -> {
            JsonNode expectedOperation = expected.get(name);
            if (expectedOperation == null) {
                violations.add(name + ": 공식 명세에 없는 주소입니다");
                return;
            }
            compareQuery(name, expectedOperation, operation);
            compareRequestBody(name, expectedOperation, operation);
            compareResponses(name, expectedOperation, operation);
        });
    }

    // 경로 변수 이름은 FE 와 상관없으므로 {} 로 맞춘다
    private static Map<String, JsonNode> operations(JsonNode spec) {
        Map<String, JsonNode> operations = new LinkedHashMap<>();
        spec.path("paths").properties().stream()
            .filter(path -> path.getKey().startsWith("/api/"))
            .forEach(path -> path.getValue().properties().stream()
                .filter(method -> METHODS.contains(method.getKey()))
                .forEach(method -> operations.put(
                    method.getKey().toUpperCase() + " " + path.getKey().replaceAll("\\{[^}]+}", "{}"),
                    method.getValue())));
        return operations;
    }

    private void compareQuery(String name, JsonNode expected, JsonNode operation) {
        Map<String, JsonNode> expectedQuery = queryOf(expected);
        Map<String, JsonNode> query = queryOf(operation);
        expectedQuery.forEach((key, parameter) -> {
            String where = name + " 쿼리 " + key;
            if (!query.containsKey(key)) {
                violations.add(where + ": 빠졌습니다" + others(query.keySet(), expectedQuery.keySet()));
                return;
            }
            compareSchema(where, parameter.path("schema"), query.get(key).path("schema"), true);
        });
        query.forEach((key, parameter) -> {
            boolean optional = !expectedQuery.containsKey(key) || !isRequired(expectedQuery.get(key));
            if (isRequired(parameter) && optional) {
                violations.add(name + " 쿼리 " + key + ": FE 가 보내지 않을 수 있어 필수로 받으면 안 됩니다");
            }
        });
    }

    private static Map<String, JsonNode> queryOf(JsonNode operation) {
        Map<String, JsonNode> query = new LinkedHashMap<>();
        operation.path("parameters").forEach(parameter -> {
            if ("query".equals(parameter.path("in").asString())) {
                query.put(parameter.path("name").asString(), parameter);
            }
        });
        return query;
    }

    private static boolean isRequired(JsonNode parameter) {
        return parameter.path("required").asBoolean(false);
    }

    private void compareRequestBody(String name, JsonNode expected, JsonNode operation) {
        JsonNode expectedContent = expected.path("requestBody").path("content");
        JsonNode content = operation.path("requestBody").path("content");
        for (Map.Entry<String, JsonNode> body : expectedContent.properties()) {
            if (!content.has(body.getKey())) {
                violations.add(name + " 요청: FE 는 " + body.getKey() + " 로 보내는데 "
                    + (content.isEmpty() ? "본문을 받지 않습니다" : content.propertyNames() + " 로 받습니다"));
                continue;
            }
            compareSchema(name + " 요청", body.getValue().path("schema"),
                content.path(body.getKey()).path("schema"), true);
        }
    }

    private void compareResponses(String name, JsonNode expected, JsonNode operation) {
        JsonNode expectedResponses = expected.path("responses");
        for (Map.Entry<String, JsonNode> response : operation.path("responses").properties()) {
            String status = response.getKey();
            if (!status.startsWith("2")) {
                continue; // 실패 응답은 FE 가 본문을 읽지 않고, 문서에 적는 범위도 담당자가 정한다
            }
            JsonNode expectedResponse = expectedResponses.path(status);
            if (expectedResponse.isMissingNode()) {
                boolean emptyBody = "204".equals(status) && schemaOf(expectedResponses.path("200")).isMissingNode();
                if (!emptyBody) { // 본문이 없는 API 는 200 대신 204 를 써도 된다
                    violations.add(name + " 응답: 명세에 없는 상태 코드 " + status + " 입니다 (명세: "
                        + successCodes(expectedResponses) + ")");
                }
                continue;
            }
            JsonNode expectedSchema = schemaOf(expectedResponse);
            JsonNode schema = schemaOf(response.getValue());
            if (expectedSchema.isMissingNode()) {
                continue;
            }
            if (schema.isMissingNode()) {
                violations.add(name + " 응답 " + status + ": 본문이 없습니다");
                continue;
            }
            compareSchema(name + " 응답", expectedSchema, schema, false);
        }
    }

    private static Set<String> successCodes(JsonNode responses) {
        Set<String> codes = new TreeSet<>(responses.propertyNames());
        codes.removeIf(code -> !code.startsWith("2"));
        return codes;
    }

    private static JsonNode schemaOf(JsonNode response) {
        for (JsonNode content : response.path("content")) {
            return content.path("schema");
        }
        return response.path("content").path("schema");
    }

    private void compareSchema(String where, JsonNode expectedRef, JsonNode actualRef, boolean request) {
        JsonNode expected = resolve(contract, expectedRef);
        JsonNode schema = resolve(actual, actualRef);
        String expectedType = typeOf(expected);
        String type = typeOf(schema);
        if (!expectedType.equals(type)) {
            violations.add(where + ": 타입이 " + expectedType + " 이어야 하는데 " + type + " 입니다");
            return;
        }
        String expectedFormat = expected.path("format").asString("");
        String format = schema.path("format").asString("");
        if ("string".equals(type) && !expectedFormat.isEmpty() && !format.isEmpty() && !expectedFormat.equals(format)) {
            violations.add(where + ": 형식이 " + expectedFormat + " 이어야 하는데 " + format + " 입니다");
        }
        compareEnum(where, expected, schema, request);
        if ("array".equals(type)) {
            compareSchema(where + "[]", expected.path("items"), schema.path("items"), request);
        }
        compareFields(where, expected, schema, request);
    }

    private void compareEnum(String where, JsonNode expected, JsonNode schema, boolean request) {
        Set<String> expectedValues = strings(expected.path("enum"));
        Set<String> values = strings(schema.path("enum"));
        if (expectedValues.isEmpty() || values.isEmpty()) {
            return; // String 으로 받으면 비교할 값 목록이 없다
        }
        // 요청은 FE 가 보낼 값을 모두 받아야 하고, 응답은 FE 가 모르는 값을 보내면 안 된다
        boolean compatible = request ? values.containsAll(expectedValues) : expectedValues.containsAll(values);
        if (!compatible) {
            violations.add(where + ": 값이 " + expectedValues + " 이어야 하는데 " + values + " 입니다");
        }
    }

    private void compareFields(String where, JsonNode expected, JsonNode schema, boolean request) {
        JsonNode expectedFields = expected.path("properties");
        JsonNode fields = schema.path("properties");
        for (Map.Entry<String, JsonNode> field : expectedFields.properties()) {
            String fieldName = where + " " + field.getKey();
            if (!fields.has(field.getKey())) {
                violations.add(fieldName + ": 빠졌습니다" + others(fields.propertyNames(), expectedFields.propertyNames()));
                continue;
            }
            compareSchema(fieldName, field.getValue(), fields.path(field.getKey()), request);
        }
        if (request) {
            Set<String> requiredOnlyByUs = strings(schema.path("required"));
            requiredOnlyByUs.removeAll(strings(expected.path("required")));
            requiredOnlyByUs.forEach(field -> violations.add(
                where + " " + field + ": FE 가 보내지 않을 수 있어 필수로 받으면 안 됩니다"));
        }
    }

    // 이름을 잘못 적었을 때 바로 알아보도록, 명세에 없는 우리 쪽 이름을 함께 보여 준다
    private static String others(Iterable<String> names, Iterable<String> expectedNames) {
        Set<String> extra = new TreeSet<>();
        names.forEach(extra::add);
        expectedNames.forEach(extra::remove);
        return extra.isEmpty() ? "" : " (명세에 없는 이름: " + String.join(", ", extra) + ")";
    }

    private static JsonNode resolve(JsonNode spec, JsonNode schema) {
        if (schema.has("$ref")) {
            return resolve(spec, spec.at(schema.path("$ref").asString().substring(1)));
        }
        for (String wrapper : List.of("allOf", "oneOf", "anyOf")) {
            for (JsonNode option : schema.path(wrapper)) {
                if (!"null".equals(option.path("type").asString(""))) {
                    return resolve(spec, option);
                }
            }
        }
        return schema;
    }

    private static String typeOf(JsonNode schema) {
        JsonNode type = schema.path("type");
        for (JsonNode option : type) { // ["string", "null"]
            if (!"null".equals(option.asString())) {
                return option.asString();
            }
        }
        return type.isString() ? type.asString() : "object";
    }

    private static Set<String> strings(JsonNode values) {
        Set<String> strings = new TreeSet<>();
        values.forEach(value -> {
            if (!value.isNull()) {
                strings.add(value.asString());
            }
        });
        return strings;
    }
}

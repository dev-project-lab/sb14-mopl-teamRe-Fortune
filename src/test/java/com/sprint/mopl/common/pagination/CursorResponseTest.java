package com.sprint.mopl.common.pagination;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

class CursorResponseTest {

    private record Item(UUID id, String name) {
    }

    private enum ItemSortBy implements CursorSort<Item> {
        NAME;

        @Override
        public String getSortBy() {
            return "name";
        }

        @Override
        public String extractCursor(Item item) {
            return item.name();
        }
    }

    private final Item first = new Item(UUID.randomUUID(), "a");
    private final Item second = new Item(UUID.randomUUID(), "b");
    private final Item third = new Item(UUID.randomUUID(), "c");

    private CursorResponse<Item> of(List<Item> rows) {
        return CursorResponse.of(rows, 2, 10, ItemSortBy.NAME, SortDirection.ASCENDING, Item::id);
    }

    @Test
    @DisplayName("limit 보다 많이 조회되면 limit 개만 담고 마지막 항목으로 다음 커서를 만든다")
    void ofWithNextPage() {
        CursorResponse<Item> response = of(List.of(first, second, third));

        assertThat(response.data()).containsExactly(first, second);
        assertThat(response.hasNext()).isTrue();
        assertThat(response.lastSortValue()).isEqualTo("b");
        assertThat(response.lastId()).isEqualTo(second.id());
        assertThat(response.totalCount()).isEqualTo(10);
        assertThat(response.sortBy()).isEqualTo("name");
        assertThat(response.sortDirection()).isEqualTo(SortDirection.ASCENDING);
    }

    @Test
    @DisplayName("조회 결과가 limit 개와 같으면 다음 페이지가 없다")
    void ofWithExactlyLimit() {
        CursorResponse<Item> response = of(List.of(first, second));

        assertThat(response.data()).containsExactly(first, second);
        assertThat(response.hasNext()).isFalse();
        assertThat(response.lastSortValue()).isNull();
        assertThat(response.lastId()).isNull();
    }

    @Test
    @DisplayName("조회 결과가 없으면 빈 목록을 담는다")
    void ofWithEmptyRows() {
        CursorResponse<Item> response = of(List.of());

        assertThat(response.data()).isEmpty();
        assertThat(response.hasNext()).isFalse();
        assertThat(response.lastSortValue()).isNull();
        assertThat(response.lastId()).isNull();
    }

    @Test
    @DisplayName("map 은 data 만 순서대로 변환하고 커서 정보는 그대로 둔다")
    void map() {
        CursorResponse<Item> source = of(List.of(first, second, third));

        CursorResponse<String> mapped = source.map(Item::name);

        assertThat(mapped.data()).containsExactly("a", "b");
        assertThat(mapped).usingRecursiveComparison()
            .ignoringFields("data")
            .isEqualTo(source);
        assertThat(source.data()).containsExactly(first, second);
    }

    @Test
    @DisplayName("JSON 으로 바꾸면 커서 필드 이름은 nextCursor, nextIdAfter 다")
    void serializedFieldNames() {
        CursorResponse<Item> response = of(List.of(first, second, third));

        JsonNode json = JsonMapper.shared().valueToTree(response);

        assertThat(json.propertyNames()).containsExactlyInAnyOrder(
            "data", "nextCursor", "nextIdAfter", "hasNext", "totalCount", "sortBy", "sortDirection");
        assertThat(json.path("nextCursor").asString()).isEqualTo("b");
        assertThat(json.path("nextIdAfter").asString()).isEqualTo(second.id().toString());
    }
}

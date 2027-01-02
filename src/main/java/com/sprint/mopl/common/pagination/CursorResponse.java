package com.sprint.mopl.common.pagination;

import java.util.List;
import java.util.UUID;
import java.util.function.Function;

import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * 커서 페이지네이션 응답.
 *
 * <p>정렬 기준은 {@link CursorSort} 를 구현한 enum 으로 넘긴다.
 *
 * <p>Service 사용 예시: {@code limit + 1} 개를 조회해 {@code CursorResponse.of(...)} 에 넘기고,
 * Entity 는 {@code map(...)} 으로 DTO 로 바꿔 반환한다.
 * <pre>{@code
 * package com.sprint.mopl.sample.application.service;
 *
 * @Service
 * @RequiredArgsConstructor
 * @Transactional(readOnly = true)
 * public class SampleService {
 *
 *     private final SampleRepository sampleRepository;
 *     private final SampleMapper sampleMapper;
 *
 *     public CursorResponse<SampleDto> findSamples(SampleSearchQuery query) {
 *         // 없는 정렬 기준이면 조회하기 전에 400
 *         SampleSortBy sortBy = SampleSortBy.from(query.sortBy());
 *
 *         // 다음 페이지가 있는지 알 수 있도록 limit + 1 개를 조회
 *         List<Sample> rows = sampleRepository.findPage(query, sortBy);
 *         // 커서를 빼고 검색 조건만으로 센 개수
 *         long totalCount = sampleRepository.countByQuery(query);
 *
 *         return CursorResponse.of(rows, query.limit(), totalCount,
 *                 sortBy, query.sortDirection(), Sample::getId)
 *             .map(sampleMapper::toDto);
 *     }
 * }
 * }</pre>
 *
 * @param <T> 목록에 담는 항목의 타입
 */
public record CursorResponse<T>(
    List<T> data,
    @JsonProperty("nextCursor")
    String lastSortValue,

    @JsonProperty("nextIdAfter")
    UUID lastId,
    boolean hasNext,
    long totalCount,
    String sortBy,
    SortDirection sortDirection
) {
    public static <E> CursorResponse<E> of(
        List<E> rows,                 // limit + 1개 조회한 결과
        int limit,
        long totalCount,
        CursorSort<E> sort,           // 정렬 기준
        SortDirection sortDirection,  // 정렬 방향
        Function<E, UUID> idExtractor // ID 꺼내는 함수
    ) {
        boolean hasNext = rows.size() > limit;
        List<E> page = hasNext ? rows.subList(0, limit) : rows;
        E last = hasNext ? page.get(page.size() - 1) : null;

        return new CursorResponse<>(
            page,
            hasNext ? sort.extractCursor(last) : null,
            hasNext ? idExtractor.apply(last) : null,
            hasNext,
            totalCount,
            sort.getSortBy(),
            sortDirection
        );
    }

    // 커서 정보는 그대로 두고 data만 변환
    public <R> CursorResponse<R> map(Function<T, R> mapper) {
        return new CursorResponse<>(
            data.stream().map(mapper).toList(),
            lastSortValue,
            lastId,
            hasNext,
            totalCount,
            sortBy,
            sortDirection
        );
    }
}

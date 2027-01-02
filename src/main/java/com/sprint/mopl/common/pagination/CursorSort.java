package com.sprint.mopl.common.pagination;

/**
 * 커서 페이지네이션의 정렬 기준. 도메인별 enum 이 구현한다.
 *
 * <p>enum 에는 정렬 기준마다 요청 이름과 커서 값을 꺼내는 함수를 함께 두고,
 * 요청 문자열을 enum 으로 바꾸는 {@code from(...)} 을 만든다. 없는 값이면 400 으로 응답한다.
 *
 * <p>위치: 구현 enum 은 각 도메인의 {@code domain} 패키지에 둔다.
 * {@code common} 에는 이 인터페이스만 두며, {@code common} 은 도메인 타입을 참조하지 않는다.
 * <pre>
 * com.sprint.mopl
 * ├── common.pagination
 * │   └── CursorSort          // 인터페이스
 * └── sample.domain
 *     ├── Sample
 *     ├── SampleSortBy        // 구현 enum
 *     └── SampleErrorCode     // INVALID_SORT (400)
 * </pre>
 *
 * <p>구현 예시:
 * <pre>{@code
 * package com.sprint.mopl.sample.domain;
 *
 * @RequiredArgsConstructor
 * public enum SampleSortBy implements CursorSort<Sample> {
 *     NAME("name", Sample::getName),
 *     EMAIL("email", Sample::getEmail),
 *     CREATED_AT("createdAt", sample -> sample.getCreatedAt().toString());
 *
 *     private final String sortBy;
 *     private final Function<Sample, String> extractor;
 *
 *     @Override
 *     public String getSortBy() {
 *         return sortBy;
 *     }
 *
 *     @Override
 *     public String extractCursor(Sample sample) {
 *         return extractor.apply(sample);
 *     }
 *
 *     public static SampleSortBy from(String value) {
 *         return Arrays.stream(values())
 *             .filter(sort -> sort.sortBy.equals(value))
 *             .findFirst()
 *             .orElseThrow(() -> new MoplException(SampleErrorCode.INVALID_SORT));
 *     }
 * }
 * }</pre>
 *
 * @param <E> 커서 값을 꺼낼 항목의 타입
 */
public interface CursorSort<E> {

    /** 요청과 응답에 쓰는 정렬 기준 이름. 예: "name" */
    String getSortBy();

    /** 항목에서 커서로 쓸 값을 꺼낸다. */
    String extractCursor(E item);
}

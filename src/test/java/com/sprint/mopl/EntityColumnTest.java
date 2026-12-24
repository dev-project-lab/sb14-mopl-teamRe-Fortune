package com.sprint.mopl;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.hibernate.Length;
import org.hibernate.engine.spi.SessionFactoryImplementor;
import org.hibernate.metamodel.mapping.SelectableMapping;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;

import jakarta.persistence.EntityManagerFactory;

import com.sprint.mopl.config.PostgresTestConfig;

/**
 * 앱을 켤 때 하는 검사(ddl-auto: validate)는 컬럼이 있는지와 타입만 본다. 나머지를 여기서 본다.
 *
 * <p>Entity에 적은 것만 비교한다. 길이나 NOT NULL을 적지 않아도 DB가 막으므로 넘어간다.
 *
 * <p>UNIQUE, FK, 인덱스, 범위를 정한 CHECK는 Entity에 적지 않으므로 리뷰에서 확인한다.
 */
@SpringBootTest
@Import(PostgresTestConfig.class)
class EntityColumnTest {

    @Autowired
    private EntityManagerFactory entityManagerFactory;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    @DisplayName("Entity에 적은 NOT NULL, 길이, 자릿수가 SQL과 같고 enum 값을 CHECK가 모두 허용한다")
    void entityMatchesSql() {
        List<String> differences = new ArrayList<>();
        entityManagerFactory.unwrap(SessionFactoryImplementor.class).getMappingMetamodel()
            .forEachEntityDescriptor(entity -> entity.forEachAttributeMapping(
                attribute -> attribute.forEachSelectable((index, column) -> compare(column, differences))));

        assertThat(differences).isEmpty();
    }

    private void compare(SelectableMapping column, List<String> differences) {
        if (column.isFormula()) {
            return;
        }
        String table = column.getContainingTableExpression();
        String name = column.getSelectionExpression();
        Map<String, Object> sql = jdbcTemplate.queryForMap("""
            SELECT is_nullable = 'YES' AS nullable, character_maximum_length AS length, data_type AS type,
                   numeric_precision AS digits, numeric_scale AS scale
            FROM information_schema.columns WHERE table_schema = 'public' AND table_name = ? AND column_name = ?
            """, table, name);

        List<String> found = new ArrayList<>();
        if (!column.isNullable() && Boolean.TRUE.equals(sql.get("nullable"))) {
            found.add("NOT NULL: Entity에는 있고 SQL에는 없음");
        }
        if (sql.get("length") instanceof Number length && isWritten(column.getLength())
            && length.longValue() != column.getLength()) {
            found.add("길이: Entity " + column.getLength() + ", SQL " + length);
        }
        if ("numeric".equals(sql.get("type")) && isWritten(column.getPrecision())
            && !(sql.get("digits").equals(column.getPrecision()) && sql.get("scale").equals(column.getScale()))) {
            found.add("자릿수: Entity (" + column.getPrecision() + ", " + column.getScale() + "), SQL (" + sql.get("digits") + ", " + sql.get("scale") + ")");
        }
        found.addAll(enumValuesNotAllowed(column, table, name));
        found.forEach(difference -> differences.add(table + "." + name + " " + difference));
    }

    // 적지 않으면 Hibernate가 길이는 255, 자릿수는 38로 채운다. 그래서 이 값을 직접 적은 것도 적지 않은 것으로 본다.
    private boolean isWritten(Long length) {
        return length != null && length != Length.DEFAULT;
    }

    private boolean isWritten(Integer precision) {
        return precision != null && precision != 38;
    }

    private List<String> enumValuesNotAllowed(SelectableMapping column, String table, String name) {
        Object[] constants = column.getJdbcMapping().getMappedJavaType().getJavaTypeClass().getEnumConstants();
        List<String> checks = jdbcTemplate.queryForList("""
            SELECT pg_get_constraintdef(k.oid) FROM pg_constraint k
            JOIN pg_attribute a ON a.attrelid = k.conrelid AND k.conkey = ARRAY[a.attnum]
            WHERE k.contype = 'c' AND k.conrelid = ?::regclass AND a.attname = ?
            """, String.class, table, name);
        List<String> missing = new ArrayList<>();
        for (Object constant : constants == null ? new Object[0] : constants) {
            Object saved = column.getJdbcMapping().convertToRelationalValue(constant);
            String value = saved instanceof Enum<?> plain ? plain.name() : String.valueOf(saved);
            if (checks.stream().anyMatch(check -> !check.contains("'" + value + "'"))) {
                missing.add("CHECK에 없는 enum 값: " + value);
            }
        }
        return missing;
    }
}

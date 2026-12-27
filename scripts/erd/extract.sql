-- DB 카탈로그에서 ERD에 필요한 정보만 JSON 한 줄로 뽑는다. 테이블은 만든 순서(oid)로 나온다.
WITH t AS (
  SELECT c.oid, c.relname, obj_description(c.oid, 'pg_class') AS descr
  FROM pg_class c
  WHERE c.relnamespace = 'public'::regnamespace AND c.relkind IN ('r', 'p') AND NOT c.relispartition
    AND c.relname NOT IN ('flyway_schema_history', 'batch_job_instance', 'batch_job_execution', 'batch_job_execution_params',
      'batch_job_execution_context', 'batch_step_execution', 'batch_step_execution_context') -- Flyway, Spring Batch 관리용
)
SELECT json_build_object(
  'outside', (SELECT coalesce(json_agg(c.oid::regclass::text), '[]') FROM pg_class c JOIN pg_namespace n ON n.oid = c.relnamespace
    WHERE c.relkind IN ('r', 'p') AND n.nspname <> 'public' AND n.nspname <> 'information_schema' AND n.nspname NOT LIKE 'pg\_%'),
  'tables', coalesce(json_agg(json_build_object(
  'name', t.relname,
  'comment', t.descr,
  'columns', (SELECT json_agg(json_build_object(
      'name', a.attname, 'type', format_type(a.atttypid, a.atttypmod), 'nullable', NOT a.attnotnull,
      'default', pg_get_expr(d.adbin, d.adrelid), 'comment', col_description(t.oid, a.attnum)) ORDER BY a.attnum)
    FROM pg_attribute a LEFT JOIN pg_attrdef d ON d.adrelid = a.attrelid AND d.adnum = a.attnum
    WHERE a.attrelid = t.oid AND a.attnum > 0 AND NOT a.attisdropped),
  'constraints', (SELECT coalesce(json_agg(json_build_object(
      'name', k.conname, 'type', k.contype, 'def', pg_get_constraintdef(k.oid),
      'columns', (SELECT json_agg(a.attname ORDER BY u.n) FROM unnest(k.conkey) WITH ORDINALITY u(num, n)
                  JOIN pg_attribute a ON a.attrelid = k.conrelid AND a.attnum = u.num),
      'refTable', (SELECT relname FROM pg_class WHERE oid = k.confrelid)) ORDER BY k.contype, k.conname), '[]')
    FROM pg_constraint k WHERE k.conrelid = t.oid AND k.contype IN ('p', 'u', 'f', 'c')),
  'indexes', (SELECT coalesce(json_agg(pg_get_indexdef(i.indexrelid) ORDER BY i.indexrelid), '[]')
    FROM pg_index i WHERE i.indrelid = t.oid
      AND NOT EXISTS (SELECT 1 FROM pg_constraint k WHERE k.conindid = i.indexrelid AND k.contype IN ('p', 'u')))
) ORDER BY t.oid), '[]')) FROM t;

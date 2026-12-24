// 마이그레이션 SQL을 빈 PostgreSQL에 순서대로 적용하고, 구조를 뽑아 ERD HTML 하나로 합친다.
// 사용법: node scripts/erd/build.mjs [출력 폴더] [SQL 폴더]   (Docker 필요, 로컬 개발 DB는 건드리지 않는다)
import { execFileSync } from 'node:child_process';
import { existsSync, mkdirSync, readFileSync, readdirSync, writeFileSync } from 'node:fs';
import { dirname, join } from 'node:path';
import { fileURLToPath } from 'node:url';
import { siteFrame } from './site-frame.mjs';

const here = dirname(fileURLToPath(import.meta.url));
const root = join(here, '../..');
const [outDir = join(root, 'build/erd'), sqlDir = join(root, 'src/main/resources/db/migration')] = process.argv.slice(2);
const fail = message => { console.error(process.env.GITHUB_ACTIONS ? `::error::${message.trim().replace(/%/g, '%25').replace(/\r?\n/g, '%0A')}` : message); process.exitCode = 1; };

const version = f => f.slice(1, f.indexOf('__')).split(/[._]/).map(Number);
const compare = (a, b) => {
  const [x, y] = [version(a), version(b)];
  for (let i = 0; i < Math.max(x.length, y.length); i++) if ((x[i] ?? 0) !== (y[i] ?? 0)) return (x[i] ?? 0) - (y[i] ?? 0);
  return 0;
};
const files = readdirSync(sqlDir).filter(f => /^V[\d._]+__.+\.sql$/.test(f)).sort(compare);
if (!files.length) throw new Error(`${sqlDir}에 V버전__이름.sql 파일이 없습니다`);
for (let i = 1; i < files.length; i++) if (!compare(files[i - 1], files[i])) throw new Error(`버전이 같습니다: ${files[i - 1]}, ${files[i]}`);

// 머리글과 색은 문서 사이트에서 가져온다. 출력 폴더가 사이트 안이면 그 사이트, 아니면 저장소의 docs를 읽는다.
const frame = siteFrame([join(outDir, '..'), join(root, 'docs')].find(d => existsSync(join(d, '_includes/header.html'))) ?? join(root, 'docs'));

const name = `mopl-erd-${process.pid}`;
const docker = (args, input) => execFileSync('docker', args, { input, encoding: 'utf8', stdio: ['pipe', 'pipe', 'pipe'] });
const psql = (input, ...opt) => docker(['exec', '-i', name, 'psql', '-h', '127.0.0.1', '-U', 'postgres', '-v', 'ON_ERROR_STOP=1', '-qAt', ...opt], input);
let schema;
try {
  docker(['run', '-d', '--rm', '--name', name, '--tmpfs', '/var/lib/postgresql/data', '-e', 'POSTGRES_PASSWORD=erd', 'postgres:15-alpine']);
  for (let i = 0; ; i++) {
    try { psql('select 1'); break; } catch (e) { if (i > 60) throw e; Atomics.wait(new Int32Array(new SharedArrayBuffer(4)), 0, 0, 500); }
  }
  for (const f of files) {
    try { psql(readFileSync(join(sqlDir, f), 'utf8'), '-1'); } catch (e) { throw new Error(`${f} 적용 실패\n${e.stderr}`); }
  }
  schema = JSON.parse(psql(readFileSync(join(here, 'extract.sql'), 'utf8')));
} catch (e) {
  fail(e.message);
} finally {
  try { docker(['rm', '-f', name]); } catch { /* 시작하지 못한 경우 */ }
}

// ERD에 그대로 보이므로 모든 테이블과 컬럼에 한글 설명(COMMENT)이 있어야 한다.
const noComment = (schema?.tables ?? []).flatMap(t => [...(t.comment ? [] : [t.name]), ...t.columns.filter(c => !c.comment).map(c => `${t.name}.${c.name}`)]);
if (noComment.length) fail(`COMMENT가 없습니다: ${noComment.join(', ')}`);

// public 밖의 테이블은 ERD에 나오지 않으므로 조용히 빠뜨리지 않고 실패시킨다.
const outside = schema?.outside ?? [];
if (outside.length) fail(`public 스키마에 만들어야 합니다: ${outside.join(', ')}`);

if (schema && !noComment.length && !outside.length) {
  const layout = JSON.parse(readFileSync(join(here, 'erd-layout.json'), 'utf8'));
  const placed = layout.columns.flat().flatMap(z => z.tables.flat()), names = schema.tables.map(t => t.name);
  const missing = names.filter(n => !placed.includes(n)), gone = placed.filter(n => !names.includes(n));
  const data = JSON.stringify({ schema, layout, build: { commit: (process.env.GITHUB_SHA ?? 'local').slice(0, 7), at: new Date().toISOString() } }).replace(/</g, '\\u003c');
  mkdirSync(outDir, { recursive: true });
  writeFileSync(join(outDir, 'schema.json'), JSON.stringify(schema, null, 2));
  const parts = { '/*SITE_CSS*/': frame.css, '/*SITE_THEME*/': frame.theme, '<!--SITE_HEADER-->': frame.header, '/*ERD_DATA*/null': data };
  const page = Object.entries(parts).reduce((html, [slot, text]) => html.replace(slot, () => text), readFileSync(join(here, 'erd.html'), 'utf8'));
  writeFileSync(join(outDir, 'index.html'), page);
  const fks = schema.tables.flatMap(t => t.constraints).filter(c => c.type === 'f').length;
  console.log(`SQL ${files.length}개 → 테이블 ${names.length}, 컬럼 ${schema.tables.flatMap(t => t.columns).length}, FK ${fks} → ${join(outDir, 'index.html')}`);
  if (missing.length) console.log(`미분류에 배치: ${missing.join(', ')}`);
  if (gone.length) console.log(`배치 파일에만 있음: ${gone.join(', ')}`);
}

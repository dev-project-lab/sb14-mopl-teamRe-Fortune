// ADR의 빈칸, 겹친 번호, 문서 없이 커밋에 적은 번호를 찾는다. 파일은 바꾸지 않고, ❌가 하나라도 있으면 1로 끝난다.
// 양식은 docs/design.md의 "ADR 양식"이다. 내용이 사실인지는 사람이 본다.
import { execFileSync } from 'node:child_process';
import { existsSync, readFileSync, readdirSync } from 'node:fs';

const problems = [];
const files = readdirSync('docs/adr').filter((file) => /^adr-.*\.md$/.test(file)).sort();
const hasAdr = (id) => files.some((file) => file.startsWith(`${id}-`));
const owner = new Map();

for (const file of files) {
  const bad = (message) => problems.push(`docs/adr/${file}: ${message}`);
  const [, id, domain] = file.match(/^(adr-([a-z]+)-\d{2,})-[a-z0-9-]+\.md$/) ?? [];
  if (!id) { bad('파일 이름은 adr-도메인-번호-주제.md입니다. 도메인에는 하이픈을 쓰지 않습니다'); continue; }
  if (owner.has(id)) bad(`번호가 ${owner.get(id)}와 겹칩니다`);
  owner.set(id, file);
  if (!existsSync(`src/main/java/com/sprint/mopl/${domain}`)) bad(`패키지에 없는 도메인입니다: ${domain}`);

  const text = readFileSync(`docs/adr/${file}`, 'utf8').replaceAll('\r\n', '\n');
  const section = (name) => text.split(/^## /m).find((part) => part.split('\n')[0].trim() === name)?.split('\n').slice(1).join('\n').trim() ?? '';
  if (!text.startsWith(`# ${id}. `) || !text.split('\n')[0].slice(`# ${id}. `.length).trim()) bad(`첫 줄은 "# ${id}. 결정한 내용"입니다`);
  const [status, next] = text.match(/^- 상태: (?:제안|승인|대체됨 \((adr-[a-z]+-\d{2,})\))$/m) ?? [];
  if (!status) bad('상태는 "제안", "승인", "대체됨 (새 번호)" 중 하나입니다');
  if (next && !hasAdr(next)) bad(`대체한 ${next} 문서가 없습니다`);
  if (!/^- 날짜: \d{4}-\d{2}-\d{2}$/m.test(text)) bad('날짜는 YYYY-MM-DD입니다');
  for (const name of ['맥락', '검토한 후보', '결정', '결과']) if (!section(name)) bad(`"${name}" 칸이 비어 있습니다`);
  const rows = section('검토한 후보').split('\n').filter((line) => line.startsWith('|')).slice(2);
  if (rows.length < 2) bad('검토한 후보가 둘보다 적습니다');
  const cells = rows.map((row) => row.split('|').slice(1, -1));
  if (cells.some((row) => row.length < 3 || row.some((cell) => !cell.trim()))) bad('검토한 후보 표에 빈칸이 있습니다');
  for (const name of ['좋은 점', '감수할 점']) if (!new RegExp(`^- ${name}: *\\S`, 'm').test(section('결과'))) bad(`"${name}"이 비어 있습니다`);
}

const titles = execFileSync('git', ['log', '--format=%s', 'origin/develop..HEAD'], { encoding: 'utf8' }).split('\n');
for (const title of titles) {
  const [, scope] = title.match(/^[^:(]+\(([^)]*)\): /) ?? [];
  if (scope && !/^adr-[a-z]+-\d{2,}$/.test(scope)) problems.push(`커밋의 괄호에는 ADR 번호만 씁니다: ${title}`);
  else if (scope && !hasAdr(scope)) problems.push(`커밋에 적은 ${scope}의 문서가 없습니다: ${title}`);
}

for (const problem of problems) {
  console.log(`❌ ${problem}`);
  if (process.env.GITHUB_ACTIONS) console.log(`::error::${problem}`);
}
if (!problems.length) console.log('✅ ADR 문서에 문제가 없습니다.');
process.exit(problems.length ? 1 : 0);

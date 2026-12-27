// 새 유즈케이스의 틀을 도메인 파일 맨 아래에 더한다. 번호, 필드의 순서, API 주소는 여기서 정하고, "채우기"로 적힌 곳과 state는 사람이나 AI가 정한다
// 쓰는 법: node scripts/usecase-add.mjs <도메인> "<제목>" ["<메서드 주소>" ...] [--actor guest|member|admin|system,...]
// 예: node scripts/usecase-add.mjs review "리뷰 신고"
import { appendFileSync, existsSync, readFileSync } from "node:fs";
import { fileURLToPath } from "node:url";

const root = fileURLToPath(new URL("..", import.meta.url)), read = f => readFileSync(root + f, "utf8");
const fail = message => { console.error(`❌ ${message}`); process.exit(1); };
const args = process.argv.slice(2), at = args.indexOf("--actor");
const actors = at < 0 ? ["member"] : (args.splice(at, 2)[1] ?? "").split(",");
const [domain, title, ...api] = args;
if (!domain || !title) fail('쓰는 법: node scripts/usecase-add.mjs <도메인> "<제목>" ["<메서드 주소>" ...] [--actor member]');

const common = read("docs/_data/usecase/common.yml"), domains = common.match(/^order: \[(.+)\]/m)[1].split(", ");
if (!domains.includes(domain)) fail(`도메인 ${domain}이(가) 없습니다. 있는 것: ${domains.join(", ")}`);
for (const a of actors) if (!["guest", "member", "admin", "system"].includes(a)) fail(`액터 ${a}이(가) 없습니다. 있는 것: guest, member, admin, system`);
const { paths } = JSON.parse(read("src/test/resources/contract/openapi.json"));
for (const line of api) {
  const [method, path] = line.split(" ");
  if (!paths[path]?.[method.toLowerCase()]) fail(`API 명세(openapi.json)에 ${line}이(가) 없습니다. 주소를 빼고 만든 뒤, 제공받은 화면이 부르는 주소면 web에, 아니면 notes에 적습니다`);
}

const file = `docs/_data/usecase/${domain}.yml`, text = read(file);
for (const d of domains) if (read(`docs/_data/usecase/${d}.yml`).split("\n").some(l => l === `  title: ${title}` || l === `  title: ${JSON.stringify(title)}`)) fail(`${d}.yml에 제목이 같은 유즈케이스가 있습니다`);
const ids = [...text.matchAll(/^- id: UC-([A-Z])(\d\d)/gm)], letter = ids[0][1];
const id = `UC-${letter}${String(Math.max(...ids.map(m => +m[2])) + 1).padStart(2, "0")}`;

// 타원에는 한 줄에 11자쯤 들어간다. 넘으면 가운데에 가까운 빈칸에서 두 줄로 나눈다
const gaps = [...title.matchAll(/ /g)].map(m => m.index).sort((a, b) => Math.abs(a - title.length / 2) - Math.abs(b - title.length / 2));
const lines = title.length > 11 && gaps.length ? [title.slice(0, gaps[0]), title.slice(gaps[0] + 1)] : [title];
const cls = common.match(new RegExp(`^  ${domain}:\\n    cls: (\\w+)`, "m"))[1];
const made = existsSync(`${root}src/main/java/com/sprint/mopl/${domain}/adapter/in/web/${cls}Controller.java`);
const q = JSON.stringify;

appendFileSync(root + file, `${text.endsWith("\n") ? "" : "\n"}
- id: ${id}
  title: ${q(title)}
  shortLines: [${lines.map(q).join(", ")}]
  actors: [${actors.join(", ")}]
${actors.join() === "admin" ? "  adminOnly: true\n" : ""}  code: [${made ? domain : ""}]
${api.length ? `  api: [${api.map(q).join(", ")}]\n` : ""}  tables: [채우기]
  state: ${made ? "frame" : "none"}
  sections:
    기본 흐름: |-
      1. 채우기
    비즈니스 로직: |-
      1. 채우기
    예외·대안 흐름: |-
      1a. 채우기
`);
console.log(`✅ ${file}에 ${id} ${title}을(를) 더했습니다. 그림의 자리는 자동으로 정해집니다
다음 할 일
- "채우기"를 모두 바꾸고, 구현을 마쳤으면 state를 done으로 고칩니다. 해당 없는 칸은 지우고, 읽거나 쓰는 테이블이 없으면 tables: []로 둡니다. 다 쓴 뒤 node scripts/usecase-check.mjs로 확인합니다
- 다른 유즈케이스를 부르면 relations.yml의 relations와 usecase.js의 선을, Port를 쓰면 portUses를 더합니다
- relations.yml의 extra에 같은 기능이 있으면 지웁니다`);

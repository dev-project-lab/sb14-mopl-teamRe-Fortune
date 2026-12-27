// 유즈케이스가 어긋난 곳을 찾는다: 없는 유즈케이스를 가리키는 관계, 그림 코드(usecase.js)와 다른 데이터, API 명세나 저장소에 없는 주소와 Port
// 쓰는 법: node scripts/usecase-check.mjs (Docker로 데이터를 만들어 본다). 이미 만든 사이트가 있으면 뒤에 <사이트>/usecase/data.js를 적는다
import { spawnSync } from "node:child_process";
import { cpSync, existsSync, mkdirSync, mkdtempSync, readFileSync, readdirSync, rmSync, writeFileSync } from "node:fs";
import { tmpdir } from "node:os";
import { join } from "node:path";
import vm from "node:vm";

// PR의 docs 검사와 같은 이미지로 유즈케이스 데이터만 만든다
function build() {
  const dir = mkdtempSync(join(tmpdir(), "usecase-")), docs = f => new URL(`../docs/${f}`, import.meta.url);
  try {
    mkdirSync(join(dir, "src/usecase"), { recursive: true }); mkdirSync(join(dir, "out"));
    cpSync(docs("_data"), join(dir, "src/_data"), { recursive: true }); cpSync(docs("usecase/data.js"), join(dir, "src/usecase/data.js"));
    writeFileSync(join(dir, "src/_config.yml"), 'title: check\nurl: ""\nbaseurl: ""\nrepository: local/check\n');
    const env = { GITHUB_WORKSPACE: "/w", INPUT_SOURCE: "src", INPUT_DESTINATION: "out", INPUT_FUTURE: "false", INPUT_VERBOSE: "false", INPUT_TOKEN: "", INPUT_BUILD_REVISION: "local", GITHUB_REPOSITORY: "local/check", PAGES_REPO_NWO: "local/check" };
    const r = spawnSync("docker", ["run", "--rm", "--network", "none", "-v", `${dir}:/w`, "-w", "/w", ...Object.entries(env).flatMap(([k, v]) => ["-e", `${k}=${v}`]), "ghcr.io/actions/jekyll-build-pages:v1.0.13"], { encoding: "utf8" });
    const out = join(dir, "out/usecase/data.js");
    if (r.status || !existsSync(out)) {
      console.error(`❌ 유즈케이스 데이터를 만들지 못했습니다. Docker가 켜져 있는지, YAML 문법이 맞는지 봅니다\n${r.error?.message ?? (r.stdout + r.stderr).split("\n").filter(l => /error|\.yml/i.test(l) && !/^\s*from /.test(l)).slice(0, 4).join("\n")}`);
      process.exitCode = 1; return "";
    }
    return readFileSync(out, "utf8");
  } finally { rmSync(dir, { recursive: true, force: true }); }
}
const source = process.argv[2] ? readFileSync(process.argv[2], "utf8") : build();
if (!source) process.exit(1);
const data = vm.runInNewContext(`${source};DATA`);
const drawing = readFileSync(new URL("../docs/usecase/usecase.js", import.meta.url), "utf8");

const { paths } = JSON.parse(readFileSync(new URL("../src/test/resources/contract/openapi.json", import.meta.url), "utf8"));

const errors = [];
const ids = new Set(data.ucs.map(u => u.id));
const rels = new Set(data.relations.map(r => r.id));
const domains = new Set(data.domains.map(d => d.key));
const need = (set, value, where, what) => {
  if (!set.has(value)) errors.push(`${where}: ${what} ${value}이(가) 없습니다`);
};

// 1. 데이터끼리
for (const [name, list, set] of [["유즈케이스", data.ucs, ids], ["관계", data.relations, rels]]) {
  if (list.length !== set.size) errors.push(`${name}의 id가 겹칩니다`);
}
for (const u of data.ucs) {
  need(domains, u.domain, u.id, "도메인");
  for (const x of u.externals ?? []) need(new Set(Object.keys(data.externals)), x, u.id, "외부 시스템");
  if (JSON.stringify(u).includes("채우기")) errors.push(`${u.id}: "채우기"가 남아 있습니다`);
  for (const line of u.api ?? []) {
    const [method, path] = line.split(" ");
    if (!paths[path]?.[method.toLowerCase()]) errors.push(`${u.id}: API 명세(openapi.json)에 ${method} ${path}이(가) 없습니다`);
  }
  for (const c of u.code.filter(c => !c.includes("/"))) need(new Set(Object.keys(data.packages)), c, u.id, "패키지");
}
for (const r of data.relations) for (const end of [r.from, r.to]) need(ids, end, `관계 ${r.id}`, "유즈케이스");
for (const [uc, port] of data.portUses) {
  need(ids, uc, "portUses", "유즈케이스");
  need(new Set(Object.keys(data.ports)), port, `portUses ${uc}`, "Port");
}
for (const q of data.questions) {
  for (const id of [...q.ucs, ...(q.known ?? [])]) need(ids, id, "questions", "유즈케이스");
  if (q.ask) for (const id of q.ucs.filter(id => ids.has(id) && !data.ucs.find(u => u.id === id).question)) errors.push(`questions: ${id}에 남은 질문이 ask뿐입니다. ask와 found를 유즈케이스의 question과 known으로 옮깁니다`);
  else for (const u of data.ucs.filter(u => q.ucs.includes(u.id) && !u.question)) errors.push(`questions: ${u.id}에 question이 없습니다. 정해진 질문이면 questions에서도 이 번호를 뺍니다`);
}
const asked = new Set(data.questions.flatMap(q => q.ucs));
for (const u of data.ucs) if (u.question) need(asked, u.id, "relations.yml", "questions에");
for (const a of data.answered) for (const id of a.ucs) need(ids, id, "answered", "유즈케이스");
for (const m of data.missing) need(ids, m.uc, "missing", "유즈케이스");
for (const x of data.extra) need(domains, x.domain, `extra ${x.name}`, "도메인");
for (const p of Object.values(data.parts)) for (const d of p.domains) need(domains, d, `파트 ${p.no}`, "도메인");

// 2. 그림 코드와. 선이 id마다 직접 적혀 있어, 한쪽만 바뀌면 화면이 멈추거나 그려지지 않는다
const quoted = (text, pattern) => new Set([...text.matchAll(pattern)].map(m => m[1]));
const UC = /"(UC-[A-Z]\d{2}(?:-\d)?|ADMIN-SEED|CSRF)"/g, REL = /"(rel-[a-z]\d{2}-[a-z]\d{2})"/g;
for (const id of quoted(drawing, UC)) need(ids, id, "usecase.js", "데이터에 유즈케이스");
for (const id of quoted(drawing, REL)) need(rels, id, "usecase.js", "데이터에 관계");
// 관계의 선은 전체 그림과 파트별 그림에 따로 적는다. 유즈케이스의 자리는 적지 않아도 fillRows가 정한다
for (const [name, view] of [["layoutDomains", "전체 그림"], ["layoutParts", "파트별 그림"]]) {
  const body = drawing.split(`function ${name}(`)[1]?.split("\n}\n")[0] ?? "";
  const lined = quoted(body, REL);
  for (const id of rels) need(lined, id, `usecase.js의 ${name}`, `${view}에 관계의 선`);
  // 액터의 선은 도메인(전체 그림)이나 파트(파트별 그림)마다 하나씩 적는다
  for (const u of data.ucs) for (const a of u.actors.filter(a => !(a === "admin" && u.actors.includes("member")))) {
    const to = name === "layoutDomains" ? u.domain : Object.keys(data.parts).find(p => data.parts[p].domains.includes(u.domain));
    if (!body.includes(`assoc("${a}", "${to}"`)) errors.push(`usecase.js의 ${name}: ${view}에 액터의 선 ${a} → ${to}이(가) 없습니다 (${u.id})`);
  }
}

// 3. Port 목록과 저장소. port/out의 인터페이스는 모두 common.yml의 ports에 있어야 한다
const java = new URL("../src/main/java/com/sprint/mopl/", import.meta.url);
const listed = new Set(Object.values(data.ports).flatMap(p => p.files ?? []));
for (const [id, p] of Object.entries(data.ports)) {
  if (p.exists !== Boolean(p.files?.length)) errors.push(`Port ${id}: ${p.exists ? "exists가 true면 files를 적습니다" : "files가 있으면 exists를 true로 바꿉니다"}`);
  for (const f of p.files ?? []) if (!existsSync(new URL(f, java))) errors.push(`Port ${id}: ${f} 파일이 없습니다`);
}
for (const f of readdirSync(java, { recursive: true }).map(f => f.replaceAll("\\", "/")).filter(f => /\/port\/out\/.*\.java$/.test(f))) {
  if (/\binterface\b/.test(readFileSync(new URL(f, java), "utf8"))) need(listed, f, "common.yml의 ports", "files에");
}

for (const e of errors) console.log(`❌ ${e}`);
if (errors.length) process.exit(1);
console.log(`✅ 유즈케이스 ${ids.size}개, 관계 ${rels.size}개가 그림과 맞습니다`);

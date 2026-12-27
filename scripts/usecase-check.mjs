// 유즈케이스 화면이 깨지는 곳을 찾는다: 관계가 없는 유즈케이스를 가리키거나, 그림 코드(usecase.js)와 데이터가 어긋난 곳
// 쓰는 법: 사이트를 만든 뒤 node scripts/usecase-check.mjs <만든 사이트>/usecase/data.js
import { readFileSync } from "node:fs";
import vm from "node:vm";

const file = process.argv[2];
if (!file) {
  console.error("쓰는 법: node scripts/usecase-check.mjs <만든 사이트>/usecase/data.js");
  process.exit(2);
}
const data = vm.runInNewContext(`${readFileSync(file, "utf8")};DATA`);
const drawing = readFileSync(new URL("../docs/usecase/usecase.js", import.meta.url), "utf8");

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
  for (const c of u.code.filter(c => !c.includes("/"))) need(new Set(Object.keys(data.packages)), c, u.id, "패키지");
}
for (const r of data.relations) for (const end of [r.from, r.to]) need(ids, end, `관계 ${r.id}`, "유즈케이스");
for (const [uc, port] of data.portUses) {
  need(ids, uc, "portUses", "유즈케이스");
  need(new Set(Object.keys(data.ports)), port, `portUses ${uc}`, "Port");
}
for (const q of data.questions) {
  for (const id of [...q.ucs, ...(q.known ?? [])]) need(ids, id, "questions", "유즈케이스");
  if (!q.ask) for (const u of data.ucs.filter(u => q.ucs.includes(u.id) && !u.question)) errors.push(`questions: ${u.id}에 question이 없습니다. 정해진 질문이면 questions에서도 이 번호를 뺍니다`);
}
const asked = new Set(data.questions.flatMap(q => q.ucs));
for (const u of data.ucs) if (u.question) need(asked, u.id, "relations.yml", "questions에");
for (const a of data.answered) for (const id of a.ucs) need(ids, id, "answered", "유즈케이스");
for (const m of data.missing) need(ids, m.uc, "missing", "유즈케이스");
for (const x of data.extra) need(domains, x.domain, `extra ${x.name}`, "도메인");
for (const p of Object.values(data.parts)) for (const d of p.domains) need(domains, d, `파트 ${p.no}`, "도메인");

// 2. 그림 코드와. 자리와 선이 id마다 직접 적혀 있어, 한쪽만 바뀌면 화면이 멈추거나 그려지지 않는다
const quoted = (text, pattern) => new Set([...text.matchAll(pattern)].map(m => m[1]));
const UC = /"(UC-[A-Z]\d{2}(?:-\d)?|ADMIN-SEED|CSRF)"/g, REL = /"(rel-[a-z]\d{2}-[a-z]\d{2})"/g;
for (const id of quoted(drawing, UC)) need(ids, id, "usecase.js", "데이터에 유즈케이스");
for (const id of quoted(drawing, REL)) need(rels, id, "usecase.js", "데이터에 관계");
// 전체 그림과 파트별 그림은 자리와 선을 따로 적는다. 자리는 도메인 이름으로 시작하는 줄에만 있다
for (const [name, view] of [["layoutDomains", "전체 그림"], ["layoutParts", "파트별 그림"]]) {
  const body = drawing.split(`function ${name}(`)[1]?.split("\n}\n")[0] ?? "";
  const rows = body.split("\n").filter(line => /^\s*(placeRows\("|\w+: \[\d, \d, \[)/.test(line)).join("\n");
  const placed = quoted(rows, UC), lined = quoted(body, REL);
  for (const id of ids) need(placed, id, `usecase.js의 ${name}`, `${view}에 유즈케이스의 자리`);
  for (const id of rels) need(lined, id, `usecase.js의 ${name}`, `${view}에 관계의 선`);
}

for (const e of errors) console.log(`❌ ${e}`);
if (errors.length) process.exit(1);
console.log(`✅ 유즈케이스 ${ids.size}개, 관계 ${rels.size}개가 그림과 맞습니다`);

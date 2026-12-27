"use strict";
/* 인프라 탭의 화면. 내용(구성요소, 설명, 회의 안건)은 data.js에 있다 */
(() => {
const $ = id => document.getElementById(id), all = q => [...document.querySelectorAll(q)];
const esc = s => String(s).replaceAll("&", "&amp;").replaceAll("<", "&lt;").replaceAll(">", "&gt;").replaceAll('"', "&quot;");
const load = (k, d) => { try { return JSON.parse(localStorage.getItem("mopl-infra-" + k)) ?? d; } catch { return d; } };
const save = (k, v) => { try { localStorage.setItem("mopl-infra-" + k, JSON.stringify(v)); return true; } catch { return false; } };
all("[data-icon]").forEach(e => e.innerHTML = `<svg viewBox="0 0 24 24" aria-hidden="true"><path d="${INFRA.icons[e.dataset.icon]}"/></svg>`);
let timer;
function tell(s) { clearTimeout(timer); $("notice").textContent = s; $("notice").hidden = false; timer = setTimeout(() => $("notice").hidden = true, 2800); }

/* ── 그림: 칸의 위치와 선 ── */
const BLUE = 1, VIOLET = 2, GREEN = 3; // 요청, 배포·설정, 데이터 연동
const COLORS = ["", "var(--blue)", "var(--violet)", "var(--green)"];
const CARD_W = 208, APPS = ["ecs", "ecs2"], SHARED = ["ecr", "ssm", "kafka", "cw", "s3", "search", "api"]; // SHARED: 선은 앱 하나에만 그렸지만 두 앱이 함께 쓰는 것
const text = (x, y, t, size = 14, cls = "sub", weight = 600) => `<text x="${x}" y="${y}" class="${cls}" font-size="${size}" font-weight="${weight}">${t}</text>`;
const zone = (x, y, w, h, c, title, dash) => `<g style="--c:var(--${c})"><rect x="${x}" y="${y}" width="${w}" height="${h}" rx="15" fill="var(--c)" fill-opacity=".043" stroke="var(--c)" stroke-opacity=".43" stroke-width="1.4"${dash ? ' stroke-dasharray="6 5"' : ""}/>${text(x + 16, y + 25, title, 14, "zone")}</g>`;
const section = (x, y, no, t, c) => `<g style="--c:var(--${c})"><rect x="${x}" y="${y - 17}" width="29" height="24" rx="7" fill="var(--c)" fill-opacity=".12"/>${text(x + 6, y, no, 13, "zone")}${text(x + 38, y, t, 16, "", 700)}</g>`;
// 선: [출발, 도착, 색, 경로, 이름, 이름의 x, y]
const MAPS = [
  {
    size: [1080, 660], card: 84,
    at: { git: [16, 60], ci: [293, 60], ecr: [570, 60], ssm: [847, 60], user: [16, 309], alb: [293, 309], ecs: [570, 309], rds: [847, 309], api: [293, 547], s3: [570, 547], cw: [847, 547] },
    back: () => zone(257, 197, 821, 292, "ink-3", "VPC  ·  10.0.0.0/16", true) + zone(274, 239, 522, 236, "blue", "Public Subnet  ·  2 AZ") + zone(826, 239, 236, 236, "green", "Private Subnet  ·  2 AZ")
      + section(16, 35, "01", "자동 배포", "violet") + section(16, 282, "02", "서비스 요청", "blue") + section(16, 576, "03", "데이터 연동", "green")
      + text(16, 607, "콘텐츠 수집 · 이미지 저장", 14, "sub", 500) + text(16, 629, "로그와 지표 수집", 14, "sub", 500)
      + text(310, 451, "ALB 보안 그룹 → 8080", 13, "sub", 500) + text(863, 451, "Single-AZ · gp3 20 GB", 13, "sub", 500),
    links: [
      ["git", "ci", VIOLET, "M224 102H290", "Push", 258, 92],
      ["ci", "ecr", VIOLET, "M501 102H567", "빌드", 535, 92],
      ["ci", "ecs", VIOLET, "M397 144V174H595V306", "서비스 갱신", 486, 166],
      ["ecr", "ecs", VIOLET, "M674 144V306", "Pull", 674, 188],
      ["ssm", "ecs", VIOLET, "M951 144V174H752V306", "비밀값 주입", 854, 166],
      ["user", "alb", BLUE, "M224 351H290", "HTTPS", 258, 340],
      ["alb", "ecs", BLUE, "M501 351H567", "8080", 535, 340],
      ["ecs", "rds", BLUE, "M778 351H844", "5432", 811, 340],
      ["ecs", "api", GREEN, "M598 393V514H397V544", "배치 수집", 489, 506],
      ["ecs", "s3", GREEN, "M674 393V544", "이미지", 674, 519],
      ["ecs", "cw", GREEN, "M748 393V514H951V544", "로그 전송", 853, 506],
    ],
  },
  {
    size: [1210, 780], card: 78,
    at: { git: [14, 54], ci: [255, 54], ecr: [496, 54], ssm: [737, 54], oauth: [14, 465], user: [14, 304], alb: [255, 304], nginx: [496, 304], ecs: [737, 244], ecs2: [737, 404], rds: [982, 221], redis: [982, 348], search: [982, 475], api: [14, 661], s3: [255, 661], cw: [496, 661], kafka: [737, 661] },
    back: () => section(14, 28, "01", "자동 배포", "violet") + section(14, 257, "02", "서비스 요청", "blue") + section(14, 634, "03", "데이터 연동", "green")
      + zone(237, 192, 723, 386, "blue", "퍼블릭 서브넷  ·  2 AZ   /   NAT 미사용") + zone(969, 166, 234, 412, "green", "프라이빗 서브넷")
      + text(984, 72, "시드니  ·  2 AZ", 16, "", 700) + text(984, 99, "실선은 요청과 데이터 흐름", 13) + text(984, 120, "점선은 배포와 설정", 13)
      + text(274, 475, "443  →  80", 15, "", 650) + text(274, 501, "ALB에서 HTTPS 처리") + text(515, 475, "80  →  8080", 15, "", 650) + text(515, 501, "Nginx에서 앱으로 분산")
      + text(981, 668, "두 앱이 연동을 공유합니다.", 14, "", 670) + text(981, 692, "하단 연결은 앱 B에 표시", 13),
    links: [
      ["git", "ci", VIOLET, "M222 96H252"],
      ["ci", "ecr", VIOLET, "M463 96H493"],
      ["ecr", "nginx", VIOLET, "M600 138V301", "이미지", 600, 179],
      ["ecr", "ecs", VIOLET, "M638 138V163H785V241", "이미지", 705, 154],
      ["ssm", "ecs", VIOLET, "M887 138V241", "비밀값", 887, 180],
      ["user", "alb", BLUE, "M222 346H252"],
      ["user", "oauth", BLUE, "M118 388V462", "OAuth", 118, 432],
      ["alb", "nginx", BLUE, "M463 346H493"],
      ["nginx", "ecs", BLUE, "M704 346H720V286H734"],
      ["nginx", "ecs2", BLUE, "M704 346H720V446H734"],
      ["ecs", "rds", BLUE, "M945 263H979"],
      ["ecs2", "rds", BLUE, "M945 425H963V263H979"],
      ["ecs", "redis", GREEN, "M945 302H955V390H979"],
      ["ecs2", "redis", GREEN, "M945 459H972V390H979"],
      ["ecs2", "search", GREEN, "M925 482V517H979", "색인", 942, 539],
      ["ecs2", "api", GREEN, "M765 482V597H150V658", "배치 수집", 334, 590],
      ["ecs2", "s3", GREEN, "M800 482V616H359V658", "이미지", 487, 610],
      ["ecs2", "cw", GREEN, "M835 482V635H600V658", "로그", 687, 629],
      ["ecs2", "kafka", GREEN, "M886 482V658", "발행 · 소비", 886, 628],
    ],
  },
];
let phase = 0, sel = "";
const part = k => (phase && INFRA.advanced[k]) || INFRA.mvp[k];
const has = k => Object.hasOwn(MAPS[phase].at, k);
/* 고른 것과 선으로 이어진 것. 두 앱은 하나로 본다 */
const isOn = ([a, b]) => !sel || a === sel || b === sel || phase === 1 && APPS.includes(sel) && (APPS.includes(a) || APPS.includes(b));
function related() {
  const on = new Set(MAPS[phase].links.filter(isOn).flatMap(([a, b]) => [a, b])); on.add(sel);
  if (phase && (SHARED.includes(sel) || APPS.includes(sel))) APPS.forEach(k => on.add(k));
  return on;
}
function draw() {
  const { size: [w, h], card, at, back, links } = MAPS[phase], on = related(), mid = card / 2;
  const svg = $("scene"); svg.setAttribute("viewBox", `0 0 ${w} ${h}`); svg.setAttribute("width", w); svg.setAttribute("height", h);
  const heads = "<defs>" + [BLUE, VIOLET, GREEN].map(i => `<marker id="arr${i}" markerUnits="userSpaceOnUse" markerWidth="9" markerHeight="10" refX="8" refY="5" orient="auto"><path d="M0 0L9 5L0 10Z" fill="${COLORS[i]}"/></marker>`).join("") + "</defs>";
  const wires = links.map(l => { const [a, b, c, d, t, x, y] = l;
    return `<g class="edge${isOn(l) ? "" : " faded"}" data-a="${a}" data-b="${b}" style="--c:${COLORS[c]}"><path class="wire" d="${d}" marker-end="url(#arr${c})"${c === VIOLET ? ' stroke-dasharray="6 5"' : ""}/>${t ? `<text class="wirelabel" text-anchor="middle" x="${x}" y="${y}">${t}</text>` : ""}<path class="hit" d="${d}"/></g>`; }).join("");
  const nodes = Object.entries(at).map(([k, [x, y]]) => { const [name, sub, icon, color] = part(k);
    return `<g class="node${sel === k ? " selected" : sel && !on.has(k) ? " faded" : ""}" transform="translate(${x} ${y})" role="button" tabindex="0" data-node="${k}" aria-label="${esc(name)} 상세" style="--c:${color}"><rect class="card" width="${CARD_W}" height="${card}" rx="13"/><rect x="13" y="${mid - 21}" width="42" height="42" rx="11" fill="${color}"/><path transform="translate(22 ${mid - 12})" d="${INFRA.icons[icon]}" stroke="white" stroke-linecap="round" stroke-linejoin="round" stroke-width="1.8" fill="none"/>${text(66, mid - 3, esc(name), name.length > 13 ? 15 : 16, "", 720)}${text(66, mid + 18, esc(sub), 13.3, "sub", 500)}</g>`; }).join("");
  svg.innerHTML = heads + back() + wires + nodes;
  all("#scene .edge").forEach(g => g.onclick = e => { e.stopPropagation(); if (!dragged) select(sel === g.dataset.b ? g.dataset.a : g.dataset.b); });
  all("#scene .node").forEach(g => {
    const k = g.dataset.node; g.onclick = () => { if (!dragged) select(k); };
    g.onkeydown = e => { if (e.key !== "Enter" && e.key !== " ") return; e.preventDefault(); select(k); document.querySelector(`[data-node="${k}"]`)?.focus({ preventScroll: true }); };
  });
}

/* ── 확대와 이동 ── */
const view = $("canvas"); let base = 1, z = 1, tx = 0, ty = 0, drag = null, dragged = false;
const clamp = (v, lo, hi) => Math.min(hi, Math.max(lo, v));
const room = () => view.clientWidth - ($("side").hidden || innerWidth <= 960 ? 0 : $("side").offsetWidth + 10); // 상세에 가려지지 않은 너비
function paint() {
  const [w, h] = MAPS[phase].size, s = base * z, ox = (room() - w * s) / 2, oy = (view.clientHeight - h * s) / 2;
  const mx = Math.max(0, -ox) + 36, my = Math.max(0, -oy) + 36; tx = clamp(tx, -mx, mx); ty = clamp(ty, -my, my);
  $("scene").style.transform = `translate(${ox + tx}px,${oy + ty}px) scale(${s})`; $("percent").textContent = Math.round(100 * z) + "%";
  $("minus").disabled = z <= .65; $("plus").disabled = z >= 3; view.classList.toggle("enlarged", z > 1);
}
function fit() { if (!view.clientWidth) return; const [w, h] = MAPS[phase].size; base = Math.min((room() - 12) / w, (view.clientHeight - 12) / h); tx = ty = 0; z = 1; paint(); }
function zoom(v, x = 0, y = 0) { const n = clamp(z * v, .65, 3); tx = x + (tx - x) * n / z; ty = y + (ty - y) * n / z; z = n; paint(); }
$("minus").onclick = () => zoom(.8); $("plus").onclick = () => zoom(1.25); $("fit").onclick = fit;
$("full").onclick = async () => { try { if (document.fullscreenElement) await document.exitFullscreen(); else await $("map").requestFullscreen(); } catch { tell("이 브라우저는 전체 화면을 지원하지 않습니다."); } };
view.onpointerdown = e => { if (e.button) return; dragged = false; drag = [e.clientX, e.clientY, tx, ty, e.pointerId]; };
view.onpointermove = e => {
  if (!drag || drag[4] !== e.pointerId || innerWidth <= 960 && z <= 1) return; // 좁은 화면에서는 확대했을 때만 끈다. 아니면 페이지를 내린다
  const x = e.clientX - drag[0], y = e.clientY - drag[1]; if (!dragged && Math.hypot(x, y) < 5) return;
  dragged = true; view.setPointerCapture(e.pointerId); tx = drag[2] + x; ty = drag[3] + y; paint();
};
addEventListener("pointerup", () => drag = null); view.onpointercancel = () => drag = null;
view.onclick = e => { if (!dragged && !e.target.closest(".node") && sel) select(""); };
view.addEventListener("wheel", e => { if (!e.ctrlKey && !e.metaKey) return; e.preventDefault(); const r = view.getBoundingClientRect(); zoom(Math.exp(-e.deltaY * .002), e.clientX - r.left - r.width / 2, e.clientY - r.top - r.height / 2); }, { passive: false });
new ResizeObserver(fit).observe(view);
document.addEventListener("fullscreenchange", () => { $("full").ariaLabel = $("full").title = document.fullscreenElement ? "전체 화면 닫기" : "전체 화면"; });

/* ── 오른쪽 설명 ── */
const hops = ks => `<div class="hops">${ks.filter(has).map(k => `<button class="btn sm" type="button" data-hop="${k}" aria-pressed="${k === sel}">${esc(part(k)[0])}</button>`).join("")}</div>`;
const GROUPS = [["사용자 요청", ["user", "alb", "nginx", "ecs", "ecs2", "oauth"]], ["데이터와 알림", ["rds", "redis", "kafka", "search", "api", "s3"]], ["배포와 운영", ["git", "ci", "ecr", "ssm", "cw"]]];
function sideHtml() {
  const [role, path, from, work, result, check] = (phase && INFRA.flowAdvanced[sel]) || INFRA.flow[sel];
  const leg = (t, s, last) => `<div class="leg${last ? " last" : ""}"><b>${t}</b>${esc(s)}</div>`;
  return `<div class="between"><span class="tag">${phase ? "2차 · 심화" : "1차 · MVP"}</span><button class="btn sm" type="button" data-hop="">닫기</button></div><h2>${esc(part(sel)[0])}</h2><p>${esc(role)}</p><div class="path">${esc(path)}</div>`
    + leg("받는 내용", from) + leg("처리 과정", work) + leg("전달 결과", result, true) + `<div class="check"><b>확인할 점</b>${esc(check)}</div><h3>연결된 구성요소</h3>${hops([...related()].filter(k => k !== sel))}`;
}
function showMap() {
  all("[data-layout]").forEach(b => b.setAttribute("aria-pressed", +b.dataset.layout === phase)); draw();
  $("parts").innerHTML = GROUPS.map(([t, ks]) => `<div><h2>${t}</h2>${hops(ks)}</div>`).join("");
  $("side").hidden = !sel; $("side").innerHTML = sel ? sideHtml() : ""; $("side").scrollTop = 0; z === 1 && !tx && !ty ? fit() : paint(); // 확대하거나 옮겨 보던 중이면 배율을 그대로 둔다
}
function select(k) { sel = k; showMap(); }
$("parts").onclick = e => { const k = e.target.closest("[data-hop]")?.dataset.hop; if (k) { select(k === sel ? "" : k); $("parts").querySelector(`[data-hop="${k}"]`).focus({ preventScroll: true }); } };
$("side").onclick = e => { const b = e.target.closest("[data-hop]"); if (b) select(b.dataset.hop); };
all("[data-layout]").forEach(b => b.onclick = () => { phase = +b.dataset.layout; if (!has(sel)) sel = ""; showMap(); fit(); });
addEventListener("keydown", e => { if (e.key === "Escape" && sel && !$("map").hidden) select(""); });

/* ── 회의 검토. 고른 것은 이 브라우저에만 저장한다 ── */
const TOPICS = INFRA.topics, PREP = 5, SCOPES = ["전체 안건", "배포 준비", "운영·확장", "미결정"], CUSTOM = 2;
let votes = load("votes", {}), scope = 0;
const fixed = i => TOPICS[i].length === 3; // 이미 정해서 고를 것이 없는 안건
const chosen = i => fixed(i) || votes[i]?.v >= 0;
$("scopes").innerHTML = SCOPES.map((s, i) => `<button class="pill-btn" type="button" data-scope="${i}">${s}</button>`).join("");
function updateResult() {
  const done = TOPICS.filter((_, i) => chosen(i)).length, lines = ["모두의 플리 | AWS 인프라 회의 결과", `합의 ${done} / ${TOPICS.length}`, ""];
  TOPICS.forEach(([name, , a, b], i) => { if (!chosen(i) && !$("include").checked) return; const v = votes[i]; lines.push(`${i + 1}. ${name}: ${fixed(i) ? a : chosen(i) ? [a, b, "별도 합의"][v.v] : "미결정"}${v?.m ? "\n   " + v.m : ""}`); });
  $("count").textContent = `${done} / ${TOPICS.length}`; $("meter").style.width = done / TOPICS.length * 100 + "%"; $("summary").value = lines.join("\n");
}
function record() { $("state").textContent = save("votes", votes) ? "이 브라우저에 저장했습니다." : "저장하지 못했습니다. MD로 보관하세요."; updateResult(); }
function showBoard() {
  all("[data-scope]").forEach(b => { const on = +b.dataset.scope === scope; b.classList.toggle("active", on); b.setAttribute("aria-pressed", on); });
  $("list").innerHTML = TOPICS.map(([t, d, a, b], i) => {
    if (scope === 1 && i >= PREP || scope === 2 && i < PREP || scope === 3 && chosen(i)) return "";
    return `<section class="panel topic"><div class="between"><span class="tag" style="--c:var(--${i < PREP ? "blue" : "violet"})">${String(i + 1).padStart(2, "0")} · ${i < PREP ? "배포 준비" : "운영·확장"}</span><span class="tag" style="--c:var(--${chosen(i) ? "green" : "amber"})">${fixed(i) ? "결정됨" : chosen(i) ? "합의" : "미결정"}</span></div><h2>${esc(t)}</h2><p>${esc(d)}</p>`
      + `<div class="choices">${fixed(i) ? `<b class="fixed">${esc(a)}</b>` : [a, b, "별도 합의"].map((s, j) => `<button class="btn" type="button" data-vote="${i}" data-value="${j}" aria-pressed="${votes[i]?.v === j}">${esc(s)}${j ? "" : " · 추천"}</button>`).join("")}</div>${fixed(i) ? "" : `<textarea aria-label="${esc(t)} 메모" data-memo="${i}" rows="2" placeholder="결정 이유나 담당자를 기록하세요.">${esc(votes[i]?.m || "")}</textarea>`}</section>`;
  }).join("") || '<p class="panel none">모든 안건을 결정했습니다.</p>';
  updateResult();
}
$("list").onclick = e => {
  const b = e.target.closest("[data-vote]"); if (!b) return; const i = +b.dataset.vote, v = +b.dataset.value;
  if (v === CUSTOM && votes[i]?.v !== CUSTOM && !votes[i]?.m?.trim()) { document.querySelector(`[data-memo="${i}"]`).focus(); tell("메모에 합의 내용을 먼저 적어 주세요."); return; }
  votes[i] = { ...votes[i], v: votes[i]?.v === v ? -1 : v }; record(); showBoard(); document.querySelector(`[data-vote="${i}"][data-value="${v}"]`)?.focus({ preventScroll: true });
};
$("list").oninput = e => { const i = e.target.dataset.memo; if (i === undefined) return; votes[i] = { ...votes[i], m: e.target.value }; record(); };
$("scopes").onclick = e => { const b = e.target.closest("[data-scope]"); if (b) { scope = +b.dataset.scope; showBoard(); } };
$("include").onchange = updateResult;
$("reset").onclick = () => { if (confirm("저장된 합의와 메모를 모두 지울까요?")) { votes = {}; record(); showBoard(); } };
$("copy").onclick = async () => { try { await navigator.clipboard.writeText($("summary").value); tell("회의 결과를 복사했습니다."); } catch { $("summary").select(); tell("선택된 내용을 복사하세요."); } };
$("export").onclick = () => { const a = document.createElement("a"); a.href = URL.createObjectURL(new Blob(["\uFEFF", $("summary").value], { type: "text/markdown;charset=utf-8" })); a.download = "MOPL-인프라-회의결과.md"; a.click(); setTimeout(() => URL.revokeObjectURL(a.href), 1500); };

/* ── 화면 고르기. 주소 끝의 #review로 회의 검토를 바로 연다 ── */
function show(name) {
  const map = name !== "review"; $("map").hidden = !map; $("board").hidden = map;
  all("[data-view]").forEach(b => b.setAttribute("aria-pressed", (b.dataset.view === "map") === map));
  all(".tools").forEach(t => { t.hidden = (t.dataset.for === "map") !== map; });
  if (map) { showMap(); fit(); } else showBoard();
}
all("[data-view]").forEach(b => b.onclick = () => { show(b.dataset.view); history.replaceState(null, "", b.dataset.view === "review" ? "#review" : location.pathname); scrollTo(0, 0); });
addEventListener("hashchange", () => { if (["", "#review"].includes(location.hash)) show(location.hash.slice(1)); });
show(location.hash.slice(1));
})();

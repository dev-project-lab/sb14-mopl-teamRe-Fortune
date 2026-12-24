"use strict";
/* 자동화 탭 화면. 내용은 data.js에 있다 */
(() => {
const D = window.MOPL_AUTO, ST = D.states, ITEMS = D.items, REAL = ITEMS.filter(x => !x.g), NODES = ITEMS.filter(x => !x.p);
const byId = Object.fromEntries(ITEMS.map(x => [x.id, x]));
const own = n => [n, ...ITEMS.filter(x => x.p === n.id)], kidsOf = n => own(n).slice(1).concat((n.also || []).map(i => byId[i]));
const no = n => `${n.z}-${NODES.filter(x => x.z === n.z).indexOf(n) + 1}`;
const $ = id => document.getElementById(id), all = (q, r = document) => [...r.querySelectorAll(q)];
const esc = s => String(s).replace(/[&<>"]/g, c => ({ "&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;" }[c]));
const url = h => h.startsWith("#") ? `${D.repo}/issues/${h.slice(1)}` : /* GitHub가 PR 번호면 PR로 넘겨 준다 */ h.startsWith("run:") ? `${D.repo}/actions/runs/${h.slice(4)}` : h;
const md = s => esc(s).replace(/`([^`]+)`/g, "<code>$1</code>").replace(/\[([^\]]+)\]\(([^)]+)\)/g, (_, t, h) => `<a href="${url(h)}">${t}</a>`);
const ul = (a, c = "pts") => `<ul class="${c}">${a.map(x => `<li>${md(x)}</li>`).join("")}</ul>`;
const tag = x => `<span class="tag" data-st="${x.st}"><span class="dot"></span>${ST[x.st]}</span>`;
const calm = matchMedia("(prefers-reduced-motion: reduce)"), narrow = matchMedia("(max-width: 1099px)");

/* 필터 버튼. 다시 그려도 초점을 잃지 않는다 */
function chips(el, defs, cur, cb) {
  el.innerHTML = defs.map(([k, l, n, st]) => `<button class="pill-btn${cur === k ? " active" : ""}" type="button" data-k="${k}" aria-pressed="${cur === k}"${st ? ` data-st="${st}"` : ""}>${st ? '<span class="dot"></span>' : ""}${esc(l)} <b>${n}</b></button>`).join("");
  all("button", el).forEach(b => b.onclick = () => { cb(b.dataset.k); el.querySelector(`[data-k="${b.dataset.k}"]`)?.focus(); });
}

/* ---------- 항목 설명 (파이프라인과 전체 목록이 함께 쓴다) ---------- */
const fileRow = ([path, note, link]) => {
  const href = path ? `${D.repo}/${path.endsWith("/") ? "tree" : "blob"}/develop/${path}` : link ? D.repo + link : "";
  return `<li>${path ? `<a class="f" href="${href}">${esc(path)}</a>` : ""}<span class="d2">${href && !path ? `<a href="${href}">${md(note)}</a>` : md(note)}</span></li>`;
};
const body = x => `<dl class="facts"><div><dt>언제 도나요</dt><dd>${md(x.when)}</dd></div><div><dt>실패하면</dt><dd>${md(x.stop)}</dd></div><div><dt>이렇게 고칩니다</dt><dd>${md(x.fix)}</dd></div></dl>
  <div class="det-g"><div><h3>실제 파일과 위치</h3><ul class="files">${x.files.map(fileRow).join("")}</ul></div><div><h3>설정 핵심</h3>${ul(x.core)}</div>
  <div><h3>확인 결과</h3><ul class="chk">${x.chk.map(([k, t]) => `<li data-k="${k}"><b>${{ ok: "확인됨", q: "조회함", todo: "확인 전" }[k]}</b><span>${md(t)}</span></li>`).join("")}</ul>${x.skill ? `<p class="more"><button class="link" type="button" data-skill="${x.skill}">무엇을 묻고 만드는지 보기</button></p>` : ""}</div></div>`;
const tags = x => `${tag(x)}${x.must ? '<span class="tag must">머지 필수</span>' : ""}<span class="tag">${esc(x.at)}</span>`;

/* ---------- 파이프라인 ---------- */
/* 한 줄에 놓을 단계와, 단계 안에서 잇는 선. 여기 없는 관계는 선 대신 설명 글에 적는다 */
const LANES = [["PR을 올리기 전", [1, 2, 3, 4]], ["PR을 올린 뒤", [5, 6, 7]]];
const JOB = ["change-checks", "gradle-build", "smoke-test", "quality-comment"], WIDE = ["name-checks", "docs-check"];
const WIRES = [["issue-form", "auto-branch"], ["local-app", "flyway"], ["hooks", "pre-commit"], ["pre-commit", "commit-msg"], ["pr-ready", "migrate"], ["migrate", "adr"], ["adr", "pr-skill"],
  ["change-checks", "gradle-build"], ["gradle-build", "smoke-test"], ["smoke-test", "quality-comment"], ["protect-develop", "protect-main"]];
let cur = "", node = "", pf = "", opened = new Set([1]);
const flag = n => { if (n.st === "off" || n.st === "wait") return ST[n.st]; for (const st of ["off", "wait"]) { const k = kidsOf(n).filter(x => x.st === st).length; if (k) return `${k}개 ${ST[st]}`; } return ""; };
/* 고른 상태(pf)에 맞는 항목. 상자는 안쪽 항목까지 보고, 누르면 맞는 첫 항목을 연다 */
const match = x => !pf || (!x.g && x.st === pf), hits = n => own(n).some(match), first = n => own(n).find(match) || n;
const btn = n => `<button class="nd${WIDE.includes(n.id) ? " wide" : ""}" type="button" data-n="${n.id}" data-st="${n.st}"><span class="nd-cap">${no(n)}</span><span class="nd-b"><b>${esc(n.t)}</b><small>${esc(n.s)}</small></span>${flag(n) ? `<span class="nd-tag" data-st="${flag(n).endsWith(ST.wait) ? "wait" : "off"}">${flag(n)}</span>` : n.must && !JOB.includes(n.id) ? '<span class="nd-tag must">필수</span>' : ""}<span class="sr">${ST[n.st]}</span></button>`;
function zone(z) {
  const s = D.stages[z - 1], ns = NODES.filter(n => n.z === z), open = !narrow.matches || opened.has(z), title = `<span class="z-no">${z}</span><span class="z-t">${esc(s.t)}</span>`;
  let inner = ns.map(btn).join("");
  if (z === 1) inner += `<div class="z-note"><b>지금은 직접 만듭니다</b><code>git switch -c feat/12-리뷰-등록 origin/develop</code></div>`;
  if (z === 4) inner = btn(ns[0]) + `<div class="stack">${ns.slice(1).map(btn).join("")}</div>`;
  if (z === 5) {
    const b = i => btn(byId[i]), job = `<div class="job"><p><code>build</code> 검사가 도는 순서<span class="nd-tag must">필수</span></p>${JOB.map(b).join("")}</div>`;
    inner = ns.filter(n => !JOB.includes(n.id)).slice(0, 3).map(btn).join("") + job + ns.filter(n => !JOB.includes(n.id)).slice(3).map(btn).join("");
  }
  return `<section class="zone z${z}" data-z="${z}" aria-label="${z}단계 ${esc(s.t)}">${narrow.matches ? `<h3><button class="z-h fold" type="button" aria-expanded="${open}">${title}<span class="z-n">${ns.length}</span></button></h3>` : `<h3 class="z-h">${title}</h3>`}<div class="z-g"${open ? "" : " hidden"}>${inner}</div></section>`;
}
function drawFlow() {
  $("pipe").append($("det"));
  $("flow").innerHTML = LANES.map(([t, zs]) => `<div class="lane" role="group" aria-label="${t}">${zs.map(zone).join("")}</div>`).join(`<p class="turn"><span>push하고 PR 열기</span></p>`) + `<svg class="wires" aria-hidden="true"></svg>`;
  all(".nd").forEach(b => b.onclick = () => narrow.matches && node === b.dataset.n ? close() : pick(first(byId[b.dataset.n]).id, b.dataset.n, true));
  all("button.z-h").forEach(b => b.onclick = () => { const z = +b.closest(".zone").dataset.z; opened.has(z) ? opened.delete(z) : opened.add(z); b.setAttribute("aria-expanded", opened.has(z)); b.closest(".zone").querySelector(".z-g").hidden = !opened.has(z); wire(); });
  drawFilter(); if (cur) pick(cur, node); else if (!narrow.matches) pick(NODES[0].id); else close();
}
/* 상자 위치를 재서 선을 긋는다. 화면 크기가 바뀌면 다시 긋는다 */
function wire() {
  const svg = document.querySelector(".wires"), o = $("flow").getBoundingClientRect(); if (!svg || !o.width) return;
  const at = el => { const r = el.getBoundingClientRect(); return { l: r.left - o.left, r: r.right - o.left, t: r.top - o.top, b: r.bottom - o.top, cx: (r.left + r.right) / 2 - o.left, cy: (r.top + r.bottom) / 2 - o.top, on: r.width > 0 }; };
  const det = at($("det")), line = (a, b, id = "") => {
    if (!a.on || !b.on || (det.on && det.t >= a.b && det.b <= b.t)) return ""; // 두 상자 사이에 설명이 열려 있으면 긋지 않는다
    if (b.l >= a.r - 1 && Math.min(a.b, b.b) > Math.max(a.t, b.t)) { const y = (Math.max(a.t, b.t) + Math.min(a.b, b.b)) / 2; return path(`M${a.r + 1} ${y}H${b.l - 2}`, id); }
    if (b.t >= a.b - 1 && Math.min(a.r, b.r) > Math.max(a.l, b.l)) { const x = (Math.max(a.l, b.l) + Math.min(a.r, b.r)) / 2; return path(`M${x} ${a.b + 1}V${b.t - 2}`, id); }
    return "";
  };
  const path = (d, id) => `<path class="eg${id && id.split(" ").includes(node) ? " hot" : ""}" d="${d}" marker-end="url(#${id && id.split(" ").includes(node) ? "ah2" : "ah"})"/>`;
  const zs = all(".zone").map(at), mark = (id, c) => `<marker id="${id}" viewBox="0 0 8 8" refX="7" refY="4" markerWidth="7" markerHeight="7" markerUnits="userSpaceOnUse" orient="auto"><path class="${c}" d="M0 0L8 4L0 8Z"/></marker>`;
  let out = WIRES.map(([a, b]) => { const p = document.querySelector(`[data-n="${a}"]`), q = document.querySelector(`[data-n="${b}"]`); return line(at(p), at(q), `${a} ${b}`); }).join("");
  if (narrow.matches) zs.slice(1).forEach((z, i) => { out += path(`M${z.cx} ${zs[i].b + 1}V${z.t - 2}`); });
  else {
    zs.forEach((z, i) => { const n = zs[i + 1]; if (n && i !== 3) out += path(`M${z.r + 1} ${z.t + 27}H${n.l - 2}`); });
    const a = zs[3], b = zs[4], y = (a.b + b.t) / 2, x = b.l + 60; out += path(`M${a.cx} ${a.b + 1}V${y - 9}Q${a.cx} ${y} ${a.cx - 9} ${y}H${x + 9}Q${x} ${y} ${x} ${y + 9}V${b.t - 2}`);
  }
  svg.setAttribute("viewBox", `0 0 ${o.width} ${o.height}`); svg.innerHTML = `<defs>${mark("ah", "ah")}${mark("ah2", "ah hot")}</defs>${out}`;
}
function drawFilter() {
  chips($("pipe-f"), [["", "전체", REAL.length], ...Object.keys(ST).map(k => [k, ST[k], REAL.filter(x => x.st === k).length, k])], pf, k => {
    pf = k;
    if (cur && !match(byId[cur])) { const n = hits(byId[node]) ? byId[node] : narrow.matches ? null : NODES.find(hits) || NODES[0]; cur = n ? first(n).id : ""; node = n ? n.id : ""; } // 보던 항목이 맞지 않으면 맞는 항목으로 바꾼다
    if (narrow.matches) { if (k) NODES.filter(hits).forEach(n => opened.add(n.z)); drawFlow(); } else { drawFilter(); pick(cur, node); }
  });
  all(".nd").forEach(b => b.classList.toggle("dim", !hits(byId[b.dataset.n])));
}
/* 이전과 다음. 상태를 골랐으면 안쪽 항목까지 맞는 것만, 아니면 상자만 차례로 돈다 */
const ORDER = NODES.flatMap(own);
function step(d) {
  const from = pf && byId[cur].p === node ? byId[cur] : byId[node], stop = x => pf ? match(x) : !x.p; let i = ORDER.indexOf(from);
  do i = (i + d + ORDER.length) % ORDER.length; while (!stop(ORDER[i]) && ORDER[i] !== from);
  pick(ORDER[i].id);
}
function close() { cur = node = ""; $("pipe").append($("det")); $("det").innerHTML = ""; all(".nd").forEach(b => { b.classList.remove("sel"); b.setAttribute("aria-pressed", "false"); }); wire(); }
function pick(id, parent, user) {
  const x = byId[id], n = byId[parent || x.p || id], kids = kidsOf(n), det = $("det"); cur = id; node = n.id;
  if (narrow.matches && !opened.has(n.z)) { opened.add(n.z); drawFlow(); }
  const el = document.querySelector(`[data-n="${n.id}"]`), top = el.getBoundingClientRect().top;
  all(".nd").forEach(b => { b.classList.toggle("sel", b === el); b.setAttribute("aria-pressed", b === el); });
  det.innerHTML = `<div class="det-h"><div><div class="row"><span class="no" data-st="${x.st}">${no(n)}</span><h2>${esc(x.t)}</h2>${tags(x)}</div><p>${md(x.lead)}</p></div><div class="det-nav"><button class="btn" type="button" data-step="-1">이전</button><button class="btn" type="button" data-step="1">다음</button></div></div>
    ${kids.length ? `<div class="kids" role="group" aria-label="${esc(n.t)} 안에서 고르기">${[n, ...kids].map((k, i) => `<button class="pill-btn${k.id === id ? " active" : ""}" type="button" data-kid="${k.id}" data-st="${k.st}" aria-pressed="${k.id === id}">${i ? '<span class="dot"></span>' + esc(k.t) : "한눈에 보기"}</button>`).join("")}</div>` : ""}${body(x)}`;
  all("[data-kid]", det).forEach(b => b.onclick = () => { pick(b.dataset.kid, n.id, true); det.querySelector(`[data-kid="${b.dataset.kid}"]`).focus({ preventScroll: true }); });
  all("[data-step]", det).forEach(b => b.onclick = () => {
    step(+b.dataset.step); hash();
    $("det").querySelector(`[data-step="${b.dataset.step}"]`).focus({ preventScroll: true }); if (narrow.matches) document.querySelector(".nd.sel").scrollIntoView({ block: "start" });
  });
  link(det); if (narrow.matches) { const box = el.closest(".stack, .job") || el; det.remove(); [...box.parentNode.children].filter(k => k.offsetTop === box.offsetTop).pop().after(det); } names(det); // 같은 줄의 마지막 상자 뒤에 넣어 옆자리가 비지 않게 한다
  if (narrow.matches) { if (user) { scrollBy(0, el.getBoundingClientRect().top - top); if (det.getBoundingClientRect().top > innerHeight - 160) el.scrollIntoView({ block: "start" }); } } // 화면 아래 끝에 있는 상자를 누르면 설명이 보이게 올린다
  else if (user) { const r = det.getBoundingClientRect(), low = r.bottom - innerHeight; if (low > 0 && !document.fullscreenElement) scrollBy({ top: Math.min(low + 16, el.getBoundingClientRect().top - 90), behavior: calm.matches ? "auto" : "smooth" }); else if (document.fullscreenElement) det.scrollIntoView({ block: "nearest" }); }
  if (user) { hash(); $("say").textContent = `${x.t} 설명을 아래에 열었습니다.`; }
  wire();
}
const hash = () => history.replaceState(null, "", "#" + cur);
const link = r => all("[data-skill]", r).forEach(b => b.onclick = () => { skill(b.dataset.skill); go("skills", true); });

/* 위쪽 요약 */
{
  const c = k => REAL.filter(x => x.st === k).length, ks = Object.keys(ST);
  $("asof").textContent = `${D.checked} 저장소와 GitHub 조회 기준`;
  $("kpi-t").textContent = `자동화 ${REAL.length}개 중 ${c("on")}개가 동작 중입니다`;
  $("kpi-bar").innerHTML = ks.map(k => `<i data-st="${k}" style="flex:${c(k)}"></i>`).join("");
  const what = { on: "조건이 맞으면 스스로 돕니다", manual: "사람이 불러야 돕니다", off: "지금은 돌지 않습니다", wait: "아직 연결하지 않았습니다" };
  $("kpi-cards").innerHTML = ks.map(k => `<button class="kpi-card" type="button" data-st="${k}"><span class="n">${c(k)}<small>개</small></span><span class="l"><span class="dot"></span>${ST[k]}</span><span class="w">${what[k]}</span></button>`).join("");
  all(".kpi-card").forEach(b => b.onclick = () => { reset(); flt.st = b.dataset.st; drawList(); go("list", true); });
  $("gate").innerHTML = [["branch-name-check", "branch-name-check"], ["commit-lint", "commit-lint"], ["gradle-build", "build"]].map(([i, l]) => `<button class="gate" type="button" data-i="${i}">${l}</button>`).join("");
  all(".gate").forEach(b => b.onclick = () => { pf = ""; drawFilter(); pick(b.dataset.i, "", true); const el = document.querySelector(".nd.sel"); if (narrow.matches) el.scrollIntoView({ block: "start" }); el.focus({ preventScroll: true }); });
}
$("full").onclick = () => document.fullscreenElement ? document.exitFullscreen() : $("pipe").requestFullscreen?.().catch(() => { $("full").textContent = "전체 화면을 쓸 수 없음"; });
if (!document.fullscreenEnabled) $("full").hidden = true;
document.addEventListener("fullscreenchange", () => { $("full").textContent = document.fullscreenElement ? "전체 화면 닫기" : "전체 화면"; });

/* ---------- 전체 목록 ---------- */
const flt = { st: "", z: "", q: "" }, openZ = new Set([1]), openRow = new Set();
const hay = x => [x.t, x.s, x.lead, x.when, x.stop, x.fix, x.at, ST[x.st], byId[x.p]?.t, x.must && "머지 필수", ...x.files.flat(), ...x.core, ...x.chk.map(c => c[1])].join(" ").replace(/`/g, "").toLowerCase();
function reset() { flt.st = flt.z = flt.q = $("q").value = ""; openRow.clear(); openZ.clear(); openZ.add(1); }
function drawList() {
  const words = flt.q.toLowerCase().split(/\s+/).filter(Boolean), on = !!(flt.st || flt.z || words.length), word = x => words.every(w => hay(x).includes(w));
  const by = (st, z) => REAL.filter(x => word(x) && (!st || x.st === st) && (!z || x.z === +z));
  chips($("f-st"), [["", "전체", by("", flt.z).length], ...Object.keys(ST).map(k => [k, ST[k], by(k, flt.z).length, k])], flt.st, k => { flt.st = k; drawList(); });
  chips($("f-z"), [["", "전체", by(flt.st, "").length], ...D.stages.map((s, i) => [String(i + 1), s.t, by(flt.st, i + 1).length])], flt.z, k => { flt.z = k; drawList(); });
  const rows = by(flt.st, flt.z); $("cnt").textContent = on ? `${rows.length}개 찾음` : `모두 ${REAL.length}개`;
  $("groups").innerHTML = D.stages.map((s, i) => {
    const xs = rows.filter(x => x.z === i + 1), open = on || openZ.has(i + 1); if (!xs.length) return "";
    const n = Object.keys(ST).map(k => [k, xs.filter(x => x.st === k).length]).filter(a => a[1]);
    return `<section class="panel grp" data-z="${i + 1}"><h2><button class="grp-h fold" type="button" aria-expanded="${open}"${on ? " disabled" : ""}><span class="z-no">${i + 1}</span><span class="grp-t">${esc(s.t)}<small>${esc(s.d)}</small></span><span class="grp-n">${n.map(([k, v]) => `<span data-st="${k}"><span class="dot"></span>${ST[k]} ${v}</span>`).join("")}</span></button></h2>
      ${open ? `<div class="cols" aria-hidden="true"><span>하는 일</span><span>언제</span><span>실패하면</span><span></span></div><ul class="rows">${xs.map(x => `<li id="row-${x.id}"><button class="row-h" type="button" data-i="${x.id}" aria-expanded="${openRow.has(x.id)}"><span class="row-t" data-st="${x.st}"><span class="dot"></span><span><b>${esc(x.t)}</b><small>${md(x.lead)}</small></span></span><span class="row-w"><i>언제</i>${md(x.when)}</span><span class="row-w"><i>실패하면</i>${md(x.stop)}</span><span class="row-s">${x.must ? '<span class="tag must">머지 필수</span>' : ""}${x.st === "on" ? "" : tag(x)}</span></button>${openRow.has(x.id) ? `<div class="row-b">${body(x)}<p class="more"><button class="link" type="button" data-see="${x.id}">파이프라인에서 위치 보기</button></p></div>` : ""}</li>`).join("")}</ul>` : ""}</section>`;
  }).join("") || `<div class="panel none">맞는 항목이 없습니다. <button class="link" type="button" id="clear2">처음부터 다시 보기</button></div>`;
  all(".grp-h", $("groups")).forEach(b => b.onclick = () => { const z = +b.closest(".grp").dataset.z; openZ.has(z) ? openZ.delete(z) : openZ.add(z); drawList(); document.querySelector(`.grp[data-z="${z}"] .grp-h`).focus({ preventScroll: true }); });
  all(".row-h").forEach(b => b.onclick = () => { const i = b.dataset.i; openRow.has(i) ? openRow.delete(i) : openRow.add(i); drawList(); document.querySelector(`[data-i="${i}"].row-h`).focus({ preventScroll: true }); });
  all("[data-see]").forEach(b => b.onclick = () => { pf = ""; go("pipeline"); drawFilter(); pick(b.dataset.see); hash(); document.querySelector(".nd.sel").scrollIntoView({ block: "center" }); document.querySelector(".nd.sel").focus({ preventScroll: true }); });
  link($("groups")); names($("groups")); if ($("clear2")) $("clear2").onclick = $("clear").onclick;
}
$("q").oninput = e => { flt.q = e.target.value.trim(); drawList(); };
$("clear").onclick = () => { reset(); drawList(); $("q").focus(); };

/* ---------- Claude 스킬 ---------- */
$("ship").innerHTML = D.ship.map((s, i) => `<li${s.me ? ' class="me"' : ""}><span class="z-no">${i + 1}</span><b>${esc(s.t)}</b><p>${md(s.d)}</p>${s.me ? '<span class="tag" data-st="off">내가 답할 때</span>' : s.use.map(u => `<span class="tag" data-st="manual">/${u}</span>`).join(" ")}</li>`).join("");
let sk = "pr-ready";
function skill(id) {
  sk = id; const s = D.skills.find(x => x.id === id), x = ITEMS.find(i => i.skill === id), box = (t, a) => `<div><h3>${t}</h3>${ul(a)}</div>`;
  $("sk-pick").innerHTML = D.skills.map(k => `<button type="button" class="panel${k.id === id ? " on" : ""}" data-k="${k.id}" aria-pressed="${k.id === id}"><code>${k.t}</code><span>${esc(k.d)}</span></button>`).join("");
  all("button", $("sk-pick")).forEach(b => b.onclick = () => { skill(b.dataset.k); $("sk-pick").querySelector(`[data-k="${b.dataset.k}"]`).focus(); });
  $("sk").innerHTML = `<div class="sk-l"><h2>${s.t}</h2><p>${md(s.lead)}</p><h3>하는 순서</h3><ol class="steps">${s.steps.map(([t, d], i) => `<li><span class="z-no">${i + 1}</span><div><b>${esc(t)}</b><p>${md(d)}</p></div></li>`).join("")}</ol></div>
    <div class="sk-r"><div class="four">${box("언제 쓰나요", s.when)}${box("무엇을 읽나요", s.read)}${box("무엇을 묻나요", s.ask)}${box("무엇을 만드나요", s.make)}</div><p class="warn-box">${md(s.note)}</p><p class="src">원문 <a href="${D.repo}/blob/develop/${x.files[0][0]}"><code>${x.files[0][0]}</code></a></p></div>`;
  names($("sk"));
}

/* ---------- 화면 전환과 주소 ---------- */
const VIEWS = ["pipeline", "list", "skills"];
function go(v, push) {
  VIEWS.forEach(k => { $(k + "-view").hidden = k !== v; const t = $("tab-" + k); t.setAttribute("aria-selected", k === v); t.tabIndex = k === v ? 0 : -1; });
  if (push) { history.replaceState(null, "", "#" + v); scrollTo(0, 0); } if (v === "pipeline") wire();
}
all(".seg button").forEach((b, i, bs) => {
  b.onclick = () => go(b.dataset.view, true);
  b.onkeydown = e => { const d = { ArrowRight: 1, ArrowLeft: -1 }[e.key]; if (d) { const n = bs[(i + d + bs.length) % bs.length]; n.click(); n.focus(); } };
});
function route() {
  let h = ""; try { h = decodeURIComponent(location.hash.slice(1)); } catch { /* 잘못된 주소는 첫 화면으로 */ }
  if (h === "main") return; // ‘본문으로 건너뛰기’는 보던 화면을 바꾸지 않는다
  if (VIEWS.includes(h)) return go(h);
  if (h.startsWith("skill-") && D.skills.some(s => "skill-" + s.id === h)) { skill(h.slice(6)); return go("skills"); }
  go("pipeline"); if (byId[h]) { pf = ""; drawFilter(); pick(h); document.querySelector(".nd.sel").scrollIntoView({ block: "center" }); }
}
skill(sk); drawList(); go("pipeline"); drawFlow(); route();
addEventListener("hashchange", route); narrow.addEventListener("change", drawFlow); new ResizeObserver(wire).observe($("flow")); ["det", "groups", "sk"].forEach(i => fit.observe($(i))); document.fonts?.ready.then(wire);
})();

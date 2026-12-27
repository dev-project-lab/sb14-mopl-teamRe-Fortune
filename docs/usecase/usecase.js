"use strict";
/* 유즈케이스 탭의 화면. 내용(유즈케이스, 관계, Port, 파트)은 docs/_data/usecase/의 YAML에 있다. */
const SVG_NS = "http://www.w3.org/2000/svg";
const { parts: PARTS, ports: PORTS, externals: EXTERNALS } = DATA;
for (const map of [PARTS, PORTS, EXTERNALS]) for (const [id, v] of Object.entries(map)) v.id = id;
const ucById = Object.fromEntries(DATA.ucs.map(u => [u.id, u]));
const domByKey = Object.fromEntries(DATA.domains.map(d => [d.key, d]));
const relById = Object.fromEntries(DATA.relations.map(r => [r.id, r]));
const DOM_LETTER = { auth: "A", user: "B", content: "C", review: "R", follow: "F", playlist: "P", conversation: "D", notification: "N", watchsession: "S" };
const PRIMARY_ACTORS = {
  guest: { id: "guest", name: "비회원", sub: "Guest" },
  system: { id: "system", name: "시스템", sub: "초기화, 보안" },
  admin: { id: "admin", name: "관리자", sub: `Admin (전용 ${DATA.ucs.filter(u => u.adminOnly).length})` },
  member: { id: "member", name: "회원", sub: `Member (공통 ${DATA.ucs.filter(u => u.actors.includes("member")).length})` },
};
const PORT_USES = DATA.portUses.map(([uc, port, how, basis, src]) => ({ uc, port, how, basis, src }));
const BASIS = { spec: "유즈케이스", arch: "docs/architecture.md", infer: "추정" };
const STATE = {
  frame: ["미완성", "클래스는 있고, 아직 다 구현하지 않음"],
  none: ["코드 없음", "이 일을 할 클래스가 없음"],
  done: ["구현됨", "메서드 본문까지 있음"],
};

const partOfDom = Object.fromEntries(Object.values(PARTS).flatMap(p => p.domains.map(d => [d, p.id])));
const partOf = u => PARTS[partOfDom[u.domain]];
const ucsOfPart = id => DATA.ucs.filter(u => partOfDom[u.domain] === id);
const usesOfUc = id => PORT_USES.filter(p => p.uc === id);
const usesOfPort = id => PORT_USES.filter(p => p.port === id);
const portsOfPart = id => Object.values(PORTS).filter(p => p.part === id);
const endsOf = r => [partOf(ucById[r.from]).id, partOf(ucById[r.to]).id];
const CONTACTS = DATA.relations.filter(r => { const [a, b] = endsOf(r); return a !== b; });
const contactNo = Object.fromEntries(CONTACTS.map((r, i) => [r.id, i + 1]));
const contactsOf = id => CONTACTS.filter(r => endsOf(r).includes(id));
const countState = (list, s) => list.filter(u => u.state === s).length;
const partName = p => `P${p.no} ${p.name}`;
const commOf = r => r.from === "UC-B03"
  ? ["같은 API", "관리자용 주소가 따로 없어 대상 도메인의 삭제 API를 그대로 부릅니다."]
  : ["커밋 뒤 이벤트", "DomainEventPublisher로 발행하면 NotificationEventListener가 커밋 뒤에 받을 예정입니다. 알림이 실패해도 본 작업은 그대로 남습니다. 별도 스레드에서 실행할지는 정하지 않았습니다."];
const roleOf = r => r.when ? `${r.label}, ${r.when}` : r.label;

const DOMAIN_MIN_FIT = 0.55;
const FILTERS = [["all", "전체 액터"], ["guest", "비회원"], ["member", "회원"], ["adminOnly", "관리자 전용"], ["adminAll", "관리자 상속 포함"], ["system", "시스템"], ["warn", "확인 필요"], ["none", "코드 없음"], ["done", "구현됨"]];
const ACTOR_FILTER = { guest: "guest", member: "member", admin: "adminOnly", system: "system" };
const FILTER_ACTORS = { guest: ["guest"], member: ["member"], adminOnly: ["admin"], adminAll: ["admin", "member"], system: ["system"] };

// sel: 인스펙터에 열린 대상 { kind: uc | actor | ext | port | rel | part, id }
const state = { tab: "full", view: "domain", filter: "all", part: null, sel: null, hover: null, hoverActor: null, showRels: true, showExt: true, showPorts: true, activeDomain: "auth" };

const $ = id => document.getElementById(id);
const esc = s => String(s).replace(/&/g, "&amp;").replace(/</g, "&lt;").replace(/>/g, "&gt;").replace(/"/g, "&quot;");
const codeOf = u => u.noId ? "번호 없음" : u.id;
const shortCode = u => u.noId ? "-" : u.id.replace("UC-", "");
const domName = u => domByKey[u.domain].name;
const actorNames = u => u.actors.map(a => PRIMARY_ACTORS[a].name).join(", ");
const relsOf = id => DATA.relations.filter(r => r.from === id || r.to === id);
for (const u of DATA.ucs) u.externals = u.externals || [];
const extNames = u => u.externals.map(k => EXTERNALS[k].name).join(", ");
const reduceMotion = () => matchMedia("(prefers-reduced-motion: reduce)").matches;
let keyed = false; // 마지막 조작이 키보드였는지. 그때만 초점을 따라 화면을 옮기고, 연 곳으로 초점을 보낸다
addEventListener("keydown", () => { keyed = true; }, true); addEventListener("pointerdown", () => { keyed = false; }, true);
// 회원 전용이 기본이므로 예외만 태그로 표시
const roleTag = u => u.titleOnly ? "시스템" : u.adminOnly ? "관리자" : u.actors.includes("guest") ? (u.actors.includes("member") ? "비회원, 회원" : "비회원") : null;

/* ================= SVG helpers ================= */
function el(tag, attrs = {}, parent = null, text = null) {
  const node = document.createElementNS(SVG_NS, tag);
  for (const [k, v] of Object.entries(attrs)) if (v !== undefined && v !== null) node.setAttribute(k, String(v));
  if (text !== null) node.textContent = text;
  if (parent) parent.appendChild(node);
  return node;
}
function activate(node, label, fn) {
  node.setAttribute("tabindex", "0"); node.setAttribute("role", "button"); node.setAttribute("aria-label", label);
  node.addEventListener("click", e => { e.stopPropagation(); fn(); });
  node.addEventListener("keydown", e => { if (e.key === "Enter" || e.key === " ") { e.preventDefault(); fn(); } });
  node.addEventListener("focus", () => { if (keyed) showFocused(node); });
}
function addDefs(svg, pfx) {
  const defs = el("defs", {}, svg);
  for (const t of ["include", "extend"]) {
    const m = el("marker", { id: `${pfx}-${t}`, viewBox: "0 0 10 10", refX: 9, refY: 5, markerWidth: 10, markerHeight: 10, markerUnits: "userSpaceOnUse", orient: "auto" }, defs);
    el("path", { d: "M 1 1 L 9 5 L 1 9", fill: "none", style: `stroke:var(--${t})`, "stroke-width": 1.8, "stroke-linecap": "round", "stroke-linejoin": "round" }, m);
  }
  const g = el("marker", { id: `${pfx}-gen`, viewBox: "0 0 14 14", refX: 13, refY: 7, markerWidth: 14, markerHeight: 14, markerUnits: "userSpaceOnUse", orient: "auto" }, defs);
  el("path", { d: "M 1 1 L 13 7 L 1 13 Z", class: "gen-head" }, g); // UML 일반화: 속이 빈 삼각형
}
function roundedPath(points, r = 6) {
  let d = `M ${points[0][0]} ${points[0][1]}`;
  for (let i = 1; i < points.length - 1; i++) {
    const [x0, y0] = points[i - 1], [x1, y1] = points[i], [x2, y2] = points[i + 1];
    const l1 = Math.hypot(x1 - x0, y1 - y0), l2 = Math.hypot(x2 - x1, y2 - y1), cr = Math.min(r, l1 / 2, l2 / 2);
    if (cr < 1) { d += ` L ${x1} ${y1}`; continue; }
    const p = (ax, ay, l) => `${(x1 + (ax - x1) / l * cr).toFixed(1)} ${(y1 + (ay - y1) / l * cr).toFixed(1)}`;
    d += ` L ${p(x0, y0, l1)} Q ${x1} ${y1} ${p(x2, y2, l2)}`;
  }
  const last = points[points.length - 1];
  return `${d} L ${last[0]} ${last[1]}`;
}
function fitText(svg) {
  svg.querySelectorAll("text[data-max]").forEach(t => {
    const max = +t.getAttribute("data-max"), fs = t.dataset.fs ||= t.getAttribute("font-size"); // 글꼴이 늦게 와도 처음 크기에서 다시 맞춤
    t.setAttribute("font-size", fs);
    const w = t.getComputedTextLength();
    if (w > max) t.setAttribute("font-size", (fs * max / w).toFixed(2));
  });
}
const textW = (s, fs) => [...s].reduce((w, ch) => w + (/[ -~·]/.test(ch) ? 0.61 : 0.95), 0) * fs;
const hexPath = (x, y, r) => `M ${[0, 1, 2, 3, 4, 5].map(i => { const a = Math.PI / 3 * i + Math.PI / 6; return `${(x + r * Math.cos(a)).toFixed(1)} ${(y + r * Math.sin(a)).toFixed(1)}`; }).join(" L ")} Z`;
const HEX = `<svg viewBox="0 0 14 14" aria-hidden="true"><path d="${hexPath(7, 7, 5.6)}"/></svg>`;
/* 상자 네 모서리의 굵은 선. r은 상자의 모서리 반지름 */
const brackets = (x, y, w, h, s, r = 10) => `M ${x} ${y + s} V ${y + r} Q ${x} ${y} ${x + r} ${y} H ${x + s} M ${x + w - s} ${y} H ${x + w - r} Q ${x + w} ${y} ${x + w} ${y + r} V ${y + s} M ${x + w} ${y + h - s} V ${y + h - r} Q ${x + w} ${y + h} ${x + w - r} ${y + h} H ${x + w - s} M ${x + s} ${y + h} H ${x + r} Q ${x} ${y + h} ${x} ${y + h - r} V ${y + h - s}`;

function drawActor(parent, cx, cy, actor, onClick) {
  const g = el("g", { class: "actor-node fade", "data-actor": actor.id }, parent);
  el("rect", { x: cx - 48, y: cy - 28, width: 96, height: 92, fill: "transparent" }, g);
  el("rect", { class: "actor-ring", x: cx - 28, y: cy - 28, width: 56, height: 56, rx: 14 }, g);
  el("rect", { class: "actor-tile", x: cx - 24, y: cy - 24, width: 48, height: 48, rx: 11 }, g);
  if (actor.id === "system") el("path", { class: "actor-fig", d: `M ${cx - 13} ${cy - 13} h 26 v 18 h -26 Z M ${cx} ${cy + 5} v 8 M ${cx - 8} ${cy + 13} h 16` }, g);
  else {
    el("circle", { class: "actor-fig", cx, cy: cy - 11, r: 5.2 }, g);
    el("path", { class: "actor-fig", d: `M ${cx} ${cy - 5.5} V ${cy + 6} M ${cx - 10} ${cy - 1} H ${cx + 10} M ${cx - 8} ${cy + 16} L ${cx} ${cy + 6} L ${cx + 8} ${cy + 16}` }, g);
  }
  el("text", { class: "actor-name", x: cx, y: cy + 45 }, g, actor.name);
  el("text", { class: "actor-sub", x: cx, y: cy + 60 }, g, actor.sub);
  activate(g, `액터 ${actor.name}`, () => onClick(actor.id));
}
function drawExternal(parent, cx, cy, ext, w, onClick) {
  const g = el("g", { class: "actor-node fade", "data-ext": ext.id }, parent);
  el("rect", { class: "ext-card", x: cx - w / 2, y: cy - 31, width: w, height: 62, rx: 10 }, g);
  el("text", { class: "ext-st m", x: cx, y: cy - 14 }, g, "«external»");
  el("text", { class: "actor-name", x: cx, y: cy + 4, style: "font-size:13.5px" }, g, ext.name);
  el("text", { class: "actor-sub", x: cx, y: cy + 20 }, g, ext.sub);
  activate(g, `외부 시스템 ${ext.name}`, () => onClick(ext.id));
}
/* 타원 테두리에 걸치는 작은 태그. x는 왼쪽 끝, cy는 세로 중심 */
function drawTag(parent, x, cy, text, z, port) {
  const fs = 9.8 * z, h = 14.5 * z, hx = port ? 11 * z : 0, w = textW(text, fs) + 9 * z + hx;
  const g = el("g", port ? { class: `port-tag${portCls(PORTS[port])}`, "data-port": port } : { class: "role-tag" }, parent);
  el("rect", { class: "tag-box", x, y: cy - h / 2, width: w, height: h, rx: 4 * z }, g);
  if (port) el("path", { class: "hex", d: hexPath(x + 9 * z, cy, 4 * z) }, g);
  el("text", { class: "m", x: x + 4.5 * z + hx, y: cy + 3.5 * z, "font-size": fs }, g, text);
  return w;
}
const tagW = (text, z) => textW(text, 9.8 * z) + 20 * z;
/* 유즈케이스 타원: 왼쪽 캡 = 담당 파트 색 + ID, 오른쪽 = 이름, 테두리 태그 = 액터(위) · Port(아래) */
function drawUseCase(parent, uc, p, z, onClick) {
  const { x, y, w, h } = p, r = h / 2, cap = 45 * z, part = partOf(uc), uses = usesOfUc(uc.id);
  const g = el("g", { class: `uc-node fade${uc.titleOnly ? " title-only" : ""}${uc.adminOnly ? " admin-only" : ""}`, "data-uc": uc.id, "data-part": part.id }, parent);
  el("rect", { class: "uc-ring", x: x - 4, y: y - 4, width: w + 8, height: h + 8, rx: r + 4 }, g);
  el("rect", { class: "uc-oval", x, y, width: w, height: h, rx: r }, g);
  const i = 1.2, ri = r - i;
  el("path", { class: "uc-cap", d: `M ${x + cap} ${y + i} V ${y + h - i} H ${x + r} A ${ri} ${ri} 0 0 1 ${x + r} ${y + i} Z` }, g);
  el("text", { class: "uc-id m", x: x + cap / 2 + 2.5 * z, y: y + r + 4 * z, "font-size": 12 * z, "data-max": 33 * z }, g, shortCode(uc));
  const tx = x + cap + 7 * z, max = w - cap - 17 * z - (uc.question ? 8 * z : 0), L = uc.shortLines;
  if (L.length === 1) el("text", { class: "uc-t", x: tx, y: y + r + 4.9 * z, "font-size": 14 * z, "data-max": max }, g, L[0]);
  else {
    const soft = L[1].startsWith("(");
    el("text", { class: "uc-t", x: tx, y: y + r - 2.4 * z, "font-size": 13.4 * z, "data-max": max }, g, L[0]);
    el("text", { class: `uc-t${soft ? " soft" : ""}`, x: tx, y: y + r + 12.4 * z, "font-size": (soft ? 11.4 : 13.4) * z, "data-max": max }, g, L[1]);
  }
  const role = roleTag(uc);
  if (role) drawTag(g, x + 20 * z, y, role, z);
  // D06은 오른쪽 아래로 관계선이 들어오므로 왼쪽부터 배치
  let px = uc.id === "UC-D06" ? x + 58 * z : x + w - 16 * z - uses.reduce((s, u) => s + tagW(PORTS[u.port].short, z) + 3 * z, -3 * z);
  for (const u of uses) px += drawTag(g, px, y + h, PORTS[u.port].short, z, u.port) + 3 * z;
  if (uc.question) {
    el("circle", { class: "q-badge", cx: x + w - 9 * z, cy: y + 4 * z, r: 8.5 * z }, g);
    el("text", { class: "q-mark", x: x + w - 9 * z, y: y + 8 * z, "font-size": 11.5 * z }, g, "?");
  }
  if (uc.state === "done") { // ?와 함께 있으면 그 왼쪽에 놓는다
    const cx = x + w - (uc.question ? 28 : 9) * z, cy = y + 4 * z;
    el("circle", { class: "done-badge", cx, cy, r: 8.5 * z }, g);
    el("path", { class: "done-mark", d: `M ${cx - 3.8 * z} ${cy + .2 * z} l ${2.7 * z} ${2.8 * z} l ${4.9 * z} ${-5.4 * z}` }, g);
  }
  el("title", {}, g, `${codeOf(uc)} ${uc.title} (${actorNames(uc)})\n담당 ${partName(part)}, ${STATE[uc.state][0]}${uses.length ? `\nPort: ${uses.map(u => PORTS[u.port].name).join(", ")}` : ""}`);
  activate(g, `${codeOf(uc)} ${uc.title}, 담당 ${partName(part)}, ${STATE[uc.state][0]}${uc.question ? ", 확인 필요" : ""}`, () => onClick(uc.id));
  return g;
}
/* 파트가 다른 관계는 접점 번호를 붙이고 굵게. note = 역할 글자 위치 [x, y, anchor] */
function drawRelation(parent, pfx, rel, d, label, note, onClick = id => select("rel", id)) {
  const no = contactNo[rel.id];
  const g = el("g", { class: `rel-group fade${no ? " contact" : ""}`, "data-from": rel.from, "data-to": rel.to, "data-rel": rel.id, "data-rel-type": rel.type }, parent);
  el("path", { class: "rel-path", d, "marker-end": `url(#${pfx}-${rel.type})` }, g);
  el("path", { class: "rel-hit", d }, g);
  el("title", {}, g, `${no ? `접점 ${no}, ` : ""}«${rel.type}» ${rel.from} → ${rel.to}: ${roleOf(rel)}`);
  if (label) {
    const [x, y] = label, w = no ? 80 : 62, h = no ? 18 : 16;
    el("rect", { class: "rel-pill", x: x - w / 2, y: y - h / 2, width: w, height: h, rx: h / 2 }, g);
    if (no) {
      el("circle", { class: "balloon", cx: x - w / 2 + 9, cy: y, r: 7.4 }, g);
      el("text", { class: "balloon-n m", x: x - w / 2 + 9, y: y + 4 }, g, String(no));
    }
    el("text", { class: "rel-txt m", x: x + (no ? 7.5 : 0), y: y + 3.6 }, g, `«${rel.type}»`);
  }
  if (note) {
    const [x, y, anchor] = note, w = textW(rel.label, 12) + 6, x0 = anchor === "start" ? x - 3 : anchor === "end" ? x - w + 3 : x - w / 2;
    el("rect", { class: "rel-note-bg", x: x0, y: y - 12, width: w, height: 16, rx: 4 }, g); // 글자 뒤로 선이 비치지 않게
    el("text", { class: "rel-note", x, y, "text-anchor": anchor }, g, rel.label);
  }
  activate(g, `${no ? `접점 ${no}, ` : ""}${rel.type} 관계, ${rel.from}에서 ${rel.to}로, ${roleOf(rel)}`, () => onClick(rel.id));
}

/* ================= Pan / zoom ================= */
class PanZoom {
  constructor(wrap, zoomBar, { wheelPan, minFit = 0, inset = 0, onApply = null }) {
    Object.assign(this, { wrap, wheelPan, minFit, inset, onApply, k: 1, x: 0, y: 0, touched: false, whole: false, W: 1, H: 1 });
    zoomBar.innerHTML = `
      <button type="button" data-z="out" aria-label="축소" title="축소 (−)"><svg viewBox="0 0 24 24"><path d="M5 12h14"/></svg></button>
      <output aria-label="배율">100%</output>
      <button type="button" data-z="in" aria-label="확대" title="확대 (+)"><svg viewBox="0 0 24 24"><path d="M5 12h14M12 5v14"/></svg></button>
      <button type="button" data-z="fit" title="전체 맞춤 (0)">맞춤</button>`;
    this.out = zoomBar.querySelector("output");
    zoomBar.addEventListener("click", e => {
      const z = e.target.closest("[data-z]")?.dataset.z;
      if (z === "in") this.zoomBy(1.25); else if (z === "out") this.zoomBy(0.8); else if (z === "fit") this.reset();
    });
    wrap.addEventListener("wheel", e => {
      if (!e.ctrlKey && !e.metaKey && !this.wheelPan) return;
      e.preventDefault();
      this.touched = true; this.stop();
      const u = e.deltaMode === 1 ? 16 : 1;
      if (e.ctrlKey || e.metaKey) {
        const b = wrap.getBoundingClientRect();
        this.zoomAt(Math.exp(-Math.max(-60, Math.min(60, e.deltaY * u)) * 0.008), e.clientX - b.left, e.clientY - b.top);
      } else { this.x -= (e.shiftKey && !e.deltaX ? e.deltaY : e.deltaX) * u; if (!e.shiftKey || e.deltaX) this.y -= e.deltaY * u; this.apply(); }
    }, { passive: false });
    const pts = new Map(); let moved = 0;
    wrap.addEventListener("pointerdown", e => { if (e.button) return; pts.set(e.pointerId, [e.clientX, e.clientY]); if (pts.size === 1) moved = 0; this.stop(); });
    window.addEventListener("pointermove", e => {
      const prev = pts.get(e.pointerId); if (!prev) return;
      const cur = [e.clientX, e.clientY];
      if (pts.size === 2) {
        const other = [...pts].find(([id]) => id !== e.pointerId)[1], b = wrap.getBoundingClientRect();
        const d0 = Math.hypot(prev[0] - other[0], prev[1] - other[1]), d1 = Math.hypot(cur[0] - other[0], cur[1] - other[1]);
        moved = 99; this.touched = true;
        this.zoomAt(d1 / (d0 || 1), (cur[0] + other[0]) / 2 - b.left, (cur[1] + other[1]) / 2 - b.top);
      } else {
        moved += Math.abs(cur[0] - prev[0]) + Math.abs(cur[1] - prev[1]);
        if (moved > 5) { this.touched = true; wrap.classList.add("dragging"); this.x += cur[0] - prev[0]; this.y += cur[1] - prev[1]; this.apply(); }
      }
      pts.set(e.pointerId, cur);
    });
    const up = e => { pts.delete(e.pointerId); if (!pts.size) wrap.classList.remove("dragging"); };
    window.addEventListener("pointerup", up); window.addEventListener("pointercancel", up);
    // 드래그로 끝난 클릭은 선택으로 처리하지 않음
    wrap.addEventListener("click", e => { if (moved > 5) { e.stopPropagation(); e.preventDefault(); moved = 0; } }, true);
    new ResizeObserver(() => { if (!this.wrap.clientWidth) return; if (!this.touched) this.fit(); else this.apply(); }).observe(wrap);
  }
  mount(svg, world, W, H) { Object.assign(this, { world, W, H, touched: false, whole: false }); this.wrap.replaceChildren(svg); this.fit(); }
  size() { return [this.wrap.clientWidth, this.wrap.clientHeight]; }
  wholeK(pad = 8) { const [w, h] = this.size(), m = this.inset + pad * 2; return Math.min((w - m) / this.W, (h - m) / this.H, 1.6); } // 전체가 들어오는 배율
  /* 처음에는 글자를 읽을 수 있는 배율(minFit)까지만 줄이고, ‘맞춤’을 누른 뒤에는(whole) 전체가 보이게 더 줄인다 */
  fitView() {
    const [cw, ch] = this.size(), pad = 8, i = this.inset, k = this.whole ? this.wholeK() : Math.max(this.minFit, this.wholeK());
    return { k, x: Math.max(i + (cw - i - this.W * k) / 2, i + pad), y: Math.max(i + (ch - i - this.H * k) / 2, i + pad) };
  }
  fit() { if (!this.world || !this.wrap.clientWidth) return; this.stop(); Object.assign(this, this.fitView()); this.apply(); }
  refit() { this.touched = false; this.to(this.fitView()); }
  reset() { this.whole = true; this.refit(); }
  zoomBy(f) { const [w, h] = this.size(); this.touched = true; const k = this.clamp(this.k * f), q = k / this.k; this.to({ k, x: w / 2 - (w / 2 - this.x) * q, y: h / 2 - (h / 2 - this.y) * q }); }
  zoomAt(f, px, py) { const k = this.clamp(this.k * f), q = k / this.k; this.x = px - (px - this.x) * q; this.y = py - (py - this.y) * q; this.k = k; this.apply(); }
  centerOn(wx, wy) { const [w, h] = this.size(); this.stop(); this.touched = true; this.x = w / 2 - wx * this.k; this.y = h / 2 - wy * this.k; this.apply(); }
  clamp(k) { return Math.max(Math.min(0.25, this.wholeK()), Math.min(4, k)); }
  stop() { cancelAnimationFrame(this.raf); this.goal = null; }
  to(v) {
    this.stop();
    if (reduceMotion() || document.hidden) { Object.assign(this, v); return this.apply(); }
    const a = { k: this.k, x: this.x, y: this.y }, t0 = performance.now();
    this.goal = v;
    const step = t => {
      const p = Math.min(1, Math.max(0, (t - t0) / 340)), e = 1 - Math.pow(1 - p, 3);
      for (const n of ["k", "x", "y"]) this[n] = a[n] + (v[n] - a[n]) * e;
      this.apply(); if (p < 1) this.raf = requestAnimationFrame(step); else this.goal = null;
    };
    this.raf = requestAnimationFrame(step);
  }
  apply() {
    const [w, h] = this.size(), m = 80; // 다이어그램이 화면 밖으로 완전히 사라지지 않게
    this.x = Math.min(w - m, Math.max(m - this.W * this.k, this.x));
    this.y = Math.min(h - m, Math.max(m - this.H * this.k, this.y));
    this.world.setAttribute("transform", `translate(${this.x.toFixed(2)} ${this.y.toFixed(2)}) scale(${this.k.toFixed(4)})`);
    this.out.textContent = `${Math.round(this.k * 100)}%`;
    this.wrap.classList.toggle("cut", !this.touched && this.k > this.wholeK() * 1.01); // 처음부터 잘려 보이면 안내를 띄운다
    // 모눈: 다이어그램과 함께 움직이는 24 단위 격자, 5칸마다 굵은 선
    const s = 24 * this.k * (this.k < 0.25 ? 4 : this.k < 0.5 ? 2 : 1), S = s * 5;
    this.wrap.style.backgroundSize = `${S}px ${S}px, ${S}px ${S}px, ${s}px ${s}px, ${s}px ${s}px`;
    this.wrap.style.backgroundPosition = `${this.x}px ${this.y}px`;
    this.onApply?.(this);
  }
  /* 인스펙터에 가려지지 않는 영역(free) 안에 bbox가 들어오도록 최소한으로만 이동. 움직이는 중이면 멈출 자리(goal)를 기준으로 삼는다 */
  reveal(b, free) {
    const from = this.goal || this, pad = 24 + this.inset, fw = free.w - pad * 2, fh = free.h - pad * 2;
    const k = this.clamp(Math.min(from.k, Math.max(0.5, Math.min(fw / b.w, fh / b.h))));
    const cx = (free.w / 2 - from.x) / from.k, cy = (free.h / 2 - from.y) / from.k;
    let x = free.w / 2 - cx * k, y = free.h / 2 - cy * k;
    const shift = (o, lo, len, size) => {
      const s = o + lo * k, e = s + len * k;
      if (len * k > size - pad * 2) return o + (size / 2 - (s + e) / 2);
      return s < pad ? o + pad - s : e > size - pad ? o - (e - size + pad) : o;
    };
    if (k === from.k) { x = from.x; y = from.y; }
    const to = { k, x: shift(x, b.x, b.w, free.w), y: shift(y, b.y, b.h, free.h) };
    if (["k", "x", "y"].some(n => to[n] !== from[n])) { this.touched = true; this.to(to); }
  }
}

/* ================= TAB 1: 전체 다이어그램 ================= */
let fullPos = {}, fullBox = {}, fullZone = {}, fullSize = [1, 1], actorCol = null, fullPZ, domainPZ, savedView = null;
const GRID_COLS = 8, GRID_ROWS = 5;
const coordOf = p => "ABCDEFGH"[Math.min(GRID_COLS - 1, Math.floor(p.cx / fullSize[0] * GRID_COLS))] + (Math.min(GRID_ROWS - 1, Math.floor(p.cy / fullSize[1] * GRID_ROWS)) + 1);

/* 자리가 적혀 있지 않은 유즈케이스를 도메인 상자에 넣는다. 빈칸(null)을 먼저 채우고, 모자라면 줄을 더한다.
   관계선이 상자 아래쪽으로 나가는 도메인은 새 줄을 위에 더해, 선이 새 타원 뒤로 지나가지 않게 한다 */
const ADD_ON_TOP = ["user", "review", "conversation", "content"];
function fillRows(key, rows) {
  const listed = rows.flat(), rest = DATA.ucs.filter(u => u.domain === key && !listed.includes(u.id)).map(u => u.id), more = [];
  const full = rows.map(row => row.map(id => id ?? rest.shift() ?? null));
  while (rest.length) more.push([rest.shift(), rest.shift() ?? null]);
  return ADD_ON_TOP.includes(key) ? [...more, ...full] : [...full, ...more];
}
function placeRows(key, x, y, w, h, rows, { pad, head, foot, ow, oh, cg }) {
  fullBox[key] = { x, y, w, h, r: x + w, b: y + h };
  const gap = rows.length > 1 ? (h - head - foot - rows.length * oh) / (rows.length - 1) : 0;
  rows.forEach((row, r) => row.forEach((id, i) => {
    if (!id) return;
    const pw = row.length === 1 ? w - pad * 2 : ow, px = x + pad + i * (ow + cg), py = y + head + r * (oh + gap);
    fullPos[id] = { x: px, y: py, w: pw, h: oh, cx: px + pw / 2, cy: py + oh / 2, r: px + pw, b: py + oh };
  }));
}
function drawDomainBox(L, dom, pad, withOwner) {
  const b = fullBox[dom.key], n = DATA.ucs.filter(u => u.domain === dom.key).length, part = PARTS[partOfDom[dom.key]];
  const g = el("g", { "data-dom": dom.key, "data-part": part.id, class: "dom-hit" }, L.bg);
  el("rect", { class: "dom-box", x: b.x, y: b.y, width: b.w, height: b.h, rx: 10 }, g);
  el("rect", { class: "part-tile", x: b.x + pad, y: b.y + 8, width: 19, height: 19, rx: 5 }, g);
  el("text", { class: "on-tile m", x: b.x + pad + 9.5, y: b.y + 21.8, "font-size": 12 }, g, DOM_LETTER[dom.key]);
  const t = el("text", { class: "dom-name", x: b.x + pad + 26, y: b.y + 22.5 }, g, dom.name);
  el("tspan", { class: "dom-cnt", dx: 5 }, t, String(n));
  el("tspan", { class: "dom-pkg m", dx: 6 }, t, dom.key);
  el("title", {}, g, `${dom.name}: ${dom.desc}\n두 번 누르면 영역별 확대로 이동`);
  g.addEventListener("dblclick", () => openDomain(dom.key));
  if (withOwner) {
    el("path", { class: "bracket", d: brackets(b.x, b.y, b.w, b.h, 11) }, g);
    const o = el("g", { class: "owner-hit" }, g);
    el("rect", { x: b.r - 160, y: b.y + 4, width: 156, height: 26, fill: "transparent" }, o);
    el("text", { class: "owner", x: b.r - pad, y: b.y + 22 }, o, partName(part));
    activate(o, `${partName(part)} 카드 열기`, () => select("part", part.id));
  }
}
function drawCommonNote(L, x, y, w, h, lines) {
  const f = 12, g = el("g", { class: "note-node fade", "data-note": "UC-A06" }, L.bg);
  el("path", { class: "note-shape", d: `M ${x} ${y} H ${x + w - f} L ${x + w} ${y + f} V ${y + h} H ${x} Z M ${x + w - f} ${y} V ${y + f} H ${x + w}` }, g);
  lines.forEach((s, i) => el("text", { x: x + w / 2, y: y + h / 2 + 5 + (i - (lines.length - 1) / 2) * 20, "text-anchor": "middle", "font-size": 13.5, "font-weight": 600 }, g, s));
  activate(g, "공통 include 메모, UC-A06 상세 보기", () => select("uc", "UC-A06"));
}
/* Port 표시: 담당 영역 테두리에 걸친 명판. 저장소에 아직 없는 것은 점선 */
function drawHomePorts(L, domKey) {
  const b = fullBox[domKey]; let x = b.x + 14;
  for (const p of Object.values(PORTS).filter(p => p.home === domKey)) {
    const w = textW(p.name, 11.5) + 30;
    if (p.id === "emitter") x = b.r - 14 - w; // 알림 상자 가운데로 관계선이 지나가므로 오른쪽 끝에 둠
    const g = el("g", { class: `port-row fade${portCls(p)}`, "data-port": p.id }, L.nodes);
    el("rect", { class: "home-port", x, y: b.b - 10, width: w, height: 20, rx: 6 }, g);
    el("path", { class: "hex", d: hexPath(x + 12, b.b, 5) }, g);
    el("text", { class: p.exists ? "m" : "", x: x + 21, y: b.b + 4, "font-size": 11.5, "font-weight": 700 }, g, p.name);
    el("title", {}, g, `${p.name}: ${p.role}\n${p.exists ? "저장소에 있음" : "저장소에 아직 없음"}`);
    activate(g, `Port ${p.name}, ${p.exists ? "저장소에 있음" : "저장소에 아직 없음"}, 담당 ${partName(PARTS[p.part])}`, () => select("port", p.id));
    x += w + 6;
  }
}

/* 마우스를 올린 동안만 강조한다 */
function onHover(node, key, id) {
  node.addEventListener("pointerenter", e => { if (e.pointerType === "mouse") { state[key] = id; applyVisual(); } });
  node.addEventListener("pointerleave", () => { if (state[key]) { state[key] = null; applyVisual(); } });
}
function renderFullDiagram() {
  fullPos = {}; fullBox = {}; fullZone = {};
  const svg = el("svg", { class: "d", role: "group", "aria-label": `MOPL 전체 유즈케이스 다이어그램, ${state.view === "part" ? "파트별" : "도메인별"} 보기` });
  addDefs(svg, "f");
  const world = el("g", {}, svg), L = {};
  for (const n of ["bg", "assoc", "ext", "rels", "nodes", "actors"]) L[n] = el("g", { id: `full-${n}-layer` }, world);
  const ctx = {
    L,
    assoc(actor, key, pts) { // key: 도메인 보기는 영역, 파트별 보기는 파트
      const g = el("g", { class: "assoc-line fade", "data-actor": actor, "data-target": key }, L.assoc), e = pts[pts.length - 1];
      el("path", { class: "assoc", d: roundedPath(pts) }, g);
      el("circle", { class: "port", cx: e[0], cy: e[1], r: 4.5 }, g);
    },
    gen(x, y1, y2, side) { // 일반화: 관리자 ──▷ 회원
      const g = el("g", { class: "gen-group fade" }, L.assoc);
      el("path", { class: "gen-line", d: `M ${x} ${y1} V ${y2}`, "marker-end": "url(#f-gen)" }, g);
      el("title", {}, g, "관리자는 회원의 모든 기능을 상속");
      el("text", { x: x - 10, y: (y1 + y2) / 2 + side, "text-anchor": "end", "font-size": 11.5, "font-weight": 650 }, g, "상속");
    },
    ext(id, key, pts) {
      const g = el("g", { class: "ext-link fade", "data-uc": id, "data-ext": key }, L.ext);
      el("path", { class: "ext-line", d: roundedPath(pts) }, g);
    },
    rel(id, pts, label, note) { drawRelation(L.rels, "f", relById[id], roundedPath(pts), label, note); },
    vert(id, dx = 0) {
      const r = relById[id], a = fullPos[r.from], b = fullPos[r.to], x = a.cx + dx, down = b.y > a.y, y1 = down ? a.b : a.y, y2 = down ? b.y - 1 : b.b + 1;
      this.rel(id, [[x, y1], [x, y2]], [x, (y1 + y2) / 2 + 2]);
    },
    actors(x, ys) { for (const k of Object.keys(ys)) drawActor(L.actors, x, ys[k], PRIMARY_ACTORS[k], id => selectActor(id)); },
    externals(x, w, ys) { for (const [k, e] of Object.entries(EXTERNALS)) drawExternal(L.actors, x + w / 2, ys[k], e, w, id => select("ext", id, { filter: "all", part: null })); },
    system(x, y, w, h, tx) {
      el("rect", { class: "sys-box", x, y, width: w, height: h, rx: 16 }, L.bg);
      el("text", { class: "sys-title", x: tx, y: 43 }, L.bg, "«system» 모두의 플리 (MOPL)");
    },
  };
  fullSize = state.view === "part" ? layoutParts(ctx) : layoutDomains(ctx);

  for (const uc of DATA.ucs) {
    const g = drawUseCase(L.nodes, uc, fullPos[uc.id], 1, id => select("uc", id));
    onHover(g, "hover", uc.id);
  }
  svg.querySelectorAll("[data-actor].actor-node").forEach(g => onHover(g, "hoverActor", g.dataset.actor));
  buildMinimap(); buildRulers();
  fullPZ.mount(svg, world, ...fullSize);
  fitText(svg);
  applyVisual();
}

/* ---------- 9개 도메인 배치 ---------- */
function layoutDomains(c) {
  const { L, assoc, gen, ext, rel, actors, externals, system } = c, p = fullPos;
  const DW = 412, HEAD = 34, colX = [184, 654, 1124];
  const o = { pad: 14, head: HEAD, foot: 18, ow: 180, oh: 44, cg: 24 };
  // 관계선이 다른 타원을 지나지 않도록 잡은 배치: [열, 밴드, [[왼쪽, 오른쪽], …]] · 1칸짜리 행은 전체 폭
  // 여기에 없는 유즈케이스는 fillRows가 자리를 정한다
  const LAYOUT = {
    auth: [0, 0, [["UC-A01", "UC-A03-2"], ["UC-A02-1", "UC-A04"], ["UC-A05", "UC-A06"], ["ADMIN-SEED", "CSRF"]]],
    playlist: [1, 0, [["UC-P01", "UC-P02"], ["UC-P03", "UC-P04"], ["UC-P06", "UC-P05"], ["UC-P07", "UC-P08"], ["UC-P09", null]]],
    conversation: [2, 0, [["UC-D01", "UC-D03"], ["UC-D02", "UC-D04"], ["UC-D07", "UC-D05"], ["UC-D06", "UC-D08"]]],
    user: [0, 1, [["UC-B01", "UC-B02"], ["UC-B04", "UC-B03"]]],
    review: [1, 1, [["UC-R01", "UC-R02"], ["UC-R03", "UC-R04"]]],
    notification: [2, 1, [["UC-N03"], ["UC-N01", "UC-N02"]]],
    follow: [0, 2, [["UC-F01", "UC-F02"], ["UC-F03", "UC-F04"]]],
    watchsession: [1, 2, [["UC-S01"], ["UC-S02"]]],
    content: [2, 2, [["UC-C01", "UC-C02"], ["UC-C04", "UC-C03"], [null, "UC-C05"]]],
  };
  // 줄이 늘면 그 밴드가 커지고(한 줄에 64), 아래의 상자와 통로가 그만큼 내려간다. 1, 2, 3은 밴드 하나, 둘, 셋을 지난 자리
  const inner = [300, 108, 172], filled = Object.fromEntries(Object.entries(LAYOUT).map(([key, [, , rows]]) => [key, fillRows(key, rows)]));
  const grow = b => 64 * Math.max(...Object.entries(LAYOUT).filter(([, l]) => l[1] === b).map(([key, l]) => filled[key].length - l[2].length));
  const d1 = grow(0), d2 = d1 + grow(1), d3 = d2 + grow(2), bandY = [64, 472 + d1, 708 + d2], W = 1760, H = 962 + d3;
  for (const [key, [col, b, rows]] of Object.entries(LAYOUT)) {
    const low = b === 2 && rows.length === 2; // 두 줄짜리 상자는 셋째 밴드에서도 낮게 둔다
    placeRows(key, colX[col], bandY[b], DW, HEAD + (low ? 108 + 64 * (filled[key].length - 2) : inner[b] + [d1, d2 - d1, d3 - d2][b]) + 18, filled[key], o);
  }
  system(150, 10, 1422, 942 + d3, 184);
  for (const dom of DATA.domains) drawDomainBox(L, dom, 14, true);
  for (const k of ["auth", "content", "notification"]) drawHomePorts(L, k);
  drawCommonNote(L, 184, 896 + d3, 882, 40, ["공통 «include»: 모든 인증 API 1단계 검증 = UC-A06 (세션 ID + JWT 검증)"]);

  /* 액터 연결선: 영역 사이 통로를 따라 영역 테두리까지 */
  const AX = 62, A = { guest: 120, system: 262, member: 436 + d1, admin: 592 + d2 }, ax = AX + 24, m1 = A.member, a2 = 678 + d2, m2 = 694 + d2;
  const [low1, top2, top3] = [416 + d1, bandY[1], bandY[2]]; // 첫 밴드의 아래, 둘째와 셋째 밴드의 위
  assoc("guest", "auth", [[ax, A.guest], [184, A.guest]]);
  assoc("system", "auth", [[ax, A.system], [126, A.system], [126, p["ADMIN-SEED"].cy], [184, p["ADMIN-SEED"].cy]]);
  assoc("member", "auth", [[ax, m1], [560, m1], [560, low1]]);
  assoc("member", "playlist", [[ax, m1], [1006, m1], [1006, low1]]);
  assoc("member", "review", [[ax, m1], [1034, m1], [1034, top2]]);
  assoc("member", "conversation", [[ax, m1], [1486, m1], [1486, low1]]);
  assoc("member", "notification", [[ax, m1], [1420, m1], [1420, top2]]);
  assoc("member", "user", [[ax, m1], [300, m1], [300, top2]]);
  assoc("member", "follow", [[ax, m1], [112, m1], [112, m2], [470, m2], [470, top3]]);
  assoc("member", "watchsession", [[ax, m1], [112, m1], [112, m2], [940, m2], [940, top3]]);
  assoc("member", "content", [[ax, m1], [112, m1], [112, m2], [1394, m2], [1394, top3]]);
  assoc("admin", "user", [[ax, A.admin], [184, A.admin]]);
  assoc("admin", "content", [[ax, A.admin], [128, A.admin], [128, a2], [1420, a2], [1420, top3]]);
  gen(AX, A.admin - 25, A.member + 67, 8);

  /* 외부 시스템 */
  const EX = 1604, E = { oauth: 42, mail: 130, realtime: 452 + d1, s3: p["UC-C03"].cy }, bus = 1554;
  ext("UC-A03-2", "oauth", [[p["UC-A03-2"].r, p["UC-A03-2"].cy], [609, p["UC-A03-2"].cy], [609, 30], [EX, 30]]);
  { const a = p["UC-A05"], y = a.b + 20; ext("UC-A05", "mail", [[a.x + 36, a.b], [a.x + 36, y], [623, y], [623, 46], [1588, 46], [1588, E.mail], [EX, E.mail]]); }
  { const d = p["UC-D06"], y = d.b + 13; ext("UC-D06", "realtime", [[d.x + 44, d.b], [d.x + 44, y], [bus, y], [bus, E.realtime], [EX, E.realtime]]); }
  for (const [id, k] of [["UC-D08", "realtime"], ["UC-N03", "realtime"], ["UC-C02", "s3"], ["UC-C05", "s3"]]) ext(id, k, [[p[id].r, p[id].cy], [bus, p[id].cy], [bus, E[k]], [EX, E[k]]]);
  ext("UC-C03", "s3", [[p["UC-C03"].r, E.s3], [EX, E.s3]]);

  /* «include» / «extend» 15개 */
  for (const id of ["rel-a05-a02", "rel-d04-d03", "rel-d04-d05", "rel-d02-d07"]) c.vert(id);
  { const a = p["UC-D06"], b = p["UC-D08"], y = a.y - 20; rel("rel-d06-d08", [[a.r - 45, a.y], [a.r - 45, y], [b.x + 45, y], [b.x + 45, b.y - 1]], [(a.r + b.x) / 2, y]); }
  { const a = p["UC-P03"], b = p["UC-P08"]; rel("rel-p03-p08", [[a.r, a.cy], [855, a.cy], [855, b.cy + 8], [b.x - 1, b.cy + 8]], [826, p["UC-P06"].b + 10]); }
  { const a = p["UC-P08"], b = p["UC-P01"]; rel("rel-p08-p01", [[a.x, a.cy - 8], [865, a.cy - 8], [865, b.cy], [b.r + 1, b.cy]], [865, b.b + 10]); }
  { const a = p["UC-B03"], b = p["UC-R03"]; rel("rel-b03-r03", [[a.r, a.cy], [b.x - 1, b.cy]], [625, a.cy - 17]); }
  { const a = p["UC-B03"], b = p["UC-P06"]; rel("rel-b03-p06", [[a.cx, a.y], [a.cx, a.y - 8.5], [639, a.y - 8.5], [639, b.cy], [b.x - 1, b.cy]], [626, 376 + d1]); }
  { const a = p["UC-B03"], b = p["UC-C04"]; rel("rel-b03-c04", [[a.cx, a.b], [a.cx, 642 + d2], [1095, 642 + d2], [1095, b.cy], [b.x - 1, b.cy]], [760, 642 + d2]); }
  { const a = p["UC-F01"], n = p["UC-N03"]; rel("rel-f01-n03", [[n.cx, n.b], [n.cx, 661 + d2], [167, 661 + d2], [167, a.cy], [a.x - 1, a.cy]], [880, 661 + d2]); }
  { const a = p["UC-P04"], n = p["UC-N03"]; rel("rel-p04-n03", [[n.x, n.cy - 8], [1103, n.cy - 8], [1103, a.cy], [a.r + 1, a.cy]], [1096, 248]); }
  { const n = p["UC-N03"], b = p["UC-P08"]; rel("rel-n03-p08", [[n.x, n.cy + 8], [1087, n.cy + 8], [1087, b.cy], [b.r + 1, b.cy]], [1090, 382]); }
  { const n = p["UC-N03"], b = p["UC-B01"]; rel("rel-n03-b01", [[1293, n.y], [1293, 454 + d1], [167, 454 + d1], [167, b.cy], [b.x - 1, b.cy]], [860, 454 + d1]); }
  { const n = p["UC-N03"], b = p["UC-D06"]; rel("rel-n03-d06", [[1304, n.y], [1304, b.b]], [1304, 434 + d1]); }

  actors(AX, A); externals(EX, 140, E);
  actorCol = { x: 10, y: 92, r: 110, b: 660 + d2 };
  return [W, H];
}

/* ---------- 파트별 배치: 가운데 십자 통로를 파트 간 접점 전용으로 비움 ---------- */
function layoutParts(c) {
  const { L, assoc, gen, ext, rel, actors, externals, system } = c, p = fullPos;
  const DW = 374, DG = 22, ZP = 10, BAND = 40, ZW = ZP * 2 + DW * 2 + DG, X1 = 222, X2 = X1 + ZW + 132, Y1 = 88;
  // 여기에 없는 유즈케이스는 fillRows가 자리를 정한다. 줄이 늘면(한 줄에 72) 그 상자와 파트가 커지고 아래가 내려간다
  const ROWS = {
    auth: [["UC-A01", "UC-A03-2"], ["UC-A04", "UC-A02-1"], ["ADMIN-SEED", "UC-A05"], ["CSRF", "UC-A06"]],
    user: [["UC-B04", "UC-B02"], ["UC-B01", "UC-B03"]],
    review: [["UC-R01", "UC-R02"], ["UC-R03", "UC-R04"]],
    content: [["UC-C03"], ["UC-C01", "UC-C02"], ["UC-C04", "UC-C05"]],
    follow: [["UC-F02", "UC-F01"], ["UC-F03", "UC-F04"]],
    playlist: [["UC-P02", "UC-P06"], ["UC-P05", "UC-P04"], ["UC-P01", "UC-P08"], ["UC-P07", "UC-P03"], ["UC-P09"]],
    notification: [["UC-N03"], ["UC-N01", "UC-N02"]],
    watchsession: [["UC-S01", "UC-S02"]],
    conversation: [["UC-D01", "UC-D03"], ["UC-D02", "UC-D04"], ["UC-D07", "UC-D05"], ["UC-D06", "UC-D08"]],
  };
  const rows = Object.fromEntries(Object.entries(ROWS).map(([key, r]) => [key, fillRows(key, r)])), add = key => 72 * (rows[key].length - ROWS[key].length);
  const IH1 = 310 + Math.max(...["auth", "user", "review", "content"].map(add)), IH2 = 368 + Math.max(add("follow"), add("playlist"), add("notification") + add("watchsession"), add("conversation"));
  const Y2 = Y1 + BAND + IH1 + ZP + 118, zr = X2 + ZW, zb = Y2 + BAND + IH2 + ZP, W = 2114, H = zb + 36;
  fullZone = {
    p1: { x: X1, y: Y1, w: ZW, h: BAND + IH1 + ZP }, p2: { x: X2, y: Y1, w: ZW, h: BAND + IH1 + ZP },
    p3: { x: X1, y: Y2, w: ZW, h: BAND + IH2 + ZP }, p4: { x: X2, y: Y2, w: ZW, h: BAND + IH2 + ZP },
  };
  for (const z of Object.values(fullZone)) { z.r = z.x + z.w; z.b = z.y + z.h; }
  const o = { pad: 10, head: 34, foot: 14, ow: 168, oh: 46, cg: 18 };
  const colL = X => X + ZP, colR = X => X + ZP + DW + DG, T1 = Y1 + BAND, T2 = Y2 + BAND;
  const place = (key, x, y, h) => placeRows(key, x, y, DW, h, rows[key], o), hu = 166 + add("user"), hr = 166 + add("review");
  place("auth", colL(X1), T1, IH1); place("user", colR(X1), T1 + IH1 - hu, hu);
  place("review", colL(X2), T1 + IH1 - hr, hr); place("content", colR(X2), T1, IH1);
  place("follow", colL(X1), T2, 212 + add("follow")); place("playlist", colR(X1), T2, IH2);
  place("notification", colL(X2), T2, 152 + add("notification")); place("watchsession", colL(X2), T2 + 160 + add("notification"), 94 + add("watchsession"));
  place("conversation", colR(X2), T2, IH2);

  system(192, 10, zr + 16 - 192, H - 20, X1);
  for (const part of Object.values(PARTS)) {
    const z = fullZone[part.id], g = el("g", { class: "zone", "data-part": part.id }, L.bg), tx = colR(z.x) + 6;
    const n = ucsOfPart(part.id);
    el("rect", { class: "zone-box", x: z.x, y: z.y, width: z.w, height: z.h, rx: 14 }, g);
    const bandG = el("g", { class: "zone-band-hit" }, g);
    el("rect", { class: "zone-band", x: z.x + 6, y: z.y + 6, width: z.w - 12, height: 28, rx: 9 }, bandG);
    el("rect", { class: "part-tile", x: z.x + 6, y: z.y + 6, width: 34, height: 28, rx: 9 }, bandG);
    el("text", { class: "on-tile m", x: z.x + 23, y: z.y + 25.2, "font-size": 15 }, bandG, `P${part.no}`);
    el("text", { class: "zone-owner", x: z.x + 50, y: z.y + 26.4 }, bandG, part.name);
    el("text", { class: "zone-stat", x: tx, y: z.y + 25 }, bandG, `유즈케이스 ${n.length}개, 접점 ${contactsOf(part.id).length}, 구현 ${countState(n, "done")}`);
    activate(bandG, `${partName(part)} 카드 열기`, () => select("part", part.id));
    el("path", { class: "bracket", d: brackets(z.x, z.y, z.w, z.h, 24, 14) }, g);
  }
  for (const dom of DATA.domains) drawDomainBox(L, dom, 10, false);

  /* 파트 명세 패널: 맡은 Port, 다른 파트의 Port, 테이블 */
  const panel = (id, x, y, h) => {
    const g = el("g", { "data-part": id, class: "zone" }, L.bg), mine = portsOfPart(id), S = h < 120 ? 20 : 23; // S: 한 줄의 높이
    el("rect", { class: "spec-panel", x, y, width: DW, height: h, rx: 10 }, g);
    let cy = y + S - 5;
    for (const port of mine) {
      const r = el("g", { class: `port-row fade${portCls(port)}`, "data-port": port.id }, g);
      el("rect", { class: "port-hit", x: x + 4, y: cy - S / 2 - 1, width: DW - 8, height: S, rx: 6 }, r);
      el("path", { class: "hex", d: hexPath(x + 18, cy - 1, 5.6) }, r);
      el("text", { class: `port-name${port.exists ? " m" : ""}`, x: x + 30, y: cy + 3.5 }, r, port.name);
      el("text", { class: "port-swap", x: x + DW - 12, y: cy + 3 }, r, port.exists ? "있음" : "아직 없음");
      activate(r, `Port ${port.name}, ${port.exists ? "저장소에 있음" : "저장소에 아직 없음"}`, () => select("port", port.id));
      cy += S;
    }
    const line = (k, v, dy) => { const t = el("text", { class: "panel-sub", x: x + 12, y: cy + 4 }, g, k); t.setAttribute("font-size", 11); t.style.fontWeight = 650; el("text", { class: "panel-sub m", x: x + 68, y: cy + 4, "font-size": 11, "data-max": DW - 80 }, g, v); cy += dy; };
    if (!mine.length) line("맡은 Port", "없음", S);
    const used = [...new Set(PORT_USES.filter(u => partOf(ucById[u.uc]).id === id && PORTS[u.port].part !== id).map(u => u.port))];
    for (const k of used) line("쓰는 Port", `${PORTS[k].name}  ${usesOfPort(k).filter(u => partOf(ucById[u.uc]).id === id).map(u => shortCode(ucById[u.uc])).join(" ")}`, S);
    const tb = PARTS[id].tables;
    if (tb.length < 4) line("테이블", tb.join(", "), S);
    else { line("테이블", `${tb.slice(0, 2).join(", ")},`, 16); line("", tb.slice(2).join(", "), S); }
    if (PARTS[id].common) line("공통", PARTS[id].common, 0);
  };
  panel("p1", colR(X1), T1, 132); panel("p2", colL(X2), T1, 132);
  panel("p3", colL(X1), T2 + 224 + add("follow"), 144); panel("p4", colL(X2), T2 + 262 + add("notification") + add("watchsession"), 106);

  drawCommonNote(L, X1 + ZP, Y2 - 92, 342, 58, ["공통 «include»: 모든 인증 API 1단계 검증", "= UC-A06 (세션 ID + JWT 검증)"]);

  /* 액터 → 파트 존 */
  const AX = 98, A = { admin: 140, member: 285, guest: 385, system: 486 }, ax = AX + 24, tU = 164, tD = 207, yT = 72, yB = zb + 13;
  assoc("admin", "p1", [[ax, A.admin], [X1, A.admin]]);
  assoc("admin", "p2", [[ax, A.admin], [148, A.admin], [148, 60], [X2 + 60, 60], [X2 + 60, Y1]]);
  assoc("member", "p1", [[ax, A.member], [X1, A.member]]);
  assoc("member", "p2", [[ax, A.member], [tU, A.member], [tU, yT], [X2 + 90, yT], [X2 + 90, Y1]]);
  assoc("member", "p3", [[ax, A.member], [tD, A.member], [tD, Y2 + 130], [X1, Y2 + 130]]);
  assoc("member", "p4", [[ax, A.member], [tD, A.member], [tD, yB], [X2 + 90, yB], [X2 + 90, zb]]);
  assoc("guest", "p1", [[ax, A.guest], [X1, A.guest]]);
  assoc("system", "p1", [[ax, A.system], [176, A.system], [176, 428], [X1, 428]]);
  gen(AX, A.admin + 65, A.member - 27, 4);

  /* 외부 시스템 */
  const EX = 1976, bus = 1963, E = { oauth: 42, mail: 124, s3: p["UC-C02"].cy, realtime: p["UC-D08"].cy };
  { const a = p["UC-A03-2"]; ext("UC-A03-2", "oauth", [[a.r, a.cy], [611, a.cy], [611, 30], [EX, 30]]); }
  { const a = p["UC-A05"]; ext("UC-A05", "mail", [[a.r, a.cy], [621, a.cy], [621, 46], [bus, 46], [bus, E.mail], [EX, E.mail]]); }
  ext("UC-C02", "s3", [[p["UC-C02"].r, E.s3], [EX, E.s3]]);
  for (const id of ["UC-C03", "UC-C05"]) ext(id, "s3", [[p[id].r, p[id].cy], [bus, p[id].cy], [bus, E.s3], [EX, E.s3]]);
  ext("UC-D08", "realtime", [[p["UC-D08"].r, E.realtime], [EX, E.realtime]]);
  { const d = p["UC-D06"], y = d.b + 19; ext("UC-D06", "realtime", [[d.x + 44, d.b], [d.x + 44, y], [bus, y], [bus, E.realtime], [EX, E.realtime]]); }
  { const n = p["UC-N03"], y = Y2 - 12; ext("UC-N03", "realtime", [[n.r, n.cy - 8], [1533, n.cy - 8], [1533, y], [bus, y], [bus, E.realtime], [EX, E.realtime]]); }

  /* 파트 안 관계 */
  c.vert("rel-a05-a02", -22); c.vert("rel-p03-p08", -22);
  for (const id of ["rel-d02-d07", "rel-d04-d03", "rel-d04-d05"]) c.vert(id);
  { const a = p["UC-D06"], b = p["UC-D08"], y = a.y - 20; rel("rel-d06-d08", [[a.r - 40, a.y], [a.r - 40, y], [b.x + 40, y], [b.x + 40, b.y - 1]], [(a.r + b.x) / 2, y]); }
  { const a = p["UC-P08"], b = p["UC-P01"], y = a.y - 11; rel("rel-p08-p01", [[a.x + 36, a.y], [a.x + 36, y], [b.r - 36, y], [b.r - 36, b.y - 1]], [(b.r + a.x) / 2, y]); }
  { const n = p["UC-N03"], d = p["UC-D06"]; rel("rel-n03-d06", [[n.r, n.cy + 8], [1542, n.cy + 8], [1542, d.cy], [d.x - 1, d.cy]], [1540, T2 + 182]); }

  /* 파트 간 접점: 번호 + 역할을 통로 가운데에 정렬 */
  const b3 = p["UC-B03"], n = p["UC-N03"], gx = (X1 + ZW + X2) / 2, y1 = Y2 - 94, y2 = Y2 - 62, y3 = Y2 - 30, nx = gx + 48;
  rel("rel-b03-r03", [[b3.r, b3.cy], [p["UC-R03"].x - 1, b3.cy]], [gx, b3.cy], [gx, b3.cy + 24, "middle"]);
  rel("rel-b03-c04", [[b3.cx + 34, b3.b], [b3.cx + 34, y1], [p["UC-C04"].cx - 24, y1], [p["UC-C04"].cx - 24, p["UC-C04"].b + 1]], [gx, y1], [nx, y1 + 4.5, "start"]);
  rel("rel-n03-b01", [[1470, n.y], [1470, y2], [p["UC-B01"].x + 34, y2], [p["UC-B01"].x + 34, p["UC-B01"].b + 1]], [gx, y2], [nx, y2 + 4.5, "start"]);
  rel("rel-f01-n03", [[1424, n.y], [1424, y3], [617, y3], [617, p["UC-F01"].cy], [p["UC-F01"].r + 1, p["UC-F01"].cy]], [gx, y3], [nx, y3 + 4.5, "start"]);
  rel("rel-b03-p06", [[b3.cx - 14, b3.b], [b3.cx - 14, p["UC-P06"].y - 1]], [b3.cx - 14, (y1 + y2) / 2 + 1], [b3.cx - 62, (y1 + y2) / 2 + 5, "end"]);
  { const a = p["UC-P04"]; rel("rel-p04-n03", [[n.x, n.cy - 8], [1050, n.cy - 8], [1050, a.cy], [a.r + 1, a.cy]], [1063, a.cy - 40], [1063, a.cy - 17, "middle"]); }
  { const b = p["UC-P08"]; rel("rel-n03-p08", [[n.x, n.cy + 8], [1112, n.cy + 8], [1112, b.cy], [b.r + 1, b.cy]], [1088, b.cy - 30], [1078, b.cy + 22, "middle"]); }

  actors(AX, A); externals(EX, 130, E);
  actorCol = { x: 40, y: 100, r: 160, b: 560 };
  return [W, H];
}

/* ---------- 도면 좌표 자 · 미니맵 ---------- */
function buildRulers() {
  $("ruler-x").innerHTML = [..."ABCDEFGH"].map(c => `<span>${c}</span>`).join("");
  $("ruler-y").innerHTML = Array.from({ length: GRID_ROWS }, (_, i) => `<span>${i + 1}</span>`).join("");
}
function buildMinimap() {
  const svg = $("mm-svg"), [W, H] = fullSize;
  svg.replaceChildren(); svg.setAttribute("viewBox", `0 0 ${W} ${H}`); svg.style.aspectRatio = `${W} / ${H}`;
  for (const [id, z] of Object.entries(fullZone)) el("rect", { class: "mm-zone", "data-part": id, x: z.x, y: z.y, width: z.w, height: z.h }, svg);
  if (state.view === "domain") for (const [k, b] of Object.entries(fullBox)) el("rect", { class: "mm-zone", "data-part": partOfDom[k], x: b.x, y: b.y, width: b.w, height: b.h }, svg);
  for (const u of DATA.ucs) { const q = fullPos[u.id]; el("rect", { class: "mm-uc", "data-uc": u.id, "data-part": partOf(u).id, x: q.x, y: q.y + 6, width: q.w, height: q.h - 12, rx: 16 }, svg); }
  el("rect", { class: "mm-view", id: "mm-view" }, svg);
}
function syncOverlays(pz) {
  const [w, h] = pz.size(), [W, H] = fullSize, v = $("mm-view");
  if (v) { // 화면에 보이는 범위를 도면 안쪽으로 잘라 표시
    const x0 = Math.max(7, -pz.x / pz.k), y0 = Math.max(7, -pz.y / pz.k), x1 = Math.min(W - 7, (w - pz.x) / pz.k), y1 = Math.min(H - 7, (h - pz.y) / pz.k);
    for (const [a, n] of Object.entries({ x: x0, y: y0, width: Math.max(0, x1 - x0), height: Math.max(0, y1 - y0) })) v.setAttribute(a, n.toFixed(1));
  }
  const cw = W / GRID_COLS * pz.k, rh = H / GRID_ROWS * pz.k;
  [...$("ruler-x").children].forEach((s, i) => { s.style.left = `${pz.x + i * cw}px`; s.style.width = `${cw}px`; });
  [...$("ruler-y").children].forEach((s, i) => { s.style.top = `${pz.y - 18 + i * rh}px`; s.style.height = `${rh}px`; });
}

/* ================= 강조 계산 ================= */
function matchesFilter(uc, filter) {
  if (filter === "guest") return uc.actors.includes("guest");
  if (filter === "member") return uc.actors.includes("member");
  if (filter === "adminOnly") return uc.adminOnly;
  if (filter === "adminAll") return uc.actors.includes("admin") || uc.actors.includes("member");
  if (filter === "system") return uc.actors.includes("system");
  if (filter === "warn") return Boolean(uc.question);
  if (filter === "none" || filter === "done") return uc.state === filter;
  return true;
}
const matchesPart = (u, part) => !part || partOf(u).id === part;
const coreList = (filter = state.filter) => DATA.ucs.filter(u => matchesFilter(u, filter) && matchesPart(u, state.part));

/* 무엇을 강조할지 한곳에서 계산. null = 강조 없음
   core 주인공 · partners 관계 상대 · rels 강조할 관계선 · wires 액터선을 켤 유즈케이스 */
function computeFocus() {
  const { sel, part, hover, hoverActor } = state, plain = !sel && state.filter === "all" && !part;
  const filter = plain && hoverActor ? ACTOR_FILTER[hoverActor] : state.filter; // 액터에 커서를 올리면 그 액터로 거른 것처럼 보여 준다
  const ucId = sel?.kind === "uc" ? sel.id : plain ? hover : null;
  const F = (core, o = {}) => {
    const C = new Set(core);
    return { core: C, partners: new Set((o.partners || []).filter(id => !C.has(id))), rels: new Set(o.rels || []), actors: new Set(o.actors || []), exts: new Set(o.exts || []), wires: o.wires || [], relHot: Boolean(o.relHot), main: o.main || null };
  };
  if (ucId) {
    const u = ucById[ucId], rs = relsOf(ucId);
    return F([ucId], { main: ucId, partners: rs.flatMap(r => [r.from, r.to]), rels: rs.map(r => r.id), actors: u.actors, exts: u.externals, wires: [u], relHot: true });
  }
  if (sel?.kind === "rel") { const r = relById[sel.id]; return F([r.from, r.to], { rels: [r.id], relHot: true }); }
  if (sel?.kind === "ext") return F(DATA.ucs.filter(u => u.externals.includes(sel.id)).map(u => u.id), { exts: [sel.id] });
  if (sel?.kind === "port") return F(usesOfPort(sel.id).map(u => u.uc));
  if (filter === "all" && !part) return null;
  const list = coreList(filter), ids = new Set(list.map(u => u.id));
  // 파트 필터: 다른 파트 접점만 남김 / 액터 필터만: 양 끝이 모두 해당하는 관계
  const rs = part ? CONTACTS.filter(r => ids.has(r.from) || ids.has(r.to)) : DATA.relations.filter(r => ids.has(r.from) && ids.has(r.to));
  const allowed = FILTER_ACTORS[filter];
  return F(ids, {
    partners: part ? rs.flatMap(r => [r.from, r.to]) : [], rels: rs.map(r => r.id), relHot: Boolean(part),
    actors: list.flatMap(u => u.actors).filter(a => !allowed || allowed.includes(a)), exts: list.flatMap(u => u.externals), wires: list,
  });
}

function applyVisual() {
  const svg = document.querySelector("#full-svg-wrap svg");
  if (!svg) return;
  svg.querySelector("#full-rels-layer").style.display = state.showRels ? "" : "none";
  svg.querySelector("#full-ext-layer").style.display = state.showExt ? "" : "none";
  svg.classList.toggle("no-ports", !state.showPorts);
  const f = computeFocus(), on = f !== null, sel = state.sel, lit = id => !on || f.core.has(id) || f.partners.has(id);
  const each = (q, fn, root = svg) => root.querySelectorAll(q).forEach(n => fn(n, n.dataset));
  const mark = (n, hit, hot) => { n.classList.toggle("dimmed", on && !hit); n.classList.toggle("hot", on && Boolean(hit) && hot); };

  each(".uc-node", (n, d) => {
    mark(n, on && lit(d.uc), false);
    n.classList.toggle("selected", sel?.kind === "uc" && d.uc === sel.id);
    n.classList.toggle("linked", on && f.partners.has(d.uc));
  });
  each(".rel-group", (n, d) => mark(n, f?.rels.has(d.rel), Boolean(f?.relHot)));
  // 대상 영역/파트 안에 그 액터가 쓰는 유즈케이스가 있으면 켬 (관리자선은 관리자 전용만)
  const inTarget = (u, t) => u.domain === t || partOf(u).id === t;
  each(".assoc-line", (n, d) => {
    const hit = on && f.actors.has(d.actor) && f.wires.some(u => inTarget(u, d.target) && u.actors.includes(d.actor) && (d.actor !== "admin" || u.adminOnly));
    mark(n, hit, true);
    if (hit) n.parentNode.appendChild(n); // 강조된 선을 위로
  });
  each(".gen-group", n => mark(n, on && f.actors.has("admin") && f.actors.has("member"), true));
  each(".ext-link", (n, d) => mark(n, on && f.core.has(d.uc) && f.exts.has(d.ext), true));
  each(".actor-node[data-actor]", (n, d) => { mark(n, on && f.actors.has(d.actor), false); n.classList.toggle("selected", sel?.kind === "actor" && d.actor === sel.id); });
  each(".actor-node[data-ext]", (n, d) => { mark(n, on && f.exts.has(d.ext), false); n.classList.toggle("selected", sel?.kind === "ext" && d.ext === sel.id); });
  each(".note-node", n => mark(n, on && lit("UC-A06"), false));
  each(".port-tag", (n, d) => n.classList.toggle("hit", sel?.kind === "port" && d.port === sel.id));
  each(".port-row", (n, d) => n.classList.toggle("selected", sel?.kind === "port" && d.port === sel.id));
  const parts = on ? new Set([...f.core].map(id => partOf(ucById[id]).id).concat(sel?.kind === "port" ? PORTS[sel.id].part : [])) : null;
  each(".zone, .dom-hit", (n, d) => n.classList.toggle("off", on && !parts.has(d.part)));
  each("#full-nodes-layer > .port-row", (n, d) => n.classList.toggle("off", on && (sel?.kind === "port" ? d.port !== sel.id : !parts.has(PORTS[d.port].part))));
  each(".mm-uc", (n, d) => { n.classList.toggle("off", !lit(d.uc)); n.classList.toggle("sel", sel?.kind === "uc" && d.uc === sel.id); }, $("mm-svg"));
}

/* ================= 선택 상태 ================= */
/* 주소에는 지금 보이는 유즈케이스만 적는다 */
const syncHash = () => history.replaceState(null, "", state.tab === "full" && state.sel?.kind === "uc" ? `#${state.sel.id}` : location.pathname);
function commit(patch) {
  const { sel: was, part } = state, inside = $("inspector").contains(document.activeElement);
  Object.assign(state, { hover: null, hoverActor: null }, patch);
  syncControls(); renderInspector(); applyVisual(); if (state.part !== part) renderMatrixRows();
  const open = Boolean(state.sel);
  if ("sel" in patch) syncHash();
  if (open && !was && !savedView) savedView = { k: fullPZ.k, x: fullPZ.x, y: fullPZ.y, touched: fullPZ.touched };
  if (open && "sel" in patch) revealSelection();
  if (!open && was && savedView) { if (savedView.touched) fullPZ.to(savedView); else fullPZ.refit(); savedView = null; }
  if (inside) if (open) focusInspector(); else nodeOf(was).focus({ preventScroll: true }); // 닫으면 보던 도형으로 초점을 돌려준다
}
const focusInspector = () => $("inspector").querySelector(".insp-body").focus({ preventScroll: true });
/* 그림에서 고른 대상을 나타내는 도형. 관계선을 감췄으면 출발 유즈케이스 */
function nodeOf({ kind, id }) {
  if (kind === "rel" && !state.showRels) [kind, id] = ["uc", relById[id].from];
  const q = { uc: ".uc-node", rel: ".rel-group", port: ".port-row" }[kind] || ".actor-node";
  return $("full-svg-wrap").querySelector(kind === "part" ? `[data-part="${id}"] :is(.zone-band-hit, .owner-hit)` : `${q}[data-${kind}="${id}"]`);
}
const isSel = (kind, id) => state.sel?.kind === kind && state.sel.id === id;
/* 같은 대상을 다시 누르면 닫힘 */
function select(kind, id, patch = {}) {
  if (isSel(kind, id)) return clearSelection();
  if (kind === "part") patch = { part: id, filter: "all", ...patch };
  commit({ sel: { kind, id }, ...(state.sel?.kind === "actor" ? { filter: "all" } : {}), ...patch });
  if (keyed) focusInspector();
}
function selectActor(id) { select("actor", id, { filter: ACTOR_FILTER[id], part: null }); }
function clearSelection() { commit({ sel: null, filter: state.sel?.kind === "actor" ? "all" : state.filter }); }
function setPart(id) {
  const part = state.part === id ? null : id;
  commit({ part, sel: part && state.sel?.kind === "part" ? { kind: "part", id: part } : null, filter: state.sel?.kind === "actor" ? "all" : state.filter });
}
function setView(view) {
  if (state.view === view) return;
  const inside = $("inspector").contains(document.activeElement);
  state.view = view; state.hover = state.hoverActor = null; savedView = null;
  syncControls(); renderFullDiagram(); renderInspector(); if (inside) focusInspector();
  if (state.sel) { savedView = { touched: false }; revealSelection(); }
}
/* 인스펙터에 가려지지 않는 자리 */
function freeArea(pz) {
  const [w, h] = pz.size(), insp = $("inspector");
  if (pz !== fullPZ || !state.sel) return { w, h };
  return insp.offsetWidth > w * 0.75 ? { w, h: h - insp.offsetHeight - 8 } : { w: w - insp.offsetWidth - 12, h };
}
/* 키보드로 옮겨 간 도형을 보이는 자리로 옮긴다 */
function showFocused(node) {
  const { x, y, width: w, height: h } = (node.querySelector(".rel-pill") || node).getBBox(), pz = state.tab === "full" ? fullPZ : domainPZ;
  pz.reveal({ x, y, w, h }, freeArea(pz));
}
function revealSelection() {
  const { kind, id } = state.sel, boxes = [];
  if (kind === "uc") boxes.push(...[id, ...relsOf(id).flatMap(r => [r.from, r.to])].map(i => fullPos[i]));
  if (kind === "rel") boxes.push(fullPos[relById[id].from], fullPos[relById[id].to]);
  if (kind === "ext") boxes.push(...DATA.ucs.filter(u => u.externals.includes(id)).map(u => fullPos[u.id]));
  if (kind === "port") boxes.push(...usesOfPort(id).map(u => fullPos[u.uc]), fullBox[PORTS[id].home]);
  if (kind === "part") boxes.push(...(fullZone[id] ? [fullZone[id]] : PARTS[id].domains.map(d => fullBox[d])));
  if (kind === "actor") boxes.push(actorCol, ...DATA.ucs.filter(u => matchesFilter(u, state.filter)).map(u => fullPos[u.id]));
  const x = Math.min(...boxes.map(p => p.x)), y = Math.min(...boxes.map(p => p.y));
  const side = kind === "uc" || kind === "rel" ? 32 : 0; // 타원 바깥으로 돌아가는 관계선 여유
  const b = { x: x - side, y, w: Math.max(...boxes.map(p => p.r)) - x + side * 2, h: Math.max(...boxes.map(p => p.b)) - y };
  fullPZ.touched = true;
  fullPZ.reveal(b, freeArea(fullPZ));
}
function showInDiagram(kind, id) { switchTab("full"); state.sel = null; commit({ sel: { kind, id }, filter: "all", part: kind === "part" ? id : null }); if (keyed) focusInspector(); }
function openDomain(key, ucId) { state.activeDomain = key; switchTab("domain"); window.scrollTo(0, 0); if (ucId) flashSpec(ucId); }

/* ================= 명세 렌더링 (번호만 정렬) ================= */
function lineHtml(line) {
  if (!line.trim()) return `<div class="ln gap"></div>`;
  const http = s => esc(s).replace(/(^|[^\d])([245]\d\d)(?=를|을|로|으로|\s|:|$)/g, '$1<span class="http">$2</span>');
  const m = line.match(/^\s*(\d+[a-z]?(?:-\d+)*[.)]|\d+[a-z](?=\s)|-(?=\s))\s*(.*)$/);
  if (!m) return `<div class="ln plain">${http(line)}</div>`;
  return `<div class="ln${/^\d+-\d/.test(m[1]) ? " l3" : ""}"><span class="mk">${esc(m[1])}</span><span>${http(m[2])}</span></div>`;
}
const sectionsHtml = uc => Object.entries(uc.sections).map(([k, v]) =>
  `<section class="sec"><h4>${esc(k)}</h4><div class="lines">${v.split("\n").map(lineHtml).join("")}</div></section>`).join("");
const askBox = (q, known) => `<div class="ask"><strong>구현 전 확인 필요</strong><p>${esc(q)}</p>${known ? `<p class="known"><b>지금까지 확인한 것</b> ${esc(known)}</p>` : ""}</div>`;
const askHtml = uc => (uc.question ? askBox(uc.question, uc.known) : "")
  + DATA.questions.filter(q => q.ask && q.ucs.includes(uc.id)).map(q => askBox(q.ask, q.found)).join("")
  + DATA.answered.filter(a => a.ucs.includes(uc.id)).map(a => `<div class="ask" data-c="ok"><strong>저장소에서 답을 찾은 질문</strong><p>${esc(a.question)}</p><p class="known">${esc(a.answer)} ${srcHtml(a.src)}</p></div>`).join("");
const metaHtml = uc => `<dl class="meta">
  <dt>영역</dt><dd>${esc(domName(uc))} <span class="pkg">${uc.domain}</span></dd>
  <dt>액터</dt><dd>${esc(actorNames(uc))}</dd>
  ${uc.externals.length ? `<dt>외부 연동</dt><dd>${esc(extNames(uc))}</dd>` : ""}</dl>`;
const pt = p => `<span class="pt" data-part="${p.id}">P${p.no}</span>`;
const ownHtml = p => `<span class="own" data-part="${p.id}">${esc(partName(p))}</span>`;
const portCls = p => p.exists ? "" : " absent";
const portBtn = (id, short) => { const p = PORTS[id]; return `<button type="button" class="port-btn${portCls(p)}" data-port="${id}" title="${esc(p.name)}: ${p.exists ? "저장소에 있음" : "저장소에 아직 없음"}"${short ? ` aria-label="${esc(p.name)}"` : ""}>${HEX}${esc(short ? p.short : p.name)}</button>`; };
const stateHtml = s => `<span class="st" data-state="${s}">${STATE[s][0]}</span>`;

/* 저장소 파일 링크. 패키지 이름이면 Controller, Facade, Service로 푼다 */
const fileLink = (path, text) => `<a href="${esc(DATA.repo + path)}" target="_blank" rel="noopener">${esc(text)}</a>`;
const srcHtml = ([path, where]) => `<span class="srcs">${fileLink(path, path.split("/").pop())}${where ? `<span>${esc(where)}</span>` : ""}</span>`;
const codeFiles = uc => uc.code.flatMap(c => c.includes("/") ? [c]
  : ["adapter/in/web/%Controller.java", "application/service/%Facade.java", "application/service/%Service.java"].map(p => `${c}/${p.replace("%", DATA.packages[c].cls)}`));
const apiHtml = s => { const [addr, note] = s.split(" | "), [m, path] = addr.split(" "); return `<li><span class="mt" data-m="${m}">${m}</span><code>${esc(path)}</code>${note ? `<small>${esc(note)}</small>` : ""}</li>`; };
const webHtml = s => `<li><span class="mt">화면</span><code>${esc(s)}</code></li>`;
const diffHtml = d => `<div class="diff"><p><b>적힌 것</b> ${esc(d.said)}</p><p><b>저장소</b> ${esc(d.repo)} ${srcHtml(d.src)}</p></div>`;
function repoHtml(uc) {
  const errors = [...new Set(uc.code.flatMap(c => DATA.packages[c]?.errors || []))], files = codeFiles(uc);
  const row = (k, v) => v ? `<div class="rp"><span class="k">${k}</span><div>${v}</div></div>` : "";
  return `<section class="sec repo"><h4>저장소와 대조<span>${STATE[uc.state][1]}</span></h4>
    ${row("API", uc.api ? `<ul class="apis">${uc.api.map(apiHtml).join("")}</ul>` : uc.web ? "" : '<span class="in">부르는 주소가 없습니다.</span>')}
    ${row("화면이 부르는 주소", uc.web ? `<ul class="apis">${uc.web.map(webHtml).join("")}</ul><span class="in">API 명세에는 없습니다.</span>` : "")}
    ${row("코드", files.length ? `<ul class="files">${files.map(f => `<li>${fileLink(DATA.java + f, f.split("/").pop().replace(".java", ""))}<small>${esc(f.slice(0, f.lastIndexOf("/")))}</small></li>`).join("")}</ul>` : '<span class="in">맡은 코드가 아직 없습니다.</span>')}
    ${row("테이블", uc.tables.length ? `<span class="tables">${uc.tables.map(t => `<code>${t}</code>`).join("")}</span>` : "")}
    ${row("오류 코드", errors.length ? `<span class="tables">${errors.map(t => `<code>${t}</code>`).join("")}</span><span class="in">지금 있는 것만 적었습니다.</span>` : "")}
    ${row("알아 둘 점", uc.notes ? `<ul class="notes">${uc.notes.map(n => `<li>${esc(n)}</li>`).join("")}</ul>` : "")}
    ${row("다른 곳", uc.diffs ? uc.diffs.map(diffHtml).join("") : "")}</section>`;
}

/* 담당 표제란: 담당 파트, 구현 상태, Port, 도면 좌표 */
function titleBlock(uc, withCoord) {
  const p = partOf(uc), ports = usesOfUc(uc.id);
  return `<div class="tb">
    <div><span class="k">담당</span><span class="v">${pt(p)}${esc(p.name)}</span></div>
    <div><span class="k">구현 상태</span><span class="v">${stateHtml(uc.state)}</span></div>
    <div${withCoord ? "" : ' class="wide"'}><span class="k">Outbound Port</span><span class="v">${ports.length ? ports.map(u => portBtn(u.port)).join("") : "<small>없음</small>"}</span></div>
    ${withCoord ? `<div><span class="k">도면 좌표</span><span class="v mono">${coordOf(fullPos[uc.id])}</span></div>` : ""}
  </div>`;
}
const basisHtml = u => `<span class="basis" data-b="${u.basis}">${BASIS[u.basis]}</span> ${esc(u.src)}`;
function portsHtml(uc) {
  const uses = usesOfUc(uc.id);
  if (!uses.length) return "";
  return `<section class="sec"><h4>Outbound Port<span>${uses.length}</span></h4><div class="rel-list">${uses.map(u => {
    const p = PORTS[u.port], owner = PARTS[p.part];
    return `<button type="button" class="port-card${portCls(p)}" data-port="${p.id}"><span class="h"><span${p.exists ? ' class="mono"' : ""}>${esc(p.name)}</span><span class="have" data-have="${p.exists}">${p.exists ? "있음" : "아직 없음"}</span>${owner.id !== partOf(uc).id ? ownHtml(owner) : ""}</span>
      <span class="why"><b>${esc(u.how)}</b></span><span class="why">${basisHtml(u)}</span></button>`;
  }).join("")}</div></section>`;
}
function relationsHtml(uc) {
  const rels = relsOf(uc.id);
  if (!rels.length) return "";
  return `<section class="sec"><h4>연관 유즈케이스<span>${rels.length}</span></h4><div class="rel-list">${rels.map(r => {
    const out = r.from === uc.id, o = ucById[out ? r.to : r.from], no = contactNo[r.id];
    return `<button type="button" class="rel-chip${no ? " contact" : ""}" data-jump="${o.id}" data-rel-type="${r.type}">
      <span class="h">${no ? `<span class="bn" title="파트 간 접점 ${no}">${no}</span>` : ""}<span class="stereo">«${r.type}»</span><span>${out ? "→" : "←"} <span class="mono">${esc(codeOf(o))}</span> ${esc(o.title)}</span>${no ? ownHtml(partOf(o)) : o.domain !== uc.domain ? `<span class="in">${esc(domName(o))}</span>` : ""}</span>
      <span class="why"><b>${esc(roleOf(r))}</b></span><span class="why">${esc(r.evidence)}</span></button>`;
  }).join("")}</div></section>`;
}
const ucItem = (u, tail = "") => `<button type="button" class="uc-item" data-jump="${u.id}" data-part="${partOf(u).id}"><span class="mono">${esc(codeOf(u))}</span><span>${esc(u.title)}${tail}</span>${u.question ? `<span class="q">확인 필요</span>` : ""}</button>`;
const ucListHtml = list => DATA.domains.map(d => {
  const items = list.filter(u => u.domain === d.key);
  return items.length ? `<section class="sec"><h4>${esc(d.name)}<span>${items.length}</span></h4><div class="uc-list">${items.map(u => ucItem(u)).join("")}</div></section>` : "";
}).join("");

const ICON = {
  close: '<svg viewBox="0 0 24 24" aria-hidden="true"><path d="M6 6l12 12M18 6L6 18"/></svg>',
  prev: '<svg viewBox="0 0 24 24" aria-hidden="true"><path d="M15 5l-7 7 7 7"/></svg>',
  next: '<svg viewBox="0 0 24 24" aria-hidden="true"><path d="M9 5l7 7-7 7"/></svg>',
};

/* 종류별 인스펙터: [머리글, 본문, 이동 단추] */
const INSPECT = {
  uc(id) {
    const uc = ucById[id], i = DATA.ucs.indexOf(uc), last = DATA.ucs.length - 1;
    return [`<span class="code" data-part="${partOf(uc).id}">${esc(codeOf(uc))}</span><span class="num">${i + 1} / ${DATA.ucs.length}</span>`,
      `<h2 class="insp-title">${esc(uc.title)}</h2>${titleBlock(uc, true)}${metaHtml(uc)}${askHtml(uc)}${repoHtml(uc)}${relationsHtml(uc)}${portsHtml(uc)}${sectionsHtml(uc)}`,
      `<button class="btn icon" type="button" data-step="-1" aria-label="이전 유즈케이스" title="이전" ${i === 0 ? "disabled" : ""}>${ICON.prev}</button>
       <button class="btn icon" type="button" data-step="1" aria-label="다음 유즈케이스" title="다음" ${i === last ? "disabled" : ""}>${ICON.next}</button>`];
  },
  actor(id) {
    const a = PRIMARY_ACTORS[id], list = DATA.ucs.filter(u => matchesFilter(u, ACTOR_FILTER[id])), cnt = f => DATA.ucs.filter(u => matchesFilter(u, f)).length;
    const lead = {
      guest: "로그인하지 않은 사용자입니다.", member: "로그인한 사용자입니다. 관리자도 이 기능을 모두 쓸 수 있습니다.",
      admin: `아래는 관리자만 쓰는 기능입니다. 회원 기능 ${cnt("member")}개를 상속하므로 모두 ${cnt("adminAll")}개를 쓸 수 있습니다.`,
      system: "제목만 있는 항목입니다. 상세 흐름은 구현 전에 합의가 필요합니다.",
    }[id];
    return ["액터", `<h2 class="insp-title">${esc(a.name)}</h2><dl class="meta"><dt>구분</dt><dd>${esc(a.sub)}</dd><dt>유즈케이스</dt><dd>${list.length}개</dd></dl><p class="lead">${lead}</p>${ucListHtml(list)}`];
  },
  ext(id) {
    const x = EXTERNALS[id], list = DATA.ucs.filter(u => u.externals.includes(id));
    return ["외부 시스템", `<h2 class="insp-title">${esc(x.name)}</h2><dl class="meta"><dt>구분</dt><dd>${esc(x.sub)}</dd><dt>유즈케이스</dt><dd>${list.length}개</dd></dl><p class="lead">${esc(x.repo)}</p>${ucListHtml(list)}`];
  },
  port(id) {
    const p = PORTS[id], o = PARTS[p.part], uses = usesOfPort(id);
    return [`${HEX.replace("<svg", '<svg class="hx"')}Outbound Port`, `<h2 class="insp-title${p.exists ? " mono" : ""}">${esc(p.name)}</h2><p class="lead">${esc(p.role)}</p>
      <div class="tb">
        <div><span class="k">담당</span><span class="v">${pt(o)}${esc(o.name)}</span></div>
        <div><span class="k">저장소</span><span class="v"><span class="have" data-have="${p.exists}">${p.exists ? "있음" : "아직 없음"}</span></span></div>
        <div class="wide"><span class="k">${p.exists ? "위치" : "둘 곳"}</span><span class="v mono">${esc(p.where)}</span></div>
        <div class="wide"><span class="k">지금 상태</span><span class="v soft">${esc(p.now)}</span></div>
        ${p.files ? `<div class="wide"><span class="k">코드</span><span class="v">${p.files.map(f => fileLink(DATA.java + f, f.split("/").pop().replace(".java", ""))).join("")}</span></div>` : ""}
      </div>
      <section class="sec"><h4>쓰는 유즈케이스<span>${uses.length}</span></h4><div class="uc-list">${uses.map(u => ucItem(ucById[u.uc], `<span class="why"><b>${esc(u.how)}</b></span><span class="why">${basisHtml(u)}</span>`)).join("")}</div></section>`];
  },
  rel(id) {
    const r = relById[id], no = contactNo[id], a = ucById[r.from], b = ucById[r.to], [how, why] = commOf(r);
    const end = (k, u) => `<div><span class="k">${k}</span><span class="v">${ownHtml(partOf(u))}</span><button type="button" class="link" data-jump="${u.id}"><span class="mono">${esc(codeOf(u))}</span> ${esc(u.title)}</button></div>`;
    return [no ? `<span class="bn" data-rel-type="${r.type}">${no}</span>파트 간 접점 ${no} / ${CONTACTS.length}` : "파트 안 관계", `<h2 class="insp-title">${esc(r.label)}</h2>
      <div class="tb">${end("출발", a)}${end("도착", b)}
        <div${no ? "" : ' class="wide"'}><span class="k">관계</span><span class="v" data-rel-type="${r.type}"><span class="stereo">«${r.type}»</span><small>${esc(r.type === "extend" ? "조건부 확장" : r.when || "필수 포함")}</small></span></div>
        ${no ? `<div><span class="k">통신 방식</span><span class="v">${how}</span></div>` : ""}</div>
      <section class="sec"><h4>근거</h4><p>${esc(r.evidence)}</p></section>
      ${no ? `<section class="sec"><h4>부르는 방법</h4><p>${why}</p></section>` : ""}`];
  },
  part(id) {
    const p = PARTS[id], list = ucsOfPart(id), ports = portsOfPart(id);
    return [`${pt(p)}담당 파트`, `<h2 class="insp-title">${esc(partName(p))}</h2><p class="lead">${esc(p.scope)}</p>
      <div class="tb">
        <div><span class="k">패키지</span><span class="v mono">${p.domains.join(", ")}</span></div>
        <div><span class="k">구현 상태</span><span class="v">구현 ${countState(list, "done")} / ${list.length}<small>미완성 ${countState(list, "frame")}, 코드 없음 ${countState(list, "none")}</small></span></div>
        ${p.common ? `<div class="wide"><span class="k">함께 쓰는 코드</span><span class="v mono">${esc(p.common)}</span></div>` : ""}
        <div class="wide"><span class="k">Outbound Port</span><span class="v">${ports.length ? ports.map(x => portBtn(x.id)).join("") : "<small>없음</small>"}</span></div>
        <div class="wide"><span class="k">테이블</span><span class="tables">${p.tables.map(t => `<code>${t}</code>`).join("")}</span></div>
      </div>
      <section class="sec"><h4>다른 파트와의 접점<span>${contactsOf(id).length}</span></h4><div class="rel-list">${contactsOf(id).map(r => {
        const a = ucById[r.from], b = ucById[r.to], other = partOf(a).id === id ? partOf(b) : partOf(a);
        return `<button type="button" class="rel-chip contact" data-rel="${r.id}" data-rel-type="${r.type}"><span class="h"><span class="bn">${contactNo[r.id]}</span>${esc(roleOf(r))}${ownHtml(other)}</span><span class="why"><span class="mono">${esc(shortCode(a))} → ${esc(shortCode(b))}</span> ${commOf(r)[0]}</span></button>`;
      }).join("")}</div></section>${ucListHtml(list)}`];
  },
};
function renderInspector() {
  const box = $("inspector");
  box.classList.toggle("closed", !state.sel);
  if (!state.sel) return;
  const { kind, id } = state.sel, [head, body, nav = ""] = INSPECT[kind](id);
  box.innerHTML = `<div class="insp-bar"><span class="where">${head}</span>${nav}<button class="btn icon" type="button" id="insp-clear" aria-label="선택 해제" title="선택 해제 (Esc)">${ICON.close}</button></div><div class="insp-body" tabindex="0">${body}</div>`;
}

/* ================= TAB 2: 영역별 확대 ================= */
let domainSize = null;
function sizeDomainStage() {
  if (!domainSize || state.tab !== "domain") return;
  const [W, H] = domainSize, stage = $("domain-stage"), k = Math.max(DOMAIN_MIN_FIT, Math.min(1.1, stage.clientWidth / W));
  stage.style.height = `${Math.round(Math.max(280, Math.min(780, H * k + 20)))}px`;
}
function renderDomainPills() {
  const wrap = $("domain-pills");
  wrap.innerHTML = Object.values(PARTS).map(p => `<div class="nav-part" data-part="${p.id}"><h3>${pt(p)}${esc(p.name)}<span class="num">${ucsOfPart(p.id).length}개</span></h3><div>${p.domains.map(k => {
    const d = domByKey[k], active = k === state.activeDomain;
    return `<button type="button" class="dom-btn${active ? " active" : ""}" data-dom="${k}" aria-pressed="${active}"><span class="row">${DOM_LETTER[k]}<i>${DATA.ucs.filter(u => u.domain === k).length}</i></span><span class="nm">${esc(d.name)}</span></button>`;
  }).join("")}</div></div>`).join("");
}

function renderDomainView() {
  const dom = domByKey[state.activeDomain], items = DATA.ucs.filter(u => u.domain === dom.key), inDom = id => ucById[id].domain === dom.key;
  const part = PARTS[partOfDom[dom.key]];
  const usedActors = ["guest", "member", "admin", "system"].filter(a => items.some(u => u.actors.includes(a)));
  const rels = DATA.relations.filter(r => inDom(r.from) || inDom(r.to));
  const ghosts = [...new Set(rels.flatMap(r => [r.from, r.to]).filter(id => !inDom(id)))];
  const usedExts = [...new Set(items.flatMap(u => u.externals))];
  const domPorts = Object.values(PORTS).filter(p => items.some(u => usesOfUc(u.id).some(x => x.port === p.id)) || p.home === dom.key);

  $("domain-title").innerHTML = `${esc(dom.name)} ${items.length}개 <span class="pkg">${dom.key}</span>`;
  $("domain-desc").textContent = dom.desc;
  $("domain-owner").innerHTML = `${domPorts.map(p => portBtn(p.id)).join("")}<span class="who">${pt(part)} ${esc(part.name)}</span>`;

  const OW = 330, OH = 56, OX = 252, SX = 212, SW = 560, RX = 1010, W = 1140;
  const n = items.length;
  const contentH = Math.max(n * (OH + 20) - 20 + 84, usedActors.length * 128 + 16, (usedExts.length + ghosts.length) * 84 + 24, 250);
  const SY = 12, H = contentH + 24;
  const GAP = Math.min(52, (contentH - 84 - n * OH) / (n - 1));
  const pos = {}, y0 = SY + 56 + (contentH - 84 - (n * (OH + GAP) - GAP)) / 2;
  items.forEach((u, i) => { const y = y0 + i * (OH + GAP); pos[u.id] = { x: OX, y, w: OW, h: OH, r: OX + OW, cy: y + OH / 2, i }; });

  const svg = el("svg", { class: "d", role: "group", "aria-label": `${dom.name} 유즈케이스 다이어그램`, "data-part": part.id });
  addDefs(svg, "z");
  const world = el("g", {}, svg);
  el("rect", { class: "dom-box", x: SX, y: SY, width: SW, height: contentH, rx: 14 }, world);
  el("path", { class: "bracket", d: brackets(SX, SY, SW, contentH, 24, 14) }, world);
  el("text", { class: "sys-title", x: SX + 22, y: SY + 33 }, world, `«subsystem» ${dom.name}`);
  el("text", { class: "owner", x: SX + SW - 20, y: SY + 32, style: "font-size:14px" }, world, partName(part));
  const lines = el("g", {}, world), relLayer = el("g", {}, world), shapes = el("g", {}, world);

  /* 액터: 연결된 유즈케이스의 평균 높이에 배치하고 겹치면 밀어냄 */
  const spread = (list, size) => {
    list.sort((a, b) => a.want - b.want);
    let prev = -Infinity;
    for (const it of list) { it.y = Math.max(it.want, prev + size, SY + size / 2); prev = it.y; }
    let next = SY + contentH - size / 2 + size;
    for (const it of [...list].reverse()) { it.y = Math.min(it.y, next - size); next = it.y; }
  };
  const avg = a => a.reduce((s, v) => s + v, 0) / a.length;
  const linkedTo = a => items.filter(u => u.actors.includes(a) && !(a === "admin" && u.actors.includes("member")));
  const acts = usedActors.map(a => ({ a, want: linkedTo(a).length ? avg(linkedTo(a).map(u => pos[u.id].cy)) : SY + contentH * 0.8 }));
  spread(acts, 126);
  const AX = 76, ay = Object.fromEntries(acts.map(o => [o.a, o.y - 18]));
  for (const { a } of acts) for (const u of linkedTo(a)) {
    const p = pos[u.id], x1 = AX + 24, mx = (x1 + p.x) / 2;
    el("path", { class: "assoc", "data-uc": u.id, d: `M ${x1} ${ay[a]} C ${mx} ${ay[a]} ${mx} ${p.cy} ${p.x} ${p.cy}` }, lines);
  }
  if (ay.admin !== undefined && ay.member !== undefined) {
    const up = ay.admin > ay.member;
    el("path", { class: "gen-line", d: up ? `M ${AX} ${ay.admin - 25} V ${ay.member + 67}` : `M ${AX} ${ay.admin + 64} V ${ay.member - 26}`, "marker-end": "url(#z-gen)" }, lines);
  }
  for (const { a } of acts) drawActor(shapes, AX, ay[a], PRIMARY_ACTORS[a], id => { switchTab("full"); state.sel = null; selectActor(id); });

  /* 오른쪽: 외부 시스템 + 다른 영역 유즈케이스 */
  const right = [
    ...usedExts.map(k => ({ k, ids: items.filter(u => u.externals.includes(k)).map(u => u.id) })),
    ...ghosts.map(id => ({ id, ids: rels.filter(r => r.from === id || r.to === id).map(r => r.from === id ? r.to : r.from) })),
  ].map(o => ({ ...o, want: avg(o.ids.map(i => pos[i].cy)) }));
  spread(right, 80);
  for (const o of right) {
    if (o.k) {
      for (const id of o.ids) {
        const p = pos[id], x2 = RX - 95, mx = (p.r + x2) / 2 + 40;
        el("path", { class: "ext-line", "data-uc": id, d: `M ${p.r} ${p.cy} C ${mx} ${p.cy} ${mx} ${o.y} ${x2} ${o.y}` }, lines);
      }
      drawExternal(shapes, RX, o.y, EXTERNALS[o.k], 190, id => showInDiagram("ext", id));
    } else {
      const u = ucById[o.id], op = partOf(u), w = 226, h = 52;
      pos[o.id] = { x: RX - w / 2, r: RX + w / 2, cy: o.y };
      const g = el("g", { class: "ghost-node", "data-part": op.id }, shapes);
      el("rect", { class: "ghost-oval", x: RX - w / 2, y: o.y - h / 2, width: w, height: h, rx: h / 2 }, g);
      const t = el("text", { x: RX, y: o.y - 6, "text-anchor": "middle", "font-size": 12, "font-weight": 700, style: "fill:var(--c)" }, g, `${shortCode(u)}, ${partName(op)}`);
      t.setAttribute("data-max", w - 30);
      el("text", { class: "uc-t", x: RX, y: o.y + 13, "text-anchor": "middle", "font-size": 13.5, "data-max": w - 36 }, g, u.shortLines.join(" "));
      el("title", {}, g, `${u.id} ${u.title}: ${domName(u)} 영역으로 이동`);
      activate(g, `${u.id} ${u.title}, ${domName(u)} 영역으로 이동`, () => openDomain(u.domain, u.id));
    }
  }

  /* 관계선: 영역 안은 오른쪽 여백의 호, 영역 밖은 완만한 곡선 */
  const spanOf = r => inDom(r.from) && inDom(r.to) ? Math.abs(pos[r.from].i - pos[r.to].i) : Infinity;
  const placed = [], free = q => placed.every(o => Math.abs(o[0] - q[0]) > 84 || Math.abs(o[1] - q[1]) > 21);
  const edge = (p, dy) => p.r - (p.h / 2 - Math.sqrt((p.h / 2) ** 2 - dy * dy)); // 타원 오른쪽 둥근 면 위의 x
  // 영역 밖으로 나가는 곡선을 미리 계산해, 라벨이 다른 선 위에 놓이지 않게 함
  const curve = r => {
    const out = inDom(r.from), a = pos[out ? r.from : r.to], g = pos[out ? r.to : r.from], mx = (a.r + g.x) / 2 + 30;
    const A = [a.r, a.cy], B = [mx, a.cy], C = [mx, g.cy], Z = [g.x, g.cy];
    return { out, A, B, C, Z, at: s => [0, 1].map(i => (1 - s) ** 3 * A[i] + 3 * (1 - s) ** 2 * s * B[i] + 3 * (1 - s) * s * s * C[i] + s ** 3 * Z[i]) };
  };
  const curves = Object.fromEntries(rels.filter(r => !(inDom(r.from) && inDom(r.to))).map(r => [r.id, curve(r)]));
  const clear = (q, id) => Object.entries(curves).every(([k, c]) => k === id || Array.from({ length: 41 }, (_, i) => c.at(i / 40)).every(o => Math.abs(o[0] - q[0]) > 43 || Math.abs(o[1] - q[1]) > 12));
  let longArcs = 0;
  for (const r of [...rels].sort((a, b) => spanOf(a) - spanOf(b))) {
    const f = pos[r.from], t = pos[r.to];
    let d, label;
    if (inDom(r.from) && inDom(r.to)) {
      const span = Math.abs(f.i - t.i), b = span === 1 ? 48 : span === 2 ? 76 : 120 + 42 * longArcs++, dir = Math.sign(t.cy - f.cy);
      const y1 = f.cy + dir * 5, y2 = t.cy - dir * 15, x1 = edge(f, 5), x2 = edge(t, 15) + 1;
      d = `M ${x1} ${y1} C ${x1 + b * 1.34} ${y1} ${x2 + b * 1.34} ${y2} ${x2} ${y2}`;
      label = [x1 + b, (y1 + y2) / 2];
    } else {
      const { out, A, B, C, Z, at } = curves[r.id], spots = [0.62, 0.7, 0.54, 0.78, 0.46, 0.84, 0.38, 0.3].map(at);
      d = out ? `M ${A} C ${B} ${C} ${Z}` : `M ${Z} C ${C} ${B} ${A}`;
      label = spots.find(q => free(q) && clear(q, r.id)) || spots.find(free) || spots[0];
    }
    placed.push(label);
    drawRelation(relLayer, "z", r, d, label, null, id => showInDiagram("rel", id));
  }

  for (const u of items) {
    const g = drawUseCase(shapes, u, pos[u.id], 1.18, flashSpec);
    const hi = on => {
      const ids = new Set([u.id, ...relsOf(u.id).flatMap(r => [r.from, r.to])]);
      svg.querySelectorAll(".uc-node").forEach(n => n.classList.toggle("dimmed", on && !ids.has(n.dataset.uc)));
      svg.querySelectorAll(".rel-group").forEach(n => { const h = n.dataset.from === u.id || n.dataset.to === u.id; n.classList.toggle("hot", on && h); n.classList.toggle("dimmed", on && !h); });
      svg.querySelectorAll("path[data-uc]").forEach(n => { n.style.opacity = on && n.dataset.uc !== u.id ? 0.15 : ""; n.style.strokeWidth = on && n.dataset.uc === u.id ? 2.6 : ""; });
    };
    g.addEventListener("pointerenter", e => { if (e.pointerType === "mouse") hi(true); });
    g.addEventListener("pointerleave", () => hi(false));
  }

  domainSize = [W, H];
  sizeDomainStage();
  domainPZ.mount(svg, world, W, H);
  fitText(svg);

  $("domain-cards-wrap").innerHTML = `<h2>상세 명세</h2><p>코드는 <span class="mono">${DATA.java}</span> 아래에 있습니다.</p>` + items.map(u => `
    <article class="spec" id="spec-${u.id}" data-part="${part.id}">
      <div><span class="code">${esc(codeOf(u))}</span><h3>${esc(u.title)}</h3>${titleBlock(u, false)}${metaHtml(u)}${askHtml(u)}
        <div class="spec-acts"><button type="button" class="btn" data-show="${u.id}">전체 UML에서 보기</button></div></div>
      <div class="spec-main"><div class="spec-secs">${sectionsHtml(u)}</div>${repoHtml(u)}</div>
    </article>`).join("") + extraHtml(dom.key);
}
/* 저장소에는 있지만 유즈케이스가 없는 기능 */
function extraHtml(key) {
  const list = DATA.extra.filter(x => x.domain === key);
  return list.length ? `<h2>유즈케이스에 없는 기능</h2><p>저장소에는 있지만 유즈케이스로 정리하지 않은 것입니다.</p><ul class="extras">${list.map(x => `<li><b>${esc(x.name)}</b>${extraAddr(x)}<p>${esc(x.found)} ${srcHtml([x.src])}</p></li>`).join("")}</ul>` : "";
}
/* 그 자리로 스크롤한다. 키보드로 눌렀으면 초점도 옮겨 거기서부터 이어서 볼 수 있게 한다 */
function goTo(node) {
  if (keyed) { node.tabIndex = -1; node.focus({ preventScroll: true }); }
  node.scrollIntoView({ behavior: reduceMotion() ? "auto" : "smooth", block: "start" });
}
function flashSpec(id) {
  const card = $(`spec-${id}`);
  goTo(card);
  card.classList.add("flash");
  setTimeout(() => card.classList.remove("flash"), 1800);
}

/* ================= TAB 3: 관계, 확인 필요, 전체 유즈케이스 ================= */
function renderMatrix() {
  const diffs = DATA.ucs.flatMap(u => (u.diffs || []).map(d => ({ u, d })));
  const counts = { questions: DATA.questions.length, compare: DATA.missing.length + DATA.extra.length + diffs.length, contacts: CONTACTS.length, ports: Object.keys(PORTS).length, rels: DATA.relations.length + 2, matrix: DATA.ucs.length };
  $("jump").innerHTML = [["questions", "확인 필요"], ["compare", "저장소와 대조"], ["contacts", "파트 간 접점"], ["ports", "Outbound Port"], ["rels", "관계 전체"], ["matrix", "전체 유즈케이스"]]
    .map(([k, t]) => `<button type="button" class="pill-btn" data-goto="b-${k}">${t} <b>${counts[k]}</b></button>`).join("");
  document.querySelectorAll("[data-count]").forEach(n => { n.textContent = counts[n.dataset.count]; });

  const refs = ids => ids.map(id => `<span><span class="ref">${esc(codeOf(ucById[id]))}</span> <button type="button" class="link" data-show="${id}">${esc(ucById[id].title)}</button> ${ownHtml(partOf(ucById[id]))}</span>`).join("");
  $("questions-tbody").innerHTML = DATA.questions.map(({ ucs, known = [ucs[0]], ask, found }) => `
    <li><div class="refs">${refs(ucs)}</div><div><p>${esc(ask || ucById[ucs[0]].question)}</p>${(ask ? [found] : known.map(id => ucById[id].known)).filter(Boolean).map(t => `<p class="known"><b>지금까지 확인한 것</b> ${esc(t)}</p>`).join("")}</div></li>`).join("");
  $("answered-tbody").innerHTML = DATA.answered.map(a => `
    <li data-c="ok"><div class="refs">${refs(a.ucs)}</div><div><p>${esc(a.question)}</p><p class="known">${esc(a.answer)} ${srcHtml(a.src)}</p></div></li>`).join("");

  const ref = id => `<button type="button" class="link" data-show="${id}"><span class="mono">${esc(codeOf(ucById[id]))}</span> ${esc(ucById[id].title)}</button><span class="in">${esc(domName(ucById[id]))}, ${ownHtml(partOf(ucById[id]))}</span>`;
  $("missing-tbody").innerHTML = DATA.missing.map(m => `<tr><td>${ref(m.uc)}</td><td>${esc(m.text)}</td><td>${srcHtml(m.src)}</td></tr>`).join("");
  $("extra-tbody").innerHTML = DATA.extra.map(x => `<tr><td><b>${esc(x.name)}</b><span class="in">${esc(domByKey[x.domain].name)}, ${ownHtml(PARTS[partOfDom[x.domain]])}</span></td><td>${extraAddr(x)}${esc(x.found)}</td><td>${srcHtml([x.src])}</td></tr>`).join("");
  $("diff-tbody").innerHTML = diffs.map(({ u, d }) => `<tr><td>${ref(u.id)}</td><td>${esc(d.said)}</td><td>${esc(d.repo)}</td><td>${srcHtml(d.src)}</td></tr>`).join("");

  const whenHtml = r => r.when ? `<span class="in">${esc(r.when)}</span>` : "";
  $("contacts-tbody").innerHTML = CONTACTS.map(r => `
      <tr data-rel-type="${r.type}"><td><button type="button" class="bn" data-show-rel="${r.id}" aria-label="접점 ${contactNo[r.id]} 다이어그램에서 보기">${contactNo[r.id]}</button></td><td><span class="stereo">«${r.type}»</span></td><td>${ref(r.from)}</td><td>${ref(r.to)}</td><td><b>${esc(r.label)}</b>${whenHtml(r)}</td><td><b>${commOf(r)[0]}</b><span class="in">${commOf(r)[1]}</span></td></tr>`).join("");
  $("ports-tbody").innerHTML = Object.values(PORTS).map(p => `
      <tr><td>${portBtn(p.id)}<span class="in mono">${esc(p.where)}</span></td><td>${ownHtml(PARTS[p.part])}</td><td><span class="have" data-have="${p.exists}">${p.exists ? "있음" : "아직 없음"}</span><span class="in">${esc(p.now)}</span></td><td>${esc(p.role)}</td>
      <td>${usesOfPort(p.id).map(u => `<span class="use" title="${esc(`${u.how} (${BASIS[u.basis]}: ${u.src})`)}"><button type="button" class="link mono" data-show="${u.uc}">${esc(shortCode(ucById[u.uc]))}</button>${u.basis === "infer" ? ' <span class="basis" data-b="infer">추정</span>' : ""}</span>`).join("")}</td></tr>`).join("");

  const both = DATA.ucs.filter(u => u.actors.includes("admin") && u.actors.includes("member")).length;
  const extraRels = [
    { type: "일반화", from: "관리자", to: "회원", label: "권한 상속", evidence: `액터에 회원과 관리자가 함께 적힌 것이 ${both}개입니다. 관리자는 회원 기능을 모두 쓸 수 있습니다.` },
    { type: "공통 include", from: "인증이 필요한 모든 유즈케이스", to: "UC-A06 API 호출", label: "1단계 세션, JWT 검증", evidence: "UC-A06 비고: ‘모든 API 호출 시 1단계 검증 과정’" },
  ];
  const n = t => DATA.relations.filter(r => r.type === t).length;
  $("rels-sum").textContent = `일반화 1개, 공통 1단계 1개, «include» ${n("include")}개, «extend» ${n("extend")}개입니다. «include» 가운데 ${DATA.relations.filter(r => r.when).length}개는 역할에 적은 조건이 맞을 때만 실행합니다. 알림은 이벤트로 이어지므로 알림 전송(UC-N03)이 다른 유즈케이스를 확장하는 방향으로 그렸습니다.`;
  $("rels-tbody").innerHTML = extraRels.map(r => `
      <tr><td><span class="stereo">${esc(r.type)}</span></td><td>${esc(r.from)}</td><td>${esc(r.to)}</td><td><b>${esc(r.label)}</b></td><td>${esc(r.evidence)}</td></tr>`).join("")
    + DATA.relations.map(r => `
      <tr data-rel-type="${r.type}"><td><span class="stereo">«${r.type}»</span></td><td>${ref(r.from)}</td><td>${ref(r.to)}</td><td><b>${esc(r.label)}</b>${whenHtml(r)}</td><td>${esc(r.evidence)}</td></tr>`).join("");

  const only = DATA.ucs.filter(u => u.titleOnly).length;
  $("coverage").textContent = `명세가 있는 ${DATA.ucs.length - only}개와 제목만 있는 ${only}개를 더해 ${DATA.ucs.length}개입니다. 행을 누르면 다이어그램에서 열립니다.`;
  renderMatrixRows();
}
const extraAddr = x => x.api || x.web ? `<ul class="apis">${(x.api || []).map(apiHtml).join("")}${(x.web || []).map(webHtml).join("")}</ul>` : "";
function renderMatrixRows() {
  const q = $("matrix-search").value, kw = q.trim().toLowerCase();
  const rows = DATA.ucs.filter(u => {
    const p = partOf(u);
    return matchesPart(u, state.part) && (!kw || `${u.id} ${codeOf(u)} ${u.domain} ${domName(u)} ${u.title} ${actorNames(u)} ${u.externals.join(" ")} ${extNames(u)} ${p.name} 파트${p.no} p${p.no} ${usesOfUc(u.id).map(x => `${PORTS[x.port].name} ${PORTS[x.port].short}`).join(" ")} ${(u.api || []).concat(u.web || []).join(" ")} ${u.tables.join(" ")} ${STATE[u.state][0]}`.toLowerCase().includes(kw));
  });
  $("matrix-count").textContent = `${rows.length} / ${DATA.ucs.length}개`;
  $("matrix-tbody").innerHTML = rows.map(u => `
    <tr data-show="${u.id}" data-part="${partOf(u).id}">
      <td class="num">${DATA.ucs.indexOf(u) + 1}</td>
      <td class="mono id">${u.noId ? "-" : esc(u.id)}</td>
      <td><span class="pt" title="${esc(partName(partOf(u)))}">P${partOf(u).no}</span></td>
      <td class="nw">${esc(domName(u))}</td>
      <td><button type="button" class="link nm" data-show="${u.id}">${esc(u.title)}</button></td>
      ${["guest", "member", "admin", "system"].map(a => `<td class="ac">${u.actors.includes(a) ? `<span class="yes" role="img" aria-label="${PRIMARY_ACTORS[a].name}"></span>` : '<span class="no" aria-hidden="true">·</span>'}</td>`).join("")}
      <td class="api">${u.api || u.web ? `<ul class="apis">${(u.api || []).map(s => apiHtml(s.split(" | ")[0])).join("")}${(u.web || []).map(webHtml).join("")}</ul>` : "-"}</td>
      <td>${u.externals.length ? esc(extNames(u)) : "-"}</td>
      <td>${usesOfUc(u.id).map(x => portBtn(x.port, true)).join("") || "-"}</td>
      <td class="nw">${stateHtml(u.state)}</td>
      <td class="nw">${u.question ? '<span class="st" data-c="warn">확인 필요</span>' : u.titleOnly ? "제목만 있음" : "-"}</td>
    </tr>`).join("") || `<tr class="empty"><td colspan="14" class="none">${kw ? `‘${esc(q.trim())}’에 맞는 유즈케이스가 없습니다.` : "맞는 유즈케이스가 없습니다."} ${state.part ? `${partName(PARTS[state.part])} 파트에서만 찾고 있습니다. 파트 필터를 ‘전체’로 바꿔 보세요.` : "ID(예: P08)나 파트 이름으로 다시 찾아보세요."}</td></tr>`;
}

/* ================= 이벤트 ================= */
function syncControls() {
  const toggle = (b, on) => { b.classList.toggle("active", on); b.setAttribute("aria-pressed", on); };
  document.querySelectorAll("#actor-filters button").forEach(b => {
    toggle(b, b.dataset.filter === state.filter);
    b.querySelector("b").textContent = DATA.ucs.filter(u => matchesFilter(u, b.dataset.filter) && matchesPart(u, state.part)).length; // 파트 필터 안에서의 개수
  });
  document.querySelectorAll("[data-part-filter]").forEach(b => toggle(b, (b.dataset.partFilter || null) === state.part));
  document.querySelectorAll("#view-switch button").forEach(b => toggle(b, b.dataset.view === state.view));
  const n = coreList().length, part = PARTS[state.part];
  const hot = CONTACTS.filter(r => coreList().some(u => u.id === r.from || u.id === r.to)).length;
  $("readout").innerHTML = state.filter === "all" && !part ? `유즈케이스 ${DATA.ucs.length}, 접점 ${CONTACTS.length}, Port ${Object.keys(PORTS).length}`
    : n ? `강조 ${n} / ${DATA.ucs.length}${part ? `, 접점 ${hot}<button type="button" class="btn sm" data-card="${part.id}">P${part.no} 카드</button>` : ""}`
    : '<span class="zero">맞는 유즈케이스가 없습니다</span><button type="button" class="btn sm" data-card="">필터 해제</button>';
  // 접어 둔 필터가 걸려 있으면 단추에 이름을 보여 준다
  const more = $("more-btn"), name = FILTERS.find(([k]) => k === state.filter)[1]; more.textContent = state.filter === "all" ? "필터" : `필터: ${name}`; more.classList.toggle("on", state.filter !== "all");
}
function switchTab(tab) {
  state.tab = tab;
  document.querySelectorAll("[data-tab]").forEach(b => { const on = b.dataset.tab === tab; b.setAttribute("aria-selected", on); b.tabIndex = on ? 0 : -1; });
  for (const t of ["full", "domain", "matrix"]) $(`tab-${t}`).classList.toggle("hidden", t !== tab);
  document.querySelectorAll(".tools").forEach(t => t.classList.toggle("hidden", t.dataset.for !== tab));
  if (tab === "domain") { renderDomainPills(); renderDomainView(); }
  if (tab === "full" && !fullPZ.touched) fullPZ.fit();
  window.scrollTo(0, 0); syncHash();
}
$("summary").textContent = `${DATA.ucs.length}개 중 구현 ${countState(DATA.ucs, "done")}개, 미완성 ${countState(DATA.ucs, "frame")}개, 코드\u00a0없음\u00a0${countState(DATA.ucs, "none")}개`;
$("asof").textContent = `${DATA.checked} 저장소 기준`;
$("questions-sum").textContent = `아직 정하지 않은 질문 ${DATA.questions.length}건이 유즈케이스 ${DATA.ucs.filter(u => u.question).length}개에 걸려 있습니다. 유즈케이스를 누르면 다이어그램에서 위치와 상세 명세를 볼 수 있습니다.`;
$("actor-filters").innerHTML = FILTERS.map(([k, name]) => `<button type="button" class="pill-btn" data-filter="${k}"${k === "warn" ? ' data-c="warn"' : ""}>${name} <b></b></button>`).join("");
document.querySelectorAll(".part-chips").forEach(w => {
  w.innerHTML = `<button type="button" class="pill-btn" data-part-filter="">전체 <b>${DATA.ucs.length}</b></button>` + Object.values(PARTS).map(p =>
    `<button type="button" class="pill-btn" data-part="${p.id}" data-part-filter="${p.id}" title="${esc(`${partName(p)}\n접점 ${contactsOf(p.id).length}개 (단축키 ${p.no})`)}">${pt(p)}${esc(p.name)} <b>${ucsOfPart(p.id).length}</b></button>`).join("");
  w.addEventListener("click", e => { const b = e.target.closest("[data-part-filter]"); if (b) setPart(b.dataset.partFilter || null); });
});
{
  const line = (c, dash, head = "", w = 2) => `<svg viewBox="0 0 28 14" style="color:var(--${c})"><path d="M0 7H${head ? 24 : 28}" fill="none" stroke="currentColor" stroke-width="${w}"${dash ? ' stroke-dasharray="5 3"' : ""}/>${head}</svg>`;
  const open = '<path d="M21 3l6 4-6 4" fill="none" stroke="currentColor" stroke-width="1.6"/>', tri = '<path d="M17 2l10 5-10 5z" fill="var(--surface)" stroke="currentColor" stroke-width="1.5"/>';
  const oval = (c, dash) => `<svg viewBox="0 0 28 14" style="color:var(--${c})"><rect x="1" y="1" width="26" height="12" rx="6" fill="var(--surface)" stroke="currentColor" stroke-width="1.5"${dash ? ' stroke-dasharray="4 2.5"' : ""}/></svg>`;
  $("legend").innerHTML = [
    [oval("p1"), "유즈케이스 (색은 담당 파트)"], [oval("p1", true), "제목만 있음"],
    ['<svg viewBox="0 0 14 14" style="width:14px"><circle cx="7" cy="7" r="7" fill="var(--warn)"/><text x="7" y="10.6" text-anchor="middle" font-size="10" font-weight="800" fill="var(--surface)">?</text></svg>', "확인 필요"],
    ['<svg viewBox="0 0 14 14" style="width:14px"><circle cx="7" cy="7" r="7" fill="var(--ok)"/><path d="M3.8 7.2l2.2 2.3 4.1-4.5" fill="none" stroke="var(--surface)" stroke-width="1.6"/></svg>', "구현됨"],
    ['<svg viewBox="0 0 14 14" style="width:14px"><circle cx="7" cy="7" r="7" fill="var(--include)"/><text x="7" y="10.6" text-anchor="middle" font-size="10" font-weight="800" fill="var(--surface)">1</text></svg>', "파트 간 접점"],
    [line("include", true, open), "«include» 포함"], [line("extend", true, open), "«extend» 조건부"],
    [`<svg viewBox="0 0 14 14" style="width:14px"><path d="${hexPath(7, 7, 6)}" fill="none" stroke="currentColor" stroke-width="1.5"/></svg>`, "Port (점선은 아직 없음)"],
    [line("ink-2", false, tri, 1.5), "상속"], [line("wire", false, "", 1.5), "액터, 외부 연결"],
  ].map(([s, t]) => `<li>${s}${t}</li>`).join("");
}

fullPZ = new PanZoom($("full-svg-wrap"), $("full-zoom"), { wheelPan: true, minFit: 0.42, inset: 18, onApply: syncOverlays });
domainPZ = new PanZoom($("domain-svg-wrap"), $("domain-zoom"), { wheelPan: false, minFit: DOMAIN_MIN_FIT });
window.addEventListener("resize", sizeDomainStage);
$("full-screen").hidden = !document.fullscreenEnabled;
$("full-screen").addEventListener("click", () => document.fullscreenElement ? document.exitFullscreen() : $("tab-full").requestFullscreen());
document.addEventListener("fullscreenchange", () => { const b = $("full-screen"); b.ariaLabel = b.title = document.fullscreenElement ? "전체 화면 닫기" : "전체 화면"; });
$("more-btn").addEventListener("click", () => { const open = $("more").hidden; $("more").hidden = !open; $("more-btn").setAttribute("aria-expanded", open); });

document.querySelectorAll("[data-tab]").forEach((b, i, all) => {
  b.addEventListener("click", () => switchTab(b.dataset.tab));
  b.addEventListener("keydown", e => { // 화살표로 탭 이동
    const step = { ArrowRight: 1, ArrowDown: 1, ArrowLeft: -1, ArrowUp: -1 }[e.key]; if (!step) return;
    const next = all[(i + step + all.length) % all.length];
    e.preventDefault(); next.focus(); switchTab(next.dataset.tab);
  });
});
$("view-switch").addEventListener("click", e => { const b = e.target.closest("[data-view]"); if (b) setView(b.dataset.view); });
$("actor-filters").addEventListener("click", e => { const b = e.target.closest("[data-filter]"); if (b) commit({ sel: null, filter: b.dataset.filter }); });
$("readout").addEventListener("click", e => {
  const b = e.target.closest("[data-card]"); if (!b) return;
  if (b.dataset.card) select("part", b.dataset.card); else commit({ sel: null, filter: "all", part: null });
});
for (const [id, key] of [["toggle-rels", "showRels"], ["toggle-ext", "showExt"], ["toggle-ports", "showPorts"]]) $(id).addEventListener("change", e => { state[key] = e.target.checked; applyVisual(); });
$("matrix-search").addEventListener("input", renderMatrixRows);
$("full-svg-wrap").addEventListener("click", () => { if (state.sel) clearSelection(); });
$("inspector").addEventListener("click", e => {
  const b = e.target.closest("button"); if (!b) return;
  const d = b.dataset, jump = (kind, id) => commit({ sel: { kind, id }, filter: state.sel.kind === "actor" ? "all" : state.filter });
  if (b.id === "insp-clear") clearSelection();
  else if (d.step) { jump("uc", DATA.ucs[DATA.ucs.indexOf(ucById[state.sel.id]) + Number(d.step)].id); $("inspector").querySelector(`[data-step="${d.step}"]`)?.focus(); }
  else if (d.jump) jump("uc", d.jump);
  else if (d.port) jump("port", d.port);
  else if (d.rel) jump("rel", d.rel);
});
$("domain-pills").addEventListener("click", e => {
  const b = e.target.closest("[data-dom]"); if (!b) return;
  state.activeDomain = b.dataset.dom; renderDomainPills(); renderDomainView();
  $("domain-pills").querySelector(`[data-dom="${state.activeDomain}"]`).focus({ preventScroll: true });
});
for (const id of ["jump", "tab-domain", "tab-matrix"]) $(id).addEventListener("click", e => {
  if (e.target.closest("a")) return;
  const t = e.target.closest("[data-goto], [data-port], [data-show-rel], [data-show]"); if (!t) return;
  const d = t.dataset;
  if (d.goto) goTo($(d.goto));
  else if (d.port) showInDiagram("port", d.port);
  else if (d.showRel) showInDiagram("rel", d.showRel);
  else showInDiagram("uc", d.show);
});
document.addEventListener("keydown", e => {
  if (e.target.closest("input[type=search]") || e.metaKey || e.ctrlKey || e.altKey) return;
  if (state.tab === "matrix") return;
  const pz = state.tab === "full" ? fullPZ : domainPZ;
  if (e.key === "+" || e.key === "=") pz.zoomBy(1.25);
  else if (e.key === "-") pz.zoomBy(0.8);
  else if (e.key === "0") pz.reset();
  else if (state.tab !== "full") return;
  else if (e.key === "Escape" && !document.fullscreenElement) { if (state.sel) clearSelection(); }
  else if (/^[1-4]$/.test(e.key)) setPart(`p${e.key}`);
  else if (e.code === "KeyV") setView(state.view === "domain" ? "part" : "domain");
});
{
  const svg = $("mm-svg");
  const go = e => { const b = svg.getBoundingClientRect(); fullPZ.centerOn((e.clientX - b.left) / b.width * fullSize[0], (e.clientY - b.top) / b.height * fullSize[1]); };
  svg.addEventListener("pointerdown", e => { svg.setPointerCapture(e.pointerId); go(e); });
  svg.addEventListener("pointermove", e => { if (e.buttons) go(e); });
  const fold = min => { $("minimap").classList.toggle("min", min); $("mm-toggle").setAttribute("aria-expanded", !min); };
  $("mm-toggle").addEventListener("click", () => fold(!$("minimap").classList.contains("min")));
  if (innerWidth <= 1240) fold(true); // 좁은 화면에서는 미니맵이 그림을 가리므로 접어 둔다
}

renderFullDiagram();
syncControls();
renderMatrix();
/* 주소의 #UC-B05로 그 유즈케이스를 바로 연다 */
const route = () => { const id = location.hash.slice(1); if (ucById[id] && !isSel("uc", id)) showInDiagram("uc", id); else if (!id && state.sel?.kind === "uc") clearSelection(); };
route(); addEventListener("hashchange", route);
document.fonts?.ready.then(() => document.querySelectorAll("svg.d").forEach(fitText));

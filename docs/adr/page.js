"use strict";
/* 도메인마다 최근 3개만 보이고 나머지는 단추로 펼친다.
   상태로 거르기. 고른 값은 주소에 남겨 본문에 다녀와도 그대로다 */
const cards = $$(".card"), bar = document.getElementById("filter"), chips = bar.querySelector(".chips");
const known = ["제안", "승인", "대체됨"], rank = s => (known.indexOf(s) + 1) || 9, url = new URL(location);
const states = [...new Set(cards.map(c => c.dataset.status))].sort((a, b) => rank(a) - rank(b));
let status = states.find(s => s === url.searchParams.get("status")) || "";
["", ...states].forEach(s => {
  const b = document.createElement("button"), n = document.createElement("b"); b.type = "button"; b.className = "pill-btn"; b.dataset.value = s;
  if (s) { const dot = document.createElement("i"); dot.className = "dot"; b.dataset.st = cards.find(c => c.dataset.status === s).dataset.st; b.append(dot); }
  n.textContent = cards.filter(c => !s || c.dataset.status === s).length; b.append(s || "전체", n);
  b.onclick = () => { status = s; show(); s ? url.searchParams.set("status", s) : url.searchParams.delete("status"); Drawer.close(true); history.replaceState(null, "", url); }; chips.append(b);
});
const MAX = 3, folds = $$(".domain ul").map(ul => {
  const b = document.createElement("button"), f = { b, own: $$(".card", ul), open: false }; b.type = "button"; b.className = "fold";
  b.onclick = () => { f.open = !f.open; show(); }; ul.after(b); return f;
});
function show() {
  folds.forEach(f => {
    const hit = f.own.filter(c => !status || c.dataset.status === status), rest = hit.length - MAX;
    f.own.forEach(c => { const i = hit.indexOf(c); c.hidden = i < 0 || (!f.open && i >= MAX); });
    f.b.hidden = rest <= 0; f.b.textContent = f.open ? "접기" : `${rest}개 더 보기`; f.b.setAttribute("aria-expanded", f.open);
  });
  $$("button", chips).forEach(b => { const on = b.dataset.value === status; b.classList.toggle("active", on); b.setAttribute("aria-pressed", on); });
}
show();
/* 결정 목록과 쓰는 법. 주소 끝의 #write로 쓰는 법을 바로 연다 */
const tabs = $$('[role="tab"]');
function view(name) { tabs.forEach(t => { const on = t.dataset.view === name; t.setAttribute("aria-selected", on); t.tabIndex = on ? 0 : -1; document.getElementById(t.dataset.view).hidden = !on; }); bar.hidden = name !== "list" || !cards.length; }
/* 카드를 누르면 본문을 오른쪽에 연다. 주소 끝의 #adr-도메인-번호로 바로 열 수 있다 */
const idOf = c => c.querySelector(".no").textContent.trim(), byId = id => cards.find(c => idOf(c) === id), keep = id => { url.hash = id; history.replaceState(null, "", url); };
async function read(card, focus) {
  if (card.hidden) { status = ""; url.searchParams.delete("status"); folds.forEach(f => { if (f.own.includes(card)) f.open = true; }); show(); }
  const a = card.querySelector(".t"), mark = on => cards.forEach(c => c.classList.toggle("sel", on && c === card));
  const box = await Drawer.page(a.href, { head: idOf(card), cls: "adr", from: a, focus, closed: () => { mark(false); keep(""); } }); if (!box) return;
  mark(true); keep(idOf(card));
}
document.getElementById("main").addEventListener("click", e => {
  const a = e.target.closest("a[href]"); if (!a || a.matches(".btn") || e.button || e.metaKey || e.ctrlKey || e.shiftKey || e.altKey) return;
  const card = cards.find(c => c.querySelector(".t").href === a.href); if (card) { e.preventDefault(); read(card, !e.detail); }
});
const route = () => { const h = location.hash.slice(1); if (h === "main") return; view(h === "write" ? "write" : "list"); const c = byId(h); c ? read(c) : Drawer.close(true); };
tabs.forEach((t, i) => {
  t.onclick = () => { Drawer.close(true); view(t.dataset.view); url.hash = t.dataset.view === "write" ? "write" : ""; history.replaceState(null, "", url); scrollTo(0, 0); };
  t.onkeydown = e => { if (/^Arrow/.test(e.key)) { e.preventDefault(); const n = tabs[1 - i]; n.click(); n.focus(); } };
});
addEventListener("hashchange", route); route();

"use strict";
/* 도메인마다 최근 3개만 보이고 나머지는 단추로 펼친다.
   상태로 거르기. 상태가 둘 이상일 때만 단추가 보인다. 고른 값은 주소에 남겨 본문에 다녀와도 그대로다 */
const cards = $$(".card"), bar = document.getElementById("filter"), chips = bar.querySelector(".chips");
const known = ["제안", "승인", "대체됨"], rank = s => (known.indexOf(s) + 1) || 9, url = new URL(location);
const states = [...new Set(cards.map(c => c.dataset.status))].sort((a, b) => rank(a) - rank(b));
let status = states.find(s => s === url.searchParams.get("status")) || "";
["", ...states].forEach(s => {
  const b = document.createElement("button"), n = document.createElement("b"); b.type = "button"; b.className = "pill-btn"; b.dataset.value = s;
  if (s) { const dot = document.createElement("i"); dot.className = "dot"; b.dataset.st = cards.find(c => c.dataset.status === s).dataset.st; b.append(dot); }
  n.textContent = cards.filter(c => !s || c.dataset.status === s).length; b.append(s || "전체", n);
  b.onclick = () => { status = s; show(); s ? url.searchParams.set("status", s) : url.searchParams.delete("status"); history.replaceState(null, "", url); }; chips.append(b);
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
bar.hidden = states.length < 2; if (bar.hidden) status = ""; show();

"use strict";
/* 상태와 도메인으로 거르기. 고를 것이 둘 이상일 때만 필터가 보인다. 고른 값은 주소에 남겨 본문에 다녀와도 그대로다 */
const rows = $$(".list tbody tr"), bar = document.getElementById("filter"), chips = bar.querySelector(".chips"), pick = bar.querySelector("select");
const kinds = key => [...new Set(rows.map(r => r.dataset[key]))], known = ["제안", "승인", "대체됨"], rank = s => (known.indexOf(s) + 1) || 9;
const states = kinds("status").sort((a, b) => rank(a) - rank(b)), domains = kinds("domain").sort(), url = new URL(location);
let status = states.find(s => s === url.searchParams.get("status")) || "", domain = domains.find(d => d === url.searchParams.get("domain")) || "";
["", ...states].forEach(s => {
  const b = document.createElement("button"), n = document.createElement("b"); b.type = "button"; b.className = "pill-btn"; b.dataset.value = s;
  if (s) { const dot = document.createElement("i"); dot.className = "dot"; b.dataset.st = rows.find(r => r.dataset.status === s).dataset.st; b.append(dot); }
  b.append(s || "전체", n); b.onclick = () => { status = s; show(true); }; chips.append(b);
});
["", ...domains].forEach(d => pick.add(new Option(d || "전체", d)));
pick.onchange = () => { domain = pick.value; show(true); };
function show(save) {
  const inDomain = rows.filter(r => !domain || r.dataset.domain === domain); let left = 0;
  rows.forEach(r => { r.hidden = !inDomain.includes(r) || !!status && r.dataset.status !== status; left += !r.hidden; });
  $$("button", chips).forEach(b => { const s = b.dataset.value, on = s === status; b.classList.toggle("active", on); b.setAttribute("aria-pressed", on); b.querySelector("b").textContent = inDomain.filter(r => !s || r.dataset.status === s).length; });
  pick.value = domain; if (rows.length) { document.querySelector(".list").hidden = !left; document.getElementById("none").hidden = !!left; }
  if (save) { for (const [k, v] of [["status", status], ["domain", domain]]) v ? url.searchParams.set(k, v) : url.searchParams.delete(k); history.replaceState(null, "", url); }
}
chips.hidden = states.length < 2; pick.parentElement.hidden = domains.length < 2; bar.hidden = chips.hidden && pick.parentElement.hidden; show();

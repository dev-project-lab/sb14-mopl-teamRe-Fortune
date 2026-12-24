"use strict";
const $$ = (q, r = document) => [...r.querySelectorAll(q)];
/* 모바일 메뉴 */
const menuBtn = document.querySelector(".menu-btn");
if (menuBtn) menuBtn.onclick = () => menuBtn.setAttribute("aria-expanded", document.getElementById("menu").classList.toggle("open"));
/* 글 안의 코드마다 이름과 복사 버튼을 단다. 언어가 없는 상자는 글에서 {: data-name="PR 제목"}처럼 이름을 붙이고, 안 붙이면 모양을 보고 정한다. 데이터를 지우는 명령에는 data-st="block"도 붙여 이름이 빨갛게 보이게 한다 */
const LANG = { sh: "터미널", java: "Java", sql: "SQL", md: "Markdown", yaml: "YAML", yml: "YAML", json: "JSON", gradle: "Gradle", groovy: "Gradle", properties: "설정" };
const shape = text => /[├└]─/.test(text) ? "구조" : /[→▶]/.test(text) ? "흐름" : "예시";
function codeBox(pre, name, st) {
  const box = document.createElement("div"), b = document.createElement("button"), head = document.createElement("header"), label = document.createElement("span");
  box.className = "codeb"; label.textContent = name; if (st) label.dataset.st = st; b.className = "btn sm"; b.type = "button"; b.textContent = "복사"; head.append(label, b); pre.replaceWith(box); box.append(head, pre); pre.tabIndex = 0;
  b.onclick = async () => { try { await navigator.clipboard.writeText(pre.textContent.trimEnd()); b.textContent = "복사됨"; } catch { b.textContent = "복사 실패"; } setTimeout(() => b.textContent = "복사", 1500); };
}
$$(".prose pre, pre.code").forEach(pre => {
  const old = pre.closest(".highlighter-rouge") || pre, lang = (old.className.match(/language-(\w+)/) || [])[1], name = old.dataset.name || LANG[lang] || shape(pre.textContent);
  if (old !== pre) old.replaceWith(pre); codeBox(pre, name, old.dataset.st);
});
/* 긴 이름을 낱말 경계에서 나눈다. 예) compose.elk|.yaml, Follow|Created|Event */
const cut = c => {
  const parts = c.textContent.replace(/[/_}](?=\S)|[a-z0-9](?=[A-Z])|[^\s.](?=[.:]\w)/g, "$&\u200b").split("\u200b");
  if (!c.children.length) c.replaceChildren(...parts.flatMap((s, i) => i ? [document.createElement("wbr"), s] : [s]));
};
/* 글 안의 짧은 이름은 한 덩어리로 두고, 한 줄에 다 들어가지 않는 이름만 나눈다 */
const names = root => $$("code, .f", root).forEach(c => {
  const line = c.closest("p, li, dd, summary, h2, h3, div"); if (c.children.length || c.closest("pre, td") || !line?.clientWidth) return;
  c.classList.toggle("nb", !/\s/.test(c.textContent)); c.style.overflowWrap = "normal";
  if (line.scrollWidth > line.clientWidth) { c.classList.remove("nb"); cut(c); }
  c.style.overflowWrap = "";
});
/* 표는 화면보다 넓을 때만 나눈다 */
const fit = new ResizeObserver(list => requestAnimationFrame(() => list.forEach(({ target: box }) => {
  if (!box.matches(".tbl")) names(box); else if (box.scrollWidth > box.clientWidth) { fit.unobserve(box); $$("td code", box).forEach(cut); }
})));
$$(".prose").forEach(e => fit.observe(e));
$$(".prose table").forEach(t => { let box = t.closest(".tbl"); if (!box) { box = document.createElement("div"); box.className = "tbl"; t.replaceWith(box); box.append(t); } fit.observe(box); });
/* 스크린샷을 누르면 크게 */
$$(".shot-open").forEach(b => b.onclick = () => {
  const d = document.createElement("dialog"), x = document.createElement("button"), box = document.createElement("div");
  d.className = "shot-big"; d.setAttribute("aria-label", "확대된 스크린샷"); x.className = "btn"; x.type = "button"; x.textContent = "닫기"; box.tabIndex = 0;
  box.append(b.querySelector(".shot-in").cloneNode(true)); d.append(x, box); document.body.append(d); d.onclick = () => d.close(); d.onclose = () => d.remove(); d.showModal(); x.focus();
});

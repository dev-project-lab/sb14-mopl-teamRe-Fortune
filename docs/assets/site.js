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
const dress = root => $$(".prose pre, pre.code", root).forEach(pre => {
  const old = pre.closest(".highlighter-rouge") || pre, lang = (old.className.match(/language-(\w+)/) || [])[1], name = old.dataset.name || LANG[lang] || shape(pre.textContent);
  if (old !== pre) old.replaceWith(pre); codeBox(pre, name, old.dataset.st);
});
dress(document);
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
const fitAll = root => {
  $$(".prose", root).forEach(e => fit.observe(e));
  $$(".prose table", root).forEach(t => { let box = t.closest(".tbl"); if (!box) { box = document.createElement("div"); box.className = "tbl"; t.replaceWith(box); box.append(t); } fit.observe(box); });
};
fitAll(document);
/* 스크린샷을 누르면 크게 */
$$(".shot-open").forEach(b => b.onclick = () => {
  const d = document.createElement("dialog"), x = document.createElement("button"), box = document.createElement("div");
  d.className = "shot-big"; d.setAttribute("aria-label", "확대된 스크린샷"); x.className = "btn"; x.type = "button"; x.textContent = "닫기"; box.tabIndex = 0;
  box.append(b.querySelector(".shot-in").cloneNode(true)); d.append(x, box); document.body.append(d); d.onclick = () => d.close(); d.onclose = () => d.remove(); d.showModal(); x.focus();
});
/* 오른쪽 상세 창. ADR과 자동화가 함께 쓰고, 글을 모으는 새 탭도 이것을 쓴다.
   open: head(위쪽 글자), html(내용), acts(위쪽 버튼), from(누른 것. 가려지지 않게 밀고, 닫으면 초점을 돌려준다), focus(내용으로 초점을 옮길지), closed(닫을 때 할 일)
   page: 글의 주소를 받아 그 글의 본문을 연다. 읽지 못하면 그 페이지로 간다 */
const Drawer = (() => {
  let now = null, turn = 0;
  const box = document.createElement("aside"), area = document.querySelector(".content"), slides = () => $$(".slide", area);
  box.className = "drawer"; box.setAttribute("aria-label", "상세 정보");
  box.innerHTML = '<div class="drawer-h"><span></span><div class="acts" hidden></div><button class="btn icon" type="button" aria-label="닫기" title="닫기 (Esc)"><svg viewBox="0 0 16 16" aria-hidden="true"><path d="M4 4l8 8M12 4l-8 8"/></svg></button></div><div class="drawer-b" tabindex="0"></div>';
  const [head, body] = box.children, [name, acts, x] = head.children;
  function reveal(el) {
    if (!el?.isConnected) return; const sheet = innerWidth <= 960, wall = box.getBoundingClientRect(), r = el.getBoundingClientRect(), slide = el.closest(".slide");
    if (slide && !sheet) { const s = slide.getBoundingClientRect(); if (r.right > wall.left - 14) slide.scrollLeft += r.right - wall.left + 14; else if (r.left < s.left + 14) slide.scrollLeft -= s.left + 14 - r.left; }
    const top = sheet || !document.fullscreenElement ? 110 : 20, low = sheet ? wall.top : innerHeight, by = r.bottom > low - 14 ? Math.min(r.bottom - low + 14, r.top - top) : r.top < top ? r.top - top : 0;
    (document.fullscreenElement || window).scrollBy(0, by);
  }
  function open({ head: h = "", html = "", acts: a = "", from, focus, closed }) {
    turn++; now = { from, closed }; name.textContent = h; acts.innerHTML = a; acts.hidden = !a; body.innerHTML = html; if (!box.isConnected) area.append(box); body.scrollTop = 0;
    slides().forEach(s => s.classList.add("pushed")); reveal(from); if (focus) body.focus({ preventScroll: true }); return box;
  }
  function close(quiet) {
    turn++; if (!now) return; const { from, closed } = now, inside = box.contains(document.activeElement); now = null; box.remove(); slides().forEach(s => { s.scrollLeft = 0; s.classList.remove("pushed"); });
    closed?.(); if (inside && !quiet && from?.isConnected) from.focus({ preventScroll: true });
  }
  async function page(href, opt) {
    const mine = ++turn; let art;
    try { const r = await fetch(href); if (r.ok) art = new DOMParser().parseFromString(await r.text(), "text/html").querySelector("article.prose"); } catch { /* 아래에서 그 페이지로 간다 */ }
    if (mine !== turn) return; if (!art) { location.href = href; return; }
    open({ ...opt, acts: `<a class="btn" href="${href}">페이지로 열기</a>`, html: `<div class="${opt.cls || ""}"><div class="prose">${art.innerHTML}</div></div>` }); dress(body); fitAll(body); return box;
  }
  x.onclick = () => close(); addEventListener("keydown", e => { if (e.key === "Escape" && now && !e.defaultPrevented) close(); });
  return { open, close, page, box };
})();

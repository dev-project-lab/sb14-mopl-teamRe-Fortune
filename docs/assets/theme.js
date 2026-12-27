"use strict";
// 화면이 그려지기 전에 테마를 정한다. 직접 고른 적이 없으면 컴퓨터 설정을 따른다
(() => {
  const root = document.documentElement, os = matchMedia("(prefers-color-scheme: dark)");
  const saved = () => { try { return localStorage.getItem("mopl-theme"); } catch { return null; } };
  const apply = theme => {
    root.dataset.theme = theme || saved() || (os.matches ? "dark" : "light");
    const b = document.getElementById("theme"); if (b) b.title = b.ariaLabel = root.dataset.theme === "dark" ? "화이트 모드로 바꾸기" : "다크 모드로 바꾸기";
  };
  apply(); os.addEventListener("change", () => apply()); addEventListener("storage", () => apply()); addEventListener("pageshow", () => apply());
  document.addEventListener("DOMContentLoaded", () => {
    apply();
    const tab = document.querySelector(".site-tabs [aria-current]"), bar = tab?.parentNode; if (bar) bar.scrollLeft = tab.offsetLeft - bar.offsetLeft - (bar.clientWidth - tab.offsetWidth) / 2; // 좁은 화면에서도 지금 탭이 보이게 한다
    document.getElementById("theme").onclick = () => { const next = root.dataset.theme === "dark" ? "light" : "dark"; try { localStorage.setItem("mopl-theme", next); } catch {} apply(next); };
  });
})();
// 왼쪽 메뉴 접기. 버튼이나 B 키로 접고, 다른 탭으로 가도 그대로 둔다
(() => {
  const root = document.documentElement, KEY = "mopl-side";
  try { root.dataset.side = localStorage.getItem(KEY) || ""; } catch {}
  document.addEventListener("DOMContentLoaded", () => {
    const head = document.querySelector(".lside-t"); if (!head) return;
    const b = document.createElement("button"); b.id = "side-toggle"; b.className = "btn icon"; b.type = "button"; b.innerHTML = '<svg viewBox="0 0 16 16" aria-hidden="true"><path d="M10 3L5 8l5 5"/></svg>'; head.append(b);
    const paint = () => { const min = root.dataset.side === "min", name = `왼쪽 메뉴 ${min ? "펼치기" : "접기"}`; b.setAttribute("aria-expanded", !min); b.ariaLabel = name; b.title = `${name} (B)`; };
    b.onclick = () => { root.dataset.side = root.dataset.side === "min" ? "" : "min"; try { localStorage.setItem(KEY, root.dataset.side); } catch {} paint(); dispatchEvent(new Event("resize")); };
    paint();
    addEventListener("keydown", e => { if (e.code === "KeyB" && b.offsetParent /* 접지 않는 좁은 화면에서는 버튼이 없다 */ && !e.metaKey && !e.ctrlKey && !e.altKey && !e.target.closest?.("input, textarea")) b.click(); });
  });
})();

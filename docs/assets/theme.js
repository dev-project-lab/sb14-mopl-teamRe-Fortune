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

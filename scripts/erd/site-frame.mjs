// 문서 사이트(docs)의 머리글, 색, 테마 버튼을 읽어 ERD 파일 안에 넣을 글자로 바꾼다.
// ERD는 PR에서 파일 하나만 내려받아 열기 때문에 Jekyll을 거치지 않고, 필요한 것을 모두 안에 담는다.
import { readFileSync } from 'node:fs';
import { join } from 'node:path';

const PAGE = '/erd/index.html', UP = '..'; // ERD의 주소와, 거기서 사이트 첫 화면이 있는 폴더로 가는 길
const quoted = s => s.match(/^(["'])(.*)\1$/)?.[2];

export function siteFrame(docs) {
  const read = f => readFileSync(join(docs, f), 'utf8');
  return {
    header: liquid(read('_includes/header.html'), { page: { url: PAGE, layout: 'erd' }, site: { data: { tabs: tabs(read('_data/tabs.yml')) } } }),
    css: read('assets/base.css').replace(/url\((["']?)(?!data:)/g, `url($1${UP}/assets/`), // 글꼴은 사이트의 것을 쓴다. 파일만 열면 시스템 글꼴로 보인다
    theme: read('assets/theme.js'),
  };
}

// - { title: ERD, url: /erd/index.html, dir: /erd/ } 처럼 한 줄에 탭 하나
function tabs(yml) {
  return yml.split(/\r?\n/).filter(l => l.trim() && !l.trim().startsWith('#')).map(line => {
    const pairs = line.match(/^- \{ *(.+?) *\}\s*$/)?.[1].split(/, */).map(p => p.match(/^(\w+): *(.+)$/));
    if (!pairs?.every(Boolean)) throw new Error(`docs/_data/tabs.yml에서 읽지 못한 줄입니다: ${line}`);
    return Object.fromEntries(pairs.map(([, k, v]) => [k, quoted(v) ?? v]));
  });
}

// header.html에 쓰인 Liquid만 푼다: for, if(else), 값과 필터. 모르는 문법이 있으면 머리글이 다른 채로 배포되지 않도록 실패시킨다.
function liquid(source, top) {
  const stop = what => { throw new Error(`docs/_includes/header.html의 Liquid를 읽지 못했습니다: ${what}\nscripts/erd/site-frame.mjs에 이 문법을 추가하거나 header.html을 단순하게 바꿔 주세요.`); };
  const value = (s, vars) => quoted(s) ?? s.split('.').reduce((o, k) => o?.[k], vars) ?? stop(s);
  const compare = { '==': (a, b) => a === b, '!=': (a, b) => a !== b, contains: (a, b) => a.includes(b) };
  const filters = { relative_url: s => UP + s, replace: (s, from, to) => s.replaceAll(from, to) };
  const test = (cond, vars) => { // Liquid는 and와 or를 구분하지 않고 오른쪽부터 묶는다
    const [, first, join, rest] = cond.match(/^(.+?) (and|or) (.+)$/) ?? [, cond];
    const [, a, op, b] = first.match(/^(\S+) (==|!=|contains) (\S+)$/) ?? stop(first), yes = compare[op](value(a, vars), value(b, vars));
    return join ? (join === 'and' ? yes && test(rest, vars) : yes || test(rest, vars)) : yes;
  };
  const print = (expr, vars) => {
    const [first, ...rest] = expr.split(/ *\| */);
    return rest.reduce((s, f) => { const [, name, args = ''] = f.match(/^(\w+)(?:: *(.+))?$/) ?? stop(f); return (filters[name] ?? stop(f))(s, ...args.split(/, */).map(a => a && value(a, vars))); }, value(first, vars));
  };
  const fill = (s, vars) => s
    .replace(/\{% *for (\w+) in (\S+) *%\}(.*?)\{% *endfor *%\}/gs, (_, name, list, body) => value(list, vars).map(item => fill(body, { ...vars, [name]: item })).join(''))
    .replace(/\{% *if (.+?) *%\}(.*?)\{% *endif *%\}/gs, (_, cond, body) => body.split(/\{% *else *%\}/)[test(cond, vars) ? 0 : 1] ?? '')
    .replace(/\{\{ *(.+?) *\}\}/g, (_, expr) => print(expr, vars));
  const html = fill(source, top), left = html.match(/\{[{%].*?[%}]\}/);
  return left ? stop(left[0]) : html;
}

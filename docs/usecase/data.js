---
layout: null
---
"use strict";
/* 사이트를 만들 때 docs/_data/usecase/의 YAML을 합쳐 넣는다. 내용은 여기가 아니라 그 YAML을 고친다 */
{% assign d = site.data.usecase -%}
const DATA = {
  ...{{ d.common | jsonify }},
  ...{{ d.relations | jsonify }},
  ucs: [
{%- for key in d.common.order %}
    ...{{ d[key] | jsonify }}.map(u => ({ ...u, domain: "{{ key }}" })),
{%- endfor %}
  ],
};
// 목록의 항목을 다 지우면 YAML에서 빈 값이 된다
for (const key of ["questions", "answered", "missing", "extra"]) DATA[key] ??= [];

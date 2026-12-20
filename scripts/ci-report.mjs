#!/usr/bin/env node
/**
 * JUnit 테스트 결과, JaCoCo 커버리지, Checkstyle 위반 내역을 파싱해
 * GitHub PR 댓글 및 Job Summary용 Markdown 리포트를 생성합니다.
 * (정보 제공 목적이며, 커버리지 기준 미달로 빌드를 실패시키지 않습니다.)
 */
import fs from 'node:fs';
import path from 'node:path';

const MARKER = '<!-- mopl-ci-report -->';
const COVERAGE_TARGET = 80;
const ROOT = process.cwd();

function unescapeXml(str = '') {
  return str
    .replace(/&lt;/g, '<')
    .replace(/&gt;/g, '>')
    .replace(/&quot;/g, '"')
    .replace(/&apos;/g, "'")
    .replace(/&amp;/g, '&');
}

function getAttr(tag, name) {
  const m = tag.match(new RegExp(`${name}="([^"]*)"`));
  return m ? unescapeXml(m[1]) : '';
}

function parseJunit() {
  const dir = path.join(ROOT, 'build/test-results/test');
  if (!fs.existsSync(dir)) return null;

  const files = fs.readdirSync(dir).filter((f) => f.startsWith('TEST-') && f.endsWith('.xml'));
  if (files.length === 0) return null;

  let total = 0;
  let failures = 0;
  let errors = 0;
  let skipped = 0;
  const failedCases = [];

  for (const file of files) {
    const xml = fs.readFileSync(path.join(dir, file), 'utf8');
    const suiteMatch = xml.match(/<testsuite\b[^>]*>/);
    if (suiteMatch) {
      total += Number(getAttr(suiteMatch[0], 'tests') || 0);
      failures += Number(getAttr(suiteMatch[0], 'failures') || 0);
      errors += Number(getAttr(suiteMatch[0], 'errors') || 0);
      skipped += Number(getAttr(suiteMatch[0], 'skipped') || 0);
    }

    const caseRegex = /<testcase\b([^>]*)>([\s\S]*?)<\/testcase>/g;
    let m;
    while ((m = caseRegex.exec(xml)) !== null) {
      const attrs = m[1];
      const body = m[2];
      const failMatch = body.match(/<(failure|error)\b([^>]*)>([\s\S]*?)<\/\1>/);
      if (failMatch) {
        const classname = getAttr(attrs, 'classname').split('.').pop();
        const name = getAttr(attrs, 'name');
        const message = getAttr(failMatch[2], 'message') || failMatch[3].trim().split('\n')[0] || '상세 로그 확인';
        failedCases.push({
          test: `${classname}.${name}`,
          message: message.slice(0, 160),
        });
      }
    }
  }

  const failedTotal = failures + errors;
  const passed = Math.max(0, total - failedTotal - skipped);
  return { total, passed, failed: failedTotal, skipped, failedCases };
}

function parseJacoco() {
  const file = path.join(ROOT, 'build/reports/jacoco/test/jacocoTestReport.xml');
  if (!fs.existsSync(file)) return null;

  const xml = fs.readFileSync(file, 'utf8');
  // 최상위 <report> 직속 <counter>는 파일 끝부분에 위치합니다.
  const withoutPackages = xml.replace(/<package\b[\s\S]*?<\/package>/g, '');
  const counters = {};
  const regex = /<counter\b([^>]*)\/>/g;
  let m;
  while ((m = regex.exec(withoutPackages)) !== null) {
    const type = getAttr(m[1], 'type');
    const missed = Number(getAttr(m[1], 'missed') || 0);
    const covered = Number(getAttr(m[1], 'covered') || 0);
    const total = missed + covered;
    const pct = total > 0 ? (covered / total) * 100 : null;
    counters[type] = { missed, covered, total, pct };
  }
  return Object.keys(counters).length > 0 ? counters : null;
}

function parseCheckstyle() {
  const dir = path.join(ROOT, 'build/reports/checkstyle');
  if (!fs.existsSync(dir)) return null;

  const files = ['main.xml', 'test.xml']
    .map((f) => path.join(dir, f))
    .filter((f) => fs.existsSync(f));
  if (files.length === 0) return null;

  const violations = [];
  for (const file of files) {
    const xml = fs.readFileSync(file, 'utf8');
    const fileRegex = /<file\b([^>]*)>([\s\S]*?)<\/file>/g;
    let fm;
    while ((fm = fileRegex.exec(xml)) !== null) {
      const fullPath = getAttr(fm[1], 'name');
      const relPath = path.relative(ROOT, fullPath);
      const errRegex = /<error\b([^>]*)\/>/g;
      let em;
      while ((em = errRegex.exec(fm[2])) !== null) {
        violations.push({
          file: relPath,
          line: getAttr(em[1], 'line'),
          message: getAttr(em[1], 'message'),
        });
      }
    }
  }
  return violations;
}

function formatPct(counter) {
  if (!counter || counter.total === 0) return '-';
  return `${counter.pct.toFixed(1)}% (${counter.covered}/${counter.total})`;
}

const buildOutcome = process.env.BUILD_OUTCOME || 'unknown';
const smokeOutcome = process.env.SMOKE_OUTCOME || 'skipped';
const junit = parseJunit();
const jacoco = parseJacoco();
const checkstyle = parseCheckstyle();

const overallSuccess = buildOutcome === 'success' && (smokeOutcome === 'success' || smokeOutcome === 'skipped');
const headerIcon = overallSuccess ? '✅' : '❌';
const headerText = overallSuccess ? 'CI 빌드·테스트 통과' : 'CI 빌드·테스트 실패';

const lines = [
  MARKER,
  `## ${headerIcon} ${headerText}`,
  '',
  '| 항목 | 결과 |',
  '| --- | --- |',
  `| Gradle 빌드 | ${buildOutcome === 'success' ? '✅ 통과' : `❌ ${buildOutcome}`} |`,
  `| 스모크 테스트 | ${smokeOutcome === 'success' ? '✅ 통과' : smokeOutcome === 'skipped' ? '⏭️ 생략' : `❌ ${smokeOutcome}`} |`,
];

if (junit) {
  const testIcon = junit.failed === 0 ? '✅' : '❌';
  lines.push(`| 단위·통합 테스트 | ${testIcon} 전체 ${junit.total} · 통과 ${junit.passed} · 실패 ${junit.failed} · 생략 ${junit.skipped} |`);
}

if (checkstyle !== null) {
  const csIcon = checkstyle.length === 0 ? '✅' : '❌';
  lines.push(`| Checkstyle | ${csIcon} 위반 ${checkstyle.length}건 |`);
}

if (jacoco) {
  const lineCounter = jacoco.LINE;
  const lineBadge =
    !lineCounter || lineCounter.total === 0
      ? '➖ 측정 대상 없음'
      : lineCounter.pct >= COVERAGE_TARGET
        ? `🟢 ${formatPct(lineCounter)}`
        : `🟡 ${formatPct(lineCounter)} (권장 ${COVERAGE_TARGET}% · 참고용)`;
  lines.push(`| 라인 커버리지 (JaCoCo) | ${lineBadge} |`);
  lines.push(`| 브랜치 커버리지 (JaCoCo) | ${formatPct(jacoco.BRANCH)} |`);
}

if (junit && junit.failedCases.length > 0) {
  lines.push('', '### ❌ 실패한 테스트');
  for (const c of junit.failedCases.slice(0, 15)) {
    lines.push(`- \`${c.test}\`: ${c.message}`);
  }
  if (junit.failedCases.length > 15) {
    lines.push(`- ... 외 ${junit.failedCases.length - 15}건 (Actions 로그 확인)`);
  }
}

if (checkstyle && checkstyle.length > 0) {
  lines.push('', '### 🎨 Checkstyle 위반');
  for (const v of checkstyle.slice(0, 15)) {
    lines.push(`- \`${v.file}:${v.line}\` — ${v.message}`);
  }
  if (checkstyle.length > 15) {
    lines.push(`- ... 외 ${checkstyle.length - 15}건 (Actions 로그 확인)`);
  }
}

lines.push('', '<sub>자동 생성된 리포트입니다. 새 커밋이 푸시되면 이 댓글이 갱신됩니다.</sub>');

const markdown = `${lines.join('\n')}\n`;

fs.mkdirSync(path.join(ROOT, 'build'), { recursive: true });
fs.writeFileSync(path.join(ROOT, 'build/ci-report.md'), markdown, 'utf8');

if (process.env.GITHUB_STEP_SUMMARY) {
  fs.appendFileSync(process.env.GITHUB_STEP_SUMMARY, `${markdown}\n`, 'utf8');
}

console.log(markdown);

/**
 * build/ci-report.md를 PR 댓글로 올립니다.
 * 이미 올린 댓글이 있으면 새로 달지 않고 내용만 바꿉니다.
 */
import fs from 'node:fs';

const MARKER = '<!-- mopl-ci-report -->'; // ci-report.mjs의 MARKER와 같아야 합니다.
const REPORT_PATH = 'build/ci-report.md';

export default async function commentReport({github, context}) {
    if (!fs.existsSync(REPORT_PATH)) return;

    const body = fs.readFileSync(REPORT_PATH, 'utf8');
    const {owner, repo} = context.repo;
    const issue_number = context.issue.number;

    const comments = await github.paginate(github.rest.issues.listComments, {
        owner,
        repo,
        issue_number,
        per_page: 100,
    });
    const existing = comments.find((c) => c.body?.includes(MARKER));

    if (existing) {
        await github.rest.issues.updateComment({owner, repo, comment_id: existing.id, body});
    } else {
        await github.rest.issues.createComment({owner, repo, issue_number, body});
    }
}

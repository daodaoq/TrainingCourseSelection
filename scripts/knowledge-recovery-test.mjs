import assert from "node:assert/strict";
import { execFileSync } from "node:child_process";
import { fileURLToPath } from "node:url";

const [base, project] = process.argv.slice(2);
if (
  base !== "http://localhost:29888" ||
  !/^xuetu-qa-\d{14}-[a-f0-9]{6}$/.test(project || "")
) {
  throw new Error(
    "This failure-injection check must run against an isolated verify.ps1 project",
  );
}
const root = fileURLToPath(new URL("../", import.meta.url));
const compose = [
  "compose",
  "-p",
  project,
  "-f",
  "compose.yaml",
  "-f",
  "compose.test.yaml",
];
function docker(...args) {
  return execFileSync("docker", [...compose, ...args], {
    cwd: root,
    encoding: "utf8",
  }).trim();
}
function sql(statement) {
  return docker(
    "exec",
    "-T",
    "mysql",
    "sh",
    "-c",
    'export MYSQL_PWD="$MYSQL_PASSWORD"; exec mysql -u "$MYSQL_USER" "$MYSQL_DATABASE" -N -B -e "$1"',
    "mysql-query",
    statement,
  );
}
const wait = (ms) => new Promise((resolve) => setTimeout(resolve, ms));
async function until(read, condition, seconds, description) {
  const deadline = Date.now() + seconds * 1000;
  while (Date.now() < deadline) {
    const value = await read();
    if (condition(value)) return value;
    await wait(300);
  }
  throw new Error("Timeout: " + description);
}

let cookie = "";
async function request(method, path, body, expected = 200) {
  const headers = cookie ? { Cookie: cookie } : {};
  let payload;
  if (body instanceof FormData) {
    payload = body;
  } else if (body !== undefined) {
    headers["Content-Type"] = "application/json";
    payload = JSON.stringify(body);
  }
  const response = await fetch(base + "/api" + path, {
    method,
    headers,
    body: payload,
  });
  const session = response.headers.get("set-cookie");
  if (session) cookie = session.split(";")[0];
  const data = await response.json().catch(() => null);
  assert.equal(response.status, expected, JSON.stringify(data));
  return data;
}

const suffix = String(Date.now()).slice(-8);
const username = "qa_recovery_" + suffix;
const password = "Recovery123!";
const title = "知识索引故障恢复 " + suffix;
const body =
  "枫桥银杏知识恢复专属口令 " +
  suffix +
  "。用于验证索引失败后的原始资料与重试。";

await request(
  "POST",
  "/auth/register",
  {
    username,
    password,
    displayName: "知识库恢复测试",
    phone: "13800138019",
    email: username + "@example.test",
  },
  201,
);
await request("POST", "/auth/login", { username, password });
await until(
  () => request("GET", "/knowledge/status"),
  (status) => status.ready,
  75,
  "index ready",
);

let paused = false;
let documentId;
let jobId;
try {
  docker("pause", "qdrant");
  paused = true;
  const form = new FormData();
  form.append("title", title);
  form.append("file", new Blob([body], { type: "text/plain" }), "recovery.txt");
  const submitted = await request("POST", "/knowledge/imports", form, 202);
  jobId = submitted.id;
  assert.ok(Number.isSafeInteger(jobId));
  const draft = await until(
    () =>
      sql(
        "SELECT CONCAT(j.document_id, ':', d.index_state, ':', j.status) " +
          "FROM knowledge_import_job j JOIN knowledge_document d ON d.id=j.document_id WHERE j.id=" +
          jobId,
      ),
    (value) => /^\d+:PENDING:RUNNING$/.test(value),
    15,
    "committed draft during vector call",
  );
  documentId = Number(draft.split(":")[0]);
  // The worker is waiting on Qdrant. Its import job row must no longer be locked.
  const locked = sql(
    "START TRANSACTION; SELECT id FROM knowledge_import_job WHERE id=" +
      jobId +
      " FOR UPDATE NOWAIT; ROLLBACK;",
  );
  assert.equal(locked, String(jobId));
  console.log("PASS RECOVERY: external indexing holds no import job row lock");
  const visible = await request("GET", "/knowledge/documents");
  assert.ok(!visible.some((document) => document.id === documentId));
  await request(
    "GET",
    "/knowledge/documents/" + documentId + "/chunks",
    undefined,
    404,
  );
  console.log("PASS RECOVERY: unpublished draft is hidden during indexing");
  const failed = await until(
    () => request("GET", "/knowledge/imports"),
    (jobs) => jobs.some((job) => job.id === jobId && job.status === "FAILED"),
    35,
    "failed index attempt",
  );
  assert.equal(failed.find((job) => job.id === jobId).attempts, 1);
  assert.ok(
    !(await request("GET", "/knowledge/documents")).some(
      (document) => document.id === documentId,
    ),
  );
  console.log("PASS RECOVERY: failed attempt preserves an unpublished draft");
} finally {
  if (paused) docker("unpause", "qdrant");
}

await until(
  () => request("GET", "/knowledge/status"),
  (status) => status.ready,
  75,
  "background vector recovery",
);
await request("POST", "/knowledge/imports/" + jobId + "/retry");
const completed = await until(
  () => request("GET", "/knowledge/imports"),
  (jobs) => jobs.some((job) => job.id === jobId && job.status === "SUCCEEDED"),
  30,
  "retry success",
);
const job = completed.find((row) => row.id === jobId);
assert.equal(job.attempts, 2);
assert.equal(job.documentId, documentId);
const visible = await request("GET", "/knowledge/documents");
assert.equal(visible.filter((document) => document.title === title).length, 1);
const hit = await request("POST", "/knowledge/search", {
  query: "枫桥银杏知识恢复专属口令 " + suffix,
  limit: 8,
});
assert.ok(hit.hits.some((result) => result.documentId === documentId));
console.log(
  "PASS RECOVERY: successful retry reuses the same document and publishes it exactly once",
);

await request("DELETE", "/knowledge/documents/" + documentId);
await request(
  "GET",
  "/knowledge/documents/" + documentId + "/chunks",
  undefined,
  404,
);
console.log("PASS RECOVERY: deleted documents are inaccessible");
console.log("ALL 5 KNOWLEDGE RECOVERY CHECKS PASSED");

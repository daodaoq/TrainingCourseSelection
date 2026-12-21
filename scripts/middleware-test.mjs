import assert from "node:assert/strict";
import { createHash } from "node:crypto";
import { execFileSync } from "node:child_process";
import { fileURLToPath } from "node:url";

const [base, project] = process.argv.slice(2);
if (
  base !== "http://localhost:29888" ||
  !/^xuetu-qa-\d{14}-[a-f0-9]{6}$/.test(project || "")
) {
  throw new Error(
    "Middleware failure injection requires an isolated verify.ps1 project",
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
const docker = (...args) =>
  execFileSync("docker", [...compose, ...args], {
    cwd: root,
    encoding: "utf8",
  });
const sleep = (ms) => new Promise((resolve) => setTimeout(resolve, ms));
async function until(load, condition, seconds, label) {
  const deadline = Date.now() + seconds * 1000;
  while (Date.now() < deadline) {
    const value = await load();
    if (condition(value)) return value;
    await sleep(1000);
  }
  throw new Error("Timed out: " + label);
}

class Client {
  cookie = "";
  async request(method, path, body, status = 200, binary = false) {
    const headers = this.cookie ? { Cookie: this.cookie } : {};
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
    const cookie = response.headers.get("set-cookie");
    if (cookie) this.cookie = cookie.split(";")[0];
    const data =
      binary && response.ok
        ? Buffer.from(await response.arrayBuffer())
        : await response.json().catch(() => null);
    assert.equal(
      response.status,
      status,
      method + " " + path + ": " + JSON.stringify(data),
    );
    return data;
  }
  get(path, status = 200) {
    return this.request("GET", path, undefined, status);
  }
  post(path, body, status = 200) {
    return this.request("POST", path, body, status);
  }
  async login(username, password) {
    return this.post("/auth/login", { username, password });
  }
  download(path) {
    return this.request("GET", path, undefined, 200, true);
  }
}
const suffix = String(Date.now()).slice(-8);
const admin = new Client();
const student = new Client();
const other = new Client();
await admin.login("admin", "Admin123!");
const owner = await student.login("student", "Xuetu123!");
await other.login("student2", "Xuetu123!");
const fileBody = "MinIO 实训资料 " + suffix;
function form(name, text, title) {
  const body = new FormData();
  body.append("file", new Blob([text], { type: "text/plain" }), name);
  if (title) body.append("title", title);
  return body;
}
const privateFile = await student.post(
  "/files",
  form("private-" + suffix + ".txt", fileBody),
  201,
);
assert.equal(
  privateFile.sha256,
  createHash("sha256").update(fileBody).digest("hex"),
);
assert.equal(
  (await student.download("/files/" + privateFile.id + "/download")).toString(),
  fileBody,
);
await other.get("/files/" + privateFile.id + "/download", 404);
await admin.get("/admin/files/" + privateFile.id + "/download", 404);
assert.ok(
  (await student.get("/files/page?keyword=private-" + suffix)).items.some(
    (row) => row.id === privateFile.id,
  ),
);
console.log(
  "PASS MIDDLEWARE: MinIO private object upload, SHA-256 and ownership",
);

const official = await admin.post(
  "/admin/files",
  form("official-" + suffix + ".txt", fileBody),
  201,
);
assert.equal(
  (await other.download("/files/" + official.id + "/download")).toString(),
  fileBody,
);
await other.request("DELETE", "/files/" + official.id, undefined, 404);
await admin.request("DELETE", "/admin/files/" + official.id);
await student.request("DELETE", "/files/" + privateFile.id);
await student.get("/files/" + privateFile.id + "/download", 404);
console.log(
  "PASS MIDDLEWARE: official resource access and owner-authorized deletion",
);

await until(
  () => admin.get("/admin/search/status"),
  (state) => state.ready,
  90,
  "all Elasticsearch indexes ready",
);
const title = "混合召回实训 " + suffix;
const knowledge =
  "青梧白鹭混合召回专用关键词 " +
  suffix +
  "。此文说明青梧白鹭业务索引与职业培训。";
const submitted = await student.post(
  "/knowledge/imports",
  form("rag-" + suffix + ".txt", knowledge, title),
  202,
);
assert.ok(submitted.fileId);
assert.equal(
  (
    await student.download("/files/" + submitted.fileId + "/download")
  ).toString(),
  knowledge,
);
await other.get("/files/" + submitted.fileId + "/download", 404);
const jobs = await until(
  () => student.get("/knowledge/imports"),
  (items) =>
    items.some((job) => job.id === submitted.id && job.status === "SUCCEEDED"),
  45,
  "RabbitMQ knowledge consumer",
);
const imported = jobs.find((job) => job.id === submitted.id);
await until(
  () =>
    admin.get(
      "/admin/messaging/events?route=knowledge.document.changed&size=100",
    ),
  (page) =>
    page.items.some(
      (event) =>
        event.aggregateId === imported.documentId &&
        event.status === "CONSUMED",
    ),
  45,
  "lexical index sync",
);
const hybrid = await until(
  () =>
    student.post("/knowledge/search", {
      query: "青梧白鹭混合召回 " + suffix,
      limit: 8,
    }),
  (result) =>
    result.retrieval.keywordAvailable && result.retrieval.vectorAvailable,
  60,
  "hybrid retrieval ready",
);
assert.ok(
  hybrid.retrieval.vectorCandidates > 0 &&
    hybrid.retrieval.keywordCandidates > 0,
);
assert.equal(hybrid.retrieval.rerankMethod, "RRF (k=60)");
assert.ok(hybrid.hits.some((hit) => hit.documentId === imported.documentId));
const unauthorized = await other.post("/knowledge/search", {
  query: "青梧白鹭混合召回 " + suffix,
  limit: 8,
});
assert.ok(
  !unauthorized.hits.some((hit) => hit.documentId === imported.documentId),
);
console.log(
  "PASS MIDDLEWARE: MinIO original, RabbitMQ import, BM25 + vector RRF and owner isolation",
);

let paused = false;
let course;
try {
  docker("pause", "rabbitmq");
  paused = true;
  course = await admin.post(
    "/admin/courses",
    {
      title: "消息可靠投递课程 " + suffix,
      category: "信息技术",
      level: "入门",
      summary: "ES 和消息队列联动",
      description: "课程索引测试",
      audience: "学员",
      syllabus: "检索|消息",
      hours: 8,
      price: 99,
      icon: "code",
      color: "blue",
    },
    201,
  );
  const before = await student.get(
    "/courses/page?keyword=" + encodeURIComponent(course.title),
  );
  assert.ok(
    before.items.some((row) => row.id === course.id),
    "MySQL fallback while broker paused",
  );
  assert.ok(
    (
      await admin.get(
        "/admin/messaging/events?route=catalog.course.changed&size=100",
      )
    ).items.some(
      (event) => event.aggregateId === course.id && event.status !== "CONSUMED",
    ),
  );
  console.log(
    "PASS MIDDLEWARE: course transaction and MySQL fallback remain usable during RabbitMQ pause",
  );
} finally {
  if (paused) docker("unpause", "rabbitmq");
}
await until(
  () =>
    admin.get("/admin/messaging/events?route=catalog.course.changed&size=100"),
  (page) =>
    page.items.some(
      (event) => event.aggregateId === course.id && event.status === "CONSUMED",
    ),
  60,
  "course index event consumed",
);
const courseIndex = await admin.get("/admin/search/status");
const after = await student.get(
  "/courses/page?keyword=" + encodeURIComponent(course.title),
);
assert.ok(after.items.some((row) => row.id === course.id));
assert.ok(
  (await admin.get("/admin/search/status")).course.queries >
    courseIndex.course.queries,
);
await admin.request("DELETE", "/admin/courses/" + course.id);
await until(
  () =>
    admin.get("/admin/messaging/events?route=catalog.course.changed&size=100"),
  (page) =>
    page.items.filter(
      (event) => event.aggregateId === course.id && event.status === "CONSUMED",
    ).length === 2,
  60,
  "course delete indexed",
);
assert.ok(
  !(
    await student.get(
      "/courses/page?keyword=" + encodeURIComponent(course.title),
    )
  ).items.some((row) => row.id === course.id),
);
console.log(
  "PASS MIDDLEWARE: outbox retry, Elasticsearch course indexing, search and deletion",
);

const activity = await until(
  () => student.get("/search/order-events?size=20"),
  (value) => value.engine === "Elasticsearch" && value.page.items.length > 0,
  60,
  "order activity indexed",
);
assert.ok(activity.page.items.every((event) => event.studentId === owner.id));
const adminActivity = await admin.get("/admin/search/order-events?size=20");
assert.ok(adminActivity.page.total >= activity.page.total);
await until(
  () =>
    admin.get(
      "/admin/messaging/events?route=notification.delivery&status=CONSUMED&size=1",
    ),
  (page) => page.total > 0,
  30,
  "notification event consumed",
);
console.log(
  "PASS MIDDLEWARE: Elasticsearch order activity isolation and asynchronous business notifications",
);
await student.request("DELETE", "/knowledge/documents/" + imported.documentId);
console.log("ALL 6 MIDDLEWARE CHECK GROUPS PASSED");

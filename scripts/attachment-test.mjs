import assert from 'node:assert/strict'

const base = process.argv[2] || 'http://localhost:29888'
const nonce = Date.now().toString(36)
let checks = 0

function pass(label) {
  checks++
  console.log('PASS:', label)
}

class Client {
  cookie = ''
  async request(method, path, body, expected = 200, binary = false) {
    const headers = this.cookie ? { Cookie: this.cookie } : {}
    let payload
    if (body instanceof FormData) payload = body
    else if (body !== undefined) {
      headers['Content-Type'] = 'application/json'
      payload = JSON.stringify(body)
    }
    const response = await fetch(base + '/api' + path, { method, headers, body: payload })
    const cookie = response.headers.get('set-cookie')
    if (cookie) this.cookie = cookie.split(';')[0]
    if (!(Array.isArray(expected) ? expected : [expected]).includes(response.status)) {
      throw new Error(method + ' ' + path + ' expected ' + expected + ' got ' + response.status + ' ' + await response.text())
    }
    if (binary) {
      assert.match(response.headers.get('content-disposition'), /attachment/)
      assert.equal(response.headers.get('cache-control'), 'private, no-store')
      return Buffer.from(await response.arrayBuffer())
    }
    return response.json().catch(() => null)
  }
  login(username, password) { return this.post('/auth/login', { username, password }) }
  get(path, expected = 200) { return this.request('GET', path, undefined, expected) }
  post(path, body, expected = 200) { return this.request('POST', path, body, expected) }
  delete(path, expected = 200) { return this.request('DELETE', path, undefined, expected) }
  download(path) { return this.request('GET', path, undefined, 200, true) }
}

const student = new Client(), other = new Client(), teacher = new Client(), alien = new Client(), admin = new Client()
await Promise.all([
  student.login('student', 'Xuetu123!'), other.login('student2', 'Xuetu123!'),
  teacher.login('teacher', 'Teacher123!'), alien.login('teacher_zhao', 'Teacher123!'),
  admin.login('admin', 'Admin123!'),
])

const bytes = Buffer.from('Xuetu attachment ' + nonce)
const revised = Buffer.from('Xuetu revised ' + nonce)
function form(values = {}, files = []) {
  const data = new FormData()
  for (const [name, value] of Object.entries(values)) data.append(name, String(value))
  files.forEach(([name, content]) => data.append('files', new Blob([content]), name))
  return data
}
const s = '/attachments', t = '/teacher/attachments', a = '/admin/attachments'
const teacherClasses = (await teacher.get('/teacher/dashboard')).classes
const studentClasses = (await student.get('/course-resources/options')).classes
const own = teacherClasses.find(c => studentClasses.some(l => l.id === c.id))
assert.ok(own, 'seeded student must share teacher class')
const assignment = await teacher.post('/teacher/classes/' + own.id + '/assignments', {
  classId: own.id,
  title: 'QA attachment ' + nonce,
  instructions: '上传实验报告',
  deadline: own.endDate + 'T18:00:00',
  maxScore: 100,
})
const materials = t + '/assignments/' + assignment.id + '/materials'
const studentAssignment = s + '/assignments/' + assignment.id
await student.post(studentAssignment + '/materials', form({}, [['task.txt', bytes]]), 403)
await alien.post(materials, form({}, [['task.txt', bytes]]), 403)
await teacher.post(materials, form({}, [['empty.txt', Buffer.alloc(0)]]), 400)
await teacher.post(materials, form({}, [['too-big.bin', Buffer.alloc(8 * 1024 * 1024 + 1)]]), 400)
pass('material upload rejects unauthorized, empty and oversized files')

const saved = await teacher.post(materials, form({}, [['课堂任务.txt', bytes], ['模板.txt', revised]]))
assert.equal(saved.length, 2)
assert.equal(saved[0].name, '课堂任务.txt')
assert.ok(!('objectKey' in saved[0]))
assert.equal((await student.get(studentAssignment)).materials.length, 2)
assert.deepEqual(await student.download(s + '/' + saved[0].id + '/download'), bytes)
assert.deepEqual(await admin.download(a + '/' + saved[1].id + '/download'), revised)
await other.get(s + '/' + saved[0].id + '/download', 403)
await alien.get(t + '/' + saved[0].id + '/download', 403)
pass('task materials persist in MinIO and honor class membership')

await teacher.post(materials, form({}, [['extra1.txt', bytes], ['extra2.txt', bytes]]), 400)
await teacher.delete(materials + '/' + saved[0].id)
await student.get(s + '/' + saved[0].id + '/download', 404)
assert.equal((await student.get(studentAssignment)).materials.length, 1)
pass('material collection enforces count and deletion revokes access')

await other.post(studentAssignment + '/submit', form({}, [['unauthorized.txt', bytes]]), 409)
await student.post(studentAssignment + '/submit', form({}, Array.from({ length: 4 }, (_,i) => ['test'+i+'.txt', bytes])), 400)
const result = await student.post(studentAssignment + '/submit', form({}, [['实验成果.zip', bytes]]))
assert.equal(result.submission.status, 'SUBMITTED')
const submissionId = result.submission.id
const first = (await student.get(studentAssignment)).submission[0]
assert.equal(first.targetId, submissionId)
assert.deepEqual(await teacher.download(t + '/' + first.id + '/download'), bytes)
assert.equal((await teacher.get(t + '/submissions/' + submissionId)).length, 1)
await alien.get(t + '/submissions/' + submissionId, 403)
await other.get(s + '/submissions/' + submissionId, 403)
await other.get(s + '/' + first.id + '/download', 403)
pass('attachment-only assignment submission; grading lecturer and owner access, others denied')

await student.post(studentAssignment + '/submit', form({ content: '修改正文' }))
assert.equal((await student.get(studentAssignment)).submission[0].id, first.id)
const replaced = await student.post(studentAssignment + '/submit', form({ content: '最终版本' }, [['final.txt', revised]]))
assert.equal(replaced.submission.id, submissionId)
const latest = (await student.get(studentAssignment)).submission
assert.equal(latest.length, 1)
assert.notEqual(latest[0].id, first.id)
await student.get(s + '/' + first.id + '/download', 404)
assert.deepEqual(await teacher.download(t + '/' + latest[0].id + '/download'), revised)
pass('text edits preserve attachments; file replacement revokes old file')

await teacher.post('/teacher/submissions/' + submissionId + '/grade', { score: 90, feedback: '通过' })
await student.post(studentAssignment + '/submit', form({}, [['late.txt', bytes]]), 409)
assert.equal((await student.get(studentAssignment)).submission[0].id, latest[0].id)
pass('graded assignment cannot replace submission attachments')

await student.post(s + '/tickets', form({ title: 'invalid', category: '其他' }, [['empty.png', Buffer.alloc(0)]]), 400)
const ticket = await student.post(s + '/tickets', form({ title: 'QA ticket ' + nonce, category: '账户问题' }, [['截图.png', bytes]]))
const firstMessage = ticket.messages[0].id
const ticketPath = '/tickets/' + ticket.id
const attached = await student.get(s + ticketPath)
assert.equal(attached.length, 1)
assert.equal(attached[0].targetId, firstMessage)
assert.deepEqual(await admin.download(a + '/' + attached[0].id + '/download'), bytes)
await other.get(s + ticketPath, 403)
await other.get(s + '/' + attached[0].id + '/download', 403)
await teacher.get(t + ticketPath, 403)
await other.post(s + ticketPath + '/reply', form({ content: 'unauthorized' }, [['x.txt', bytes]]), 403)
pass('ticket creation binds evidence to first message, only owner and admin read')

const response = await admin.post(a + ticketPath + '/reply', form({
  status: 'IN_PROGRESS', priority: 'HIGH',
}, [['教务回复.pdf', revised]]))
assert.equal(response.status, 'IN_PROGRESS')
const messages = await student.get(s + ticketPath)
assert.equal(messages.length, 2)
assert.equal(messages[1].targetId, response.messages.at(-1).id)
assert.deepEqual(await student.download(s + '/' + messages[1].id + '/download'), revised)
const third = await student.post(s + ticketPath + '/reply', form({ content: '补充材料' }, [['补充.txt', bytes]]))
assert.equal((await admin.get(a + ticketPath)).at(-1).targetId, third.messages.at(-1).id)
pass('admin and student replies bind files to their own messages and support downloads')

await student.post(s + ticketPath + '/reply', form({ content: '不应保存' }, [['empty.txt', Buffer.alloc(0)]]), 400)
const persisted = (await student.get('/support/tickets')).find(row => row.id === ticket.id)
assert.equal(persisted.messages.length, third.messages.length)
assert.equal((await admin.get(a + ticketPath)).length, 3)
pass('invalid file does not leave partial ticket messages or attachment rows')

const statistics = await admin.get(a + '/statistics')
assert.ok(statistics.taskMaterials >= 1 && statistics.submissionFiles >= 1 && statistics.ticketFiles >= 3)
await student.get(s + '/statistics', 403)
await teacher.get(t + '/statistics', 403)
pass('attachment operations statistics visible only to admin')

console.log('Business attachment checks passed:', checks)

import assert from 'node:assert/strict'

const base = process.argv[2] || 'http://localhost:29888'
const suffix = String(Date.now()).slice(-8)
const password = 'Concurrent123!'
let checks = 0

function check(condition, label) {
  assert.ok(condition, label)
  checks++
  console.log('PASS CONCURRENT:', label)
}

class Client {
  cookie = ''
  async request(method, path, body) {
    const headers = this.cookie ? { Cookie: this.cookie } : {}
    if (body !== undefined) headers['Content-Type'] = 'application/json'
    const response = await fetch(base + '/api' + path, {
      method,
      headers,
      body: body === undefined ? undefined : JSON.stringify(body),
    })
    const cookie = response.headers.get('set-cookie')
    if (cookie) this.cookie = cookie.split(';')[0]
    return { status: response.status, data: await response.json().catch(() => null) }
  }
  async expect(method, path, body, expected = [200, 201]) {
    const response = await this.request(method, path, body)
    assert.ok(
      expected.includes(response.status),
      method + ' ' + path + ': ' + response.status + ' ' + JSON.stringify(response.data),
    )
    return response.data
  }
  get(path) {
    return this.expect('GET', path)
  }
  post(path, body) {
    return this.expect('POST', path, body)
  }
  async login(username, password) {
    return this.post('/auth/login', { username, password })
  }
}

function date(days) {
  const d = new Date()
  d.setDate(d.getDate() + days)
  return d.toLocaleDateString('sv-SE')
}

function assertStatuses(results, successes, label) {
  const successful = results.filter((r) => r.status === 200 || r.status === 201)
  const conflicts = results.filter((r) => r.status === 409)
  assert.equal(
    successful.length,
    successes,
    label + ' successful count: ' + JSON.stringify(results),
  )
  assert.equal(successful.length + conflicts.length, results.length, label + ' unexpected status')
  return successful
}

const admin = new Client()
await admin.login('admin', 'Admin123!')
const learners = await Promise.all(
  Array.from({ length: 6 }, async (_, i) => {
    const client = new Client()
    const username = 'qa_conc_' + suffix + '_' + i
    await client.post('/auth/register', {
      username,
      password,
      displayName: '并发验收 ' + i,
      email: username + '@example.test',
      phone: '13800138100',
    })
    await client.login(username, password)
    return client
  }),
)
const course = await admin.post('/admin/courses', {
  title: '并发验收课程 ' + suffix,
  category: '信息技术',
  level: '入门',
  summary: '并发容量验证',
  description: '并行事务验证',
  audience: '验收',
  syllabus: '并发',
  hours: 8,
  price: 1200,
  icon: 'code',
  color: 'blue',
})
const classInput = {
  courseId: course.id,
  name: '并发抢位班 ' + suffix,
  instructor: '质量验收讲师',
  location: '线上教室',
  format: '线上',
  schedule: '工作日',
  startDate: date(10),
  endDate: date(25),
  capacity: 2,
}
const training = await admin.post('/admin/classes', classInput)

const results = await Promise.all(
  learners.map((c) => c.request('POST', '/orders', { classId: training.id })),
)
assertStatuses(results, 2, 'six learners compete for two seats')
const winners = results
  .map((r, i) => ({ ...r, client: learners[i] }))
  .filter((r) => r.status === 201 || r.status === 200)
const losers = results
  .map((r, i) => ({ ...r, client: learners[i] }))
  .filter((r) => r.status === 409)
const classAfter = await winners[0].client.get('/classes/' + training.id)
check(
  classAfter.taken === 2 && classAfter.remaining === 0,
  'capacity remains consistent under concurrent enrollment',
)

const alternate = await admin.post('/admin/classes', {
  ...classInput,
  name: '同课程额外班 ' + suffix,
  capacity: 2,
})
const duplicate = await Promise.all([
  winners[0].client.request('POST', '/orders', { classId: alternate.id }),
  winners[0].client.request('POST', '/orders', { classId: alternate.id }),
])
assertStatuses(duplicate, 0, 'existing enrollment cannot duplicate')
check(
  (await winners[0].client.get('/classes/' + alternate.id)).taken === 0,
  'duplicate enrollment cannot occupy extra seats',
)

const coupon = await admin.post('/admin/marketing/campaigns', {
  title: '并发优惠活动 ' + suffix,
  description: '两张限量券',
  discountType: 'FIXED',
  discountValue: 100,
  minSpend: 1000,
  totalStock: 2,
  courseId: course.id,
  startAt: date(-1) + 'T08:00:00',
  endAt: date(20) + 'T22:00:00',
})
await admin.post('/admin/marketing/campaigns/' + coupon.campaign.id + '/activate')
const claims = await Promise.all(
  learners.map((c) => c.request('POST', '/marketing/campaigns/' + coupon.campaign.id + '/claim')),
)
assertStatuses(claims, 2, 'limited coupon race')
const campaign = (await admin.get('/admin/marketing/campaigns')).find(
  (c) => c.campaign.id === coupon.campaign.id,
)
check(
  campaign.remaining === 0 && campaign.campaign.claimedCount === 2,
  'limited coupon inventory cannot oversell',
)

const pending = winners[0].data
const reply = await winners[0].client.post('/assistant/chat', {
  message: '帮我缴费订单 #' + pending.id,
  history: [],
})
const card = reply.actions.find((a) => a.type === 'PAY')
assert.ok(card, 'AI payment confirmation generated')
const confirmations = await Promise.all(
  Array.from({ length: 5 }, () =>
    winners[0].client.request('POST', '/assistant/confirm', {
      token: card.token,
      conversationId: reply.conversationId,
    }),
  ),
)
assertStatuses(confirmations, 1, 'Redis GETDEL confirmation race')
const order = await winners[0].client.get('/orders/' + pending.id)
const ledger = await winners[0].client.get('/finance/transactions?type=PAYMENT')
check(
  order.status === 'PAID' &&
    ledger.items.filter((t) => t.transaction.orderId === pending.id).length === 1,
  'concurrent confirmation creates exactly one payment and one paid order',
)

const waitResults = await Promise.all(
  losers.map((x) => x.client.request('POST', '/waitlist/classes/' + training.id)),
)
assertStatuses(waitResults, losers.length, 'concurrent waitlist joins')
await winners[1].client.post('/orders/' + winners[1].data.id + '/cancel')
const queue = (await admin.get('/admin/waitlist')).filter((q) => q.classId === training.id)
const offered = queue.filter((q) => q.status === 'OFFERED')
check(
  offered.length === 1 && queue.filter((q) => q.status === 'WAITING').length === losers.length - 1,
  'one freed seat promotes exactly one waiting learner',
)
const offeredIndex = waitResults.findIndex((r) => r.data.id === offered[0].id)
assert.ok(offeredIndex >= 0)
const recipient = losers[offeredIndex].client
const another = losers.find((_, i) => i !== offeredIndex).client
const priorityRace = await Promise.all([
  recipient.request('POST', '/waitlist/' + offered[0].id + '/claim'),
  another.request('POST', '/orders', { classId: training.id }),
])
check(
  priorityRace[0].status === 200 && priorityRace[1].status === 409,
  'offered learner retains priority during competing enrollment',
)

console.log('ALL ' + checks + ' CONCURRENCY CHECK GROUPS PASSED')

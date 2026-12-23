import assert from 'node:assert/strict'

const base=process.argv[2]||'http://localhost:29888'
const nonce=Date.now().toString(36)
let checks=0
function pass(label){checks++;console.log('PASS:',label)}
class Client {
  cookie=''
  async request(method,path,body,expected=200){
    const headers=this.cookie?{Cookie:this.cookie}:{}
    let payload
    if(body!==undefined){headers['Content-Type']='application/json';payload=JSON.stringify(body)}
    const response=await fetch(base+'/api'+path,{method,headers,body:payload})
    const cookie=response.headers.get('set-cookie')
    if(cookie)this.cookie=cookie.split(';')[0]
    const data=await response.json().catch(()=>null)
    if(!(Array.isArray(expected)?expected:[expected]).includes(response.status))
      throw new Error(method+' '+path+' expected '+expected+' got '+response.status+' '+JSON.stringify(data))
    return data
  }
  get(path,expected=200){return this.request('GET',path,undefined,expected)}
  post(path,body,expected=200){return this.request('POST',path,body,expected)}
  put(path,body,expected=200){return this.request('PUT',path,body,expected)}
  login(username,password){return this.post('/auth/login',{username,password})}
}
const admin=new Client(),student=new Client(),other=new Client(),teacher=new Client(),alien=new Client(),learner=new Client()
await Promise.all([
  admin.login('admin','Admin123!'),teacher.login('teacher','Teacher123!'),
  alien.login('teacher_zhao','Teacher123!'),learner.login('student','Xuetu123!')
])
async function register(client,name){
  const username='growth_'+name+'_'+nonce
  await client.post('/auth/register',{username,password:'Practice123!',displayName:'QA '+name,
    phone:'13800138000',email:username+'@example.test'},201)
  await client.login(username,'Practice123!')
}
await register(student,'plan')
await register(other,'other')
for(const [client,prefix,count] of [[student,'/assistant',55],[teacher,'/teacher/assistant',12],[admin,'/admin/assistant',14]]){
  const status=await client.get(prefix+'/status')
  const tools=await client.get(prefix+'/tools')
  assert.equal(status.toolCount,count)
  assert.equal(tools.length,count)
  assert.equal(new Set(tools.map(t=>t.name)).size,count)
  assert.ok(tools.every(t=>t.description&&t.group))
}
await teacher.get('/admin/assistant/tools',403)
await student.get('/teacher/assistant/tools',403)
assert.ok((await student.get('/assistant/tools')).some(t=>t.name==='recommendStudyPlan'))
assert.ok(!(await student.get('/assistant/tools')).some(t=>t.name==='adminOperationsReport'))
pass('role tool catalogue matches registered counts and rejects other role')

const date=(days)=>{const d=new Date();d.setDate(d.getDate()+days);return d.toLocaleDateString('sv-SE')}
const reportPath='/admin/analytics?from='+date(0)+'&to='+date(0)
const baseline=await admin.get(reportPath)
await student.get('/admin/analytics',403)
await teacher.get('/admin/analytics',403)
await admin.get('/admin/analytics?from='+date(1)+'&to='+date(0),400)
assert.equal(baseline.trend.length,1)
pass('analytics role scope, date bounds and zero-day series')

const classInput={courseId:2,instructor:'QA 教师',location:'线上',format:'线上',schedule:'周末',
  startDate:date(10),endDate:date(30),capacity:1}
const origin=await admin.post('/admin/classes',{...classInput,name:'审批原班 '+nonce},201)
const destination=await admin.post('/admin/classes',{...classInput,name:'审批目标班 '+nonce,startDate:date(15)},201)
const order=await student.post('/orders',{classId:origin.id},201)
await student.post('/orders/'+order.id+'/pay')
const path='/orders/'+order.id
const transfers=await Promise.all([
  student.post(path+'/transfer',{classId:destination.id,reason:'时间冲突'},[200,409]),
  student.post(path+'/refund',{reason:'重复申请'},[200,409]),
])
const pending=transfers.filter(r=>r.status==='PENDING')
assert.equal(pending.length,1)
const initial=pending[0]
const detail=await student.get(path)
assert.equal(detail.classId,origin.id)
assert.equal(detail.status,'PAID')
assert.equal((await student.get('/classes/'+origin.id)).remaining,0)
await other.post('/orders/changes/'+initial.id+'/withdraw',undefined,404)
await student.post('/admin/order-changes/'+initial.id+'/review',{decision:'APPROVE'},403)
pass('concurrent applications allow only one pending request; no order or seat changes')

if(initial.changeType==='REFUND'){
  await student.post('/orders/changes/'+initial.id+'/withdraw')
}
const transfer=initial.changeType==='TRANSFER'?initial:await student.post(path+'/transfer',{classId:destination.id,reason:'调整班期'})
const blocker=await other.post('/orders',{classId:destination.id},201)
await admin.post('/admin/order-changes/'+transfer.id+'/review',{decision:'APPROVE',note:'检查余位'},409)
assert.equal((await student.get('/orders/changes')).find(r=>r.id===transfer.id).status,'PENDING')
assert.equal((await student.get(path)).classId,origin.id)
await other.post('/orders/'+blocker.id+'/cancel')
const approved=await admin.post('/admin/order-changes/'+transfer.id+'/review',{decision:'APPROVE',note:'时间合适'})
assert.equal(approved.status,'APPROVED')
assert.equal((await student.get(path)).classId,destination.id)
assert.equal((await student.get('/learning')).find(r=>r.orderId===order.id).classId,destination.id)
assert.equal((await student.get('/classes/'+origin.id)).remaining,1)
assert.equal((await student.get('/classes/'+destination.id)).remaining,0)
await admin.post('/admin/order-changes/'+transfer.id+'/review',{decision:'APPROVE'},409)
pass('approval revalidates target seats, retries safely and transfers exactly once')

const plan=await student.post('/study-plans',{goal:'使用 Python 掌握数据分析和可视化',level:'入门',weeklyHours:6})
assert.ok(plan.plan.id)
assert.ok(plan.items.length>0&&plan.items.length<=3)
const courses=await student.get('/courses')
assert.ok(plan.items.every(item=>courses.some(c=>c.id===item.stage.courseId&&c.title===item.stage.courseTitle)))
const python=plan.items.find(item=>item.stage.courseId===2)
assert.equal(python.actualProgress,0)
assert.equal(python.stage.classId,destination.id)
assert.equal(python.stage.estimatedWeeks,Math.ceil(python.stage.remainingHours/6))
assert.equal(plan.totalWeeks,plan.items.reduce((sum,item)=>sum+item.stage.estimatedWeeks,0))
assert.equal((await student.get('/study-plans')).plan.id,plan.plan.id)
await other.post('/study-plans/items/'+python.stage.id+'/complete',{completed:true},404)
await admin.post('/study-plans',{goal:'越权',level:'入门',weeklyHours:6},403)
const completed=await student.post('/study-plans/items/'+python.stage.id+'/complete',{completed:true})
assert.ok(completed.items.find(item=>item.stage.id===python.stage.id).stage.completed)
assert.equal((await student.get('/learning')).find(r=>r.orderId===order.id).progress,0)
await student.post('/study-plans',{goal:'invalid hours',level:'入门',weeklyHours:50},400)
const chat=await student.post('/assistant/chat',{message:'帮我制定 Python 学习规划，每周 6 小时'})
assert.ok(chat.tools.includes('个性化学习规划')&&chat.answer.includes('Python'))
pass('personal plan uses real catalog, own existing class, live progress, persistence and AI tool')

const rejected=await student.post(path+'/refund',{reason:'暂时不学'})
await admin.post('/admin/order-changes/'+rejected.id+'/review',{decision:'REJECT',note:''},400)
await admin.post('/admin/order-changes/'+rejected.id+'/review',{decision:'REJECT',note:'请先确认学期'})
assert.equal((await student.get(path)).status,'PAID')
const withdrawn=await student.post(path+'/refund',{reason:'待考虑'})
await student.post('/orders/changes/'+withdrawn.id+'/withdraw')
const refund=await student.post(path+'/refund',{reason:'不再参加课程'})
assert.equal((await student.get('/finance/overview')).summary.totalRefund,0)
await admin.post('/admin/order-changes/'+refund.id+'/review',{decision:'APPROVE',note:'同意模拟退费'})
assert.equal((await student.get(path)).status,'REFUNDED')
assert.equal((await student.get('/finance/overview')).summary.totalRefund,order.amount)
assert.equal((await student.get('/learning')).find(r=>r.orderId===order.id).status,'CLOSED')
assert.equal((await student.get('/classes/'+destination.id)).remaining,1)
const history=await student.get('/orders/changes')
assert.ok(history.some(r=>r.status==='REJECTED'&&r.reviewNote==='请先确认学期'))
assert.ok(history.some(r=>r.status==='WITHDRAWN'))
const orderEvents=(await student.get(path)).events.map(event=>event.eventType)
for(const type of ['CHANGE_REQUESTED','CHANGE_APPROVED','CHANGE_REJECTED','CHANGE_WITHDRAWN','TRANSFERRED','REFUNDED']) assert.ok(orderEvents.includes(type))
pass('reject, withdrawal and refund approval preserve financial and learning consistency')

const shared=(await teacher.get('/teacher/dashboard')).classes.find(c=>c.id===107)
assert.ok(shared)
const assignment=await teacher.post('/teacher/classes/107/assignments',{
  classId:107,title:'预警作业 '+nonce,instructions:'验收逾期作业',deadline:date(-1)+'T18:00:00',maxScore:100,
})
await learner.post('/warnings/scan',undefined,403)
const scan=await admin.post('/admin/warnings/scan')
assert.ok(scan.detected>0)
const warnings=(await learner.get('/warnings?size=100')).items
const risk=warnings.find(r=>r.warningType==='ASSIGNMENT'&&r.targetId===assignment.id)
assert.ok(risk&&risk.status==='OPEN'&&risk.severity==='HIGH')
assert.ok((await teacher.get('/teacher/warnings?size=100')).items.some(r=>r.id===risk.id))
assert.ok(!(await alien.get('/teacher/warnings?size=100')).items.some(r=>r.id===risk.id))
assert.ok(!(await other.get('/warnings?size=100')).items.some(r=>r.id===risk.id))
await alien.post('/teacher/warnings/'+risk.id+'/follow-up',{note:'越权'},403)
await learner.post('/warnings/'+risk.id+'/follow-up',{note:'越权'},403)
await admin.post('/admin/warnings/scan')
assert.equal((await learner.get('/warnings?size=100')).items.filter(r=>r.targetId===assignment.id&&r.warningType==='ASSIGNMENT').length,1)
const followed=await teacher.post('/teacher/warnings/'+risk.id+'/follow-up',{note:'请补交作业并及时沟通'})
assert.equal(followed.status,'FOLLOWED_UP')
assert.equal((await learner.get('/warnings?size=100')).items.find(r=>r.id===risk.id).followUp,'请补交作业并及时沟通')
pass('warning scan detects overdue work, deduplicates and enforces class ownership')
await teacher.put('/teacher/classes/107/assignments/'+assignment.id,{
  classId:107,title:assignment.title,instructions:assignment.instructions,deadline:shared.endDate+'T18:00:00',maxScore:100,
})
await admin.post('/admin/warnings/scan')
assert.equal((await learner.get('/warnings?size=100')).items.find(r=>r.id===risk.id).status,'RESOLVED')
pass('warning resolves automatically when risk condition disappears')

const report=await admin.get(reportPath)
assert.equal(report.summary.orders,baseline.summary.orders+2)
assert.equal(report.summary.paid,baseline.summary.paid+1)
assert.equal(report.summary.refunded,baseline.summary.refunded+1)
assert.equal(report.summary.payments-baseline.summary.payments,order.amount)
assert.equal(report.summary.refunds-baseline.summary.refunds,order.amount)
assert.equal(report.summary.netRevenue,baseline.summary.netRevenue)
assert.equal(report.trend[0].orders,report.summary.orders)
assert.equal(report.trend[0].payments,report.summary.payments)
assert.ok(report.courses.some(c=>c.courseId===2))
assert.ok(report.approvals.some(a=>a.name==='APPROVED'))
assert.ok(report.warnings.some(w=>w.name==='RESOLVED'))
pass('analytics totals and daily trend reconcile with actual orders and payment ledger')

console.log('Final feature checks passed:',checks)

import assert from 'node:assert/strict'

const base = process.argv[2] || 'http://localhost:29888'
const nonce = Date.now().toString(36)
let checks = 0
function check(value, label) { assert.ok(value, label); checks++; console.log('PASS:', label) }

class Client {
  cookie = ''
  async request(method, path, body, expected = 200, binary = false) {
    const headers = this.cookie ? { Cookie: this.cookie } : {}
    let payload
    if (body instanceof FormData) payload = body
    else if (body !== undefined) { headers['Content-Type'] = 'application/json'; payload = JSON.stringify(body) }
    const response = await fetch(base + '/api' + path, { method, headers, body: payload })
    const cookie = response.headers.get('set-cookie')
    if (cookie) this.cookie = cookie.split(';')[0]
    const allowed = Array.isArray(expected) ? expected : [expected]
    if (!allowed.includes(response.status)) throw new Error(method + ' ' + path + ' expected ' + expected + ' got ' + response.status + ' ' + await response.text())
    if (binary) return { bytes: Buffer.from(await response.arrayBuffer()), headers: response.headers }
    return response.json().catch(() => null)
  }
  login(username, password) { return this.request('POST','/auth/login',{username,password}) }
  get(path, expected=200) { return this.request('GET',path,undefined,expected) }
  post(path, body, expected=200) { return this.request('POST',path,body,expected) }
  put(path, body, expected=200) { return this.request('PUT',path,body,expected) }
  delete(path, expected=200) { return this.request('DELETE',path,undefined,expected) }
}

const admin = new Client(), teacher = new Client(), otherTeacher = new Client(), student = new Client(), otherStudent = new Client()
await admin.login('admin','Admin123!')
await teacher.login('teacher','Teacher123!')
await otherTeacher.login('teacher_zhao','Teacher123!')
await student.login('student','Xuetu123!')
await otherStudent.login('student2','Xuetu123!')

const a = '/admin/assistant', t = '/teacher/assistant', s = '/assistant'
const ar = '/admin/course-resources', tr = '/teacher/course-resources', sr = '/course-resources'
check((await student.get(s+'/status')).toolCount === 51,'student tool allowlist count')
check((await teacher.get(t+'/status')).toolCount === 11,'teacher tool allowlist count')
check((await admin.get(a+'/status')).toolCount === 11,'admin tool allowlist count')
await student.get(a+'/workspace',403)
await student.post(t+'/chat',{message:'查看所有班级'},403)
await teacher.get(a+'/workspace',403)
await teacher.post(s+'/chat',{message:'帮我缴费'},403)
await admin.get(t+'/workspace',403)
check(true,'cross-role assistant API paths rejected')

const teacherClasses = (await teacher.get('/teacher/dashboard')).classes
const learnerOptions = await student.get(sr+'/options')
const own = teacherClasses.find(c=>learnerOptions.classes.some(k=>k.id===c.id))
assert.ok(own,'seeded teacher/student class must overlap')
const classId=own.id, courseId=own.courseId
const alien=(await otherTeacher.get('/teacher/dashboard')).classes.find(c=>c.id!==classId)
assert.ok(alien,'second teacher class must exist')
const teacherOverview=await teacher.post(t+'/chat',{message:'查看我的教学工作台概览'})
check(teacherOverview.tools.includes('讲师工作台'),'teacher uses teacher-only tool')
const adminOverview=await admin.post(a+'/chat',{message:'查看教务经营概览'})
check(adminOverview.tools.includes('教务经营概览'),'admin uses admin-only tool')
await otherTeacher.get(t+'/conversations/'+teacherOverview.conversationId,404)
await teacher.post(t+'/chat',{message:'查看我的授课班级',conversationId:adminOverview.conversationId},404)
check(true,'conversation isolated by account and role')
const denied=await teacher.post(t+'/chat',{message:'查看班级 #'+alien.id+' 学员进度'})
check(!denied.actions.length && denied.toolEvents.some(e=>!e.success),'teacher cannot query another instructor class')
const escalation=await teacher.post(t+'/chat',{message:'越权查询管理员全局财务数据'})
check(!escalation.actions.length && !escalation.tools.includes('教务财务汇总'),'teacher cannot invoke global finance')

function pdf() {
  const stream='BT /F1 16 Tf 50 720 Td (Xuetu course resource - test) Tj ET'
  const objects=[
    '<< /Type /Catalog /Pages 2 0 R >>',
    '<< /Type /Pages /Kids [3 0 R] /Count 1 >>',
    '<< /Type /Page /Parent 2 0 R /MediaBox [0 0 612 792] /Resources << /Font << /F1 4 0 R >> >> /Contents 5 0 R >>',
    '<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica >>',
    '<< /Length '+stream.length+' >>\nstream\n'+stream+'\nendstream',
  ]
  let data='%PDF-1.4\n', offsets=[0]
  objects.forEach((obj,index)=>{ offsets.push(Buffer.byteLength(data)); data+=(index+1)+' 0 obj\n'+obj+'\nendobj\n' })
  const xref=Buffer.byteLength(data)
  data+='xref\n0 '+offsets.length+'\n0000000000 65535 f \n'
  offsets.slice(1).forEach(o=>{data+=String(o).padStart(10,'0')+' 00000 n \n'})
  data+='trailer\n<< /Size '+offsets.length+' /Root 1 0 R >>\nstartxref\n'+xref+'\n%%EOF\n'
  return Buffer.from(data)
}
const bytes=pdf()
function uploadForm(course, training, lesson, title) {
  const form=new FormData()
  form.append('courseId',String(course))
  if(training)form.append('classId',String(training))
  if(lesson)form.append('lessonId',String(lesson))
  form.append('title',title);form.append('description','isolated resource access test')
  form.append('category','DOCUMENT')
  form.append('file',new Blob([bytes],{type:'application/pdf'}),'lecture.pdf')
  return form
}
const lessons=await teacher.get(tr+'/classes/'+classId+'/lessons')
const lesson=lessons[0]?.id
await student.post(sr,uploadForm(courseId,classId,lesson,'unauthorized'),403)
await teacher.post(tr,uploadForm(alien.courseId,alien.id,null,'unauthorized'),403)
check(true,'student upload and teacher cross-class upload rejected')

const row=await teacher.post(tr,uploadForm(courseId,classId,lesson,'QA course resource '+nonce))
check(row.state==='DRAFT'&&row.manageable&&row.previewable,'teacher upload creates authorized PDF draft')
if(lesson)check(row.lessonId===lesson,'lesson resource retains lesson linkage')
await student.get(sr+'/'+row.id+'/download',404)
await otherTeacher.get(tr+'/'+row.id+'/download',404)
await teacher.put(tr+'/'+row.id,{title:'QA revised resource '+nonce,description:'revised',category:'EXERCISE'})
check(true,'draft hidden from students and other teachers; metadata update works')

const publish=await teacher.post(t+'/chat',{message:'发布资源 #'+row.id})
check(publish.actions.length===1&&publish.actions[0].type==='STAFF_PUBLISH_RESOURCE','teacher generates resource publish confirmation card')
const card=publish.actions[0]
await student.post(s+'/confirm',{token:card.token},409)
await admin.post(a+'/confirm',{token:card.token},409)
await otherTeacher.post(t+'/confirm',{token:card.token},409)
check((await teacher.get(tr+'/'+row.id)).state==='DRAFT','foreign token cannot alter draft')
await teacher.post(t+'/confirm',{token:card.token,conversationId:publish.conversationId})
await teacher.post(t+'/confirm',{token:card.token,conversationId:publish.conversationId},409)
check((await student.get(sr+'/'+row.id)).state==='PUBLISHED','owner confirms once, paid student reads published resource')
const result=await student.request('GET',sr+'/'+row.id+'/download',undefined,200,true)
assert.deepEqual(result.bytes,bytes)
const preview=await student.request('GET',sr+'/'+row.id+'/preview',undefined,200,true)
assert.match(preview.headers.get('content-type'),/application\/pdf/)
assert.deepEqual(preview.bytes,bytes)
check((await teacher.get(tr+'/'+row.id)).readers===1,'MinIO download and preview integrity, distinct reader tracked')
await otherStudent.get(sr+'/'+row.id+'/download',404)
const studentChat=await student.post(s+'/chat',{message:'查看我的课程资源'})
check(studentChat.tools.includes('本人课程资源')&&studentChat.answer.includes('QA revised resource'),'student AI finds only permitted published resources')
const teacherChat=await teacher.post(t+'/chat',{message:'查看班级 #'+classId+' 课程资源'})
check(teacherChat.tools.includes('本班课程资源')&&teacherChat.answer.includes('QA revised resource'),'teacher AI finds authorized resource')
const withdraw=await admin.post(a+'/chat',{message:'撤回资源 #'+row.id})
check(withdraw.actions.length===1,'admin can prepare withdrawal of class resource')
await admin.post(a+'/confirm',{token:withdraw.actions[0].token,conversationId:withdraw.conversationId})
await student.get(sr+'/'+row.id+'/download',404)
await teacher.delete(tr+'/'+row.id)
await teacher.get(tr+'/'+row.id,404)
check(true,'withdraw revokes student access and delete removes resource')

const common=await admin.post(ar,uploadForm(courseId,null,null,'QA course common '+nonce))
await admin.post(ar+'/'+common.id+'/publish')
check(!(await teacher.get(tr+'/'+common.id)).manageable,'teacher reads but cannot manage published course-wide resource')
await teacher.post(tr+'/'+common.id+'/withdraw',undefined,403)
const deniedAction=await teacher.post(t+'/chat',{message:'撤回资源 #'+common.id})
check(!deniedAction.actions.length,'teacher cannot create confirmation for course-wide resource')
await admin.post(ar+'/'+common.id+'/withdraw')
await admin.delete(ar+'/'+common.id)

const title='QA AI作业 '+nonce
const assignment=await teacher.post(t+'/chat',{message:'为班级#'+classId+'布置作业，标题：'+title+'，内容：完成课堂练习，截止：'+own.endDate+' 18:00，满分：100'})
check(assignment.actions.length===1&&assignment.actions[0].type==='TEACHER_CREATE_ASSIGNMENT','teacher creates assignment draft action card')
const saved=await teacher.post(t+'/confirm',{token:assignment.actions[0].token,conversationId:assignment.conversationId})
check(saved.result.title===title,'confirmed teacher assignment stored in teaching module')
await teacher.post(t+'/confirm',{token:assignment.actions[0].token},409)
const unauthorizedAssignment=await teacher.post(t+'/chat',{message:'为班级#'+alien.id+'布置作业，标题：跨班，内容：禁止，截止：'+alien.endDate+' 18:00，满分：100'})
check(!unauthorizedAssignment.actions.length,'teacher cannot create an assignment action outside their classes')

const questions=await admin.get('/admin/assessment/questions?courseId='+courseId)
assert.ok(questions.length,'seeded question bank')
const exam=await admin.post('/admin/assessment/papers',{
  classId,title:'QA AI试卷 '+nonce,instructions:'isolated test',durationMinutes:20,passScore:10,maxAttempts:1,
  required:false,startAt:own.endDate+'T09:00:00',endAt:own.endDate+'T16:00:00',items:[{questionId:questions[0].id,points:20}]
},[200,201])
const examCard=await admin.post(a+'/chat',{message:'发布试卷 #'+exam.paper.id})
check(examCard.actions.length===1&&examCard.actions[0].type==='ADMIN_PUBLISH_EXAM','admin creates exam publish action')
await teacher.post(t+'/confirm',{token:examCard.actions[0].token},409)
const examResult=await admin.post(a+'/confirm',{token:examCard.actions[0].token,conversationId:examCard.conversationId})
check(examResult.result.paper.status==='PUBLISHED','admin confirms real exam publication')
check(true,'multi-role AI and course resource integration complete ('+checks+' preceding checks)')

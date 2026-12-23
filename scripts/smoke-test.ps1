param([string]$BaseUrl='http://localhost:18088')
$ErrorActionPreference='Stop'
function Call-Api {
  param([string]$Method,[string]$Path,[Microsoft.PowerShell.Commands.WebRequestSession]$Session,$Body=$null)
  $params=@{Uri="$BaseUrl/api$Path";Method=$Method;WebSession=$Session;ContentType='application/json; charset=utf-8'}
  if($null -ne $Body){$params.Body=($Body | ConvertTo-Json -Depth 12 -Compress)}
  Invoke-RestMethod @params
}
function Assert-That([bool]$Condition,[string]$Name){if(-not $Condition){throw "FAIL: $Name"};Write-Host "PASS: $Name" -ForegroundColor Green}
function Expect-Status([int]$Code,[scriptblock]$Action,[string]$Name){
  $actual=0
  try{& $Action | Out-Null}catch{if($_.Exception.Response){$actual=[int]$_.Exception.Response.StatusCode}else{throw}}
  Assert-That ($actual -eq $Code) $Name
}
function Session-Login([string]$Username,[string]$Password){
  $session=[Microsoft.PowerShell.Commands.WebRequestSession]::new()
  $profile=Call-Api POST '/auth/login' $session @{username=$Username;password=$Password}
  Assert-That ($profile.username -eq $Username) "login $Username"
  return ,$session
}
$student=Session-Login 'student2' 'Xuetu123!'
$other=Session-Login 'student' 'Xuetu123!'
$admin=Session-Login 'admin' 'Admin123!'
Assert-That ((Call-Api GET '/auth/me' $student).role -eq 'STUDENT') 'student role'
Assert-That ((Call-Api GET '/auth/me' $admin).role -eq 'ADMIN') 'admin role'
Expect-Status 403 {Call-Api GET '/admin/dashboard' $student} 'student cannot access admin'
Assert-That ((Call-Api GET '/admin/dashboard' $admin).courses -ge 8) 'admin dashboard'
Assert-That ((Call-Api GET '/courses' $student).Count -ge 8) 'catalog data'
$before=Call-Api GET '/classes/103' $student
$targetBefore=Call-Api GET '/classes/104' $student
$eligibility=Call-Api GET '/orders/eligibility/103' $student
Assert-That $eligibility.eligible 'can enroll Python'
$reply=Call-Api POST '/assistant/chat' $student @{message='帮我报名 Python 周末班';history=@()}
Assert-That ($reply.actions.Count -eq 1 -and $reply.actions[0].type -eq 'ENROLL') 'natural language enrollment tool'
$card=$reply.actions[0].token
Expect-Status 409 {Call-Api POST '/assistant/confirm' $other @{token=$card}} 'AI card ownership isolation'
$created=(Call-Api POST '/assistant/confirm' $student @{token=$card}).result
Assert-That ($created.status -eq 'PENDING' -and $created.classId -eq 103) 'AI confirms actual enrollment'
Expect-Status 409 {Call-Api POST '/assistant/confirm' $student @{token=$card}} 'Redis card single-use'
Assert-That ((Call-Api GET '/classes/103' $student).remaining -eq ($before.remaining-1)) 'seat reserved'
Expect-Status 404 {Call-Api GET "/orders/$($created.id)" $other} 'order ownership isolation'
Expect-Status 409 {Call-Api POST '/orders' $student @{classId=104}} 'duplicate active course blocked'
$payReply=Call-Api POST '/assistant/chat' $student @{message="帮我给订单 #$($created.id) 缴费";history=@()}
Assert-That ($payReply.actions[0].type -eq 'PAY') 'natural language payment tool'
$paid=(Call-Api POST '/assistant/confirm' $student @{token=$payReply.actions[0].token}).result
Assert-That ($paid.status -eq 'PAID') 'simulated payment'
$learning=Call-Api GET '/learning' $student
Assert-That (($learning | Where-Object orderId -eq $created.id).status -eq 'ACTIVE') 'learning record auto-created'
$transferReply=Call-Api POST '/assistant/chat' $student @{message="帮我将订单 #$($created.id) 转班到班级 #104";history=@()}
Assert-That ($transferReply.actions[0].type -eq 'TRANSFER') 'natural language transfer tool'
$transferRequest=(Call-Api POST '/assistant/confirm' $student @{token=$transferReply.actions[0].token}).result
Assert-That ($transferRequest.status -eq 'PENDING' -and (Call-Api GET "/orders/$($created.id)" $student).classId -eq 103) 'AI submits transfer request without changing order'
$null=Call-Api POST "/admin/order-changes/$($transferRequest.id)/review" $admin @{decision='APPROVE';note='验收通过'}
$transferred=Call-Api GET "/orders/$($created.id)" $student
Assert-That ($transferred.classId -eq 104) 'approved transfer updates order'
Assert-That ((Call-Api GET '/classes/103' $student).remaining -eq $before.remaining) 'old seat released'
Assert-That ((Call-Api GET '/classes/104' $student).remaining -eq ($targetBefore.remaining-1)) 'new seat reserved'
$learning=Call-Api GET '/learning' $student
Assert-That (($learning | Where-Object orderId -eq $created.id).classId -eq 104) 'transfer updates learning'
$refundReply=Call-Api POST '/assistant/chat' $student @{message="帮我退费订单 #$($created.id)";history=@()}
Assert-That ($refundReply.actions[0].type -eq 'REFUND') 'natural language refund tool'
$refundRequest=(Call-Api POST '/assistant/confirm' $student @{token=$refundReply.actions[0].token}).result
Assert-That ($refundRequest.status -eq 'PENDING' -and (Call-Api GET "/orders/$($created.id)" $student).status -eq 'PAID') 'AI submits refund request without refunding'
$null=Call-Api POST "/admin/order-changes/$($refundRequest.id)/review" $admin @{decision='APPROVE';note='验收通过'}
$refunded=Call-Api GET "/orders/$($created.id)" $student
Assert-That ($refunded.status -eq 'REFUNDED') 'approved simulated refund'
Assert-That ((Call-Api GET '/classes/104' $student).remaining -eq $targetBefore.remaining) 'refund restores seat'
Assert-That (((Call-Api GET '/learning' $student) | Where-Object orderId -eq $created.id).status -eq 'CLOSED') 'refund closes learning record'
$search=Call-Api POST '/knowledge/search' $student @{query='退费条件以及转班规则';limit=5}
Assert-That ($search.hits.Count -gt 0) 'Qdrant knowledge retrieval'
$doc=$null
try{
  $doc=Call-Api POST '/knowledge/documents' $student @{title='实训验证资料';source='自动化验收';body='星河蓝桥职教实训专有关键词。星河蓝桥职教实训报名验证规则。'}
  $hit=Call-Api POST '/knowledge/search' $student @{query='星河蓝桥职教实训专有关键词';limit=5}
  Assert-That (@($hit.hits | Where-Object documentId -eq $doc.id).Count -gt 0) 'custom document indexed and retrieved'
  Assert-That (@((Call-Api GET '/knowledge/documents' $other) | Where-Object id -eq $doc.id).Count -eq 0) 'personal document listing isolated'
  $otherHit=Call-Api POST '/knowledge/search' $other @{query='星河蓝桥职教实训专有关键词';limit=5}
  Assert-That (@($otherHit.hits | Where-Object documentId -eq $doc.id).Count -eq 0) 'personal vector retrieval isolated'
  Assert-That (@((Call-Api GET '/admin/knowledge/documents' $admin) | Where-Object id -eq $doc.id).Count -eq 0) 'admin does not read personal knowledge'
}finally{
 if($doc){Call-Api DELETE "/knowledge/documents/$($doc.id)" $student | Out-Null}
}
Assert-That (@((Call-Api GET ('/admin/orders/page?keyword=' + [uri]::EscapeDataString($created.orderNo)) $admin).items | Where-Object {$_.order.id -eq $created.id}).Count -eq 1) 'admin order audit'
$testCourse=$null
$testClass=$null
try{
 $testCourse=Call-Api POST '/admin/courses' $admin @{title='自动化验收临时课程';category='信息技术';level='入门';summary='验收临时课程';description='验证课程配置接口';audience='测试';syllabus='概览|实践';hours=8;price=100;icon='code';color='blue'}
 Assert-That ($testCourse.id -gt 8) 'admin creates course'
 $start=(Get-Date).AddDays(40).ToString('yyyy-MM-dd')
 $end=(Get-Date).AddDays(50).ToString('yyyy-MM-dd')
 $classInput=@{courseId=$testCourse.id;name='临时开班';instructor='测试教师';location='在线直播教室';format='线上';schedule='周末';startDate=$start;endDate=$end;capacity=10}
 $testClass=Call-Api POST '/admin/classes' $admin $classInput
 Assert-That ($testClass.remaining -eq 10) 'admin creates class'
 $classInput.capacity=12
 $classEdited=Call-Api PUT "/admin/classes/$($testClass.id)" $admin $classInput
 Assert-That ($classEdited.capacity -eq 12) 'admin edits class capacity'
 Assert-That ((Call-Api GET "/classes/$($testClass.id)" $student).remaining -eq 12) 'student sees admin changes'
 Expect-Status 409 {Call-Api DELETE "/admin/courses/$($testCourse.id)" $admin} 'course with class cannot be deleted'
}finally{
 if($testClass){Call-Api DELETE "/admin/classes/$($testClass.id)" $admin | Out-Null}
 if($testCourse){Call-Api DELETE "/admin/courses/$($testCourse.id)" $admin | Out-Null}
}
Write-Host 'ALL CHECKS PASSED' -ForegroundColor Cyan



import { ArrowRight, Award, CalendarDays, ClipboardCheck, Clock3, FileQuestion } from 'lucide-react'
import { useState } from 'react'
import { Link, useNavigate } from 'react-router-dom'
import { dateTime, message } from '../../../shared/api'
import { Empty, LoadState, useToast } from '../../../shared/ui'
import { useRequest } from '../../../shared/useRequest'
import { assessmentApi } from '../api'
import { GrowthIllustration } from '../../../shared/illustrations/GrowthIllustration'

export function AssessmentPage() {
  const request = useRequest(assessmentApi.exams)
  const navigate = useNavigate()
  const toast = useToast()
  const [busy, setBusy] = useState<number>()
  const exams = request.data || []

  async function start(paperId: number) {
    setBusy(paperId)
    try {
      const attempt = await assessmentApi.start(paperId)
      navigate('/assessment/attempt/' + attempt.attempt.id)
    } catch (error) {
      toast(message(error), 'error')
      request.refresh()
    } finally {
      setBusy(undefined)
    }
  }

  return (
    <div className="exam-space">
      <header className="exam-intro">
        <div>
          <span className="workspace-kicker">ASSESSMENT</span>
          <h1>考试中心</h1>
          <p>每一次测验，都是对学习成果的检验。</p>
          <div className="exam-inline-summary">
            <span>
              <FileQuestion size={17} /> {exams.length} 门测验
            </span>
            <span>
              <ClipboardCheck size={17} /> {exams.filter((e) => e.availability === 'OPEN').length}{' '}
              门开放
            </span>
            <span>
              <Award size={17} /> {exams.filter((e) => e.attempts.some((a) => a.passed)).length}{' '}
              门通过
            </span>
          </div>
        </div>
        <GrowthIllustration className="exam-intro-art" />
      </header>
      <div className="exam-workspace">
        <aside className="exam-rules-rail">
          <h3>考试安排</h3>
          <div>
            <CalendarDays size={18} />
            <p>在开放时间内参加相应课程测验。</p>
          </div>
          <div>
            <Clock3 size={18} />
            <p>开始后按规定时长作答并及时提交。</p>
          </div>
          <div>
            <Award size={18} />
            <p>通过必考测验是领取结业证书的条件之一。</p>
          </div>
          <Link className="text-link" to="/teaching">
            返回教学中心 <ArrowRight size={15} />
          </Link>
        </aside>
        <section className="exam-main">
          <div className="secondary-section-title">
            <h2>我的考试</h2>
            <span>{exams.length} 门</span>
          </div>
          <LoadState {...request} retry={request.refresh}>
            {exams.length ? (
              <div className="exam-grid">
                {exams.map((e) => (
                  <article className="panel exam-card" key={e.paperId}>
                    <div className="exam-card-heading">
                      <span className="course-icon purple">
                        <ClipboardCheck size={24} />
                      </span>
                      <span
                        className={
                          'badge ' +
                          (e.availability === 'OPEN'
                            ? 'open'
                            : e.availability === 'CLOSED'
                              ? 'ended'
                              : 'pending')
                        }
                      >
                        <span className="badge-dot" />
                        {e.availability === 'OPEN'
                          ? '考试开放'
                          : e.availability === 'UPCOMING'
                            ? '未开始'
                            : '已结束'}
                      </span>
                    </div>
                    <h2>{e.title}</h2>
                    <p>
                      {e.courseTitle} · {e.className}
                    </p>
                    <div className="exam-meta">
                      <span>
                        <Clock3 size={16} />
                        {e.durationMinutes} 分钟
                      </span>
                      <span>
                        <Award size={16} />
                        总分 {e.totalScore} / 及格 {e.passScore}
                      </span>
                      <span>
                        <CalendarDays size={16} />
                        截至 {dateTime(e.endAt)}
                      </span>
                    </div>
                    <div className="exam-rules">
                      <span className="tag">{e.required ? '结业必考' : '练习测验'}</span>
                      <small>
                        尝试次数 {e.attempts.length}/{e.maxAttempts}
                      </small>
                    </div>
                    <div className="exam-history">
                      {e.attempts.map((a) => (
                        <Link
                          key={a.id}
                          className="exam-history-row"
                          to={'/assessment/attempt/' + a.id}
                        >
                          <span>
                            第 {a.attemptNo} 次 ·{' '}
                            {a.status === 'IN_PROGRESS'
                              ? '进行中'
                              : a.status === 'EXPIRED'
                                ? '超时结束'
                                : a.score + ' 分'}
                          </span>
                          <span className={a.passed ? 'text-success' : 'muted'}>
                            {a.passed ? '已通过' : a.status === 'SUBMITTED' ? '查看解析' : '详情'}{' '}
                            <ArrowRight size={14} />
                          </span>
                        </Link>
                      ))}
                    </div>
                    <button
                      className="button primary exam-start"
                      disabled={!e.canStart || busy === e.paperId}
                      onClick={() => start(e.paperId)}
                    >
                      {busy === e.paperId
                        ? '正在进入…'
                        : e.attempts.some((a) => a.status === 'IN_PROGRESS')
                          ? '继续考试'
                          : '开始考试'}{' '}
                      <ArrowRight size={17} />
                    </button>
                  </article>
                ))}
              </div>
            ) : (
              <div className="panel">
                <Empty
                  title="暂无考试安排"
                  detail="教务发布试卷后，已报名的学员可在这里参加测验。"
                />
              </div>
            )}
          </LoadState>
        </section>
      </div>
    </div>
  )
}

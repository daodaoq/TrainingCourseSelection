import { ArrowLeft, Award, CheckCircle2, Clock3 } from 'lucide-react'
import { useEffect, useRef, useState } from 'react'
import { Link, useParams } from 'react-router-dom'
import { dateTime, message } from '../../../shared/api'
import { LoadState, Modal, PageHeader, useToast } from '../../../shared/ui'
import { useRequest } from '../../../shared/useRequest'
import { assessmentApi } from '../api'
import type { AttemptView } from '../types'

export function ExamTakingPage() {
  const { id } = useParams()
  const numericId = Number(id)
  const request = useRequest(() => assessmentApi.attempt(numericId), [numericId])
  const toast = useToast()
  const [draft, setDraft] = useState<Record<number, string[]>>({})
  const [view, setView] = useState<AttemptView>()
  const [seconds, setSeconds] = useState(0)
  const [confirm, setConfirm] = useState(false)
  const [busy, setBusy] = useState(false)
  const submitted = useRef(false)
  const key = 'xuetu-exam-draft-' + numericId

  useEffect(() => {
    setView(request.data)
    submitted.current = false
    try {
      setDraft(JSON.parse(sessionStorage.getItem(key) || '{}'))
    } catch {
      setDraft({})
    }
  }, [request.data, key])

  useEffect(() => {
    if (view?.attempt.status === 'IN_PROGRESS') sessionStorage.setItem(key, JSON.stringify(draft))
  }, [draft, view, key])

  useEffect(() => {
    if (view?.attempt.status !== 'IN_PROGRESS') return
    const tick = () =>
      setSeconds(
        Math.max(0, Math.floor((new Date(view.attempt.deadlineAt).getTime() - Date.now()) / 1000)),
      )
    tick()
    const timer = setInterval(tick, 1000)
    return () => clearInterval(timer)
  }, [view])

  async function submit() {
    if (!view || submitted.current) return
    submitted.current = true
    setBusy(true)
    try {
      const result = await assessmentApi.submit(
        view.attempt.id,
        Object.entries(draft).map(([itemId, selected]) => ({ itemId: Number(itemId), selected })),
      )
      setView(result)
      sessionStorage.removeItem(key)
      setConfirm(false)
      toast(result.attempt.status === 'EXPIRED' ? '考试时间已结束' : '答卷已提交，成绩已生成')
    } catch (error) {
      submitted.current = false
      toast(message(error), 'error')
    } finally {
      setBusy(false)
    }
  }

  useEffect(() => {
    if (
      view?.attempt.status === 'IN_PROGRESS' &&
      seconds === 0 &&
      new Date(view.attempt.deadlineAt).getTime() <= Date.now()
    )
      void submit()
  }, [seconds, view])

  function choose(id: number, key: string, multiple: boolean) {
    setDraft((d) => {
      const selected = d[id] || []
      return {
        ...d,
        [id]: multiple
          ? selected.includes(key)
            ? selected.filter((x) => x !== key)
            : [...selected, key]
          : [key],
      }
    })
  }
  const totalAnswered = Object.values(draft).filter((x) => x.length).length
  const clock =
    String(Math.floor(seconds / 60)).padStart(2, '0') + ':' + String(seconds % 60).padStart(2, '0')

  return (
    <>
      <Link className="back-link" to="/assessment">
        <ArrowLeft size={16} /> 返回考试中心
      </Link>
      <LoadState {...request} retry={request.refresh}>
        {view && (
          <>
            <PageHeader
              title={view.title}
              description={
                '第 ' +
                view.attempt.attemptNo +
                ' 次尝试 · 满分 ' +
                view.totalScore +
                ' · 及格 ' +
                view.passScore
              }
              action={
                view.attempt.status === 'IN_PROGRESS' ? (
                  <div className={'exam-timer ' + (seconds < 60 ? 'urgent' : '')}>
                    <Clock3 size={20} />
                    <strong>{clock}</strong>
                  </div>
                ) : undefined
              }
            />
            {view.attempt.status === 'IN_PROGRESS' ? (
              <>
                <div className="panel exam-progress">
                  <div>
                    <strong>
                      答题进度 {totalAnswered}/{view.items.length}
                    </strong>
                    <small>截止 {dateTime(view.attempt.deadlineAt)}</small>
                  </div>
                  <div className="progress-track">
                    <div style={{ width: (totalAnswered / view.items.length) * 100 + '%' }} />
                  </div>
                </div>
                <div className="question-list">
                  {view.items.map((item, i) => (
                    <section className="panel question-card" key={item.id}>
                      <div className="question-title">
                        <span className="chapter-number">{i + 1}</span>
                        <span className="tag">
                          {item.questionType === 'MULTIPLE'
                            ? '多选题'
                            : item.questionType === 'JUDGMENT'
                              ? '判断题'
                              : '单选题'}
                        </span>
                        <span className="muted">{item.points} 分</span>
                      </div>
                      <h3>{item.prompt}</h3>
                      <div className="answer-options">
                        {item.options.map((option) => (
                          <label
                            className={
                              'answer-option ' +
                              ((draft[item.id] || []).includes(option.key) ? 'selected' : '')
                            }
                            key={option.key}
                          >
                            <input
                              type={item.questionType === 'MULTIPLE' ? 'checkbox' : 'radio'}
                              name={'item-' + item.id}
                              checked={(draft[item.id] || []).includes(option.key)}
                              onChange={() =>
                                choose(item.id, option.key, item.questionType === 'MULTIPLE')
                              }
                            />
                            <strong>{option.key}</strong>
                            <span>{option.text}</span>
                          </label>
                        ))}
                      </div>
                    </section>
                  ))}
                </div>
                <div className="exam-submit panel">
                  <span className="muted">答卷暂存在当前浏览器，提交后自动判分。</span>
                  <button
                    className="button primary"
                    disabled={busy}
                    onClick={() => setConfirm(true)}
                  >
                    提交答卷
                  </button>
                </div>
              </>
            ) : (
              <>
                <section className="panel score-hero">
                  <span className={'score-emblem ' + (view.attempt.passed ? 'passed' : '')}>
                    <Award size={42} />
                  </span>
                  <div>
                    <div className="eyebrow">
                      {view.attempt.status === 'EXPIRED' ? '考试超时' : '考试成绩报告'}
                    </div>
                    <h2>
                      {view.attempt.score ?? 0}
                      <small> / {view.totalScore} 分</small>
                    </h2>
                    <p>
                      {view.attempt.passed
                        ? '恭喜你通过测验！'
                        : view.attempt.status === 'EXPIRED'
                          ? '未在规定时间内提交。'
                          : '未达到及格线，可以复习后再次尝试。'}
                    </p>
                  </div>
                </section>
                <div className="section-heading">
                  <div>
                    <h2>答题解析</h2>
                    <p>针对每道题查看正确答案和知识点。</p>
                  </div>
                </div>
                <div className="question-list">
                  {view.results.map((a, i) => (
                    <section className="panel question-card" key={a.itemId}>
                      <div className="question-title">
                        <span className="chapter-number">{i + 1}</span>
                        <span className={'badge ' + (a.correct ? 'completed' : 'pending')}>
                          {a.correct ? '正确' : '错误'} · {a.awardedPoints}/{a.points} 分
                        </span>
                      </div>
                      <h3>{a.prompt}</h3>
                      <div className="answer-options">
                        {a.options.map((o) => (
                          <div
                            key={o.key}
                            className={
                              'answer-option ' +
                              (a.correctAnswers.includes(o.key)
                                ? 'correct-answer'
                                : a.selected.includes(o.key)
                                  ? 'wrong-answer'
                                  : '')
                            }
                          >
                            <strong>{o.key}</strong>
                            <span>{o.text}</span>
                            {a.correctAnswers.includes(o.key) && <CheckCircle2 size={17} />}
                          </div>
                        ))}
                      </div>
                      <div className="notice">{a.explanation}</div>
                    </section>
                  ))}
                </div>
              </>
            )}
          </>
        )}
      </LoadState>
      {confirm && (
        <Modal
          title="确认提交答卷"
          onClose={() => setConfirm(false)}
          footer={
            <>
              <button className="button secondary" onClick={() => setConfirm(false)}>
                继续作答
              </button>
              <button className="button primary" disabled={busy} onClick={submit}>
                确认提交
              </button>
            </>
          }
        >
          <p>
            已作答 {totalAnswered} / {view?.items.length} 题，提交后将立即判分，答卷不能修改。
          </p>
        </Modal>
      )}
    </>
  )
}

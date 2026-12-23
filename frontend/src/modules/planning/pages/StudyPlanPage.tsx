import { BookOpen, CalendarDays, Check, ChevronRight, Clock3, Sparkles, Target } from 'lucide-react'
import { useState, type FormEvent } from 'react'
import { Link } from 'react-router-dom'
import { api, message, post } from '../../../shared/api'
import { IconTile } from '../../../shared/IconTile'
import { Empty, LoadState, PageHeader, useToast } from '../../../shared/ui'
import { useRequest } from '../../../shared/useRequest'
import type { StudyPlan } from '../types'

const goals = [
  '转行为数据分析师',
  '提升 AI 办公效率',
  '学习 Java 全栈开发',
  '提升财务与 Excel 技能',
]
export function StudyPlanPage() {
  const request = useRequest(() => api<StudyPlan | null>('/study-plans'))
  const [goal, setGoal] = useState('')
  const [level, setLevel] = useState('入门')
  const [weeklyHours, setWeeklyHours] = useState(6)
  const [busy, setBusy] = useState(false)
  const [generated, setGenerated] = useState<StudyPlan>()
  const toast = useToast()
  const current = generated || request.data
  async function generate(event: FormEvent) {
    event.preventDefault()
    setBusy(true)
    try {
      const plan = await post<StudyPlan>('/study-plans', { goal, level, weeklyHours })
      setGenerated(plan)
      toast('学习规划已生成')
    } catch (error) {
      toast(message(error), 'error')
    } finally {
      setBusy(false)
    }
  }
  async function complete(id: number, completed: boolean) {
    setBusy(true)
    try {
      setGenerated(await post<StudyPlan>('/study-plans/items/' + id + '/complete', { completed }))
    } catch (error) {
      toast(message(error), 'error')
    } finally {
      setBusy(false)
    }
  }
  return (
    <div className="study-plan-page">
      <PageHeader
        title="AI 个性化学习规划"
        description="以系统真实课程、已报名班级、学习进度和每周时间生成规划，预计周数仅作个人学习安排。"
      />
      <div className="planning-workspace">
        <section className="panel planning-form">
          <div className="planning-form-title">
            <IconTile size="medium">
              <Target size={24} />
            </IconTile>
            <h2>设定学习目标</h2>
          </div>
          <form className="admin-form" onSubmit={generate}>
            <label>
              我的学习目标
              <textarea
                required
                value={goal}
                onChange={(e) => setGoal(e.target.value)}
                rows={4}
                maxLength={500}
                placeholder="例如：三个月内掌握 Python 数据分析"
              />
            </label>
            <div className="planning-goals">
              {goals.map((text) => (
                <button className="pill" type="button" key={text} onClick={() => setGoal(text)}>
                  {text}
                </button>
              ))}
            </div>
            <label>
              现有基础
              <select value={level} onChange={(e) => setLevel(e.target.value)}>
                <option>入门</option>
                <option>进阶</option>
                <option>不限</option>
              </select>
            </label>
            <label>
              每周学习时间（小时）
              <input
                required
                type="number"
                min={1}
                max={40}
                value={weeklyHours}
                onChange={(e) => setWeeklyHours(Number(e.target.value))}
              />
            </label>
            <button className="button primary" type="submit" disabled={busy || !goal.trim()}>
              <Sparkles size={17} />
              {busy ? '正在生成…' : '生成我的规划'}
            </button>
          </form>
          <Link className="text-link" to="/assistant">
            向 AI 助手咨询规划 <ChevronRight size={16} />
          </Link>
        </section>
        <div className="planning-results">
          <LoadState {...request} retry={request.refresh}>
            {current ? (
              <>
                <section className="panel planning-overview">
                  <span className="badge open">
                    <Sparkles size={14} />{' '}
                    {current.plan.mode === 'deepseek' ? 'DeepSeek 建议' : '本地智能规划'}
                  </span>
                  <h2>{current.plan.goal}</h2>
                  <div className="planning-metrics">
                    <div>
                      <Clock3 size={17} />
                      <strong>{current.plan.weeklyHours}h</strong>
                      <small>每周投入</small>
                    </div>
                    <div>
                      <CalendarDays size={17} />
                      <strong>{current.totalWeeks} 周</strong>
                      <small>估算周期</small>
                    </div>
                    <div>
                      <BookOpen size={17} />
                      <strong>{current.items.length}</strong>
                      <small>课程阶段</small>
                    </div>
                  </div>
                  <p>{current.plan.rationale}</p>
                </section>
                <div className="planning-roadmap">
                  {current.items.map(
                    ({ stage, actualProgress, enrollmentStatus, courseAvailable }) => (
                      <article className="panel planning-stage" key={stage.id}>
                        <div className="planning-stage-top">
                          <span className="stage-number">
                            {String(stage.sequenceNo).padStart(2, '0')}
                          </span>
                          <div className="grow">
                            <h2>{stage.courseTitle}</h2>
                            <p>
                              {stage.courseLevel} · {stage.remainingHours} 学时 · 约{' '}
                              {stage.estimatedWeeks} 周
                            </p>
                          </div>
                          <button
                            type="button"
                            className={'button secondary ' + (stage.completed ? 'plan-done' : '')}
                            disabled={busy}
                            onClick={() => complete(stage.id, !stage.completed)}
                          >
                            <Check size={15} />
                            {stage.completed ? '已完成' : '标记完成'}
                          </button>
                        </div>
                        <p className="planning-objective">{stage.objective}</p>
                        <div className="stage-topics">
                          {stage.syllabus
                            .split('|')
                            .filter(Boolean)
                            .map((topic) => (
                              <span key={topic}>{topic}</span>
                            ))}
                        </div>
                        {actualProgress !== undefined && actualProgress !== null && (
                          <div className="stage-progress">
                            <small>
                              真实学习进度 <b>{actualProgress}%</b>
                            </small>
                            <div className="progress-track">
                              <div style={{ width: actualProgress + '%' }} />
                            </div>
                          </div>
                        )}
                        <div className="planning-stage-footer">
                          <span>
                            {stage.className ? (
                              <>
                                {stage.className} · {stage.startDate}
                              </>
                            ) : (
                              '暂无可用开班'
                            )}
                          </span>
                          {enrollmentStatus === 'ACTIVE' || enrollmentStatus === 'COMPLETED' ? (
                            <Link className="text-link" to="/teaching">
                              继续学习 <ChevronRight size={15} />
                            </Link>
                          ) : (
                            courseAvailable && (
                              <Link className="text-link" to={'/courses/' + stage.courseId}>
                                查看课程 <ChevronRight size={15} />
                              </Link>
                            )
                          )}
                        </div>
                      </article>
                    ),
                  )}
                  {!current.items.length && (
                    <section className="panel">
                      <Empty title="暂无匹配课程" />
                    </section>
                  )}
                </div>
              </>
            ) : (
              <section className="panel planning-empty">
                <Sparkles size={42} />
                <h2>开始你的学习规划</h2>
                <p className="muted">选择目标与每周时间，生成与现有课程匹配的学习路径。</p>
              </section>
            )}
          </LoadState>
        </div>
      </div>
    </div>
  )
}

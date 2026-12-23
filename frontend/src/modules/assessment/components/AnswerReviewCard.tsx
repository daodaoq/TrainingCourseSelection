import { CheckCircle2, XCircle } from 'lucide-react'
import type { AnswerResult } from '../types'

export function AnswerReviewCard({ result, number }: { result: AnswerResult; number: number }) {
  const unanswered = result.selected.length === 0
  const grade = result.correct ? '正确' : unanswered ? '未作答' : '错误'
  const gradeClass = result.correct ? 'completed' : unanswered ? 'pending' : 'answer-result-error'

  return (
    <section className="panel question-card">
      <div className="question-title">
        <span className="chapter-number">{number}</span>
        <span className={'badge ' + gradeClass}>
          {grade} · {result.awardedPoints}/{result.points} 分
        </span>
      </div>
      <h3>{result.prompt}</h3>
      <div className="answer-options">
        {result.options.map((option) => {
          const selected = result.selected.includes(option.key)
          const correct = result.correctAnswers.includes(option.key)
          const state = correct ? 'correct-answer' : selected ? 'wrong-answer' : ''
          const label = correct
            ? selected
              ? '我的选择 · 正确答案'
              : '正确答案 · 漏选'
            : selected
              ? '我的选择 · 错误答案'
              : undefined

          return (
            <div className={'answer-option result-option ' + state} key={option.key}>
              <strong>{option.key}</strong>
              <span className="answer-option-text">{option.text}</span>
              {label && (
                <span className="answer-result-state">
                  {correct ? (
                    <CheckCircle2 size={17} aria-hidden="true" />
                  ) : (
                    <XCircle size={17} aria-hidden="true" />
                  )}
                  {label}
                </span>
              )}
            </div>
          )
        })}
      </div>
      <div className="notice">{result.explanation}</div>
    </section>
  )
}

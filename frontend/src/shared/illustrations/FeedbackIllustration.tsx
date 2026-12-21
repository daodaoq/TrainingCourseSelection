import { IllustrationFrame } from './IllustrationFrame'

export function FeedbackIllustration({ className = '' }: { className?: string }) {
  return (
    <IllustrationFrame className={className}>
      <ellipse cx="166" cy="123" rx="103" ry="92" fill="#e7edde" stroke="none" />
      <path
        d="M89 47H218C230 47 239 56 239 68V180C239 192 230 200 218 200H89C77 200 68 191 68 180V68C68 56 77 47 89 47Z"
        fill="#fffdfa"
      />
      <path d="M68 78H239M93 47V200" opacity=".65" />
      <path d="M117 108H218M117 121H205M117 134H214M117 147H189M117 160H208" opacity=".72" />
      <path d="M53 64H80M53 91H80M53 118H80M53 145H80M53 172H80" strokeWidth="2" />
      <path d="M111 62L116 66L122 58M140 62L145 66L151 58M169 62L174 66L180 58" stroke="#a5885f" />
      <g transform="rotate(9 244 104)">
        <path
          d="M203 71H282C291 71 297 78 297 87V104C297 113 290 120 282 120H265L250 134V120H203C195 120 188 113 188 104V87C188 78 195 71 203 71Z"
          fill="#d7e2cb"
        />
        <path
          d="M214 83L218 92L228 93L221 100L222 110L214 105L205 110L207 100L199 93L210 92Z M246 83L250 92L260 93L252 100L254 110L246 105L237 110L239 100L231 93L242 92Z"
          fill="#ead9bb"
          stroke="#a28a63"
        />
      </g>
      <path d="M38 26V44M29 35H47M272 171V190M263 181H281" stroke="#ac9470" />
      <path d="M110 214H248" opacity=".3" />
    </IllustrationFrame>
  )
}

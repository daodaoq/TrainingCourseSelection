import { IllustrationFrame } from './IllustrationFrame'

export function ChatIllustration({ className = '' }: { className?: string }) {
  return (
    <IllustrationFrame className={className}>
      <ellipse cx="160" cy="120" rx="118" ry="96" fill="#e8eddf" stroke="none" />
      <ellipse cx="162" cy="121" rx="130" ry="105" strokeDasharray="2 7" opacity=".38" />
      <path
        d="M68 67H187C201 67 210 78 210 91V121C210 135 200 143 187 143H117L92 164V143H68C54 143 45 134 45 120V91C45 78 55 67 68 67Z"
        fill="#fffff8"
        strokeWidth="2"
      />
      <path d="M72 93H166M72 108H179M72 123H143" opacity=".72" />
      <path
        d="M166 119H256C270 119 280 128 280 142V164C280 178 270 186 256 186H240V204L216 186H166C153 186 143 177 143 164V142C143 128 153 119 166 119Z"
        fill="#d6e0c9"
        strokeWidth="2"
      />
      <path d="M205 137L211 150L225 156L211 162L205 175L199 162L185 156L199 150Z" fill="#fffdf5" />
      <path
        d="M242 136V149M235 143H249M108 32V48M100 40H116M252 69V87M243 78H261"
        stroke="#ad9168"
      />
      <circle cx="107" cy="181" r="4" fill="#b29a76" stroke="none" />
      <circle cx="266" cy="99" r="3" fill="#9fae90" stroke="none" />
      <path d="M29 166C22 148 25 129 30 114M290 131C294 145 294 157 291 169" opacity=".42" />
    </IllustrationFrame>
  )
}

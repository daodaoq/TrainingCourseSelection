import { IllustrationFrame } from './IllustrationFrame'

export function ScheduleIllustration({ className = '' }: { className?: string }) {
  return (
    <IllustrationFrame className={className}>
      <circle cx="157" cy="122" r="98" fill="#ebebeb" stroke="none" />
      <g transform="rotate(-6 140 113)">
        <rect x="63" y="42" width="154" height="153" rx="13" fill="#fdfdfd" />
        <path d="M63 72H217" strokeWidth="2" />
        <path d="M98 34V52M183 34V52" strokeWidth="4" />
        {[0, 1, 2, 3, 4].map((col) => (
          <g key={col}>
            {[0, 1, 2, 3].map((row) => (
              <rect
                key={row}
                x={80 + col * 25}
                y={86 + row * 24}
                width="15"
                height="15"
                rx="3"
                strokeOpacity={col === 3 && row === 1 ? '1' : '.42'}
                fill={row === 1 && col === 3 ? '#dddddd' : 'none'}
              />
            ))}
          </g>
        ))}
        <path d="M158 118L163 123L172 113" strokeWidth="2.2" />
      </g>
      <circle cx="237" cy="155" r="40" fill="#ebebeb" strokeWidth="2" />
      <circle cx="237" cy="155" r="31" strokeDasharray="1 6" />
      <path d="M237 131V155L251 165" strokeWidth="2.2" />
      <circle cx="237" cy="155" r="3.5" fill="currentColor" />
      <path d="M34 180L48 166M37 166L50 181M261 50H280M270 41V59" stroke="#949494" />
      <path d="M271 198C282 187 295 187 304 191C297 203 285 205 271 198Z" fill="#d8d8d8" />
    </IllustrationFrame>
  )
}

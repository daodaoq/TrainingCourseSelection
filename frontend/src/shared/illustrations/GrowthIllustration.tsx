import { IllustrationFrame } from './IllustrationFrame'

export function GrowthIllustration({ className = '' }: { className?: string }) {
  return (
    <IllustrationFrame className={className}>
      <ellipse cx="161" cy="125" rx="110" ry="93" fill="#e7eddb" stroke="none" />
      <path d="M36 204H287" opacity=".45" />
      <rect x="57" y="160" width="48" height="44" rx="3" fill="#f5ead8" />
      <rect x="112" y="127" width="48" height="77" rx="3" fill="#e3d4ba" />
      <rect x="167" y="96" width="48" height="108" rx="3" fill="#d2dcc2" />
      <rect x="222" y="59" width="45" height="145" rx="3" fill="#c3d1b2" />
      <path d="M81 143L135 112L191 80L244 45" strokeWidth="2" strokeDasharray="4 5" />
      <path d="M233 45L245 43L245 55" strokeWidth="2" />
      <circle cx="81" cy="143" r="4" fill="#fbfaf3" />
      <circle cx="135" cy="112" r="4" fill="#fbfaf3" />
      <circle cx="191" cy="80" r="4" fill="#fbfaf3" />
      <path d="M43 53L77 39L111 53L77 67Z" fill="#f4e9d6" />
      <path d="M55 58V72C67 81 86 81 99 72V58M110 54V74" />
      <path d="M149 34V55M138 44H160M281 93V107M274 100H288" stroke="#a78e65" />
      <path d="M55 176H104M112 144H159M168 111H214M223 75H267" opacity=".5" />
    </IllustrationFrame>
  )
}

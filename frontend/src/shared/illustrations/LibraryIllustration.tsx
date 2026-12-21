import { IllustrationFrame } from './IllustrationFrame'

export function LibraryIllustration({ className = '' }: { className?: string }) {
  return (
    <IllustrationFrame className={className}>
      <circle cx="174" cy="112" r="88" fill="#e5eadb" stroke="none" />
      <path d="M39 201H284M69 198H256" opacity=".35" />
      <g transform="rotate(-5 113 172)">
        <rect x="55" y="150" width="169" height="31" rx="7" fill="#dfcdb0" />
        <path d="M67 158H213V174H67M74 163H197M74 169H190" />
        <path d="M66 153V179" strokeWidth="2" />
      </g>
      <g transform="rotate(4 147 130)">
        <rect x="77" y="112" width="164" height="35" rx="6" fill="#d4dfc7" />
        <path d="M87 119H229V139H87M91 125H211M91 131H207M89 113V146" />
        <path d="M112 113V147M124 113V147" opacity=".5" />
      </g>
      <g transform="rotate(-11 143 93)">
        <rect x="91" y="74" width="153" height="30" rx="6" fill="#fffdf7" />
        <path d="M103 78V101M110 83H231M110 91H224" />
      </g>
      <path d="M98 75L87 30C84 23 77 24 74 29L68 72" fill="#d5dfc6" />
      <path d="M81 33L79 68M86 44L92 56" />
      <circle cx="232" cy="65" r="33" fill="#faf9ef" strokeWidth="2" />
      <circle cx="232" cy="65" r="25" />
      <path d="M253 87L281 115L270 126L242 98" fill="#b9c5a9" strokeWidth="2" />
      <path d="M222 65L229 72L243 57" stroke="#9e875e" strokeWidth="2" />
      <path d="M38 94H54M46 86V102M270 35H283M276 28V42" stroke="#b39b76" />
      <circle cx="44" cy="137" r="3" fill="#b39b76" stroke="none" />
      <path d="M252 159C270 156 281 164 287 181C271 182 258 175 252 159Z" fill="#d0dbc4" />
      <path d="M245 194C253 180 263 175 278 171" />
    </IllustrationFrame>
  )
}

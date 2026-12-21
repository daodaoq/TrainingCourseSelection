import { IllustrationFrame } from './IllustrationFrame'

/** Open book and a branch representing continuous learning. */
export function LearningBookIllustration({ className = '' }: { className?: string }) {
  return (
    <IllustrationFrame className={className}>
      <ellipse cx="167" cy="126" rx="116" ry="99" fill="#e7e7e7" stroke="none" opacity=".62" />
      <ellipse cx="161" cy="131" rx="141" ry="106" strokeDasharray="3 8" opacity=".45" />
      <path
        d="M54 186C91 173 120 182 158 199C196 180 232 174 270 185L277 197C234 188 195 193 158 211C116 192 83 188 43 198Z"
        fill="#d7d7d7"
      />
      <path
        d="M57 109C99 98 127 116 158 138C191 116 220 100 263 109L271 183C233 174 196 185 158 203C119 184 83 174 49 183Z"
        fill="#fdfdfd"
      />
      <path
        d="M158 138V203M61 119C98 113 129 125 150 142M61 134C95 129 124 141 144 153M60 150C93 145 123 153 143 166M60 165C92 159 121 167 141 178"
        opacity=".82"
      />
      <path
        d="M167 143C192 125 224 114 251 121M174 154C194 141 225 130 252 135M175 166C199 152 229 146 254 150M176 178C203 166 232 160 256 166"
        opacity=".82"
      />
      <path d="M160 138C161 104 166 80 177 49" stroke="#7b7b7b" strokeWidth="2" />
      <path d="M164 109C150 91 138 87 123 88C126 105 145 118 164 109Z" fill="#d2d2d2" />
      <path d="M168 92C177 70 192 67 212 72C205 89 186 99 168 92Z" fill="#d2d2d2" />
      <path d="M175 69C166 48 153 41 138 40C140 54 153 68 175 69Z" fill="#d9d9d9" />
      <path d="M177 50C180 31 192 23 206 19C207 35 196 49 177 50Z" fill="#d2d2d2" />
      <path
        d="M158 109C148 101 141 97 132 92M171 92L197 77M174 69L148 47M178 49L199 26"
        stroke="#7e7e7e"
        opacity=".72"
      />
      <path d="M38 72L72 60L107 73L73 86Z" fill="#e6e6e6" />
      <path d="M51 80V93C66 102 82 100 95 92V79M105 74V94M101 95L105 100L108 95" />
      <path d="M246 50V70M236 60H256M268 92V104M262 98H274" stroke="#8f8f8f" strokeWidth="1.8" />
      <circle cx="104" cy="42" r="4" fill="#bebebe" stroke="none" />
      <circle cx="279" cy="147" r="3.5" fill="#9d9d9d" stroke="none" />
      <path d="M25 214H296" opacity=".23" />
    </IllustrationFrame>
  )
}

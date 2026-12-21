import { IllustrationFrame } from './IllustrationFrame'

/** Each discipline has a small original line drawing, kept consistent across the course catalogue. */
export function CourseIllustration({ icon, className = '' }: { icon: string; className?: string }) {
  const background = (
    <>
      <circle cx="160" cy="120" r="91" fill="#fefefe" opacity=".57" stroke="none" />
      <circle cx="160" cy="120" r="104" strokeDasharray="3 8" opacity=".25" />
      <path d="M50 205H270" opacity=".25" />
      <path d="M265 37V56M255 46H275M46 142V154M40 148H52" stroke="#8e8e8e" />
    </>
  )
  let drawing
  switch (icon) {
    case 'code':
      drawing = (
        <>
          <rect x="64" y="61" width="192" height="111" rx="9" fill="#fdfdfd" />
          <path d="M65 83H255M78 73H83M90 73H95M102 73H107" />
          <path
            d="M122 105L104 122L122 139M198 105L216 122L198 139M170 99L148 144"
            strokeWidth="2.5"
          />
          <path d="M146 173V187H174V173M123 189H197" strokeWidth="2" />
          <path d="M93 155H223" strokeDasharray="3 5" opacity=".5" />
        </>
      )
      break
    case 'chart':
    case 'calculator':
      drawing = (
        <>
          <rect x="75" y="52" width="169" height="142" rx="9" fill="#fdfdfd" />
          <path d="M90 76H228M90 89H228M98 176H222M99 99V176" />
          {icon === 'calculator' ? (
            <>
              {[0, 1, 2].map((row) => (
                <g key={row}>
                  {[0, 1, 2, 3].map((col) => (
                    <rect
                      key={col}
                      x={110 + col * 27}
                      y={102 + row * 24}
                      width="19"
                      height="17"
                      rx="3"
                      fill={row === 2 && col === 3 ? '#d0d0d0' : 'none'}
                    />
                  ))}
                </g>
              ))}
            </>
          ) : (
            <>
              <rect x="114" y="147" width="21" height="29" fill="#d3d3d3" />
              <rect x="150" y="129" width="21" height="47" fill="#dedede" />
              <rect x="186" y="112" width="21" height="64" fill="#d0d0d0" />
              <path d="M114 136L160 115L202 97" strokeWidth="2" />
            </>
          )}
        </>
      )
      break
    case 'sparkles':
      drawing = (
        <>
          <rect x="80" y="60" width="160" height="126" rx="13" fill="#fdfdfd" />
          <path d="M92 83H228M101 98H141M101 114H132M101 130H128" opacity=".75" />
          <path
            d="M170 91L183 120L212 133L183 146L170 175L157 146L128 133L157 120Z"
            fill="#e0e0e0"
            strokeWidth="1.8"
          />
          <path d="M224 98V116M215 107H233M119 163V181M110 172H128" stroke="#909090" />
        </>
      )
      break
    case 'video':
      drawing = (
        <>
          <rect x="68" y="71" width="186" height="119" rx="13" fill="#fdfdfd" />
          <path d="M70 91H252M82 82H92M100 82H110" />
          <rect x="90" y="104" width="141" height="63" rx="5" fill="#e2e2e2" />
          <path d="M150 117L177 136L150 152Z" fill="#dbdbdb" />
          <path d="M87 179H232M117 177V183M201 177V183" />
        </>
      )
      break
    case 'palette':
      drawing = (
        <>
          <path
            d="M92 67C135 40 205 56 230 106C253 155 215 184 170 179C151 177 141 165 140 153C139 142 125 137 108 142C84 148 68 123 73 103C76 88 81 76 92 67Z"
            fill="#fdfdfd"
          />
          <circle cx="119" cy="96" r="12" fill="#dddddd" />
          <circle cx="153" cy="83" r="11" fill="#d1d1d1" />
          <circle cx="189" cy="93" r="11" fill="#c5c5c5" />
          <circle cx="211" cy="125" r="11" fill="#dedede" />
          <path d="M125 182L193 107L203 116L138 192L120 199Z" fill="#cecece" />
          <path d="M193 107L207 90L216 99L203 116" fill="#cccccc" />
        </>
      )
      break
    case 'cloud':
      drawing = (
        <>
          <path
            d="M98 133C82 133 69 122 69 106C69 89 82 77 99 79C107 56 132 49 150 63C164 57 188 63 195 86C219 84 234 102 234 121C234 140 217 150 197 150H100C87 150 81 143 81 136"
            fill="#fdfdfd"
          />
          <path d="M160 102V148M160 122H116V167M160 122H207V167" />
          <rect x="102" y="166" width="28" height="19" rx="4" fill="#dadada" />
          <rect x="146" y="166" width="28" height="19" rx="4" fill="#d7d7d7" />
          <rect x="193" y="166" width="28" height="19" rx="4" fill="#dadada" />
        </>
      )
      break
    case 'languages':
      drawing = (
        <>
          <path
            d="M65 64H174C188 64 194 77 194 90V118C194 132 184 141 172 141H119L97 159V141H65C52 141 46 130 46 117V90C46 77 54 64 65 64Z"
            fill="#fdfdfd"
          />
          <path d="M86 119L108 83L132 119M95 105H123M151 83V119" strokeWidth="2" />
          <path
            d="M169 112H248C262 112 271 124 271 137V156C271 169 262 180 248 180H234V194L212 180H169C155 180 146 169 146 156V137C146 124 155 112 169 112Z"
            fill="#e0e0e0"
          />
          <path d="M182 134H230M206 126V165M190 142H222V153H190Z" strokeWidth="1.8" />
        </>
      )
      break
    default:
      drawing = (
        <>
          <path
            d="M70 75C104 66 135 76 160 96C184 76 216 66 250 75V179C218 170 186 179 160 195C134 179 102 170 70 179Z"
            fill="#fdfdfd"
          />
          <path d="M160 96V195M82 93C110 88 133 97 150 109M82 111C110 106 133 115 150 127M82 129C110 124 133 133 150 145M170 109C187 97 211 88 238 93M170 127C187 115 211 106 238 111M170 145C187 133 211 124 238 129" />
        </>
      )
  }
  return (
    <IllustrationFrame className={className}>
      {background}
      {drawing}
    </IllustrationFrame>
  )
}

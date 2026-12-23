import { IllustrationFrame } from '../../../shared/illustrations/IllustrationFrame'

export type LoginPortal = 'student' | 'admin' | 'teacher'

function StudentArtwork() {
  return (
    <>
      <rect x="133" y="61" width="254" height="181" rx="15" fill="var(--surface)" />
      <path d="M133 87H387" stroke="var(--line)" />
      <circle cx="149" cy="74" r="3" fill="var(--primary)" stroke="none" />
      <circle cx="160" cy="74" r="3" fill="var(--primary-border)" stroke="none" />
      <circle cx="171" cy="74" r="3" fill="var(--line)" stroke="none" />
      <rect
        x="154"
        y="103"
        width="136"
        height="99"
        rx="9"
        fill="var(--primary-soft)"
        stroke="var(--primary-border)"
      />
      <path
        d="M197 130l-13 12 13 12m29-24 13 12-13 12m-9-30-7 36"
        stroke="var(--primary)"
        strokeWidth="2.6"
      />
      <path d="M171 178h41m12 0h49M171 187h73" stroke="var(--primary)" opacity=".5" />
      <rect
        x="302"
        y="103"
        width="63"
        height="45"
        rx="7"
        fill="var(--surface-muted)"
        stroke="var(--line)"
      />
      <path d="M315 125l8 8 17-18" stroke="var(--success)" strokeWidth="2.5" />
      <path d="M302 160H365M302 173H352M302 186H359" opacity=".48" />
      <path d="M232 242v15h56v-15M214 257h92" />

      <rect x="46" y="115" width="111" height="88" rx="12" fill="var(--surface)" />
      <rect x="59" y="128" width="30" height="30" rx="8" fill="var(--primary-soft)" stroke="none" />
      <path d="M74 134v18m-9-9h18M100 136h43m-43 10h29" stroke="var(--primary)" />
      <path d="M60 174h84M60 187h51" opacity=".45" />

      <rect x="365" y="127" width="111" height="90" rx="11" fill="var(--surface)" />
      <path d="M379 198V148m0 50h81" opacity=".35" />
      <rect
        x="389"
        y="182"
        width="14"
        height="16"
        rx="2"
        fill="var(--primary-soft)"
        stroke="var(--primary)"
      />
      <rect
        x="411"
        y="166"
        width="14"
        height="32"
        rx="2"
        fill="var(--primary-soft)"
        stroke="var(--primary)"
      />
      <rect
        x="433"
        y="151"
        width="14"
        height="47"
        rx="2"
        fill="var(--primary-soft)"
        stroke="var(--primary)"
      />
      <path d="M386 169l25-17 30-17m-9 0h9v9" stroke="var(--primary)" strokeWidth="2" />

      <path
        d="M156 249q55-12 104 18 49-30 104-18l8 32q-57-10-112 18-55-28-112-18Z"
        fill="var(--surface-muted)"
      />
      <path
        d="M160 231q54-10 100 22 46-32 100-22l3 43q-54-8-103 20-49-28-103-20Z"
        fill="var(--surface)"
      />
      <path
        d="M260 253v41M174 246q44-4 73 16m-73-6q44-3 68 15m34-9q34-21 71-16m-67 26q35-17 67-15"
        opacity=".7"
      />
    </>
  )
}

function AdminArtwork() {
  return (
    <>
      <rect x="96" y="64" width="328" height="211" rx="15" fill="var(--surface)" />
      <path d="M96 91H424M156 91V275" stroke="var(--line)" />
      <circle cx="112" cy="77" r="3" fill="var(--primary)" stroke="none" />
      <circle cx="123" cy="77" r="3" fill="var(--primary-border)" stroke="none" />
      <circle cx="134" cy="77" r="3" fill="var(--line)" stroke="none" />
      <rect
        x="108"
        y="105"
        width="36"
        height="28"
        rx="6"
        fill="var(--primary-soft)"
        stroke="none"
      />
      <path
        d="M115 115h21m-21 7h13M109 151h27m-27 12h20m-20 12h27m-27 12h17m-17 12h24"
        stroke="var(--primary)"
        opacity=".7"
      />
      <rect
        x="171"
        y="107"
        width="70"
        height="48"
        rx="7"
        fill="var(--primary-soft)"
        stroke="var(--primary-border)"
      />
      <rect
        x="250"
        y="107"
        width="70"
        height="48"
        rx="7"
        fill="var(--success-soft)"
        stroke="none"
      />
      <rect
        x="329"
        y="107"
        width="77"
        height="48"
        rx="7"
        fill="var(--warning-soft)"
        stroke="none"
      />
      <path d="M184 120h39m-39 9h23m-23 11h31" stroke="var(--primary)" />
      <path d="M263 120h40m-40 9h22m-22 11h34" stroke="var(--success)" />
      <path d="M342 120h46m-46 9h27m-27 11h34" stroke="var(--warning)" />
      <rect
        x="171"
        y="166"
        width="140"
        height="91"
        rx="8"
        fill="var(--surface)"
        stroke="var(--line)"
      />
      <path d="M185 184v59h112" opacity=".35" />
      <path d="M193 230l22-16 21 7 20-24 20 2 15-20" stroke="var(--primary)" strokeWidth="2.5" />
      <circle cx="215" cy="214" r="3" fill="var(--surface)" stroke="var(--primary)" />
      <circle cx="256" cy="197" r="3" fill="var(--surface)" stroke="var(--primary)" />
      <rect
        x="321"
        y="166"
        width="85"
        height="91"
        rx="8"
        fill="var(--surface)"
        stroke="var(--line)"
      />
      <path d="M335 181h55M335 198h55M335 215h55M335 232h55" opacity=".45" />
      <path d="M335 188h27m-27 17h36m-36 17h21m-21 17h31" stroke="var(--primary)" opacity=".65" />

      <rect x="37" y="171" width="94" height="92" rx="10" fill="var(--surface)" />
      <path d="M37 194h94M57 164v14m54-14v14" stroke="var(--primary)" />
      <path
        d="M53 204h13v12H53Zm22 0h13v12H75Zm22 0h13v12H97Zm-44 20h13v12H53Zm22 0h13v12H75Z"
        stroke="var(--primary-border)"
      />
      <rect x="97" y="224" width="13" height="12" rx="3" fill="var(--primary)" stroke="none" />

      <rect x="382" y="204" width="98" height="75" rx="11" fill="var(--surface)" />
      <circle cx="402" cy="225" r="9" fill="var(--primary-soft)" stroke="var(--primary-border)" />
      <path d="M418 220h44m-44 9h30M395 248h66m-66 12h43" opacity=".6" />
    </>
  )
}

function TeacherArtwork() {
  return (
    <>
      <rect x="102" y="60" width="316" height="183" rx="13" fill="var(--surface)" />
      <path d="M102 86h316" stroke="var(--line)" />
      <path d="M118 74h52m11 0h31" stroke="var(--primary)" opacity=".65" />
      <rect
        x="122"
        y="103"
        width="276"
        height="121"
        rx="9"
        fill="var(--surface-muted)"
        stroke="var(--line)"
      />
      <path d="M147 135h100m-100 13h72" opacity=".65" />
      <rect
        x="145"
        y="163"
        width="51"
        height="41"
        rx="7"
        fill="var(--primary-soft)"
        stroke="var(--primary-border)"
      />
      <rect
        x="233"
        y="163"
        width="51"
        height="41"
        rx="7"
        fill="var(--success-soft)"
        stroke="none"
      />
      <rect
        x="322"
        y="163"
        width="51"
        height="41"
        rx="7"
        fill="var(--primary-soft)"
        stroke="var(--primary-border)"
      />
      <path d="M158 174h25m-25 8h25m-25 8h17" stroke="var(--primary)" />
      <path d="M246 184l8 8 17-17" stroke="var(--success)" strokeWidth="2.5" />
      <path d="M336 190l9-9 12 6 6-12" stroke="var(--primary)" strokeWidth="2.3" />
      <path d="M201 183h25m-7-6 7 6-7 6m70-6h25m-7-6 7 6-7 6" stroke="var(--primary)" />
      <path d="M260 243v33m-31 0h62" />

      <rect x="40" y="117" width="93" height="105" rx="10" fill="var(--surface)" />
      <rect x="53" y="132" width="67" height="40" rx="6" fill="var(--primary-soft)" stroke="none" />
      <path d="M79 143l16 9-16 9Z" fill="var(--primary)" stroke="none" />
      <path d="M54 185h63m-63 12h42m-42 10h54" opacity=".54" />

      <rect x="377" y="110" width="104" height="85" rx="10" fill="var(--surface)" />
      <circle cx="400" cy="136" r="10" fill="var(--success-soft)" stroke="var(--success)" />
      <path d="M396 136l3 4 6-8" stroke="var(--success)" strokeWidth="2" />
      <path d="M418 131h48m-48 10h31M388 163h79m-79 12h57" opacity=".6" />

      <path d="M143 236q45-9 91 9v47q-46-16-91-8Z" fill="var(--surface)" />
      <path
        d="M234 245q48-18 91-9v48q-44-8-91 8ZM155 251q38-6 66 8m-66 3q38-4 66 8m26-11q32-13 65-8m-65 19q35-11 65-7"
        fill="var(--surface)"
      />
      <path
        d="M332 249l35-32 9 10-35 32-13 5Z"
        fill="var(--primary-soft)"
        stroke="var(--primary)"
      />
    </>
  )
}

export function LoginIllustration({ portal }: { portal: LoginPortal }) {
  return (
    <IllustrationFrame className="login-illustration" viewBox="0 0 520 330">
      <ellipse
        cx="260"
        cy="166"
        rx="202"
        ry="136"
        fill="var(--primary-soft)"
        stroke="none"
        opacity=".7"
      />
      <ellipse
        cx="260"
        cy="166"
        rx="233"
        ry="152"
        stroke="var(--primary-border)"
        strokeDasharray="2 8"
      />
      <path
        d="M53 65v18m-9-9h18m397-8v18m-9-9h18M57 270v14m-7-7h14"
        stroke="var(--primary)"
        opacity=".7"
      />
      <circle cx="88" cy="52" r="4" fill="var(--primary-border)" stroke="none" />
      <circle cx="453" cy="265" r="4" fill="var(--primary)" stroke="none" opacity=".55" />
      <path d="M96 306h328" opacity=".25" />
      {portal === 'student' ? (
        <StudentArtwork />
      ) : portal === 'admin' ? (
        <AdminArtwork />
      ) : (
        <TeacherArtwork />
      )}
    </IllustrationFrame>
  )
}

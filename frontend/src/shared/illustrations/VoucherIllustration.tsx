import { IllustrationFrame } from './IllustrationFrame'

export function VoucherIllustration({ className = '' }: { className?: string }) {
  return (
    <IllustrationFrame className={className}>
      <circle cx="158" cy="122" r="94" fill="#eee7d7" stroke="none" />
      <g transform="rotate(-9 159 118)">
        <path
          d="M66 77H252V102C240 103 240 120 252 121V151H66V124C78 121 78 106 66 103Z"
          fill="#d4dfc6"
          strokeWidth="2"
        />
        <path d="M201 79V150" strokeDasharray="4 5" />
        <circle cx="125" cy="104" r="10" fill="#fffdf7" />
        <circle cx="160" cy="131" r="10" fill="#fffdf7" />
        <path d="M122 136L162 98" strokeWidth="2" />
        <path d="M212 94H238M212 106H235M212 118H233M212 130H238M212 141H233" opacity=".6" />
      </g>
      <path d="M83 152L83 182H237V166M92 172H228" fill="#fffdf5" />
      <path d="M75 175L65 197H258L246 176" fill="#ebd9ba" />
      <path d="M90 184H232" opacity=".6" />
      <path d="M40 64V88M28 76H52M268 44V62M259 53H277M273 166V179M266 173H280" stroke="#b0956a" />
      <path d="M102 54C108 39 116 36 128 37C128 49 117 55 102 54Z" fill="#c9d5b9" />
    </IllustrationFrame>
  )
}

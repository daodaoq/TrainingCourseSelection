import { IllustrationFrame } from './IllustrationFrame'

export function KnowledgeIllustration({ className = '' }: { className?: string }) {
  return (
    <IllustrationFrame className={className}>
      <circle cx="158" cy="125" r="104" fill="#e7eadb" stroke="none" />
      <path
        d="M46 94H108L125 113H249C260 113 267 120 267 130L254 197H61L39 111C37 101 40 94 46 94Z"
        fill="#d8c9ae"
      />
      <path d="M72 59H155L174 78V165H72Z" fill="#fffdf6" />
      <path d="M155 59V79H174M87 94H154M87 106H149M87 118H154M87 130H128" opacity=".7" />
      <path d="M148 42H226L244 59V169H148Z" fill="#f7f8ef" />
      <path d="M226 42V59H244M162 72H223M162 84H214M162 96H220M162 108H202" opacity=".68" />
      <path d="M43 134H276L258 197H61Z" fill="#d0d9c1" />
      <path d="M69 146H249M81 187H235" opacity=".45" />
      <circle cx="157" cy="165" r="9" fill="#f7f4e8" />
      <path d="M157 165L120 150M157 165L196 153M157 165L167 188" />
      <circle cx="120" cy="150" r="5" fill="#f5e5cb" />
      <circle cx="196" cy="153" r="5" fill="#f5e5cb" />
      <circle cx="167" cy="188" r="5" fill="#f5e5cb" />
      <path d="M46 42V58M38 50H54M264 73V89M256 81H272M277 116L290 122" stroke="#ac9169" />
      <path d="M42 217H282" opacity=".25" />
    </IllustrationFrame>
  )
}

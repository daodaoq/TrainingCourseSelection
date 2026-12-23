import { Search, Wrench } from 'lucide-react'
import { useState } from 'react'
import { api } from '../../../shared/api'
import { LoadState, Modal } from '../../../shared/ui'
import { useRequest } from '../../../shared/useRequest'

type Tool = { name: string; group: string; description: string }
export function AssistantToolList({
  endpoint,
  onClose,
}: {
  endpoint: string
  onClose: () => void
}) {
  const request = useRequest(() => api<Tool[]>(endpoint + '/tools'), [endpoint])
  const [keyword, setKeyword] = useState('')
  const all = request.data || []
  const filtered = all.filter((tool) =>
    (tool.name + ' ' + tool.description + ' ' + tool.group)
      .toLowerCase()
      .includes(keyword.toLowerCase().trim()),
  )
  const groups = [...new Set(filtered.map((tool) => tool.group))]
  return (
    <Modal
      title={'可用 AI 工具（' + all.length + '）'}
      onClose={onClose}
      footer={
        <button className="button secondary" onClick={onClose}>
          关闭
        </button>
      }
    >
      <div className="assistant-tool-search">
        <Search size={16} />
        <input
          value={keyword}
          onChange={(e) => setKeyword(e.target.value)}
          placeholder="搜索工具功能"
        />
      </div>
      <LoadState {...request} retry={request.refresh}>
        <div className="assistant-tool-list">
          {groups.map((group) => (
            <section key={group}>
              <h3>{group}</h3>
              {filtered
                .filter((tool) => tool.group === group)
                .map((tool) => (
                  <div className="assistant-tool-row" key={tool.name}>
                    <span className="assistant-tool-icon">
                      <Wrench size={15} />
                    </span>
                    <div>
                      <strong>{tool.description}</strong>
                      <small>{tool.name}</small>
                    </div>
                  </div>
                ))}
            </section>
          ))}
          {!filtered.length && <p className="muted">暂无匹配工具</p>}
        </div>
      </LoadState>
    </Modal>
  )
}

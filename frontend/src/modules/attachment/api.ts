import { api, ApiError } from '../../shared/api'

export type Attachment = {
  id: number
  businessType: 'ASSIGNMENT_MATERIAL' | 'SUBMISSION_FILE' | 'TICKET_MESSAGE'
  targetId: number
  name: string
  sizeBytes: number
  createdAt: string
}

export type AssignmentAttachments = {
  materials: Attachment[]
  submission: Attachment[]
}

export const attachmentApi = {
  assignment: (base: string, id: number) => api<AssignmentAttachments>(base + '/assignments/' + id),
  submission: (base: string, id: number) => api<Attachment[]>(base + '/submissions/' + id),
  ticket: (base: string, id: number) => api<Attachment[]>(base + '/tickets/' + id),
  removeMaterial: (base: string, id: number, file: number) =>
    api(base + '/assignments/' + id + '/materials/' + file, { method: 'DELETE' }),
}

export async function uploadAttachments<T = unknown>(
  path: string,
  values: Record<string, string | number | undefined>,
  files: File[],
): Promise<T> {
  const form = new FormData()
  for (const [key, value] of Object.entries(values)) {
    if (value !== undefined) form.append(key, String(value))
  }
  files.forEach((file) => form.append('files', file))
  const response = await fetch('/api' + path, {
    method: 'POST',
    credentials: 'same-origin',
    body: form,
  })
  const data = await response.json().catch(() => null)
  if (!response.ok) {
    if (response.status === 401) window.dispatchEvent(new Event('xuetu-unauthorized'))
    throw new ApiError(response.status, data?.message || '附件提交失败，请稍后重试')
  }
  return data as T
}

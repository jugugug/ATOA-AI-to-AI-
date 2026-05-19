import { get, post, put } from '@/utils/http'
import type { Resume } from '@/types'
import httpClient from '@/utils/http'

export function getMyResume() {
  return get<Resume[]>('/resume/me')
}

export function getResumeById(id: number, desensitize = true) {
  return get<Resume>(`/resume/${id}?desensitize=${desensitize}`)
}

export function createResume(data: Partial<Resume>) {
  return post<Resume>('/resume', data)
}

export function updateResume(resumeId: number, data: Partial<Resume>) {
  return put<Resume>(`/resume/${resumeId}`, data)
}

export function parseResume(rawText: string) {
  return post<Resume>('/resume/parse', rawText, {
    headers: { 'Content-Type': 'text/plain' },
  })
}

export function toggleResumeAi(resumeId: number, enabled: boolean) {
  return put<void>(`/resume/${resumeId}/ai-toggle?enabled=${enabled}`)
}

export function uploadResumeFile(file: File) {
  const formData = new FormData()
  formData.append('file', file)
  return httpClient.post('/resume/upload-parse', formData, {
    headers: { 'Content-Type': 'multipart/form-data' },
  }).then(res => res.data.data)
}

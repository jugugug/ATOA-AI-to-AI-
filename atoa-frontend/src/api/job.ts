import { get, post, put, del } from '@/utils/http'
import type { JobPosting } from '@/types'

export function getOpenJobs() {
  return get<JobPosting[]>('/job/open')
}

export function getMyJobs() {
  return get<JobPosting[]>('/job/my')
}

export function getJobById(id: number) {
  return get<JobPosting>(`/job/${id}`)
}

export function createJob(data: Partial<JobPosting>) {
  return post<JobPosting>('/job', data)
}

export function updateJob(id: number, data: Partial<JobPosting>) {
  return put<JobPosting>(`/job/${id}`, data)
}

export function deleteJob(id: number) {
  return del<void>(`/job/${id}`)
}

export function toggleJobAi(id: number, enabled: boolean) {
  return put<void>(`/job/${id}/ai-toggle?enabled=${enabled}`)
}

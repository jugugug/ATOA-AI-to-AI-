import { get, put, post } from '@/utils/http'
import type { MatchResult } from '@/types'

export function startMatch(resumeId: number, jobId: number) {
  return post<void>('/match/start', { resumeId, jobId })
}

export function triggerMatch() {
  return post<{ matchCount: number }>('/match/trigger')
}

export function getMatchResult(id: number) {
  return get<MatchResult>(`/match/${id}`)
}

export function getMatchesByResume(resumeId: number) {
  return get<MatchResult[]>(`/match/resume/${resumeId}`)
}

export function getMatchesByJob(jobId: number) {
  return get<MatchResult[]>(`/match/job/${jobId}`)
}

export function seekerDecide(matchId: number, willApply: boolean) {
  return put<void>(`/match/${matchId}/seeker-decide?willApply=${willApply}`)
}

export function recruiterDecide(matchId: number, shortlisted: boolean) {
  return put<void>(`/match/${matchId}/recruiter-decide?shortlisted=${shortlisted}`)
}

import { defineStore } from 'pinia'
import { ref } from 'vue'
import type { MatchResult } from '@/types'
import * as matchApi from '@/api/match'

export const useMatchStore = defineStore('match', () => {
  const matches = ref<MatchResult[]>([])
  const currentMatch = ref<MatchResult | null>(null)
  const loading = ref(false)
  const error = ref<string | null>(null)

  async function fetchByResume(resumeId: number) {
    loading.value = true
    try {
      matches.value = await matchApi.getMatchesByResume(resumeId)
    } catch (e: any) {
      error.value = e.message
    } finally {
      loading.value = false
    }
  }

  async function fetchByJob(jobId: number) {
    loading.value = true
    try {
      matches.value = await matchApi.getMatchesByJob(jobId)
    } catch (e: any) {
      error.value = e.message
    } finally {
      loading.value = false
    }
  }

  async function startMatch(resumeId: number, jobId: number) {
    loading.value = true
    try {
      await matchApi.startMatch(resumeId, jobId)
    } catch (e: any) {
      error.value = e.message
      throw e
    } finally {
      loading.value = false
    }
  }

  async function triggerMatchForSeeker(): Promise<number> {
    loading.value = true
    try {
      const result = await matchApi.triggerMatch()
      return result.matchCount ?? 0
    } catch (e: any) {
      error.value = e.message
      throw e
    } finally {
      loading.value = false
    }
  }

  async function seekerDecide(matchId: number, willApply: boolean) {
    try {
      await matchApi.seekerDecide(matchId, willApply)
      const m = matches.value.find(x => x.id === matchId)
      if (m) {
        m.seekerWillApply = willApply
        m.status = willApply ? 'SEEKER_EVALUATED' : 'REJECTED'
      }
    } catch (e: any) {
      error.value = e.message
      throw e
    }
  }

  async function recruiterDecide(matchId: number, shortlisted: boolean) {
    try {
      await matchApi.recruiterDecide(matchId, shortlisted)
      const m = matches.value.find(x => x.id === matchId)
      if (m) {
        m.recruiterShortlisted = shortlisted
        m.status = shortlisted ? 'RECRUITER_SCREENED' : 'REJECTED'
        if (shortlisted) m.isDesensitized = false
      }
    } catch (e: any) {
      error.value = e.message
      throw e
    }
  }

  return { matches, currentMatch, loading, error, fetchByResume, fetchByJob, startMatch, triggerMatchForSeeker, seekerDecide, recruiterDecide }
})

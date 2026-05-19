import { defineStore } from 'pinia'
import { ref } from 'vue'
import type { JobPosting } from '@/types'
import * as jobApi from '@/api/job'

export const useJobStore = defineStore('job', () => {
  const myJobs = ref<JobPosting[]>([])
  const openJobs = ref<JobPosting[]>([])
  const currentJob = ref<JobPosting | null>(null)
  const loading = ref(false)
  const error = ref<string | null>(null)

  async function fetchMyJobs() {
    loading.value = true
    try {
      myJobs.value = await jobApi.getMyJobs()
    } catch (e: any) {
      error.value = e.message
    } finally {
      loading.value = false
    }
  }

  async function fetchOpenJobs() {
    loading.value = true
    try {
      openJobs.value = await jobApi.getOpenJobs()
    } catch (e: any) {
      error.value = e.message
    } finally {
      loading.value = false
    }
  }

  async function createJob(data: Partial<JobPosting>) {
    loading.value = true
    try {
      const job = await jobApi.createJob(data)
      myJobs.value.unshift(job)
      return job
    } catch (e: any) {
      error.value = e.message
      throw e
    } finally {
      loading.value = false
    }
  }

  async function updateJob(id: number, data: Partial<JobPosting>) {
    loading.value = true
    try {
      const updated = await jobApi.updateJob(id, data)
      const idx = myJobs.value.findIndex(j => j.id === id)
      if (idx >= 0) myJobs.value[idx] = updated
      return updated
    } catch (e: any) {
      error.value = e.message
      throw e
    } finally {
      loading.value = false
    }
  }

  async function deleteJob(id: number) {
    try {
      await jobApi.deleteJob(id)
      myJobs.value = myJobs.value.filter(j => j.id !== id)
    } catch (e: any) {
      error.value = e.message
      throw e
    }
  }

  async function toggleJobAi(id: number, enabled: boolean) {
    try {
      await jobApi.toggleJobAi(id, enabled)
      const job = myJobs.value.find(j => j.id === id)
      if (job) job.isAiEnabled = enabled
    } catch (e: any) {
      error.value = e.message
      throw e
    }
  }

  return { myJobs, openJobs, currentJob, loading, error, fetchMyJobs, fetchOpenJobs, createJob, updateJob, deleteJob, toggleJobAi }
})

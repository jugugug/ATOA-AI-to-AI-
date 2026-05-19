import { defineStore } from 'pinia'
import { ref } from 'vue'
import type { Resume } from '@/types'
import * as resumeApi from '@/api/resume'

export const useResumeStore = defineStore('resume', () => {
  const resume = ref<Resume | null>(null)
  const loading = ref(false)
  const error = ref<string | null>(null)

  async function fetchMyResume() {
    loading.value = true
    error.value = null
    try {
      const list = await resumeApi.getMyResume()
      resume.value = list && list.length > 0 ? list[0] : null
    } catch (e: any) {
      if (e.message?.includes('不存在')) {
        resume.value = null
      } else {
        error.value = e.message
      }
    } finally {
      loading.value = false
    }
  }

  async function createResume(data: Partial<Resume>) {
    loading.value = true
    try {
      resume.value = await resumeApi.createResume(data)
    } catch (e: any) {
      error.value = e.message
      throw e
    } finally {
      loading.value = false
    }
  }

  async function updateResume(data: Partial<Resume>) {
    if (!resume.value?.id) {
      error.value = '简历ID不存在，无法更新'
      return
    }
    loading.value = true
    try {
      resume.value = await resumeApi.updateResume(resume.value.id, data)
    } catch (e: any) {
      error.value = e.message
      throw e
    } finally {
      loading.value = false
    }
  }

  async function parseResume(rawText: string) {
    loading.value = true
    try {
      resume.value = await resumeApi.parseResume(rawText)
    } catch (e: any) {
      error.value = e.message
      throw e
    } finally {
      loading.value = false
    }
  }

  async function toggleAi(enabled: boolean) {
    if (!resume.value?.id) {
      error.value = '简历ID不存在，无法操作'
      return
    }
    try {
      await resumeApi.toggleResumeAi(resume.value.id, enabled)
      if (resume.value) {
        resume.value.isAiEnabled = enabled
      }
    } catch (e: any) {
      error.value = e.message
      throw e
    }
  }

  async function uploadResumeFile(file: File) {
    loading.value = true
    try {
      const result = await resumeApi.uploadResumeFile(file)
      resume.value = result
    } catch (e: any) {
      error.value = e.message
      throw e
    } finally {
      loading.value = false
    }
  }

  return { resume, loading, error, fetchMyResume, createResume, updateResume, parseResume, toggleAi, uploadResumeFile }
})

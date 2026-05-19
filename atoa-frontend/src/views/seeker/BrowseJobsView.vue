<template>
  <div class="job-list-page">
    <h2>浏览职位</h2>
    <div v-if="loading" class="loading">加载中...</div>
    <div v-else-if="openJobs.length === 0" class="empty-state"><p>暂无开放职位</p></div>
    <div v-else class="job-grid">
      <div v-for="job in openJobs" :key="job.id" class="job-card">
        <div class="job-title-row">
          <h3>{{ job.title }}</h3>
          <span class="salary">{{ job.salaryRange || '面议' }}</span>
        </div>
        <p class="company">{{ job.companyName }}</p>
        <div class="job-meta">
          <span v-if="job.location">{{ job.location }}</span>
          <span v-if="job.educationRequired">{{ job.educationRequired }}</span>
          <span v-if="job.experienceRequired">{{ job.experienceRequired }}</span>
        </div>
        <div class="job-skills">
          <span v-for="s in (job.skillsRequired || '').split(/[,;，；]/).filter(Boolean).slice(0, 5)" :key="s" class="skill-tag">{{ s.trim() }}</span>
        </div>
        <p class="job-desc">{{ (job.jobDescription || '').slice(0, 120) }}{{ (job.jobDescription || '').length > 120 ? '...' : '' }}</p>
        <div class="job-actions">
          <button class="btn-primary btn-sm" @click="applyMatch(job.id)">AI匹配</button>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted } from 'vue'
import { useJobStore } from '@/stores/job'
import { useMatchStore } from '@/stores/match'
import { useResumeStore } from '@/stores/resume'

const jobStore = useJobStore()
const matchStore = useMatchStore()
const resumeStore = useResumeStore()

const openJobs = computed(() => jobStore.openJobs)
const loading = computed(() => jobStore.loading)

async function applyMatch(jobId: number) {
  if (!resumeStore.resume) {
    alert('请先创建简历')
    return
  }
  await matchStore.startMatch(resumeStore.resume.id, jobId)
  alert('匹配请求已发送，请稍后查看结果')
}

onMounted(() => {
  jobStore.fetchOpenJobs()
  resumeStore.fetchMyResume()
})
</script>

<style scoped>
.job-list-page { animation: fadeIn 0.4s ease; }
h2 { font-size: 20px; font-weight: 600; margin-bottom: 20px; }
.job-grid { display: grid; grid-template-columns: repeat(auto-fill, minmax(340px, 1fr)); gap: 16px; }
.job-card { background: var(--bg-card); border: 1px solid var(--border); border-radius: var(--radius); padding: 20px; transition: var(--transition); }
.job-card:hover { border-color: var(--primary); transform: translateY(-2px); box-shadow: var(--shadow); }
.job-title-row { display: flex; justify-content: space-between; align-items: flex-start; margin-bottom: 8px; }
.job-title-row h3 { font-size: 16px; font-weight: 600; }
.salary { font-size: 15px; font-weight: 600; color: var(--accent); }
.company { font-size: 14px; color: var(--text-secondary); margin-bottom: 12px; }
.job-meta { display: flex; gap: 12px; margin-bottom: 12px; }
.job-meta span { font-size: 12px; color: var(--text-muted); padding: 3px 8px; background: var(--bg-hover); border-radius: 4px; }
.job-skills { display: flex; flex-wrap: wrap; gap: 6px; margin-bottom: 12px; }
.skill-tag { padding: 3px 8px; background: rgba(6, 182, 212, 0.1); border: 1px solid rgba(6, 182, 212, 0.2); border-radius: 4px; font-size: 12px; color: var(--accent); }
.job-desc { font-size: 13px; color: var(--text-muted); line-height: 1.5; margin-bottom: 16px; }
.job-actions { display: flex; justify-content: flex-end; }
.btn-sm { padding: 6px 16px; font-size: 13px; }
.btn-primary { padding: 8px 20px; background: linear-gradient(135deg, var(--primary), var(--primary-dark)); border: none; border-radius: var(--radius-sm); color: white; font-size: 14px; font-weight: 600; cursor: pointer; transition: var(--transition); }
.btn-primary:hover { transform: translateY(-1px); box-shadow: 0 4px 16px rgba(99, 102, 241, 0.4); }
.loading, .empty-state { text-align: center; padding: 60px; color: var(--text-muted); }
</style>

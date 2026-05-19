<template>
  <div class="manage-jobs">
    <div class="page-header">
      <h2>职位管理</h2>
      <router-link to="/jobs/create" class="btn-primary">发布新职位</router-link>
    </div>
    <div v-if="loading" class="loading">加载中...</div>
    <div v-else-if="myJobs.length === 0" class="empty-state"><p>暂无职位，点击右上角发布</p></div>
    <div v-else class="job-list">
      <div v-for="job in myJobs" :key="job.id" class="job-card">
        <div class="job-main">
          <h3>{{ job.title }}</h3>
          <p class="company">{{ job.companyName }} · {{ job.location || '远程' }}</p>
          <div class="job-meta">
            <span class="salary">{{ job.salaryRange || '面议' }}</span>
            <span class="status" :class="job.status.toLowerCase()">{{ job.status }}</span>
            <span class="ai-badge" :class="{ active: job.isAiEnabled }">AI{{ job.isAiEnabled ? '已开启' : '未开启' }}</span>
          </div>
        </div>
        <div class="job-actions">
          <router-link :to="`/jobs/${job.id}/edit`" class="btn-outline btn-sm">编辑</router-link>
          <button class="btn-outline btn-sm danger" @click="handleDelete(job.id)">删除</button>
          <button class="btn-outline btn-sm" @click="toggleAi(job)">{{ job.isAiEnabled ? '关闭AI' : '开启AI' }}</button>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted } from 'vue'
import { useJobStore } from '@/stores/job'
import type { JobPosting } from '@/types'

const jobStore = useJobStore()
const myJobs = computed(() => jobStore.myJobs)
const loading = computed(() => jobStore.loading)

async function handleDelete(id: number) {
  if (confirm('确定删除此职位？')) {
    await jobStore.deleteJob(id)
  }
}

async function toggleAi(job: JobPosting) {
  await jobStore.toggleJobAi(job.id, !job.isAiEnabled)
}

onMounted(() => {
  jobStore.fetchMyJobs()
})
</script>

<style scoped>
.manage-jobs { animation: fadeIn 0.4s ease; }
.page-header { display: flex; justify-content: space-between; align-items: center; margin-bottom: 20px; }
h2 { font-size: 20px; font-weight: 600; }
.job-list { display: flex; flex-direction: column; gap: 12px; }
.job-card { display: flex; justify-content: space-between; align-items: center; padding: 20px; background: var(--bg-card); border: 1px solid var(--border); border-radius: var(--radius); transition: var(--transition); }
.job-card:hover { border-color: var(--primary); }
.job-main h3 { font-size: 16px; font-weight: 600; margin-bottom: 4px; }
.company { font-size: 13px; color: var(--text-secondary); margin-bottom: 8px; }
.job-meta { display: flex; align-items: center; gap: 8px; }
.salary { font-size: 14px; font-weight: 600; color: var(--accent); }
.status { font-size: 11px; padding: 2px 8px; border-radius: 4px; text-transform: uppercase; }
.status.open { background: rgba(34, 197, 94, 0.1); color: var(--success); }
.status.closed { background: rgba(239, 68, 68, 0.1); color: var(--danger); }
.ai-badge { font-size: 11px; padding: 2px 8px; border-radius: 4px; background: var(--bg-hover); color: var(--text-muted); }
.ai-badge.active { background: rgba(99, 102, 241, 0.1); color: var(--primary-light); }
.job-actions { display: flex; gap: 8px; }
.btn-primary { padding: 8px 20px; background: linear-gradient(135deg, var(--primary), var(--primary-dark)); border: none; border-radius: var(--radius-sm); color: white; font-size: 14px; font-weight: 600; cursor: pointer; text-decoration: none; transition: var(--transition); }
.btn-primary:hover { transform: translateY(-1px); }
.btn-outline { padding: 6px 14px; background: none; border: 1px solid var(--border); border-radius: var(--radius-sm); color: var(--text-secondary); font-size: 13px; cursor: pointer; text-decoration: none; transition: var(--transition); }
.btn-outline:hover { border-color: var(--primary); color: var(--primary-light); }
.btn-outline.danger:hover { border-color: var(--danger); color: var(--danger); }
.btn-sm { padding: 5px 12px; font-size: 12px; }
.loading, .empty-state { text-align: center; padding: 60px; color: var(--text-muted); }
</style>

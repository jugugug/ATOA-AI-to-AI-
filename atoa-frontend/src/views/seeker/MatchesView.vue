<template>
  <div class="matches-page">
    <h2>匹配结果</h2>
    <div v-if="loading" class="loading">加载中...</div>
    <div v-else-if="matches.length === 0" class="empty-state"><p>暂无匹配结果</p></div>
    <div v-else class="match-list">
      <div v-for="m in matches" :key="m.id" class="match-card" @click="$router.push(`/match/${m.id}`)">
        <div class="match-score" :class="scoreClass(m.overallScore)">{{ m.overallScore ?? '-' }}</div>
        <div class="match-info">
          <h3>{{ m.jobTitle }}</h3>
          <span class="match-status" :class="m.status.toLowerCase()">{{ statusLabel(m.status) }}</span>
        </div>
        <div class="match-arrow">
          <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><polyline points="9 18 15 12 9 6"/></svg>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted } from 'vue'
import { useMatchStore } from '@/stores/match'
import { useResumeStore } from '@/stores/resume'
import { storeToRefs } from 'pinia'

const matchStore = useMatchStore()
const resumeStore = useResumeStore()
const { matches, loading } = storeToRefs(matchStore)

function scoreClass(score: number | null) {
  if (score == null) return ''
  if (score >= 80) return 'high'
  if (score >= 60) return 'medium'
  return 'low'
}

function statusLabel(status: string) {
  const map: Record<string, string> = {
    PENDING: '待处理', SEEKER_EVALUATED: '已投递', RECRUITER_SCREENED: '已初筛',
    RECOMMENDED: '推荐', REJECTED: '不匹配', INTERVIEW_SCHEDULED: '面试邀约',
    CONVERSATION_COMPLETED: '对话完成',
  }
  return map[status] || status
}

onMounted(async () => {
  await resumeStore.fetchMyResume()
  if (resumeStore.resume) {
    matchStore.fetchByResume(resumeStore.resume.id)
  }
})
</script>

<style scoped>
.matches-page { animation: fadeIn 0.4s ease; }
h2 { font-size: 20px; font-weight: 600; margin-bottom: 20px; }
.match-list { display: flex; flex-direction: column; gap: 12px; }
.match-card { display: flex; align-items: center; gap: 16px; padding: 16px 20px; background: var(--bg-card); border: 1px solid var(--border); border-radius: var(--radius); cursor: pointer; transition: var(--transition); }
.match-card:hover { border-color: var(--primary); transform: translateX(4px); }
.match-score { width: 52px; height: 52px; border-radius: 12px; display: flex; align-items: center; justify-content: center; font-size: 18px; font-weight: 700; flex-shrink: 0; }
.match-score.high { background: rgba(34, 197, 94, 0.15); color: var(--success); }
.match-score.medium { background: rgba(245, 158, 11, 0.15); color: var(--warning); }
.match-score.low { background: rgba(239, 68, 68, 0.15); color: var(--danger); }
.match-info { flex: 1; }
.match-info h3 { font-size: 15px; font-weight: 600; margin-bottom: 4px; }
.match-status { font-size: 12px; padding: 2px 8px; border-radius: 4px; }
.match-status.recommended { background: rgba(34, 197, 94, 0.1); color: var(--success); }
.match-status.rejected { background: rgba(239, 68, 68, 0.1); color: var(--danger); }
.match-status.pending { background: rgba(245, 158, 11, 0.1); color: var(--warning); }
.match-arrow { color: var(--text-muted); }
.loading, .empty-state { text-align: center; padding: 60px; color: var(--text-muted); }
</style>

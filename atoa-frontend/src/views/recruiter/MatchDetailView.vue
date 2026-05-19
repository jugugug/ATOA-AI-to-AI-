<template>
  <div class="match-detail" v-if="match">
    <button class="btn-back" @click="$router.back()">← 返回</button>
    <div class="detail-header">
      <div class="score-ring" :class="scoreClass">
        <span class="score-value">{{ match.overallScore ?? '-' }}</span>
        <span class="score-label">综合评分</span>
      </div>
      <div class="detail-title">
        <h2>{{ match.resumeName }}</h2>
        <span class="desensitize-badge" v-if="match.isDesensitized">信息已脱敏</span>
        <span class="desensitize-badge clear" v-else>信息已解锁</span>
      </div>
    </div>
    <div class="detail-body">
      <div v-if="match.report" class="section"><h3>匹配报告</h3><pre class="report">{{ match.report }}</pre></div>
      <div v-if="match.recruiterReason" class="section"><h3>AI分析</h3><p>{{ match.recruiterReason }}</p></div>
      <div v-if="match.recruiterRisk" class="section risk"><h3>风险分析</h3><p>{{ match.recruiterRisk }}</p></div>
      <div v-if="match.recruiterShortlisted === null && match.status !== 'REJECTED'" class="action-section">
        <h3>你的决定</h3>
        <p class="action-hint">初筛通过后将解锁候选人完整信息</p>
        <div class="action-buttons">
          <button class="btn-accept" @click="decide(true)">初筛通过</button>
          <button class="btn-reject" @click="decide(false)">不合适</button>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted } from 'vue'
import { useRoute } from 'vue-router'
import { useMatchStore } from '@/stores/match'
import * as matchApi from '@/api/match'

const route = useRoute()
const matchStore = useMatchStore()
const match = computed(() => matchStore.matches.find(m => m.id === Number(route.params.id)))
const scoreClass = computed(() => {
  const s = match.value?.overallScore
  if (s == null) return ''
  if (s >= 80) return 'high'
  if (s >= 60) return 'medium'
  return 'low'
})

async function decide(shortlisted: boolean) {
  if (!match.value) return
  await matchStore.recruiterDecide(match.value.id, shortlisted)
}

onMounted(async () => {
  const id = Number(route.params.id)
  const result = await matchApi.getMatchResult(id)
  const idx = matchStore.matches.findIndex(m => m.id === id)
  if (idx >= 0) matchStore.matches[idx] = result
  else matchStore.matches.push(result)
})
</script>

<style scoped>
.match-detail { animation: fadeIn 0.4s ease; }
.btn-back { background: none; border: none; color: var(--text-muted); cursor: pointer; font-size: 14px; margin-bottom: 20px; }
.btn-back:hover { color: var(--text); }
.detail-header { display: flex; align-items: center; gap: 24px; margin-bottom: 24px; }
.score-ring { width: 80px; height: 80px; border-radius: 16px; display: flex; flex-direction: column; align-items: center; justify-content: center; flex-shrink: 0; }
.score-ring.high { background: rgba(34, 197, 94, 0.15); color: var(--success); }
.score-ring.medium { background: rgba(245, 158, 11, 0.15); color: var(--warning); }
.score-ring.low { background: rgba(239, 68, 68, 0.15); color: var(--danger); }
.score-value { font-size: 24px; font-weight: 700; }
.score-label { font-size: 10px; opacity: 0.8; }
.detail-title h2 { font-size: 20px; margin-bottom: 6px; }
.status-badge { font-size: 12px; padding: 3px 10px; border-radius: 4px; background: var(--bg-hover); color: var(--text-secondary); }
.detail-body { display: flex; flex-direction: column; gap: 20px; }
.section { background: var(--bg-card); border: 1px solid var(--border); border-radius: var(--radius); padding: 20px; }
.section h3 { font-size: 14px; color: var(--text-muted); margin-bottom: 10px; text-transform: uppercase; letter-spacing: 0.5px; }
.section p { font-size: 14px; line-height: 1.6; white-space: pre-wrap; }
.section.risk { border-color: rgba(239, 68, 68, 0.3); }
.report { font-size: 13px; line-height: 1.6; white-space: pre-wrap; font-family: inherit; }
.action-section { background: var(--bg-card); border: 1px solid var(--border); border-radius: var(--radius); padding: 20px; }
.action-buttons { display: flex; gap: 12px; margin-top: 12px; }
.btn-accept { padding: 10px 24px; background: var(--success); border: none; border-radius: var(--radius-sm); color: white; font-weight: 600; cursor: pointer; transition: var(--transition); }
.btn-reject { padding: 10px 24px; background: var(--bg-hover); border: 1px solid var(--border); border-radius: var(--radius-sm); color: var(--text-secondary); cursor: pointer; transition: var(--transition); }
.btn-accept:hover { opacity: 0.9; transform: translateY(-1px); }
.desensitize-badge { font-size: 12px; padding: 3px 10px; border-radius: 4px; background: rgba(245, 158, 11, 0.1); color: var(--warning); }
.desensitize-badge.clear { background: rgba(34, 197, 94, 0.1); color: var(--success); }
.action-hint { font-size: 13px; color: var(--text-muted); margin-bottom: 12px; }
</style>

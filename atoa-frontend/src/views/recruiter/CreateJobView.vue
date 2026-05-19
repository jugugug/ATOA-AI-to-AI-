<template>
  <div class="create-job">
    <h2>发布职位</h2>
    <form class="job-form" @submit.prevent="handleSubmit">
      <div class="form-grid">
        <div class="form-group"><label>职位名称 *</label><input v-model="form.title" type="text" required placeholder="如：高级Java工程师" /></div>
        <div class="form-group"><label>公司名称 *</label><input v-model="form.companyName" type="text" required /></div>
        <div class="form-group"><label>工作地点</label><input v-model="form.location" type="text" placeholder="如：北京" /></div>
        <div class="form-group"><label>薪资范围</label><input v-model="form.salaryRange" type="text" placeholder="如：20k-40k" /></div>
        <div class="form-group"><label>学历要求</label><input v-model="form.educationRequired" type="text" placeholder="如：本科及以上" /></div>
        <div class="form-group"><label>经验要求</label><input v-model="form.experienceRequired" type="text" placeholder="如：3年以上" /></div>
        <div class="form-group"><label>公司规模</label><input v-model="form.companySize" type="text" placeholder="如：500-1000人" /></div>
      </div>
      <div class="form-group full"><label>技能要求</label><textarea v-model="form.skillsRequired" rows="3" placeholder="Java, Spring Boot, MySQL, Redis..."></textarea></div>
      <div class="form-group full"><label>职位描述 *</label><textarea v-model="form.jobDescription" rows="5" required placeholder="详细描述职位职责和要求..."></textarea></div>
      <div class="form-group full"><label>加分项</label><textarea v-model="form.bonusPoints" rows="2" placeholder="有微服务经验优先..."></textarea></div>
      <div class="form-group">
        <label class="checkbox-label">
          <input type="checkbox" v-model="form.isAiEnabled" /> 开启AI智能匹配
        </label>
      </div>
      <div class="form-actions">
        <router-link to="/jobs/manage" class="btn-outline">取消</router-link>
        <button type="submit" class="btn-primary" :disabled="loading">{{ loading ? '发布中...' : '发布职位' }}</button>
      </div>
    </form>
  </div>
</template>

<script setup lang="ts">
import { reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { useJobStore } from '@/stores/job'

const router = useRouter()
const jobStore = useJobStore()
const loading = ref(false)

const form = reactive<Record<string, any>>({
  title: '', companyName: '', location: '', salaryRange: '',
  educationRequired: '', experienceRequired: '', companySize: '',
  skillsRequired: '', jobDescription: '', bonusPoints: '', isAiEnabled: true,
})

async function handleSubmit() {
  loading.value = true
  try {
    await jobStore.createJob(form)
    router.push('/jobs/manage')
  } catch {
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
.create-job { animation: fadeIn 0.4s ease; max-width: 800px; }
h2 { font-size: 20px; font-weight: 600; margin-bottom: 20px; }
.job-form { background: var(--bg-card); border: 1px solid var(--border); border-radius: var(--radius); padding: 24px; }
.form-grid { display: grid; grid-template-columns: repeat(auto-fit, minmax(240px, 1fr)); gap: 16px; }
.form-group { margin-bottom: 16px; }
.form-group.full { grid-column: 1 / -1; }
.form-group label { display: block; font-size: 13px; font-weight: 500; color: var(--text-secondary); margin-bottom: 6px; }
.form-group input, .form-group textarea { width: 100%; padding: 10px 14px; background: var(--bg-input); border: 1px solid var(--border); border-radius: var(--radius-sm); color: var(--text); font-size: 14px; outline: none; transition: var(--transition); font-family: inherit; resize: vertical; }
.form-group input:focus, .form-group textarea:focus { border-color: var(--primary); box-shadow: 0 0 0 3px rgba(99, 102, 241, 0.15); }
.checkbox-label { display: flex; align-items: center; gap: 8px; cursor: pointer; }
.checkbox-label input { width: 18px; height: 18px; accent-color: var(--primary); }
.form-actions { display: flex; gap: 12px; justify-content: flex-end; margin-top: 8px; }
.btn-primary { padding: 10px 24px; background: linear-gradient(135deg, var(--primary), var(--primary-dark)); border: none; border-radius: var(--radius-sm); color: white; font-size: 14px; font-weight: 600; cursor: pointer; transition: var(--transition); }
.btn-primary:hover:not(:disabled) { transform: translateY(-1px); box-shadow: 0 4px 16px rgba(99, 102, 241, 0.4); }
.btn-primary:disabled { opacity: 0.6; }
.btn-outline { padding: 10px 24px; background: none; border: 1px solid var(--border); border-radius: var(--radius-sm); color: var(--text-secondary); font-size: 14px; cursor: pointer; text-decoration: none; transition: var(--transition); }
.btn-outline:hover { border-color: var(--primary); color: var(--primary-light); }
</style>

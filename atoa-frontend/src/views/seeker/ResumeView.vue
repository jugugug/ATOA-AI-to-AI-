<template>
  <div class="resume-page">
    <div v-if="!resume" class="empty-state">
      <svg width="64" height="64" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.5">
        <path d="M14 2H6a2 2 0 0 0-2 2v16a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2V8z"/><polyline points="14 2 14 8 20 8"/>
      </svg>
      <h2>还没有简历</h2>
      <p>上传简历文件或手动创建，开启AI智能匹配</p>

      <div class="upload-section">
        <div class="upload-area" @click="triggerFileInput" @dragover.prevent="dragOver = true" @dragleave="dragOver = false" @drop.prevent="handleDrop" :class="{ 'drag-over': dragOver }">
          <svg width="32" height="32" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.5">
            <path d="M21 15v4a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2v-4"/><polyline points="17 8 12 3 7 8"/><line x1="12" y1="3" x2="12" y2="15"/>
          </svg>
          <p class="upload-text">拖拽简历文件到此处，或<span class="upload-link">点击上传</span></p>
          <p class="upload-hint">支持 PDF、DOCX、TXT 格式，最大 10MB</p>
          <input ref="fileInput" type="file" accept=".pdf,.docx,.doc,.txt" @change="handleFileChange" hidden />
        </div>
        <div v-if="uploadProgress" class="upload-progress">
          <div class="progress-bar"><div class="progress-fill" :style="{ width: uploadProgress + '%' }"></div></div>
          <p>{{ uploadStatus }}</p>
        </div>
      </div>

      <div class="divider"><span>或</span></div>

      <button class="btn-primary" @click="showCreateForm = true">手动创建简历</button>
    </div>

    <div v-else class="resume-content">
      <div class="resume-header">
        <h2>我的简历</h2>
        <div class="header-actions">
          <div class="ai-toggle">
            <span class="toggle-label">AI匹配</span>
            <button class="toggle-switch" :class="{ active: resume.isAiEnabled }" @click="toggleAi">
              <span class="toggle-knob"></span>
            </button>
          </div>
          <button
            v-if="resume.isAiEnabled"
            class="btn-primary btn-match"
            :disabled="matchLoading"
            @click="handleTriggerMatch"
          >
            <svg v-if="matchLoading" class="spin-icon" width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
              <path d="M21 12a9 9 0 1 1-6.219-8.56"/>
            </svg>
            {{ matchLoading ? '匹配中...' : '开始AI匹配' }}
          </button>
          <button class="btn-outline" @click="editing = !editing">
            {{ editing ? '取消' : '编辑' }}
          </button>
        </div>
      </div>

      <div class="resume-card">
        <form v-if="editing" @submit.prevent="handleSave">
          <div class="form-grid">
            <div class="form-group"><label>姓名</label><input v-model="editForm.name" type="text" /></div>
            <div class="form-group"><label>年龄</label><input v-model.number="editForm.age" type="number" min="16" max="100" /></div>
            <div class="form-group"><label>学历</label><input v-model="editForm.education" type="text" placeholder="如：本科" /></div>
            <div class="form-group"><label>院校</label><input v-model="editForm.university" type="text" /></div>
            <div class="form-group"><label>工作年限</label><input v-model.number="editForm.yearsOfExperience" type="number" min="0" /></div>
            <div class="form-group"><label>期望薪资</label><input v-model="editForm.expectedSalary" type="text" placeholder="如：15k-25k" /></div>
            <div class="form-group"><label>期望职位</label><input v-model="editForm.expectedPosition" type="text" /></div>
          </div>
          <div class="form-group full"><label>技能</label><textarea v-model="editForm.skills" rows="3" placeholder="Java, Spring Boot, Vue3..."></textarea></div>
          <div class="form-group full"><label>工作经验</label><textarea v-model="editForm.experience" rows="4" placeholder="描述你的工作经历..."></textarea></div>
          <div class="form-group full"><label>自我总结</label><textarea v-model="editForm.selfSummary" rows="3" placeholder="简短介绍自己..."></textarea></div>

          <div class="form-group full">
            <label>简历附件</label>
            <div class="file-upload-row">
              <span v-if="editForm.attachmentUrl" class="file-name">已上传附件</span>
              <span v-else class="file-name empty">未上传</span>
              <button type="button" class="btn-outline btn-sm" @click="triggerEditFileInput">上传/替换</button>
              <input ref="editFileInput" type="file" accept=".pdf,.docx,.doc,.txt" @change="handleEditFileChange" hidden />
            </div>
          </div>

          <div class="form-actions">
            <button type="submit" class="btn-primary" :disabled="loading">{{ loading ? '保存中...' : '保存' }}</button>
          </div>
        </form>

        <div v-else class="resume-display">
          <div class="resume-grid">
            <div class="field"><span class="field-label">姓名</span><span class="field-value">{{ resume.name || '-' }}</span></div>
            <div class="field"><span class="field-label">年龄</span><span class="field-value">{{ resume.age || '-' }}</span></div>
            <div class="field"><span class="field-label">学历</span><span class="field-value">{{ resume.education || '-' }}</span></div>
            <div class="field"><span class="field-label">院校</span><span class="field-value">{{ resume.university || '-' }}</span></div>
            <div class="field"><span class="field-label">工作年限</span><span class="field-value">{{ resume.yearsOfExperience != null ? resume.yearsOfExperience + '年' : '-' }}</span></div>
            <div class="field"><span class="field-label">期望薪资</span><span class="field-value">{{ resume.expectedSalary || '-' }}</span></div>
            <div class="field"><span class="field-label">期望职位</span><span class="field-value">{{ resume.expectedPosition || '-' }}</span></div>
          </div>
          <div class="field-block"><span class="field-label">技能</span><div class="tags" v-if="resume.skills"><span v-for="s in resume.skills.split(/[,;，；]/)" :key="s" class="tag">{{ s.trim() }}</span></div><span v-else class="field-value">-</span></div>
          <div class="field-block"><span class="field-label">工作经验</span><p class="field-text">{{ resume.experience || '-' }}</p></div>
          <div class="field-block"><span class="field-label">自我总结</span><p class="field-text">{{ resume.selfSummary || '-' }}</p></div>
          <div v-if="resume.aiSummary" class="field-block ai-summary"><span class="field-label">AI 总结</span><p class="field-text">{{ resume.aiSummary }}</p></div>
          <div v-if="resume.attachmentUrl" class="field-block">
            <span class="field-label">简历附件</span>
            <a :href="resume.attachmentUrl" target="_blank" class="file-download-link">查看/下载附件</a>
          </div>
        </div>
      </div>

      <div v-if="matchMessage" class="match-message" :class="matchMessageType">
        <svg v-if="matchMessageType === 'success'" width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M22 11.08V12a10 10 0 1 1-5.93-9.14"/><polyline points="22 4 12 14.01 9 11.01"/></svg>
        <svg v-else-if="matchMessageType === 'error'" width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><circle cx="12" cy="12" r="10"/><line x1="15" y1="9" x2="9" y2="15"/><line x1="9" y1="9" x2="15" y2="15"/></svg>
        <svg v-else width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><circle cx="12" cy="12" r="10"/><line x1="12" y1="8" x2="12" y2="12"/><line x1="12" y1="16" x2="12.01" y2="16"/></svg>
        <span>{{ matchMessage }}</span>
      </div>
    </div>

    <div v-if="showCreateForm" class="modal-overlay" @click.self="showCreateForm = false">
      <div class="modal">
        <h3>创建简历</h3>
        <form @submit.prevent="handleCreate">
          <div class="form-group"><label>姓名 *</label><input v-model="createForm.name" type="text" required /></div>
          <div class="form-group"><label>学历</label><input v-model="createForm.education" type="text" /></div>
          <div class="form-group"><label>院校</label><input v-model="createForm.university" type="text" /></div>
          <div class="form-group"><label>技能</label><textarea v-model="createForm.skills" rows="3"></textarea></div>
          <div class="form-group"><label>期望职位</label><input v-model="createForm.expectedPosition" type="text" /></div>
          <div class="form-actions">
            <button type="button" class="btn-outline" @click="showCreateForm = false">取消</button>
            <button type="submit" class="btn-primary" :disabled="loading">{{ loading ? '创建中...' : '创建' }}</button>
          </div>
        </form>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, onMounted, watch } from 'vue'
import { useResumeStore } from '@/stores/resume'
import { useMatchStore } from '@/stores/match'
import { storeToRefs } from 'pinia'

const resumeStore = useResumeStore()
const { resume, loading } = storeToRefs(resumeStore)
const matchStore = useMatchStore()

const editing = ref(false)
const showCreateForm = ref(false)
const editForm = reactive<Record<string, any>>({})
const createForm = reactive<Record<string, any>>({ name: '', education: '', university: '', skills: '', expectedPosition: '' })

const fileInput = ref<HTMLInputElement | null>(null)
const editFileInput = ref<HTMLInputElement | null>(null)
const dragOver = ref(false)
const uploadProgress = ref(0)
const uploadStatus = ref('')

const matchLoading = ref(false)
const matchMessage = ref('')
const matchMessageType = ref<'success' | 'error' | 'info'>('info')

watch(editing, (val) => {
  if (val && resume.value) {
    Object.assign(editForm, resume.value)
  }
})

async function handleSave() {
  await resumeStore.updateResume(editForm)
  editing.value = false
}

async function handleCreate() {
  await resumeStore.createResume(createForm)
  showCreateForm.value = false
}

async function toggleAi() {
  if (!resume.value) return
  await resumeStore.toggleAi(!resume.value.isAiEnabled)
}

async function handleTriggerMatch() {
  if (!resume.value || !resume.value.isAiEnabled) return
  matchLoading.value = true
  matchMessage.value = '正在进行规则粗筛，寻找最匹配的岗位...'
  matchMessageType.value = 'info'

  try {
    const count = await matchStore.triggerMatchForSeeker()
    if (count > 0) {
      matchMessage.value = `匹配已触发！共 ${count} 个岗位进入AI精筛，请稍后在"匹配结果"页面查看`
      matchMessageType.value = 'success'
    } else {
      matchMessage.value = '规则粗筛未找到合适的岗位，请完善简历信息或等待新岗位上线'
      matchMessageType.value = 'info'
    }
  } catch (e: any) {
    matchMessage.value = e.message || '匹配触发失败，请稍后重试'
    matchMessageType.value = 'error'
  } finally {
    matchLoading.value = false
    setTimeout(() => { matchMessage.value = '' }, 8000)
  }
}

function triggerFileInput() {
  fileInput.value?.click()
}

function triggerEditFileInput() {
  editFileInput.value?.click()
}

function handleFileChange(event: Event) {
  const target = event.target as HTMLInputElement
  const file = target.files?.[0]
  if (file) uploadAndParse(file)
}

function handleDrop(event: DragEvent) {
  dragOver.value = false
  const file = event.dataTransfer?.files?.[0]
  if (file) uploadAndParse(file)
}

async function handleEditFileChange(event: Event) {
  const target = event.target as HTMLInputElement
  const file = target.files?.[0]
  if (!file) return

  try {
    uploadStatus.value = '正在上传并解析简历...'
    uploadProgress.value = 30
    await resumeStore.uploadResumeFile(file)
    uploadProgress.value = 100
    uploadStatus.value = '简历解析完成！'
    if (resume.value) {
      Object.assign(editForm, resume.value)
    }
    setTimeout(() => { uploadProgress.value = 0; uploadStatus.value = '' }, 2000)
  } catch (e: any) {
    uploadProgress.value = 0
    uploadStatus.value = '上传失败：' + (e.message || '未知错误')
  }
}

async function uploadAndParse(file: File) {
  const maxSize = 10 * 1024 * 1024
  if (file.size > maxSize) {
    uploadStatus.value = '文件大小超出限制（最大10MB）'
    return
  }

  const allowedExts = ['pdf', 'docx', 'doc', 'txt']
  const ext = file.name.split('.').pop()?.toLowerCase() || ''
  if (!allowedExts.includes(ext)) {
    uploadStatus.value = '不支持的文件格式，请上传 PDF、DOCX 或 TXT 文件'
    return
  }

  try {
    uploadProgress.value = 10
    uploadStatus.value = '正在上传简历文件...'

    setTimeout(() => { uploadProgress.value = 40 }, 300)

    await resumeStore.uploadResumeFile(file)

    uploadProgress.value = 100
    uploadStatus.value = '简历解析完成！AI已自动提取信息'

    setTimeout(() => {
      uploadProgress.value = 0
      uploadStatus.value = ''
    }, 3000)
  } catch (e: any) {
    uploadProgress.value = 0
    uploadStatus.value = '上传失败：' + (e.message || '未知错误')
  }
}

onMounted(() => {
  resumeStore.fetchMyResume()
})
</script>

<style scoped>
.resume-page { animation: fadeIn 0.4s ease; }
.empty-state { display: flex; flex-direction: column; align-items: center; justify-content: center; padding: 60px 20px; text-align: center; color: var(--text-muted); }
.empty-state h2 { margin-top: 16px; color: var(--text); font-size: 20px; }
.empty-state p { margin: 8px 0 16px; }

.upload-section { width: 100%; max-width: 480px; margin: 0 auto; }
.upload-area { border: 2px dashed var(--border); border-radius: var(--radius); padding: 32px 24px; cursor: pointer; transition: var(--transition); display: flex; flex-direction: column; align-items: center; gap: 8px; }
.upload-area:hover, .upload-area.drag-over { border-color: var(--primary); background: rgba(99, 102, 241, 0.05); }
.upload-text { font-size: 14px; color: var(--text-secondary); margin: 0; }
.upload-link { color: var(--primary); font-weight: 600; }
.upload-hint { font-size: 12px; color: var(--text-muted); margin: 0; }
.upload-progress { margin-top: 12px; text-align: center; }
.progress-bar { width: 100%; height: 6px; background: var(--border); border-radius: 3px; overflow: hidden; }
.progress-fill { height: 100%; background: linear-gradient(90deg, var(--primary), var(--primary-dark)); transition: width 0.3s ease; border-radius: 3px; }
.upload-progress p { font-size: 13px; color: var(--text-secondary); margin-top: 6px; }

.divider { display: flex; align-items: center; width: 100%; max-width: 480px; margin: 20px auto; }
.divider::before, .divider::after { content: ''; flex: 1; height: 1px; background: var(--border); }
.divider span { padding: 0 16px; color: var(--text-muted); font-size: 13px; }

.resume-header { display: flex; align-items: center; justify-content: space-between; margin-bottom: 20px; }
.resume-header h2 { font-size: 20px; font-weight: 600; }
.header-actions { display: flex; align-items: center; gap: 16px; }
.ai-toggle { display: flex; align-items: center; gap: 8px; }
.toggle-label { font-size: 13px; color: var(--text-secondary); }
.toggle-switch { width: 44px; height: 24px; border-radius: 12px; border: none; background: var(--border); cursor: pointer; position: relative; transition: var(--transition); }
.toggle-switch.active { background: var(--primary); }
.toggle-knob { position: absolute; top: 2px; left: 2px; width: 20px; height: 20px; border-radius: 50%; background: white; transition: var(--transition); }
.toggle-switch.active .toggle-knob { left: 22px; }
.resume-card { background: var(--bg-card); border: 1px solid var(--border); border-radius: var(--radius); padding: 24px; }
.form-grid { display: grid; grid-template-columns: repeat(auto-fit, minmax(240px, 1fr)); gap: 16px; }
.form-group { margin-bottom: 16px; }
.form-group.full { grid-column: 1 / -1; }
.form-group label { display: block; font-size: 13px; font-weight: 500; color: var(--text-secondary); margin-bottom: 6px; }
.form-group input, .form-group textarea { width: 100%; padding: 10px 14px; background: var(--bg-input); border: 1px solid var(--border); border-radius: var(--radius-sm); color: var(--text); font-size: 14px; outline: none; transition: var(--transition); font-family: inherit; resize: vertical; }
.form-group input:focus, .form-group textarea:focus { border-color: var(--primary); box-shadow: 0 0 0 3px rgba(99, 102, 241, 0.15); }
.form-actions { display: flex; gap: 12px; justify-content: flex-end; margin-top: 8px; }
.btn-primary { padding: 10px 24px; background: linear-gradient(135deg, var(--primary), var(--primary-dark)); border: none; border-radius: var(--radius-sm); color: white; font-size: 14px; font-weight: 600; cursor: pointer; transition: var(--transition); }
.btn-primary:hover:not(:disabled) { transform: translateY(-1px); box-shadow: 0 4px 16px rgba(99, 102, 241, 0.4); }
.btn-primary:disabled { opacity: 0.6; cursor: not-allowed; }
.btn-outline { padding: 10px 24px; background: none; border: 1px solid var(--border); border-radius: var(--radius-sm); color: var(--text-secondary); font-size: 14px; cursor: pointer; transition: var(--transition); }
.btn-outline:hover { border-color: var(--primary); color: var(--primary-light); }
.btn-sm { padding: 6px 14px; font-size: 13px; }
.btn-match { display: flex; align-items: center; gap: 6px; font-size: 13px; padding: 8px 18px; background: linear-gradient(135deg, #6366f1, #8b5cf6); }
.btn-match:hover:not(:disabled) { box-shadow: 0 4px 16px rgba(99, 102, 241, 0.5); }
.spin-icon { animation: spin 1s linear infinite; }
@keyframes spin { from { transform: rotate(0deg); } to { transform: rotate(360deg); } }
.match-message { display: flex; align-items: center; gap: 10px; margin-top: 16px; padding: 14px 18px; border-radius: var(--radius-sm); font-size: 14px; animation: fadeIn 0.3s ease; }
.match-message.success { background: rgba(16, 185, 129, 0.1); border: 1px solid rgba(16, 185, 129, 0.3); color: #059669; }
.match-message.error { background: rgba(239, 68, 68, 0.1); border: 1px solid rgba(239, 68, 68, 0.3); color: #dc2626; }
.match-message.info { background: rgba(99, 102, 241, 0.1); border: 1px solid rgba(99, 102, 241, 0.3); color: var(--primary); }
.file-upload-row { display: flex; align-items: center; gap: 12px; }
.file-name { font-size: 13px; color: var(--text-secondary); }
.file-name.empty { color: var(--text-muted); }
.file-download-link { font-size: 13px; color: var(--primary); text-decoration: none; }
.file-download-link:hover { text-decoration: underline; }
.resume-grid { display: grid; grid-template-columns: repeat(auto-fit, minmax(200px, 1fr)); gap: 16px; margin-bottom: 20px; }
.field { display: flex; flex-direction: column; gap: 4px; }
.field-label { font-size: 12px; color: var(--text-muted); text-transform: uppercase; letter-spacing: 0.5px; }
.field-value { font-size: 15px; color: var(--text); }
.field-block { margin-bottom: 20px; }
.field-text { font-size: 14px; color: var(--text); line-height: 1.6; white-space: pre-wrap; }
.tags { display: flex; flex-wrap: wrap; gap: 6px; margin-top: 4px; }
.tag { padding: 4px 10px; background: rgba(99, 102, 241, 0.1); border: 1px solid rgba(99, 102, 241, 0.2); border-radius: 6px; font-size: 12px; color: var(--primary-light); }
.ai-summary { background: linear-gradient(135deg, rgba(99, 102, 241, 0.05), rgba(6, 182, 212, 0.05)); padding: 16px; border-radius: var(--radius-sm); border: 1px solid rgba(99, 102, 241, 0.15); }
.modal-overlay { position: fixed; inset: 0; background: rgba(0,0,0,0.6); display: flex; align-items: center; justify-content: center; z-index: 200; }
.modal { background: var(--bg-card); border: 1px solid var(--border); border-radius: var(--radius); padding: 32px; width: 100%; max-width: 500px; max-height: 90vh; overflow-y: auto; }
.modal h3 { margin-bottom: 20px; font-size: 18px; }
</style>

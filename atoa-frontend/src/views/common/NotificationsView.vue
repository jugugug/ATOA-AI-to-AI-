<template>
  <div class="notifications-page">
    <div class="page-header">
      <h2>通知中心</h2>
      <button v-if="notifications.length > 0" class="btn-outline" @click="markAllRead">全部标为已读</button>
    </div>
    <div v-if="loading" class="loading">加载中...</div>
    <div v-else-if="notifications.length === 0" class="empty-state"><p>暂无通知</p></div>
    <div v-else class="notification-list">
      <div
        v-for="n in notifications"
        :key="n.id"
        class="notification-item"
        :class="{ unread: !n.isRead }"
        @click="handleClick(n)"
      >
        <div class="notif-dot" v-if="!n.isRead"></div>
        <div class="notif-body">
          <h4>{{ n.title }}</h4>
          <p>{{ n.content }}</p>
          <span class="notif-time">{{ formatTime(n.createdAt) }}</span>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { useNotificationStore } from '@/stores/notification'
import type { Notification } from '@/types'
import { storeToRefs } from 'pinia'

const router = useRouter()
const notifStore = useNotificationStore()
const { notifications, loading } = storeToRefs(notifStore)

function formatTime(dateStr: string) {
  const d = new Date(dateStr)
  const now = new Date()
  const diff = now.getTime() - d.getTime()
  if (diff < 60000) return '刚刚'
  if (diff < 3600000) return Math.floor(diff / 60000) + '分钟前'
  if (diff < 86400000) return Math.floor(diff / 3600000) + '小时前'
  return d.toLocaleDateString('zh-CN')
}

async function handleClick(n: Notification) {
  if (!n.isRead) await notifStore.markAsRead(n.id)
  if (n.link) router.push(n.link)
}

async function markAllRead() {
  await notifStore.markAllAsRead()
}

onMounted(() => {
  notifStore.fetchNotifications()
})
</script>

<style scoped>
.notifications-page { animation: fadeIn 0.4s ease; }
.page-header { display: flex; justify-content: space-between; align-items: center; margin-bottom: 20px; }
h2 { font-size: 20px; font-weight: 600; }
.notification-list { display: flex; flex-direction: column; gap: 8px; }
.notification-item { display: flex; align-items: flex-start; gap: 12px; padding: 16px 20px; background: var(--bg-card); border: 1px solid var(--border); border-radius: var(--radius); cursor: pointer; transition: var(--transition); }
.notification-item:hover { border-color: var(--primary); }
.notification-item.unread { background: rgba(99, 102, 241, 0.05); border-color: rgba(99, 102, 241, 0.2); }
.notif-dot { width: 8px; height: 8px; border-radius: 50%; background: var(--primary); margin-top: 6px; flex-shrink: 0; }
.notif-body h4 { font-size: 14px; font-weight: 600; margin-bottom: 4px; }
.notif-body p { font-size: 13px; color: var(--text-secondary); line-height: 1.4; }
.notif-time { font-size: 11px; color: var(--text-muted); margin-top: 6px; display: block; }
.btn-outline { padding: 6px 16px; background: none; border: 1px solid var(--border); border-radius: var(--radius-sm); color: var(--text-secondary); font-size: 13px; cursor: pointer; transition: var(--transition); }
.btn-outline:hover { border-color: var(--primary); color: var(--primary-light); }
.loading, .empty-state { text-align: center; padding: 60px; color: var(--text-muted); }
</style>

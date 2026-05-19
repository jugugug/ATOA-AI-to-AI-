import { defineStore } from 'pinia'
import { ref } from 'vue'
import type { Notification } from '@/types'
import * as notifApi from '@/api/notification'

export const useNotificationStore = defineStore('notification', () => {
  const notifications = ref<Notification[]>([])
  const unreadCount = ref(0)
  const loading = ref(false)

  async function fetchNotifications(page = 0) {
    loading.value = true
    try {
      const result = await notifApi.getNotifications(page)
      notifications.value = result.content
    } catch {
    } finally {
      loading.value = false
    }
  }

  async function fetchUnreadCount() {
    try {
      unreadCount.value = await notifApi.getUnreadCount()
    } catch {
    }
  }

  async function markAsRead(id: number) {
    try {
      await notifApi.markAsRead(id)
      const n = notifications.value.find(x => x.id === id)
      if (n && !n.isRead) {
        n.isRead = true
        unreadCount.value = Math.max(0, unreadCount.value - 1)
      }
    } catch {
    }
  }

  async function markAllAsRead() {
    try {
      await notifApi.markAllAsRead()
      notifications.value.forEach(n => n.isRead = true)
      unreadCount.value = 0
    } catch {
    }
  }

  return { notifications, unreadCount, loading, fetchNotifications, fetchUnreadCount, markAsRead, markAllAsRead }
})

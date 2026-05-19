import { get, put } from '@/utils/http'
import type { Notification, PageResult } from '@/types'

export function getNotifications(page = 0, size = 20) {
  return get<PageResult<Notification>>(`/notification?page=${page}&size=${size}`)
}

export function getUnreadCount() {
  return get<number>('/notification/unread-count')
}

export function markAsRead(id: number) {
  return put<void>(`/notification/${id}/read`)
}

export function markAllAsRead() {
  return put<void>('/notification/read-all')
}

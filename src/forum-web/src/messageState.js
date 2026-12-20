import { reactive } from 'vue'
import { fetchUnread } from './api/forum'
import { authToken, currentUserId } from './currentUser'

export const unreadState = reactive({
  messages: 0,
  replies: 0,
  total: 0,
})

export function resetUnread() {
  unreadState.messages = 0
  unreadState.replies = 0
  unreadState.total = 0
}

export async function refreshUnread() {
  if (!authToken.value || !currentUserId.value) {
    resetUnread()
    return
  }
  try {
    const data = await fetchUnread(currentUserId.value)
    unreadState.messages = data.messages
    unreadState.replies = data.replies
    unreadState.total = data.total
  } catch (e) {
    // 未登录或令牌失效时保持安静，由路由守卫 / 页面处理登录
  }
}

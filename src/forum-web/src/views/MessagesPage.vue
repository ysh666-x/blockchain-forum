<script setup>
import { computed, onMounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { currentUserId } from '../currentUser'
import {
  fetchConversations,
  fetchNotifications,
  readAllNotifications,
  readNotification,
} from '../api/forum'
import { refreshUnread, unreadState } from '../messageState'
import { formatShortTime } from '../utils/format'

const route = useRoute()
const router = useRouter()

const tab = ref(route.query.tab === 'replies' ? 'replies' : 'dm')
const conversations = ref([])
const notifications = ref([])
const loading = ref(true)
const error = ref('')
const markingAll = ref(false)

const replyUnread = computed(() => notifications.value.filter((item) => !item.read).length)

async function load(silent = false) {
  if (!silent) loading.value = true
  error.value = ''
  try {
    const [conversationList, notificationList] = await Promise.all([
      fetchConversations(currentUserId.value),
      fetchNotifications(currentUserId.value),
    ])
    conversations.value = conversationList
    notifications.value = notificationList
    await refreshUnread()
  } catch (e) {
    error.value = e.message
    if (!silent) ElMessage.error(e.message)
  } finally {
    if (!silent) loading.value = false
  }
}

function openChat(peerId) {
  router.push(`/messages/${peerId}`)
}

async function openNotification(item) {
  if (!item.read) {
    try {
      await readNotification(item.id, currentUserId.value)
      item.read = true
      await refreshUnread()
    } catch (e) {
      ElMessage.error(e.message)
      return
    }
  }
  router.push({ path: `/post/${item.postId}`, query: { from: 'messages' } })
}

async function markAllRead() {
  if (markingAll.value || replyUnread.value === 0) return
  markingAll.value = true
  try {
    await readAllNotifications(currentUserId.value)
    notifications.value = notifications.value.map((item) => ({ ...item, read: true }))
    await refreshUnread()
    ElMessage.success('已全部标为已读')
  } catch (e) {
    ElMessage.error(e.message)
  } finally {
    markingAll.value = false
  }
}

watch(currentUserId, () => {
  load()
})

watch(
  () => route.fullPath,
  () => {
    if (route.path === '/messages') load(true)
  },
)

onMounted(() => load())
</script>

<template>
  <div class="page-head messages-head">
    <h1>消息</h1>
  </div>

  <div class="segmented" role="tablist" aria-label="消息分类">
    <button
      type="button"
      role="tab"
      class="segment"
      :class="{ active: tab === 'dm' }"
      :aria-selected="tab === 'dm'"
      @click="tab = 'dm'"
    >
      <span>私信</span>
      <span v-if="unreadState.messages > 0" class="tab-badge">
        {{ unreadState.messages > 99 ? '99+' : unreadState.messages }}
      </span>
    </button>
    <button
      type="button"
      role="tab"
      class="segment"
      :class="{ active: tab === 'replies' }"
      :aria-selected="tab === 'replies'"
      @click="tab = 'replies'"
    >
      <span>回复我的</span>
      <span v-if="replyUnread > 0" class="tab-badge">
        {{ replyUnread > 99 ? '99+' : replyUnread }}
      </span>
    </button>
  </div>

  <div v-if="loading" class="state-block">正在加载</div>

  <div v-else-if="error" class="state-block error">
    <p>{{ error }}</p>
    <el-button type="primary" @click="load()">重试</el-button>
  </div>

  <template v-else>
    <template v-if="tab === 'dm'">
      <div v-if="conversations.length === 0" class="empty-block">
        <p>还没有私信</p>
      </div>

      <div v-else class="conversation-list">
        <button
          v-for="item in conversations"
          :key="item.peerId"
          type="button"
          class="conversation-row"
          @click="openChat(item.peerId)"
        >
          <span class="avatar avatar-md">
            {{ item.name.slice(0, 1) }}
            <span v-if="item.unreadCount > 0" class="row-unread-dot"></span>
          </span>
          <span class="conversation-main">
            <span class="conversation-top">
              <span class="conversation-name">{{ item.name }}</span>
              <time class="conversation-time">{{ formatShortTime(item.lastAt) }}</time>
            </span>
            <span class="conversation-preview">{{ item.lastContent }}</span>
          </span>
          <span v-if="item.unreadCount > 0" class="row-unread-count">
            {{ item.unreadCount > 99 ? '99+' : item.unreadCount }}
          </span>
        </button>
      </div>
    </template>

    <template v-else>
      <div v-if="replyUnread > 0" class="replies-toolbar">
        <button type="button" class="text-button" :disabled="markingAll" @click="markAllRead">
          全部已读
        </button>
      </div>

      <div v-if="notifications.length === 0" class="empty-block">
        <p>还没有回复通知</p>
      </div>

      <div v-else class="notification-list">
        <button
          v-for="item in notifications"
          :key="item.id"
          type="button"
          class="notification-row"
          :class="{ unread: !item.read }"
          @click="openNotification(item)"
        >
          <span class="avatar avatar-md">{{ item.actorName.slice(0, 1) }}</span>
          <span class="notification-main">
            <span class="notification-head">
              <b>{{ item.actorName }}</b>
              <span class="notification-action">{{ item.kind === 'COMMENT_REPLY' ? '回复了你的评论' : '评论了你的帖子' }}</span>
              <time>{{ formatShortTime(item.createdAt) }}</time>
            </span>
            <span class="notification-title">《{{ item.postTitle }}》</span>
            <span class="notification-excerpt">{{ item.commentContent }}</span>
          </span>
          <span v-if="!item.read" class="unread-dot"></span>
        </button>
      </div>
    </template>
  </template>
</template>

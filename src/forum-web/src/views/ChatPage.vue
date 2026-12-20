<script setup>
import { computed, nextTick, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { currentUserId } from '../currentUser'
import { fetchChat, sendMessage } from '../api/forum'
import { refreshUnread } from '../messageState'
import { utf8Bytes } from '../utils/format'
import AppIcon from '../components/AppIcon.vue'

const route = useRoute()
const router = useRouter()

const chat = ref(null)
const loading = ref(true)
const error = ref('')
const draft = ref('')
const sending = ref(false)
const messagesEl = ref(null)

const overLimit = computed(() => utf8Bytes(draft.value) > 500)
const canSend = computed(
  () => draft.value.trim().length > 0 && !overLimit.value && !sending.value,
)

async function scrollToBottom() {
  await nextTick()
  const el = messagesEl.value
  if (el) el.scrollTop = el.scrollHeight
}

async function load() {
  loading.value = true
  error.value = ''
  chat.value = null
  try {
    chat.value = await fetchChat(currentUserId.value, route.params.peerId)
    await refreshUnread()
    await scrollToBottom()
  } catch (e) {
    error.value = e.message
  } finally {
    loading.value = false
  }
}

async function submit() {
  if (!canSend.value) return
  sending.value = true
  try {
    const message = await sendMessage(route.params.peerId, {
      senderId: currentUserId.value,
      content: draft.value.trim(),
    })
    chat.value.messages.push(message)
    draft.value = ''
    await scrollToBottom()
    await refreshUnread()
  } catch (e) {
    ElMessage.error(e.message)
  } finally {
    sending.value = false
  }
}

watch(
  () => [route.params.peerId, currentUserId.value],
  load,
  { immediate: true },
)
</script>

<template>
  <RouterLink to="/messages" class="back-link">
    <AppIcon name="arrow-left" />
    <span>返回消息</span>
  </RouterLink>

  <div v-if="loading" class="state-block">正在加载</div>

  <div v-else-if="error" class="state-block error">
    <p>{{ error }}</p>
    <RouterLink to="/messages">
      <el-button type="primary">返回消息</el-button>
    </RouterLink>
  </div>

  <section v-else-if="chat" class="card chat-card">
    <header class="chat-head">
      <RouterLink :to="`/user/${chat.peerId}`" class="chat-peer-link">
        <span class="avatar avatar-md">{{ chat.peerName.slice(0, 1) }}</span>
        <span class="chat-peer">{{ chat.peerName }}</span>
      </RouterLink>
    </header>

    <div ref="messagesEl" class="chat-messages">
      <p v-if="chat.messages.length === 0" class="chat-empty">还没有消息，发一条打个招呼</p>

      <div
        v-for="message in chat.messages"
        :key="message.id"
        class="bubble-row"
        :class="{ mine: message.mine }"
      >
        <div class="bubble">{{ message.content }}</div>
      </div>
    </div>

    <footer class="chat-composer">
      <el-input
        v-model="draft"
        class="chat-input"
        placeholder="发消息"
        @keyup.enter="submit"
      />
      <el-button type="primary" :loading="sending" :disabled="!canSend" @click="submit">
        <AppIcon name="send" />
        <span>发送</span>
      </el-button>
      <p v-if="overLimit" class="field-error chat-error">私信不能超过 500 字节</p>
    </footer>
  </section>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { RouterLink } from 'vue-router'
import { ElMessage } from 'element-plus'
import { fetchMyFeedback, submitFeedback } from '../api/forum'
import { formatDateTime } from '../utils/format'
import AppIcon from '../components/AppIcon.vue'

const content = ref('')
const contact = ref('')
const submitting = ref(false)
const error = ref('')
const list = ref([])
const loading = ref(true)

async function load() {
  loading.value = true
  try {
    list.value = await fetchMyFeedback()
  } catch (e) {
    // 会话失效由全局守卫处理
  } finally {
    loading.value = false
  }
}

async function submit() {
  if (submitting.value) return
  error.value = ''
  const text = content.value.trim()
  if (!text) {
    error.value = '请填写你的建议或问题'
    return
  }
  if (text.length > 1000) {
    error.value = '反馈内容不能超过 1000 字'
    return
  }
  submitting.value = true
  try {
    await submitFeedback({ content: text, contact: contact.value.trim() })
    ElMessage.success('反馈已提交，感谢你的建议')
    content.value = ''
    contact.value = ''
    await load()
  } catch (e) {
    error.value = e.message || '提交失败'
  } finally {
    submitting.value = false
  }
}

onMounted(load)
</script>

<template>
  <div class="narrow-page feedback-page">
    <RouterLink to="/" class="back-link">
      <AppIcon name="arrow-left" />
      <span>返回讨论广场</span>
    </RouterLink>

    <h1 class="page-title">意见反馈</h1>

    <section class="card form-card feedback-form-card">
      <p class="form-hint">对论坛功能、页面体验或管理方式有建议都可以写在这里。提交后反馈会送到管理员后台，管理员的回复会显示在下方。</p>

      <div class="form-field">
        <label class="field-label" for="feedback-content">反馈内容</label>
        <el-input
          id="feedback-content"
          v-model="content"
          type="textarea"
          :rows="5"
          resize="vertical"
          maxlength="1000"
          show-word-limit
          placeholder="写下你的建议或遇到的问题..."
        />
      </div>

      <div class="form-field">
        <label class="field-label" for="feedback-contact">联系方式（选填）</label>
        <el-input
          id="feedback-contact"
          v-model="contact"
          maxlength="100"
          placeholder="邮箱 / 微信 / 手机号，方便管理员进一步联系"
        />
      </div>

      <p v-if="error" class="field-error">{{ error }}</p>

      <div class="form-actions">
        <el-button type="primary" :loading="submitting" :disabled="!content.trim()" @click="submit">
          提交反馈
        </el-button>
      </div>
    </section>

    <section class="feedback-mine">
      <h2 class="section-heading">我的反馈</h2>
      <div v-if="loading" class="state-block">正在加载</div>
      <div v-else-if="list.length === 0" class="empty-block compact">
        <p>还没有提交过反馈</p>
      </div>
      <div v-else class="feedback-list">
        <article v-for="item in list" :key="item.id" class="card feedback-card">
          <div class="feedback-card-head">
            <span class="status-tag" :class="item.status === 'REPLIED' ? 'on' : 'off'">
              {{ item.status === 'REPLIED' ? '已回复' : '待处理' }}
            </span>
            <time class="post-time">{{ formatDateTime(item.createdAt) }}</time>
          </div>
          <p class="feedback-content">{{ item.content }}</p>
          <p v-if="item.contact" class="feedback-contact">联系方式：{{ item.contact }}</p>
          <div v-if="item.adminReply" class="feedback-reply">
            <div class="feedback-reply-head">
              <span class="feedback-reply-label">管理员回复</span>
              <time class="post-time">{{ formatDateTime(item.repliedAt) }}</time>
            </div>
            <p>{{ item.adminReply }}</p>
          </div>
        </article>
      </div>
    </section>
  </div>
</template>

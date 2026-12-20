<script setup>
import { computed, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { BOARDS, chainErrorMessage, createPostOnChain } from '../chain/forum'
import { isLoggedIn } from '../currentUser'
import { utf8Bytes } from '../utils/format'
import AppIcon from '../components/AppIcon.vue'

const TITLE_LIMIT = 150
const CONTENT_LIMIT = 4500

const route = useRoute()
const router = useRouter()
const category = ref(null)
const title = ref('')
const content = ref('')
const submitting = ref(false)
const submitError = ref('')

const titleOver = computed(() => utf8Bytes(title.value) > TITLE_LIMIT)
const contentOver = computed(() => utf8Bytes(content.value) > CONTENT_LIMIT)
const canSubmit = computed(
  () =>
    !!category.value &&
    title.value.trim().length > 0 &&
    content.value.trim().length > 0 &&
    !titleOver.value &&
    !contentOver.value &&
    !submitting.value,
)

async function submit() {
  if (!isLoggedIn.value) {
    router.push({ path: '/login', query: { redirect: route.fullPath } })
    return
  }
  if (!canSubmit.value) return
  submitting.value = true
  submitError.value = ''
  try {
    const created = await createPostOnChain(category.value, title.value.trim(), content.value.trim())
    ElMessage.success('帖子已写入区块链')
    router.push(`/post/${created.id}`)
  } catch (e) {
    submitError.value = chainErrorMessage(e, '发帖上链失败')
    ElMessage.error(submitError.value)
  } finally {
    submitting.value = false
  }
}
</script>

<template>
  <div class="narrow-page">
    <RouterLink to="/" class="back-link">
      <AppIcon name="arrow-left" />
      <span>返回讨论广场</span>
    </RouterLink>

    <h1 class="page-title">发布帖子</h1>

    <section class="card form-card">
      <p class="form-hint">发布时使用当前登录钱包签名，标题和正文将直接写入 Forum 智能合约，上链后不可修改。</p>

      <div class="form-field">
        <label class="field-label" for="post-category">板块</label>
        <el-select id="post-category" v-model="category" size="large" placeholder="请选择帖子板块" style="width: 100%">
          <el-option v-for="b in BOARDS" :key="b.id" :label="b.name" :value="b.id">
            <span>{{ b.name }}</span>
            <span class="board-option-desc">{{ b.desc }}</span>
          </el-option>
        </el-select>
      </div>

      <div class="form-field">
        <label class="field-label" for="post-title">标题</label>
        <el-input id="post-title" v-model="title" size="large" maxlength="500" placeholder="输入清晰简洁的标题" />
        <p v-if="titleOver" class="field-error" role="alert">标题不能超过 150 字节</p>
      </div>

      <div class="form-field">
        <label class="field-label" for="post-content">正文</label>
        <el-input
          id="post-content"
          v-model="content"
          type="textarea"
          :rows="12"
          resize="vertical"
          placeholder="写下你的内容，支持多段落排版"
        />
        <p v-if="contentOver" class="field-error" role="alert">正文不能超过 4500 字节</p>
      </div>

      <p v-if="submitError" class="field-error" role="alert">{{ submitError }}</p>

      <div class="form-actions">
        <el-button size="large" @click="router.back()">取消</el-button>
        <el-button type="primary" size="large" :loading="submitting" :disabled="!canSubmit" @click="submit">
          签名并发布
        </el-button>
      </div>
    </section>
  </div>
</template>

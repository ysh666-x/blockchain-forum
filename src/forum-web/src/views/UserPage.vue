<script setup>
import { computed, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { fetchUser } from '../api/forum'
import { fetchPostsByAuthor } from '../chain/forum'
import { currentUserId, isLoggedIn } from '../currentUser'
import { formatDateTime, hasAdminBadge } from '../utils/format'
import AppIcon from '../components/AppIcon.vue'

const route = useRoute()
const router = useRouter()
const user = ref(null)
const posts = ref([])
const loading = ref(true)
const error = ref('')

const isSelf = computed(() => user.value && user.value.id === currentUserId.value)

async function load() {
  loading.value = true
  error.value = ''
  user.value = null
  posts.value = []
  try {
    const profile = await fetchUser(route.params.id)
    user.value = profile
    if (profile.walletAddress) {
      posts.value = await fetchPostsByAuthor(profile.walletAddress, 5)
    }
  } catch (e) {
    error.value = e.message
  } finally {
    loading.value = false
  }
}

function goMessage() {
  if (!user.value || isSelf.value) return
  if (!isLoggedIn.value) {
    router.push({ path: '/login', query: { redirect: route.fullPath } })
    return
  }
  router.push(`/messages/${user.value.id}`)
}

watch(() => route.params.id, load, { immediate: true })
</script>

<template>
  <RouterLink to="/" class="back-link">
    <AppIcon name="arrow-left" />
    <span>返回讨论广场</span>
  </RouterLink>

  <div v-if="loading" class="state-block">正在加载</div>

  <div v-else-if="error" class="state-block error">
    <p>{{ error }}</p>
    <RouterLink to="/">
      <el-button type="primary">返回首页</el-button>
    </RouterLink>
  </div>

  <template v-else-if="user">
    <section class="card profile-card">
      <div class="profile-top">
        <span class="avatar avatar-lg">{{ user.name.slice(0, 1) }}</span>
        <div class="profile-info">
          <div class="profile-name-row">
            <h1>{{ user.name }}</h1>
            <span v-if="hasAdminBadge(user.role)" class="admin-mark profile-admin-mark">管理员</span>
            <span v-else class="role-text">{{ user.role }}</span>
            <el-button v-if="!isSelf" type="primary" class="profile-message-btn" @click="goMessage">
              <AppIcon name="message" />
              <span>发消息</span>
            </el-button>
          </div>
          <p class="wallet">{{ user.walletAddress || '尚未绑定钱包地址' }}</p>
        </div>
      </div>

      <div class="profile-stats">
        <div class="stat">
          <b>{{ user.postCount }}</b>
          <span>发布帖子</span>
        </div>
        <div class="stat">
          <b>{{ user.commentCount }}</b>
          <span>发表评论</span>
        </div>
      </div>
    </section>

    <section class="profile-section">
      <h2 class="section-heading">最近发布</h2>

      <div v-if="posts.length === 0" class="empty-block compact">
        <p>{{ user.walletAddress ? '还没有发布过帖子' : '注册并绑定钱包后即可发帖' }}</p>
      </div>

      <div v-else class="post-rows">
        <RouterLink v-for="post in posts" :key="post.id" :to="`/post/${post.id}`" class="post-row">
          <span class="post-row-main">
            <span class="post-row-title">{{ post.title }}</span>
            <span class="post-row-meta">{{ formatDateTime(post.createdAt) }} · {{ post.commentCount }} 条评论</span>
          </span>
          <AppIcon name="arrow-right" class="post-row-arrow" />
        </RouterLink>
      </div>
    </section>
  </template>
</template>

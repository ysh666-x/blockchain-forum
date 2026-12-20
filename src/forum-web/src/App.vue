<script setup>
import { computed, onBeforeUnmount, onMounted, ref, watch } from 'vue'
import { RouterLink, RouterView, useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { currentUser, currentUserId, isLoggedIn, loadCurrentUser, logout } from './currentUser'
import { refreshUnread, resetUnread, unreadState } from './messageState'
import AppIcon from './components/AppIcon.vue'

const route = useRoute()
const router = useRouter()
let unreadTimer = null
const meAreaRef = ref(null)

const isAdminRoute = computed(() => route.path.startsWith('/admin'))

const transitionName = ref('page-fade')
let previousPath = route.fullPath

const depthOf = (path) => router.resolve(path).meta.depth ?? 0

watch(
  () => route.fullPath,
  (nextPath) => {
    const from = depthOf(previousPath)
    const to = route.meta.depth ?? 0
    transitionName.value = to > from ? 'page-forward' : to < from ? 'page-back' : 'page-fade'
    previousPath = nextPath
    refreshUnread()
  },
)

watch(currentUserId, () => {
  refreshUnread()
})

function onGlobalKeydown(e) {
  if (e.key === 'Escape' && meAreaRef.value?.contains(document.activeElement)) {
    document.activeElement.blur()
  }
}

onMounted(async () => {
  window.addEventListener('keydown', onGlobalKeydown)
  await loadCurrentUser()
  await refreshUnread()
  unreadTimer = window.setInterval(refreshUnread, 10000)
})

onBeforeUnmount(() => {
  window.removeEventListener('keydown', onGlobalKeydown)
  if (unreadTimer) window.clearInterval(unreadTimer)
})

async function doLogout() {
  await logout()
  resetUnread()
  ElMessage.success('已退出登录')
  router.push('/')
}
</script>

<template>
  <div class="app-shell" :class="{ 'is-admin': isAdminRoute }">
    <a v-if="!isAdminRoute" href="#main-content" class="skip-link visually-hidden">跳至正文内容</a>

    <header v-if="!isAdminRoute" class="topbar">
      <div class="topbar-inner">
        <RouterLink to="/" class="brand" aria-label="链上社区">
          <span class="brand-badge" aria-hidden="true">
            <AppIcon name="brand-link" size="15" />
          </span>
          <span class="brand-name">链上社区</span>
        </RouterLink>

        <nav class="nav" aria-label="主导航">
          <RouterLink
            to="/"
            class="nav-link"
            :class="{ active: route.path === '/' }"
            :aria-current="route.path === '/' ? 'page' : undefined"
          >
            首页
          </RouterLink>
          <RouterLink
            to="/new"
            class="nav-link"
            :class="{ active: route.path === '/new' }"
            :aria-current="route.path === '/new' ? 'page' : undefined"
          >
            发布帖子
          </RouterLink>
          <RouterLink
            to="/messages"
            class="nav-link"
            :class="{ active: route.path.startsWith('/messages') }"
            :aria-current="route.path.startsWith('/messages') ? 'page' : undefined"
          >
            <span>消息</span>
            <span v-if="isLoggedIn && unreadState.total > 0" class="nav-badge">
              {{ unreadState.total > 99 ? '99+' : unreadState.total }}
            </span>
          </RouterLink>
        </nav>

        <div v-if="isLoggedIn" ref="meAreaRef" class="me-area">
          <RouterLink :to="`/user/${currentUserId}`" class="me-link" aria-label="进入个人主页">
            <span class="avatar avatar-sm">{{ (currentUser?.name || '我').slice(0, 1) }}</span>
            <span class="me-name">{{ currentUser?.name }}</span>
            <AppIcon name="chevron-down" size="13" class="me-caret" />
          </RouterLink>

          <div class="account-menu" role="menu" aria-label="账户菜单">
            <div class="account-menu-card">
              <RouterLink :to="`/user/${currentUserId}`" class="account-menu-item" role="menuitem">
                <AppIcon name="user" size="16" />
                <span>个人主页</span>
              </RouterLink>
              <RouterLink to="/feedback" class="account-menu-item" role="menuitem">
                <AppIcon name="feedback" size="16" />
                <span>意见反馈</span>
              </RouterLink>
              <span class="account-menu-divider" aria-hidden="true"></span>
              <button type="button" class="account-menu-item danger" role="menuitem" @click="doLogout">
                <AppIcon name="logout" size="16" />
                <span>退出</span>
              </button>
            </div>
          </div>
        </div>

        <div v-else class="auth-links">
          <RouterLink to="/login" class="login-entry" :class="{ active: route.path === '/login' }">
            <AppIcon name="login" size="15" class="login-entry-icon" />
            <span>登录</span>
          </RouterLink>
        </div>
      </div>
    </header>

    <main id="main-content" class="page" :class="{ 'page-wide': isAdminRoute }" tabindex="-1">
      <RouterView v-slot="{ Component }">
        <Transition :name="transitionName" mode="out-in">
          <div :key="route.fullPath" class="route-view">
            <component :is="Component" />
          </div>
        </Transition>
      </RouterView>
    </main>
  </div>
</template>

<script setup>
import { ref } from 'vue'
import { RouterLink, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { adminLogin } from '../api/admin'
import AppIcon from '../components/AppIcon.vue'

const router = useRouter()
const username = ref('admin')
const password = ref('')
const loading = ref(false)
const error = ref('')

async function submit() {
  if (loading.value) return
  error.value = ''
  if (!username.value.trim() || !password.value) {
    error.value = '请输入管理员账号和密码'
    return
  }
  loading.value = true
  try {
    const res = await adminLogin({ username: username.value.trim(), password: password.value })
    localStorage.setItem('forum_admin_token', res.token)
    localStorage.setItem('forum_admin_name', res.username)
    ElMessage.success('管理员登录成功')
    router.replace('/admin')
  } catch (e) {
    error.value = e.message || '登录失败'
  } finally {
    loading.value = false
  }
}
</script>

<template>
  <div class="admin-login-page">
    <div class="admin-topline">
      <RouterLink to="/" class="brand-inline">链上社区</RouterLink>
      <span>管理工作台</span>
    </div>

    <section class="card auth-card admin-login-card">
      <div class="auth-head">
        <div class="auth-icon-box" aria-hidden="true">
          <AppIcon name="shield" size="18" />
        </div>
        <h1>管理员登录</h1>
        <p class="auth-desc">登录后可管理社区白名单、发布置顶公告与社区投票，以及处理用户举报和反馈。</p>
      </div>

      <form class="auth-form" @submit.prevent="submit">
        <div class="form-field">
          <label class="field-label" for="admin-username">管理员账号</label>
          <el-input id="admin-username" v-model="username" size="large" autocomplete="off" />
        </div>
        <div class="form-field">
          <label class="field-label" for="admin-password">密码</label>
          <el-input id="admin-password" v-model="password" type="password" size="large" show-password autocomplete="off" />
        </div>
        <p v-if="error" class="auth-error" role="alert">{{ error }}</p>
        <el-button type="primary" size="large" class="auth-submit" native-type="submit" :loading="loading">
          登录管理后台
        </el-button>
      </form>

      <p class="auth-switch"><RouterLink to="/login">返回用户登录</RouterLink></p>
    </section>
  </div>
</template>

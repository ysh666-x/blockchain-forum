<script setup>
import { ref } from 'vue'
import { RouterLink, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { registerWallet } from '../api/forum'
import { setPendingLoginKey } from '../currentUser'
import AppIcon from '../components/AppIcon.vue'

const router = useRouter()
const name = ref('')
const inviteCode = ref('')
const submitting = ref(false)
const error = ref('')
const result = ref(null)

async function submit() {
  if (submitting.value) return
  error.value = ''
  if (!name.value.trim()) {
    error.value = '请输入姓名'
    return
  }
  if (!inviteCode.value.trim()) {
    error.value = '请输入邀请码'
    return
  }
  submitting.value = true
  try {
    const data = await registerWallet({
      name: name.value.trim(),
      inviteCode: inviteCode.value.trim(),
    })
    result.value = data
    ElMessage.success('注册成功，钱包已生成')
  } catch (e) {
    error.value = e.message || '注册失败'
  } finally {
    submitting.value = false
  }
}

async function copyText(text, label) {
  try {
    await navigator.clipboard.writeText(text)
    ElMessage.success(`${label}已复制`)
  } catch (e) {
    ElMessage.error('复制失败，请手动选择文本复制')
  }
}

function goLogin() {
  if (!result.value) return
  setPendingLoginKey(result.value.privateKey)
  router.push('/login')
}
</script>

<template>
  <div class="auth-page">
    <section class="card auth-card" :class="{ 'auth-card-wide': !!result }">
      <template v-if="!result">
        <div class="auth-head">
          <div class="auth-icon-box" aria-hidden="true">
            <AppIcon name="user" size="18" />
          </div>
          <h1>白名单注册</h1>
          <p class="auth-desc">仅限预登记白名单内的成员注册，验证姓名与邀请码后系统将自动签发链上钱包凭证。</p>
        </div>

        <form class="auth-form" @submit.prevent="submit">
          <div class="form-field">
            <label class="field-label" for="reg-name">姓名</label>
            <el-input id="reg-name" v-model="name" size="large" placeholder="请输入白名单登记的姓名" />
          </div>
          <div class="form-field">
            <label class="field-label" for="reg-code">邀请码</label>
            <el-input id="reg-code" v-model="inviteCode" size="large" placeholder="请输入邀请码" />
          </div>

          <p v-if="error" class="auth-error" role="alert">{{ error }}</p>

          <el-button type="primary" size="large" class="auth-submit" native-type="submit" :loading="submitting">
            验证并注册
          </el-button>
        </form>

        <p class="auth-switch">已有账号？<RouterLink to="/login">去登录</RouterLink></p>
      </template>

      <template v-else>
        <div class="auth-head">
          <div class="auth-icon-box" aria-hidden="true">
            <AppIcon name="check" size="18" />
          </div>
          <h1>保存钱包凭证</h1>
          <p class="auth-desc">钱包地址已绑定至白名单并写入合约，请立即妥善备份下方私钥；私钥仅显示这一次。</p>
        </div>

        <div class="credential-box">
          <div class="credential-row">
            <span class="credential-label">姓名</span>
            <span class="credential-value">{{ result.name }}</span>
          </div>
          <div class="credential-row">
            <span class="credential-label">钱包地址</span>
            <code class="credential-code">{{ result.walletAddress }}</code>
            <button type="button" class="copy-btn" @click="copyText(result.walletAddress, '钱包地址')">复制</button>
          </div>
          <div class="credential-row credential-key">
            <span class="credential-label">钱包私钥</span>
            <code class="credential-code">{{ result.privateKey }}</code>
            <button type="button" class="copy-btn" @click="copyText(result.privateKey, '私钥')">复制</button>
          </div>
        </div>

        <p class="credential-warn">
          私钥是登录和发帖签名的唯一凭证，不会再次显示；丢失后无法找回，只能联系管理员重置钱包。
        </p>

        <div class="auth-actions">
          <el-button size="large" @click="copyText(result.privateKey, '私钥')">复制私钥</el-button>
          <el-button type="primary" size="large" @click="goLogin">去登录</el-button>
        </div>
      </template>
    </section>
  </div>
</template>

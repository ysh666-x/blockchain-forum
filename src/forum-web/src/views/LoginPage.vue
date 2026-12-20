<script setup>
import { onMounted, ref } from 'vue'
import { RouterLink, useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { Wallet } from 'ethers'
import { fetchNonce, loginWithSignature } from '../api/forum'
import { CONTRACT_ADDRESS } from '../chain/forum'
import { loadCurrentUser, setAuthSession, takePendingLoginKey } from '../currentUser'
import { refreshUnread } from '../messageState'
import AppIcon from '../components/AppIcon.vue'

const route = useRoute()
const router = useRouter()
const privateKey = ref('')
const loading = ref(false)
const error = ref('')
const contractLabel = `${CONTRACT_ADDRESS.slice(0, 10)}…${CONTRACT_ADDRESS.slice(-9)}`

onMounted(() => {
  const pending = takePendingLoginKey()
  if (pending) {
    privateKey.value = pending
  }
})

async function submit() {
  const rawKey = privateKey.value.trim()
  if (!rawKey) {
    error.value = '请输入注册时下发的钱包私钥'
    return
  }
  error.value = ''
  loading.value = true
  try {
    let wallet
    try {
      wallet = new Wallet(rawKey)
    } catch (e) {
      throw new Error('私钥格式不正确，请检查是否完整复制（以 0x 开头的 66 位十六进制）')
    }
    const walletAddress = wallet.address
    const nonce = await fetchNonce(walletAddress)
    const signature = await wallet.signMessage(nonce.message)
    const result = await loginWithSignature({ walletAddress, signature })
    setAuthSession(result.token, result.user, rawKey)
    await loadCurrentUser()
    await refreshUnread()
    ElMessage.success(`欢迎回来，${result.user?.name || ''}`)
    const redirect =
      typeof route.query.redirect === 'string' && route.query.redirect ? route.query.redirect : '/'
    router.replace(redirect)
  } catch (e) {
    error.value = e.message || '登录失败'
  } finally {
    loading.value = false
  }
}
</script>

<template>
  <div class="auth-page">
    <section class="auth-card auth-split">
      <aside class="auth-aside">
        <RouterLink to="/" class="brand" aria-label="链上社区">
          <span class="brand-badge" aria-hidden="true">
            <AppIcon name="brand-link" size="15" />
          </span>
          <span class="brand-name">链上社区</span>
        </RouterLink>
        <AppIcon name="brand-link" size="230" class="auth-glyph" />

        <div class="aside-mid">
          <p class="aside-line">chainId 31337 · Hardhat 本地链</p>
          <p class="aside-title">私钥不离开浏览器。</p>
          <p class="aside-sub">帖子、评论、赞踩与投票全部写入 Forum 智能合约；登录时私钥只在本地对一次性随机消息签名。</p>
        </div>

        <div class="aside-foot">
          <span>Forum 合约</span>
          <span class="mono">{{ contractLabel }}</span>
        </div>
      </aside>

      <div class="auth-main">
        <div class="auth-head">
          <div class="auth-icon-box" aria-hidden="true">
            <AppIcon name="lock" size="18" />
          </div>
          <h1>钱包签名登录</h1>
          <p class="auth-desc">私钥仅在浏览器本地对一次性随机消息签名，不会上传至服务端。</p>
        </div>

        <form class="auth-form" @submit.prevent="submit">
          <div class="form-field">
            <label class="field-label" for="login-key">钱包私钥</label>
            <el-input
              id="login-key"
              v-model="privateKey"
              type="password"
              size="large"
              show-password
              autocomplete="off"
              placeholder="0x..."
            />
          </div>

          <p v-if="error" class="auth-error" role="alert">{{ error }}</p>

          <el-button type="primary" size="large" class="auth-submit" native-type="submit" :loading="loading">
            签名并登录
          </el-button>
        </form>

        <div class="auth-switch-row">
          <span>还没有钱包？<RouterLink to="/register">白名单注册</RouterLink></span>
          <RouterLink to="/admin/login" class="auth-admin-link">管理员入口</RouterLink>
        </div>
      </div>
    </section>
  </div>
</template>

import { computed, ref } from 'vue'
import { fetchMe, logoutRequest } from './api/forum'

const TOKEN_KEY = 'forum_auth_token'
const SIGN_KEY = 'forum_sign_key'
const PENDING_KEY = 'forum_pending_key'

export const authToken = ref(localStorage.getItem(TOKEN_KEY) || '')
export const currentUser = ref(null)
export const currentUserId = computed(() => currentUser.value?.id ?? null)
export const isLoggedIn = computed(() => !!authToken.value && !!currentUser.value)
export const currentUserName = computed(() => currentUser.value?.name || '未登录')

export function setAuthSession(token, user, privateKey) {
  authToken.value = token
  localStorage.setItem(TOKEN_KEY, token)
  currentUser.value = user
  if (privateKey) {
    sessionStorage.setItem(SIGN_KEY, privateKey)
  }
}

export function clearAuthSession() {
  authToken.value = ''
  currentUser.value = null
  localStorage.removeItem(TOKEN_KEY)
  sessionStorage.removeItem(SIGN_KEY)
}

export async function loadCurrentUser() {
  if (!authToken.value) {
    currentUser.value = null
    return null
  }
  try {
    currentUser.value = await fetchMe()
    return currentUser.value
  } catch (e) {
    clearAuthSession()
    return null
  }
}

export async function logout() {
  try {
    await logoutRequest()
  } catch (e) {
    // 会话已失效时忽略接口错误
  }
  clearAuthSession()
}

export function getSigningKey() {
  return sessionStorage.getItem(SIGN_KEY) || ''
}

export function setPendingLoginKey(privateKey) {
  sessionStorage.setItem(PENDING_KEY, privateKey)
}

export function takePendingLoginKey() {
  const key = sessionStorage.getItem(PENDING_KEY) || ''
  if (key) {
    sessionStorage.removeItem(PENDING_KEY)
  }
  return key
}

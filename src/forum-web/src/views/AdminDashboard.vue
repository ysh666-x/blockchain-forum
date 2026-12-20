<script setup>
import { computed, nextTick, onBeforeUnmount, onMounted, reactive, ref, watch } from 'vue'
import { RouterLink, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  adminAddComment,
  adminAddWhitelist,
  adminCreatePoll,
  adminDeleteWhitelist,
  adminFetchFeedback,
  adminFetchReports,
  adminFetchUsers,
  adminLogoutApi,
  adminPublishAnnouncement,
  adminReplyFeedback,
  adminSetPostPin,
  adminUpdateAllInviteCodes,
  adminUpdateReportStatus,
  adminUpdateUser,
} from '../api/admin'
import { CONTRACT_ADDRESS, fetchAdminPosts, fetchPostFromChain } from '../chain/forum'
import { formatDateTime, hasAdminBadge, utf8Bytes } from '../utils/format'
import AppIcon from '../components/AppIcon.vue'

const router = useRouter()
const adminName = ref(localStorage.getItem('forum_admin_name') || 'admin')
const activeTab = ref('content')
const composeMode = ref('notice')

const users = ref([])
const loading = ref(true)
const error = ref('')
const keyword = ref('')
const userRole = ref('')
const userRegistered = ref('')
const userActive = ref('')
const usersPage = ref(1)
const USER_PAGE_SIZE = 10
const bulkCode = ref('admin')
const bulkSaving = ref(false)

const posts = ref([])
const postsLoading = ref(true)
const postsError = ref('')
const notice = reactive({ title: '', content: '', pinned: true })
const publishing = ref(false)
const pinBusy = ref(0)

const viewVisible = ref(false)
const viewPost = ref(null)
const viewDetail = ref(null)
const viewLoading = ref(false)
const viewError = ref('')
const commentText = ref('')
const commenting = ref(false)
const replyTarget = ref(null)
const postDialogRef = ref(null)
const postModalCardRef = ref(null)
let pressedOutsideModal = false

const pollForm = reactive({ title: '', content: '', options: ['', ''], endTime: '' })
const publishingPoll = ref(false)
const toLocalInput = (date) => {
  const pad = (n) => String(n).padStart(2, '0')
  return `${date.getFullYear()}-${pad(date.getMonth() + 1)}-${pad(date.getDate())}T${pad(date.getHours())}:${pad(date.getMinutes())}`
}
const minPollTime = computed(() => toLocalInput(new Date(Date.now() + 10 * 60 * 1000)))

const reports = ref([])
const reportsLoading = ref(true)
const reportBusy = ref(0)
const reportStatus = ref('ALL')
const reportKeyword = ref('')
const reportPage = ref(1)
const REPORT_PAGE_SIZE = 8
const reportStatusOptions = [
  { key: 'ALL', label: '全部' },
  { key: 'PENDING', label: '待处理' },
  { key: 'RESOLVED', label: '已处理' },
  { key: 'IGNORED', label: '已忽略' },
]
const feedbackList = ref([])
const feedbackLoading = ref(true)
const feedbackReplies = reactive({})
const feedbackBusy = ref(0)
const feedbackStatus = ref('ALL')
const feedbackKeyword = ref('')
const feedbackPage = ref(1)
const FEEDBACK_PAGE_SIZE = 5
const feedbackStatusOptions = [
  { key: 'ALL', label: '全部' },
  { key: 'PENDING', label: '待处理' },
  { key: 'REPLIED', label: '已回复' },
]

const addVisible = ref(false)
const adding = ref(false)
const addError = ref('')
const addForm = reactive({
  name: '',
  customerNo: '',
  role: '普通用户',
  inviteCode: 'admin',
})

const editVisible = ref(false)
const saving = ref(false)
const editError = ref('')
const editForm = reactive({
  id: null,
  name: '',
  customerNo: '',
  role: '普通用户',
  status: 1,
  walletAddress: '',
  inviteCode: 'admin',
  registered: 0,
})
const roleOptions = ['普通用户', '甲方评审人员', '乙方开发人员', '管理员']

const addDialogRef = ref(null)
const editDialogRef = ref(null)

watch(addVisible, async (open) => {
  await nextTick()
  const dialog = addDialogRef.value
  if (!dialog) return
  if (open && !dialog.open) {
    if (typeof dialog.showModal === 'function') dialog.showModal()
    else dialog.setAttribute('open', '')
  } else if (!open && dialog.open) {
    dialog.close()
  }
})

watch(editVisible, async (open) => {
  await nextTick()
  const dialog = editDialogRef.value
  if (!dialog) return
  if (open && !dialog.open) {
    if (typeof dialog.showModal === 'function') dialog.showModal()
    else dialog.setAttribute('open', '')
  } else if (!open && dialog.open) {
    dialog.close()
  }
})

function onAddNativeClose() {
  if (addVisible.value) addVisible.value = false
}

function onEditNativeClose() {
  if (editVisible.value) editVisible.value = false
}

const stats = computed(() => {
  const total = users.value.length
  const registered = users.value.filter((u) => u.registered === 1).length
  const unregistered = users.value.filter((u) => u.registered !== 1).length
  const wallets = users.value.filter((u) => u.walletAddress).length
  const rate = total ? Math.round((registered * 100) / total) : 0
  return { total, registered, unregistered, wallets, rate }
})

const pendingReportsCount = computed(() => reports.value.filter((r) => r.status === 'PENDING').length)
const pendingFeedbackCount = computed(() => feedbackList.value.filter((f) => f.status === 'PENDING').length)
const pendingModerationCount = computed(() => pendingReportsCount.value + pendingFeedbackCount.value)

const reportCounts = computed(() => {
  const counts = { ALL: reports.value.length, PENDING: 0, RESOLVED: 0, IGNORED: 0 }
  reports.value.forEach((r) => {
    if (counts[r.status] !== undefined) counts[r.status] += 1
  })
  return counts
})

const filteredReports = computed(() => {
  const k = reportKeyword.value.trim().toLowerCase()
  return reports.value.filter((r) => {
    if (reportStatus.value !== 'ALL' && r.status !== reportStatus.value) return false
    if (!k) return true
    const typeLabel = r.targetType === 'POST' ? '帖子' : '评论'
    return [
      r.id,
      typeLabel,
      `帖子 #${r.postId}`,
      r.commentId ? `评论 #${r.commentId}` : '',
      r.reporterName,
      r.reason,
      r.detail,
    ].some((v) => String(v || '').toLowerCase().includes(k))
  })
})

const reportPageCount = computed(() => Math.max(1, Math.ceil(filteredReports.value.length / REPORT_PAGE_SIZE)))
const pagedReports = computed(() =>
  filteredReports.value.slice((reportPage.value - 1) * REPORT_PAGE_SIZE, reportPage.value * REPORT_PAGE_SIZE),
)

watch([reportStatus, reportKeyword], () => {
  reportPage.value = 1
})

watch(
  () => filteredReports.value.length,
  (n) => {
    const max = Math.max(1, Math.ceil(n / REPORT_PAGE_SIZE))
    if (reportPage.value > max) reportPage.value = max
  },
)

const feedbackCounts = computed(() => {
  const counts = { ALL: feedbackList.value.length, PENDING: 0, REPLIED: 0 }
  feedbackList.value.forEach((f) => {
    if (counts[f.status] !== undefined) counts[f.status] += 1
  })
  return counts
})

const filteredFeedback = computed(() => {
  const k = feedbackKeyword.value.trim().toLowerCase()
  return feedbackList.value.filter((f) => {
    if (feedbackStatus.value !== 'ALL' && f.status !== feedbackStatus.value) return false
    if (!k) return true
    return [f.id, f.userName, f.contact, f.content, f.adminReply].some((v) =>
      String(v || '').toLowerCase().includes(k),
    )
  })
})

const feedbackPageCount = computed(() => Math.max(1, Math.ceil(filteredFeedback.value.length / FEEDBACK_PAGE_SIZE)))
const pagedFeedback = computed(() =>
  filteredFeedback.value.slice((feedbackPage.value - 1) * FEEDBACK_PAGE_SIZE, feedbackPage.value * FEEDBACK_PAGE_SIZE),
)

watch([feedbackStatus, feedbackKeyword], () => {
  feedbackPage.value = 1
})

watch(
  () => filteredFeedback.value.length,
  (n) => {
    const max = Math.max(1, Math.ceil(n / FEEDBACK_PAGE_SIZE))
    if (feedbackPage.value > max) feedbackPage.value = max
  },
)

const userRoleOptions = computed(() => {
  const set = new Set(roleOptions)
  users.value.forEach((u) => {
    if (u.role) set.add(u.role)
  })
  return [...set]
})

const filteredUsers = computed(() => {
  const k = keyword.value.trim().toLowerCase()
  return users.value.filter((u) => {
    if (userRole.value && u.role !== userRole.value) return false
    if (userRegistered.value === 'registered' && u.registered !== 1) return false
    if (userRegistered.value === 'unregistered' && u.registered === 1) return false
    if (userActive.value === 'active' && u.status !== 1) return false
    if (userActive.value === 'disabled' && u.status === 1) return false
    if (!k) return true
    return [u.name, u.customerNo, u.role, u.walletAddress, u.inviteCode].some((v) =>
      String(v || '').toLowerCase().includes(k),
    )
  })
})

const usersPageCount = computed(() => Math.max(1, Math.ceil(filteredUsers.value.length / USER_PAGE_SIZE)))
const pagedUsers = computed(() =>
  filteredUsers.value.slice((usersPage.value - 1) * USER_PAGE_SIZE, usersPage.value * USER_PAGE_SIZE),
)
const hasUserFilters = computed(() =>
  Boolean(keyword.value.trim() || userRole.value || userRegistered.value || userActive.value),
)

watch([keyword, userRole, userRegistered, userActive], () => {
  usersPage.value = 1
})

watch(
  () => filteredUsers.value.length,
  (n) => {
    const max = Math.max(1, Math.ceil(n / USER_PAGE_SIZE))
    if (usersPage.value > max) usersPage.value = max
  },
)

function resetUserFilters() {
  keyword.value = ''
  userRole.value = ''
  userRegistered.value = ''
  userActive.value = ''
}

function shortHash(value) {
  if (!value) return '—'
  return value.length > 22 ? `${value.slice(0, 12)}…${value.slice(-8)}` : value
}

function handleAuthExpired() {
  localStorage.removeItem('forum_admin_token')
  localStorage.removeItem('forum_admin_name')
  router.replace('/admin/login')
}

async function load() {
  loading.value = true
  error.value = ''
  try {
    users.value = await adminFetchUsers()
    if (users.value[0]?.inviteCode) {
      bulkCode.value = users.value[0].inviteCode
    }
  } catch (e) {
    if (/登录|失效|过期/.test(e.message)) {
      handleAuthExpired()
      return
    }
    error.value = e.message
  } finally {
    loading.value = false
  }
}

function openEdit(row) {
  Object.assign(editForm, {
    id: row.id,
    name: row.name,
    customerNo: row.customerNo,
    role: row.role,
    status: row.status,
    walletAddress: row.walletAddress || '',
    inviteCode: row.inviteCode || '',
    registered: row.registered || 0,
  })
  editError.value = ''
  editVisible.value = true
}

function openAdd() {
  addForm.name = ''
  addForm.customerNo = ''
  addForm.role = '普通用户'
  addForm.inviteCode = bulkCode.value || 'admin'
  addError.value = ''
  addVisible.value = true
}

async function saveAdd() {
  if (adding.value) return
  addError.value = ''
  if (!addForm.name.trim()) {
    addError.value = '请输入姓名'
    return
  }
  if (!addForm.inviteCode.trim()) {
    addError.value = '请输入邀请码'
    return
  }
  adding.value = true
  try {
    const created = await adminAddWhitelist({
      name: addForm.name.trim(),
      customerNo: addForm.customerNo.trim(),
      role: addForm.role,
      inviteCode: addForm.inviteCode.trim(),
    })
    ElMessage.success(`已新增白名单：${created.name}（${created.customerNo}）`)
    addVisible.value = false
    await load()
  } catch (e) {
    if (/登录|失效|过期/.test(e.message)) {
      handleAuthExpired()
      return
    }
    addError.value = e.message
  } finally {
    adding.value = false
  }
}

async function removeWhitelist(row) {
  const tip = row.walletAddress
    ? `确定删除「${row.name}」的白名单吗？该客户已绑定钱包，删除后对应客户账户、钱包绑定和登录会话会一并移除；链上已发布的帖子和评论仍会保留。`
    : `确定删除「${row.name}」的白名单吗？删除后该客户将无法再注册。`
  try {
    await ElMessageBox.confirm(tip, '删除白名单', {
      type: 'warning',
      confirmButtonText: '确认删除',
      cancelButtonText: '取消',
      confirmButtonClass: 'el-button--danger',
    })
  } catch (e) {
    return
  }
  try {
    await adminDeleteWhitelist(row.id)
    ElMessage.success(`已删除白名单：${row.name}`)
    await load()
    await loadPosts()
  } catch (e) {
    if (/登录|失效|过期/.test(e.message)) {
      handleAuthExpired()
      return
    }
    ElMessage.error(e.message)
  }
}

async function saveEdit() {
  if (saving.value) return
  editError.value = ''
  if (!editForm.name.trim() || !editForm.customerNo.trim() || !editForm.inviteCode.trim()) {
    editError.value = '姓名、客户编号和邀请码不能为空'
    return
  }
  if (editForm.walletAddress.trim() && !/^0x[0-9a-fA-F]{40}$/.test(editForm.walletAddress.trim())) {
    editError.value = '钱包地址需为 0x 开头的 40 位十六进制'
    return
  }
  saving.value = true
  try {
    const updated = await adminUpdateUser(editForm.id, {
      name: editForm.name.trim(),
      customerNo: editForm.customerNo.trim(),
      role: editForm.role,
      status: editForm.status,
      walletAddress: editForm.walletAddress.trim(),
      inviteCode: editForm.inviteCode.trim(),
      registered: editForm.registered,
    })
    ElMessage.success('用户信息已更新')
    editVisible.value = false
    const idx = users.value.findIndex((u) => u.id === updated.id)
    if (idx >= 0) users.value[idx] = updated
  } catch (e) {
    if (/登录|失效|过期/.test(e.message)) {
      handleAuthExpired()
      return
    }
    editError.value = e.message
  } finally {
    saving.value = false
  }
}

async function applyBulkCode() {
  const code = bulkCode.value.trim()
  if (!code) {
    ElMessage.warning('请输入统一邀请码')
    return
  }
  bulkSaving.value = true
  try {
    const res = await adminUpdateAllInviteCodes(code)
    ElMessage.success(`已将 ${res.updated} 条白名单记录的邀请码修改为 ${res.inviteCode}`)
    await load()
  } catch (e) {
    if (/登录|失效|过期/.test(e.message)) {
      handleAuthExpired()
      return
    }
    ElMessage.error(e.message)
  } finally {
    bulkSaving.value = false
  }
}

async function loadReports() {
  reportsLoading.value = true
  try {
    reports.value = await adminFetchReports()
  } catch (e) {
    if (/登录|失效|过期/.test(e.message)) {
      handleAuthExpired()
      return
    }
    reports.value = []
  } finally {
    reportsLoading.value = false
  }
}

async function handleReport(report, status) {
  if (reportBusy.value) return
  reportBusy.value = report.id
  try {
    await adminUpdateReportStatus(report.id, status)
    ElMessage.success(status === 'RESOLVED' ? '已标记为已处理' : '已忽略该举报')
    await loadReports()
  } catch (e) {
    if (/登录|失效|过期/.test(e.message)) {
      handleAuthExpired()
      return
    }
    ElMessage.error(e.message)
  } finally {
    reportBusy.value = 0
  }
}

async function loadFeedback() {
  feedbackLoading.value = true
  try {
    feedbackList.value = await adminFetchFeedback()
  } catch (e) {
    if (/登录|失效|过期/.test(e.message)) {
      handleAuthExpired()
      return
    }
    feedbackList.value = []
  } finally {
    feedbackLoading.value = false
  }
}

async function sendFeedbackReply(item) {
  const reply = String(feedbackReplies[item.id] || '').trim()
  if (!reply) {
    ElMessage.warning('请输入回复内容')
    return
  }
  if (feedbackBusy.value) return
  feedbackBusy.value = item.id
  try {
    await adminReplyFeedback(item.id, reply)
    ElMessage.success('回复已发送')
    feedbackReplies[item.id] = ''
    await loadFeedback()
  } catch (e) {
    if (/登录|失效|过期/.test(e.message)) {
      handleAuthExpired()
      return
    }
    ElMessage.error(e.message)
  } finally {
    feedbackBusy.value = 0
  }
}

function addPollOption() {
  if (pollForm.options.length < 6) pollForm.options.push('')
}

function removePollOption(idx) {
  if (pollForm.options.length > 2) pollForm.options.splice(idx, 1)
}

async function publishPoll() {
  if (publishingPoll.value) return
  const title = pollForm.title.trim()
  const content = pollForm.content.trim()
  const options = pollForm.options.map((o) => o.trim())
  if (!title || !content) {
    ElMessage.warning('请填写投票标题和说明')
    return
  }
  if (options.length < 2 || options.length > 6 || options.some((o) => !o)) {
    ElMessage.warning('请填写完整的投票选项（2–6 个）')
    return
  }
  if (!pollForm.endTime) {
    ElMessage.warning('请选择投票结束时间')
    return
  }
  const endTime = Math.floor(new Date(pollForm.endTime).getTime() / 1000)
  if (!Number.isFinite(endTime) || endTime <= Math.floor(Date.now() / 1000) + 30) {
    ElMessage.warning('投票结束时间必须晚于当前时间')
    return
  }
  publishingPoll.value = true
  try {
    const res = await adminCreatePoll({ title, content, options, endTime })
    ElMessage.success(`投票帖已发布（帖子 #${res.postId}）`)
    pollForm.title = ''
    pollForm.content = ''
    pollForm.options = ['', '']
    pollForm.endTime = ''
    await loadPosts()
  } catch (e) {
    if (/登录|失效|过期/.test(e.message)) {
      handleAuthExpired()
      return
    }
    ElMessage.error(e.message)
  } finally {
    publishingPoll.value = false
  }
}

async function loadPosts() {
  postsLoading.value = true
  postsError.value = ''
  try {
    posts.value = await fetchAdminPosts()
  } catch (e) {
    postsError.value = e.message || '无法从区块链读取帖子'
  } finally {
    postsLoading.value = false
  }
}

async function publishNotice() {
  if (publishing.value) return
  const title = notice.title.trim()
  const content = notice.content.trim()
  if (!title || !content) {
    ElMessage.warning('请填写公告标题和正文')
    return
  }
  publishing.value = true
  try {
    const res = await adminPublishAnnouncement({ title, content, pinned: notice.pinned })
    ElMessage.success(`公告已发布（帖子 #${res.postId}${res.pinned ? '，已置顶' : ''}）`)
    notice.title = ''
    notice.content = ''
    notice.pinned = true
    await loadPosts()
  } catch (e) {
    if (/登录|失效|过期/.test(e.message)) {
      handleAuthExpired()
      return
    }
    ElMessage.error(e.message)
  } finally {
    publishing.value = false
  }
}

async function togglePin(post) {
  if (pinBusy.value) return
  pinBusy.value = post.id
  try {
    const res = await adminSetPostPin(post.id, !post.pinned)
    ElMessage.success(res.pinned ? `帖子 #${post.id} 已置顶` : `帖子 #${post.id} 已取消置顶`)
    await loadPosts()
  } catch (e) {
    if (/登录|失效|过期/.test(e.message)) {
      handleAuthExpired()
      return
    }
    ElMessage.error(e.message)
  } finally {
    pinBusy.value = 0
  }
}

async function openPost(post) {
  viewPost.value = post
  viewDetail.value = null
  viewError.value = ''
  commentText.value = ''
  replyTarget.value = null
  viewLoading.value = true
  viewVisible.value = true
  try {
    viewDetail.value = await fetchPostFromChain(post.id)
  } catch (e) {
    viewError.value = e.message || '无法从区块链读取帖子详情'
  } finally {
    viewLoading.value = false
  }
}

async function submitAdminComment() {
  if (commenting.value || !viewPost.value) return
  const content = commentText.value.trim()
  if (!content) return
  if (utf8Bytes(content) > 1500) {
    ElMessage.warning('评论不能超过 1500 字节')
    return
  }
  commenting.value = true
  try {
    const targetId = replyTarget.value?.id || 0
    const res = await adminAddComment(viewPost.value.id, content, targetId)
    ElMessage.success(targetId ? `回复已上链（#${res.commentId}）` : `评论已上链（#${res.commentId}）`)
    commentText.value = ''
    replyTarget.value = null
    viewDetail.value = await fetchPostFromChain(viewPost.value.id)
    await loadPosts()
  } catch (e) {
    if (/登录|失效|过期/.test(e.message)) {
      handleAuthExpired()
      return
    }
    ElMessage.error(e.message)
  } finally {
    commenting.value = false
  }
}

function closePost() {
  viewVisible.value = false
  replyTarget.value = null
}

function onDialogNativeClose() {
  viewVisible.value = false
  replyTarget.value = null
}

function isOutsideModalCard(e) {
  const card = postModalCardRef.value
  if (!card) return false
  const rect = card.getBoundingClientRect()
  return (
    e.clientX < rect.left ||
    e.clientX > rect.right ||
    e.clientY < rect.top ||
    e.clientY > rect.bottom
  )
}

function onDialogPointerDown(e) {
  pressedOutsideModal = isOutsideModalCard(e)
}

function onDialogPointerUp(e) {
  if (pressedOutsideModal && isOutsideModalCard(e)) {
    closePost()
  }
  pressedOutsideModal = false
}

function replyParent(comment) {
  if (!comment?.replyToId) return null
  return (viewDetail.value?.comments || []).find((c) => c.id === comment.replyToId) || null
}

function replyPreview(text) {
  const flat = String(text || '').replace(/\s+/g, ' ').trim()
  return flat.length > 48 ? `${flat.slice(0, 48)}…` : flat
}

function startReply(comment) {
  replyTarget.value = comment
  commentText.value = ''
  nextTick(() => {
    const el = document.querySelector('#admin-comment-input')
    if (el) {
      el.focus()
      el.scrollIntoView({ behavior: 'smooth', block: 'center' })
    }
  })
}

function cancelReply() {
  replyTarget.value = null
}

watch(viewVisible, async (visible) => {
  await nextTick()
  const dialog = postDialogRef.value
  if (!dialog) return
  if (visible && !dialog.open) {
    dialog.showModal()
  } else if (!visible && dialog.open) {
    dialog.close()
  }
})

async function logout() {
  try {
    await adminLogoutApi()
  } catch (e) {
    // 会话已失效时忽略
  }
  localStorage.removeItem('forum_admin_token')
  localStorage.removeItem('forum_admin_name')
  router.replace('/admin/login')
}

onMounted(() => {
  load()
  loadPosts()
  loadReports()
  loadFeedback()
})

onBeforeUnmount(() => {
  if (postDialogRef.value?.open) {
    postDialogRef.value.close()
  }
})
</script>


<template>
  <div class="admin-shell">
    <aside class="admin-side" aria-label="后台导航">
      <RouterLink to="/" class="brand" aria-label="链上社区">
        <span class="brand-badge" aria-hidden="true">
          <AppIcon name="brand-link" size="15" />
        </span>
        <span class="brand-name">链上社区</span>
      </RouterLink>
      <p class="side-sub">管理工作台</p>

      <p class="side-label">工作台分区</p>
      <nav class="side-nav" role="tablist" aria-label="工作台分区">
        <button
          type="button"
          role="tab"
          class="side-item"
          :class="{ active: activeTab === 'content' }"
          :aria-selected="activeTab === 'content'"
          @click="activeTab = 'content'"
        >
          <AppIcon name="file" size="16" />
          <span>内容与发布</span>
          <span class="cnt">{{ posts.length }}</span>
        </button>
        <button
          type="button"
          role="tab"
          class="side-item"
          :class="{ active: activeTab === 'moderation' }"
          :aria-selected="activeTab === 'moderation'"
          @click="activeTab = 'moderation'"
        >
          <AppIcon name="flag" size="16" />
          <span>举报与反馈</span>
          <span class="cnt" :class="{ accent: pendingModerationCount > 0 }">{{ pendingModerationCount }}</span>
        </button>
        <button
          type="button"
          role="tab"
          class="side-item"
          :class="{ active: activeTab === 'users' }"
          :aria-selected="activeTab === 'users'"
          @click="activeTab = 'users'"
        >
          <AppIcon name="users" size="16" />
          <span>用户与白名单</span>
          <span class="cnt">{{ stats.total }}</span>
        </button>
      </nav>

      <div class="side-bottom">
        <div class="side-user">
          <span class="avatar avatar-xs side-av" aria-hidden="true">管</span>
          <div>
            <div class="su-n">系统管理员</div>
            <div class="su-r">{{ adminName }}</div>
          </div>
        </div>
        <div class="side-links">
          <RouterLink to="/" class="side-link">
            <AppIcon name="arrow-left" size="14" />
            <span>返回论坛</span>
          </RouterLink>
          <button type="button" class="side-link" @click="logout">
            <AppIcon name="logout" size="14" />
            <span>退出管理</span>
          </button>
        </div>
      </div>
    </aside>

    <div class="admin-main">
      <header class="admin-top">
        <div>
          <h1>管理工作台</h1>
          <p>集中管理链上帖子与公告投票、处理社区举报反馈，以及维护成员白名单与钱包绑定。</p>
        </div>
        <div class="acts">
          <RouterLink to="/" class="admin-btn">返回论坛</RouterLink>
          <button type="button" class="admin-btn" @click="logout">退出管理</button>
        </div>
      </header>

      <div class="admin-stats">
        <div class="admin-stat">
          <span class="admin-stat-label">用户总数</span>
          <div class="admin-stat-row">
            <b>{{ stats.total }}</b>
            <span class="admin-stat-sub">白名单</span>
          </div>
        </div>
        <div class="admin-stat">
          <span class="admin-stat-label">已注册</span>
          <div class="admin-stat-row">
            <b>{{ stats.registered }}</b>
            <span class="admin-stat-sub ok">{{ stats.rate }}%</span>
          </div>
        </div>
        <div class="admin-stat">
          <span class="admin-stat-label">未注册</span>
          <div class="admin-stat-row">
            <b>{{ stats.unregistered }}</b>
            <span class="admin-stat-sub">待领钱包</span>
          </div>
        </div>
        <div class="admin-stat">
          <span class="admin-stat-label">链上帖 / 待处理</span>
          <div class="admin-stat-row">
            <b>{{ posts.length }}</b>
            <span class="admin-stat-sub accent">{{ pendingModerationCount }} 项待办</span>
          </div>
        </div>
      </div>

      <!-- 分区 1：内容与发布（7:5 非对称工作台） -->
      <div v-show="activeTab === 'content'" class="admin-workspace-grid">
        <section class="paper admin-card">
          <div class="users-card-head">
            <h2>帖子与置顶管理</h2>
            <span class="admin-sub-count">共 {{ posts.length }} 篇，置顶帖优先展示</span>
          </div>
          <div v-if="postsLoading" class="state-block">正在从区块链读取帖子</div>
          <div v-else-if="postsError" class="state-block error">
            <p>{{ postsError }}</p>
            <el-button type="primary" @click="loadPosts">重试</el-button>
          </div>
          <div v-else class="table-wrap">
            <table class="data-table admin-table posts-table">
              <colgroup>
                <col /><col /><col /><col /><col /><col /><col />
              </colgroup>
              <thead>
                <tr>
                  <th>ID</th>
                  <th>板块</th>
                  <th>标题</th>
                  <th>作者</th>
                  <th class="t-num">评论</th>
                  <th>状态</th>
                  <th>操作</th>
                </tr>
              </thead>
              <tbody>
                <tr v-for="row in posts" :key="row.id">
                  <td class="t-id">{{ row.id }}</td>
                  <td class="t-board">{{ row.boardName }}</td>
                  <td class="t-title" :title="row.title">{{ row.title }}</td>
                  <td class="t-author">
                    {{ row.author.name }}
                    <span v-if="hasAdminBadge(row.author.role)" class="admin-mark">管理员</span>
                  </td>
                  <td class="t-num">{{ row.commentCount }}</td>
                  <td class="t-state" :class="{ on: row.pinned }">{{ row.pinned ? '已置顶' : '常规' }}</td>
                  <td class="t-acts">
                    <el-button type="primary" link :loading="pinBusy === row.id" @click="togglePin(row)">
                      {{ row.pinned ? '取消置顶' : '置顶' }}
                    </el-button>
                    <button type="button" class="table-quiet" @click="openPost(row)">查看</button>
                  </td>
                </tr>
                <tr v-if="posts.length === 0">
                  <td colspan="7" class="muted">链上还没有帖子</td>
                </tr>
              </tbody>
            </table>
          </div>
        </section>

        <section class="paper admin-card notice-card">
          <div class="users-card-head notice-head">
            <h2>快捷发布</h2>
            <div class="admin-compose-switcher" role="tablist" aria-label="发布类型">
              <button
                type="button"
                role="tab"
                class="admin-compose-btn"
                :class="{ active: composeMode === 'notice' }"
                :aria-selected="composeMode === 'notice'"
                @click="composeMode = 'notice'"
              >
                公告通知
              </button>
              <button
                type="button"
                role="tab"
                class="admin-compose-btn"
                :class="{ active: composeMode === 'poll' }"
                :aria-selected="composeMode === 'poll'"
                @click="composeMode = 'poll'"
              >
                社区投票
              </button>
            </div>
          </div>

          <div v-show="composeMode === 'notice'" class="notice-grid">
            <div class="notice-copy">
              <p>直接写入 Forum 合约「公告通知」板块，作者显示为系统管理员。</p>
            </div>
            <div class="form-field">
              <label class="field-label" for="notice-title">公告标题</label>
              <el-input id="notice-title" v-model="notice.title" placeholder="请输入公告标题" />
            </div>
            <div class="form-field">
              <label class="field-label" for="notice-content">公告正文</label>
              <el-input id="notice-content" v-model="notice.content" type="textarea" :rows="4" placeholder="请输入公告内容" />
            </div>
            <div class="notice-actions">
              <div class="switch-line">
                <el-switch v-model="notice.pinned" />
                <span>发布后置顶</span>
              </div>
              <el-button type="primary" :loading="publishing" @click="publishNotice">发布公告</el-button>
            </div>
          </div>

          <div v-show="composeMode === 'poll'" class="poll-form">
            <div class="notice-copy">
              <p>投票帖归入「公告通知」，每人限投一票，截止时间由链上区块时间判定。</p>
            </div>
            <div class="form-field">
              <label class="field-label" for="poll-title">投票标题</label>
              <el-input id="poll-title" v-model="pollForm.title" placeholder="例如：下阶段最希望论坛优先上线哪个功能" />
            </div>
            <div class="form-field">
              <label class="field-label" for="poll-content">投票说明</label>
              <el-input id="poll-content" v-model="pollForm.content" type="textarea" :rows="2" placeholder="填写投票背景或说明" />
            </div>
            <div class="form-field">
              <label class="field-label">投票选项（2–6 个）</label>
              <div class="poll-option-inputs">
                <div v-for="(opt, idx) in pollForm.options" :key="idx" class="poll-option-row">
                  <el-input v-model="pollForm.options[idx]" :placeholder="`选项 ${idx + 1}`" />
                  <el-button v-if="pollForm.options.length > 2" link type="danger" @click="removePollOption(idx)">删除</el-button>
                </div>
                <el-button v-if="pollForm.options.length < 6" link type="primary" @click="addPollOption">+ 添加选项</el-button>
              </div>
            </div>
            <div class="poll-form-bottom">
              <div class="form-field poll-time-field">
                <label class="field-label" for="poll-end">投票结束时间</label>
                <el-input id="poll-end" v-model="pollForm.endTime" type="datetime-local" :min="minPollTime" />
              </div>
              <el-button type="primary" :loading="publishingPoll" @click="publishPoll">发布投票</el-button>
            </div>
          </div>
        </section>
      </div>

      <!-- 分区 2：举报与反馈 -->
      <div v-show="activeTab === 'moderation'">
        <section class="paper admin-card">
          <div class="users-card-head">
            <h2>举报处理</h2>
            <span class="admin-sub-count">待处理 {{ pendingReportsCount }} 条，共 {{ reports.length }} 条</span>
          </div>
          <div class="list-toolbar">
            <div class="filter-tabs" role="tablist" aria-label="举报状态筛选">
              <button
                v-for="opt in reportStatusOptions"
                :key="opt.key"
                type="button"
                role="tab"
                class="filter-tab"
                :class="{ active: reportStatus === opt.key }"
                :aria-selected="reportStatus === opt.key"
                @click="reportStatus = opt.key"
              >
                {{ opt.label }}
                <span class="n">{{ reportCounts[opt.key] }}</span>
              </button>
            </div>
            <el-input
              v-model="reportKeyword"
              class="list-search"
              placeholder="搜索举报人 / 原因 / 说明 / 帖子号"
              clearable
            />
          </div>
          <div v-if="reportsLoading" class="state-block">正在加载举报</div>
          <div v-else-if="reports.length === 0" class="empty-block compact"><p>暂无举报记录</p></div>
          <div v-else-if="filteredReports.length === 0" class="empty-block compact"><p>没有符合筛选条件的举报</p></div>
          <div v-else class="table-wrap">
            <table class="data-table admin-table reports-table">
              <colgroup>
                <col /><col /><col /><col /><col /><col /><col /><col /><col />
              </colgroup>
              <thead>
                <tr>
                  <th>ID</th>
                  <th>类型</th>
                  <th>对象</th>
                  <th>举报人</th>
                  <th>原因</th>
                  <th>补充说明</th>
                  <th>时间</th>
                  <th>状态</th>
                  <th>操作</th>
                </tr>
              </thead>
              <tbody>
                <tr v-for="row in pagedReports" :key="row.id">
                  <td class="t-id">{{ row.id }}</td>
                  <td class="t-kind">{{ row.targetType === 'POST' ? '帖子' : '评论' }}</td>
                  <td class="t-obj">
                    <button
                      type="button"
                      class="table-link table-link-btn"
                      @click="openPost({ id: row.postId, title: `帖子 #${row.postId}` })"
                    >
                      帖子 #{{ row.postId }}
                    </button>
                    <template v-if="row.commentId">
                      <span class="table-sep">/</span>
                      <span class="muted">评论 #{{ row.commentId }}</span>
                    </template>
                  </td>
                  <td class="t-author">{{ row.reporterName }}</td>
                  <td class="t-reason">{{ row.reason }}</td>
                  <td class="t-clip" :title="row.detail || ''">{{ row.detail || '—' }}</td>
                  <td class="t-time">{{ formatDateTime(row.createdAt) }}</td>
                  <td class="t-state">
                    <span class="status-tag" :class="row.status === 'PENDING' ? 'off' : 'on'">
                      {{ row.status === 'PENDING' ? '待处理' : row.status === 'RESOLVED' ? '已处理' : '已忽略' }}
                    </span>
                  </td>
                  <td class="t-acts">
                    <template v-if="row.status === 'PENDING'">
                      <el-button type="primary" link :loading="reportBusy === row.id" @click="handleReport(row, 'RESOLVED')">已处理</el-button>
                      <el-button link :loading="reportBusy === row.id" @click="handleReport(row, 'IGNORED')">忽略</el-button>
                    </template>
                    <span v-else class="muted">已归档</span>
                  </td>
                </tr>
              </tbody>
            </table>
          </div>
          <div v-if="!reportsLoading && filteredReports.length > 0" class="admin-pager">
            <span>共 <span class="mono">{{ filteredReports.length }}</span> 条 · 第 {{ reportPage }} / {{ reportPageCount }} 页</span>
            <el-pagination
              v-if="reportPageCount > 1"
              v-model:current-page="reportPage"
              layout="prev, pager, next"
              :total="filteredReports.length"
              :page-size="REPORT_PAGE_SIZE"
            />
          </div>
        </section>

        <section class="paper admin-card">
          <div class="users-card-head">
            <h2>用户反馈</h2>
            <span class="admin-sub-count">待回复 {{ pendingFeedbackCount }} 条，共 {{ feedbackList.length }} 条</span>
          </div>
          <div class="list-toolbar">
            <div class="filter-tabs" role="tablist" aria-label="反馈状态筛选">
              <button
                v-for="opt in feedbackStatusOptions"
                :key="opt.key"
                type="button"
                role="tab"
                class="filter-tab"
                :class="{ active: feedbackStatus === opt.key }"
                :aria-selected="feedbackStatus === opt.key"
                @click="feedbackStatus = opt.key"
              >
                {{ opt.label }}
                <span class="n">{{ feedbackCounts[opt.key] }}</span>
              </button>
            </div>
            <el-input
              v-model="feedbackKeyword"
              class="list-search"
              placeholder="搜索用户名 / 内容 / 联系方式"
              clearable
            />
          </div>
          <div v-if="feedbackLoading" class="state-block">正在加载反馈</div>
          <div v-else-if="feedbackList.length === 0" class="empty-block compact"><p>暂无用户反馈</p></div>
          <div v-else-if="filteredFeedback.length === 0" class="empty-block compact"><p>没有符合筛选条件的反馈</p></div>
          <div v-else class="admin-feedback-list">
            <article v-for="item in pagedFeedback" :key="item.id" class="admin-feedback-item">
              <div class="admin-feedback-head">
                <div class="admin-feedback-who">
                  <span class="author-name">{{ item.userName }}</span>
                  <span class="status-tag" :class="item.status === 'REPLIED' ? 'on' : 'off'">{{ item.status === 'REPLIED' ? '已回复' : '待回复' }}</span>
                  <time class="post-time">{{ formatDateTime(item.createdAt) }}</time>
                </div>
                <span v-if="item.contact" class="admin-feedback-contact">联系方式：{{ item.contact }}</span>
              </div>
              <p class="admin-feedback-content">{{ item.content }}</p>
              <div v-if="item.adminReply" class="admin-feedback-reply">
                <span class="feedback-reply-label">管理员回复</span>
                <p>{{ item.adminReply }}</p>
              </div>
              <div class="admin-feedback-form">
                <el-input
                  v-model="feedbackReplies[item.id]"
                  type="textarea"
                  :rows="2"
                  resize="none"
                  maxlength="1000"
                  :placeholder="item.adminReply ? '修改回复内容...' : '回复该用户的反馈...'"
                />
                <el-button type="primary" :loading="feedbackBusy === item.id" @click="sendFeedbackReply(item)">
                  {{ item.adminReply ? '更新回复' : '发送回复' }}
                </el-button>
              </div>
            </article>
          </div>
          <div v-if="!feedbackLoading && filteredFeedback.length > 0" class="admin-pager">
            <span>共 <span class="mono">{{ filteredFeedback.length }}</span> 条 · 第 {{ feedbackPage }} / {{ feedbackPageCount }} 页</span>
            <el-pagination
              v-if="feedbackPageCount > 1"
              v-model:current-page="feedbackPage"
              layout="prev, pager, next"
              :total="filteredFeedback.length"
              :page-size="FEEDBACK_PAGE_SIZE"
            />
          </div>
        </section>
      </div>

      <!-- 分区 3：用户与白名单 -->
      <div v-show="activeTab === 'users'">
        <section class="paper admin-card invite-card">
          <div class="invite-copy">
            <h2>统一修改邀请码</h2>
            <p>把白名单中全部记录的邀请码批量改为新值，注册时需要填写姓名 + 邀请码。</p>
          </div>
          <div class="invite-form">
            <el-input v-model="bulkCode" class="invite-input" placeholder="例如 admin" />
            <el-button type="primary" :loading="bulkSaving" @click="applyBulkCode">应用到全部</el-button>
          </div>
        </section>

        <section class="paper admin-card">
          <div class="users-card-head">
            <h2>全部用户与白名单</h2>
            <div class="users-head-actions">
              <el-input
                v-model="keyword"
                class="users-search"
                placeholder="搜索姓名 / 编号 / 钱包 / 邀请码"
                clearable
              />
              <el-select v-model="userRole" class="users-filter" placeholder="全部角色" aria-label="按角色筛选">
                <el-option label="全部角色" value="" />
                <el-option v-for="r in userRoleOptions" :key="r" :label="r" :value="r" />
              </el-select>
              <el-select v-model="userRegistered" class="users-filter" placeholder="全部注册" aria-label="按注册状态筛选">
                <el-option label="全部注册" value="" />
                <el-option label="已注册" value="registered" />
                <el-option label="未注册" value="unregistered" />
              </el-select>
              <el-select v-model="userActive" class="users-filter" placeholder="全部账号" aria-label="按账号状态筛选">
                <el-option label="全部账号" value="" />
                <el-option label="启用" value="active" />
                <el-option label="禁用" value="disabled" />
              </el-select>
              <el-button v-if="hasUserFilters" link type="primary" @click="resetUserFilters">重置筛选</el-button>
              <el-button type="primary" @click="openAdd">新增白名单</el-button>
            </div>
          </div>

          <div v-if="loading" class="state-block">正在加载用户数据</div>
          <div v-else-if="error" class="state-block error">
            <p>{{ error }}</p>
            <el-button type="primary" @click="load">重试</el-button>
          </div>
          <div v-else>
            <div class="table-wrap">
            <table class="data-table admin-table users-table">
              <colgroup>
                <col /><col /><col /><col /><col /><col /><col /><col /><col /><col />
              </colgroup>
              <thead>
                <tr>
                  <th>ID</th>
                  <th>姓名</th>
                  <th>客户编号</th>
                  <th>角色</th>
                  <th>状态</th>
                  <th>钱包地址</th>
                  <th>邀请码</th>
                  <th>白名单</th>
                  <th>最近登录</th>
                  <th>操作</th>
                </tr>
              </thead>
              <tbody>
                <tr v-for="row in pagedUsers" :key="row.id">
                  <td class="t-id">{{ row.id }}</td>
                  <td class="t-author">{{ row.name }}</td>
                  <td class="t-mono">{{ row.customerNo }}</td>
                  <td class="t-board">{{ row.role }}</td>
                  <td class="t-state">
                    <span class="status-tag" :class="row.status === 1 ? 'on' : 'off'">{{ row.status === 1 ? '启用' : '禁用' }}</span>
                  </td>
                  <td class="t-wallet">
                    <code v-if="row.walletAddress" class="wallet-cell" :title="row.walletAddress">{{ row.walletAddress }}</code>
                    <span v-else class="muted">未绑定</span>
                  </td>
                  <td class="t-mono">{{ row.inviteCode }}</td>
                  <td class="t-state">
                    <span class="status-tag" :class="row.registered === 1 ? 'on' : 'off'">{{ row.registered === 1 ? '已注册' : '未注册' }}</span>
                  </td>
                  <td class="t-time">{{ row.lastLoginAt ? formatDateTime(row.lastLoginAt) : '—' }}</td>
                  <td class="t-acts">
                    <el-button type="primary" link @click="openEdit(row)">编辑</el-button>
                    <el-button type="danger" link @click="removeWhitelist(row)">删除</el-button>
                  </td>
                </tr>
                <tr v-if="filteredUsers.length === 0">
                  <td colspan="10" class="muted">没有匹配的用户</td>
                </tr>
              </tbody>
            </table>
            </div>
            <div v-if="filteredUsers.length > 0" class="admin-pager">
              <span>共 <span class="mono">{{ filteredUsers.length }}</span> 人 · 第 {{ usersPage }} / {{ usersPageCount }} 页</span>
              <el-pagination
                v-if="usersPageCount > 1"
                v-model:current-page="usersPage"
                layout="prev, pager, next"
                :total="filteredUsers.length"
                :page-size="USER_PAGE_SIZE"
              />
            </div>
          </div>
        </section>
      </div>
    </div>

    <!-- 新增白名单：原生模态弹窗 -->
    <dialog
      ref="addDialogRef"
      class="app-dialog"
      closedby="any"
      aria-labelledby="add-dialog-title"
      @cancel.prevent="addVisible = false"
      @close="onAddNativeClose"
    >
      <section class="app-dialog-card">
        <header class="app-dialog-head">
          <h2 id="add-dialog-title">新增白名单</h2>
          <button type="button" class="app-dialog-close" aria-label="关闭新增白名单弹窗" @click="addVisible = false">
            <AppIcon name="close" size="16" />
          </button>
        </header>
        <div class="app-dialog-body">
          <div class="edit-grid">
            <div class="form-field">
              <label class="field-label" for="add-name">姓名</label>
              <el-input id="add-name" v-model="addForm.name" placeholder="请输入新客户姓名" />
            </div>
            <div class="form-field">
              <label class="field-label" for="add-no">客户编号</label>
              <el-input id="add-no" v-model="addForm.customerNo" placeholder="留空自动生成，如 CUST-2026-0022" />
            </div>
            <div class="form-field">
              <label class="field-label" for="add-role">角色</label>
              <el-select id="add-role" v-model="addForm.role" filterable allow-create default-first-option style="width: 100%">
                <el-option v-for="r in roleOptions" :key="r" :label="r" :value="r" />
              </el-select>
            </div>
            <div class="form-field">
              <label class="field-label" for="add-code">邀请码</label>
              <el-input id="add-code" v-model="addForm.inviteCode" placeholder="注册时需填写的邀请码" />
            </div>
          </div>
          <p v-if="addError" class="auth-error edit-error" role="alert">{{ addError }}</p>
          <p class="edit-hint">新增后会在 customer_account 创建未绑定钱包的客户记录，并在 customer_whitelist 加入白名单；客户可在注册页用「姓名 + 邀请码」注册并领取钱包。</p>
        </div>
        <footer class="app-dialog-foot">
          <el-button @click="addVisible = false">取消</el-button>
          <el-button type="primary" :loading="adding" @click="saveAdd">保存新增</el-button>
        </footer>
      </section>
    </dialog>

    <!-- 编辑用户：原生模态弹窗 -->
    <dialog
      ref="editDialogRef"
      class="app-dialog app-dialog-lg"
      closedby="any"
      aria-labelledby="edit-dialog-title"
      @cancel.prevent="editVisible = false"
      @close="onEditNativeClose"
    >
      <section class="app-dialog-card">
        <header class="app-dialog-head">
          <h2 id="edit-dialog-title">编辑用户信息</h2>
          <button type="button" class="app-dialog-close" aria-label="关闭编辑用户弹窗" @click="editVisible = false">
            <AppIcon name="close" size="16" />
          </button>
        </header>
        <div class="app-dialog-body">
          <div class="edit-grid">
            <div class="form-field">
              <label class="field-label" for="edit-name">姓名</label>
              <el-input id="edit-name" v-model="editForm.name" />
            </div>
            <div class="form-field">
              <label class="field-label" for="edit-no">客户编号</label>
              <el-input id="edit-no" v-model="editForm.customerNo" />
            </div>
            <div class="form-field">
              <label class="field-label" for="edit-role">角色</label>
              <el-select id="edit-role" v-model="editForm.role" filterable allow-create default-first-option style="width: 100%">
                <el-option v-for="r in roleOptions" :key="r" :label="r" :value="r" />
              </el-select>
            </div>
            <div class="form-field">
              <label class="field-label">状态</label>
              <div class="switch-line">
                <el-switch v-model="editForm.status" :active-value="1" :inactive-value="0" />
                <span>{{ editForm.status === 1 ? '启用' : '禁用' }}</span>
              </div>
            </div>
            <div class="form-field edit-span">
              <label class="field-label" for="edit-wallet">钱包地址</label>
              <el-input id="edit-wallet" v-model="editForm.walletAddress" placeholder="0x 开头 40 位十六进制，留空表示未绑定" />
            </div>
            <div class="form-field">
              <label class="field-label" for="edit-code">邀请码</label>
              <el-input id="edit-code" v-model="editForm.inviteCode" />
            </div>
            <div class="form-field">
              <label class="field-label">白名单状态</label>
              <div class="switch-line">
                <el-switch v-model="editForm.registered" :active-value="1" :inactive-value="0" />
                <span>{{ editForm.registered === 1 ? '已注册' : '未注册' }}</span>
              </div>
            </div>
          </div>
          <p v-if="editError" class="auth-error edit-error" role="alert">{{ editError }}</p>
          <p class="edit-hint">保存后同时更新 customer_account 与 customer_whitelist；修改钱包地址会同步更新合约白名单。</p>
        </div>
        <footer class="app-dialog-foot">
          <el-button @click="editVisible = false">取消</el-button>
          <el-button type="primary" :loading="saving" @click="saveEdit">保存修改</el-button>
        </footer>
      </section>
    </dialog>

    <!-- 原生模态弹窗（<dialog> + showModal） -->
    <dialog
      ref="postDialogRef"
      class="post-modal-dialog"
      closedby="any"
      aria-labelledby="post-modal-heading"
      @cancel.prevent="closePost"
      @close="onDialogNativeClose"
      @pointerdown="onDialogPointerDown"
      @pointerup="onDialogPointerUp"
    >
      <section ref="postModalCardRef" class="post-modal">
        <header class="post-modal-head">
          <div class="post-modal-tags">
            <span v-if="viewPost?.pinned" class="pin-pill">置顶</span>
            <span class="board-tag">{{ viewDetail?.boardName || viewPost?.boardName }}</span>
            <span class="post-modal-id">帖子 #{{ viewPost?.id }}</span>
          </div>
          <button type="button" class="post-modal-close" aria-label="关闭弹窗" @click="closePost">
            <AppIcon name="close" size="16" />
          </button>
        </header>

        <div class="post-modal-body">
          <div v-if="viewLoading" class="state-block">正在从区块链读取帖子</div>
          <div v-else-if="viewError" class="state-block error">
            <p>{{ viewError }}</p>
            <el-button type="primary" @click="openPost(viewPost)">重试</el-button>
          </div>
          <template v-else-if="viewDetail">
            <h1 id="post-modal-heading" class="post-modal-title">{{ viewDetail.title }}</h1>
            <div class="post-modal-meta">
              <span class="avatar avatar-post">{{ viewDetail.author.name.slice(0, 1) }}</span>
              <span class="post-modal-author">{{ viewDetail.author.name }}</span>
              <span v-if="hasAdminBadge(viewDetail.author.role)" class="admin-mark">管理员</span>
              <time class="post-time" :datetime="viewDetail.createdAt">{{ formatDateTime(viewDetail.createdAt) }}</time>
            </div>

            <div class="post-modal-content">{{ viewDetail.content }}</div>

            <div class="plate post-modal-chain">
              <div class="plate-head">
                <span class="live-dot" aria-hidden="true"></span>
                <span class="plate-title">链上存证</span>
                <span class="plate-sub">已写入智能合约</span>
              </div>
              <div class="plate-rows">
                <div class="kv">
                  <span class="k">交易哈希</span>
                  <span class="v" :title="viewDetail.txHash || ''">{{ viewDetail.txHash || '—' }}</span>
                </div>
                <div class="kv">
                  <span class="k">区块高度</span>
                  <span class="v">{{ viewDetail.blockNumber ? `#${viewDetail.blockNumber}` : '—' }}</span>
                </div>
                <div class="kv">
                  <span class="k">Forum 合约</span>
                  <span class="v" :title="CONTRACT_ADDRESS">{{ CONTRACT_ADDRESS }}</span>
                </div>
              </div>
            </div>

            <div v-if="viewDetail.poll" class="poll-box post-modal-poll">
              <div class="poll-head">
                <span class="poll-title-label">社区投票</span>
                <span class="poll-meta">
                  已投 {{ viewDetail.poll.totalVotes }} 票 · {{ viewDetail.poll.ended ? '已结束' : `截止 ${formatDateTime(new Date(viewDetail.poll.endTime * 1000).toISOString())}` }}
                </span>
              </div>
              <div class="poll-options">
                <div v-for="(opt, idx) in viewDetail.poll.options" :key="idx" class="poll-option poll-option-readonly">
                  <span
                    class="poll-bar-fill"
                    :style="{ transform: `scaleX(${viewDetail.poll.totalVotes ? viewDetail.poll.results[idx] / viewDetail.poll.totalVotes : 0})` }"
                    aria-hidden="true"
                  ></span>
                  <span class="poll-option-name">{{ opt }}</span>
                  <span class="poll-option-count">{{ viewDetail.poll.results[idx] }} 票</span>
                </div>
              </div>
            </div>

            <div class="post-modal-comments">
              <h3>评论 <span>{{ viewDetail.comments.length }}</span></h3>
              <p v-if="viewDetail.comments.length === 0" class="post-modal-empty">暂无评论</p>
              <div v-for="item in viewDetail.comments" :key="item.id" class="post-modal-comment">
                <span class="avatar avatar-post">{{ item.author.name.slice(0, 1) }}</span>
                <div class="post-modal-comment-main">
                  <div class="post-modal-comment-head">
                    <span class="author-name">{{ item.author.name }}</span>
                    <span v-if="hasAdminBadge(item.author.role)" class="admin-mark">管理员</span>
                    <time class="post-time" :datetime="item.createdAt">{{ formatDateTime(item.createdAt) }}</time>
                    <button type="button" class="post-modal-reply-btn" @click="startReply(item)">回复</button>
                  </div>
                  <div v-if="replyParent(item)" class="reply-quote">
                    <span class="reply-quote-label">回复 @{{ replyParent(item).author.name }}</span>
                    <span class="reply-quote-text">{{ replyPreview(replyParent(item).content) }}</span>
                  </div>
                  <p>{{ item.content }}</p>
                </div>
              </div>
            </div>

            <div class="post-modal-comment-form">
              <div v-if="replyTarget" class="post-modal-reply-banner">
                <span class="reply-banner-text">回复 @{{ replyTarget.author.name }}：{{ replyPreview(replyTarget.content) }}</span>
                <button type="button" class="reply-cancel" @click="cancelReply">取消回复</button>
              </div>
              <el-input
                id="admin-comment-input"
                v-model="commentText"
                type="textarea"
                :rows="3"
                resize="none"
                :placeholder="replyTarget ? `回复 @${replyTarget.author.name}...` : '写下你的评论...'"
              />
              <div class="post-modal-comment-actions">
                <span v-if="utf8Bytes(commentText) > 1500" class="field-error" role="alert">评论不能超过 1500 字节</span>
                <span v-else></span>
                <el-button
                  type="primary"
                  :loading="commenting"
                  :disabled="!commentText.trim() || utf8Bytes(commentText) > 1500"
                  @click="submitAdminComment"
                >
                  {{ replyTarget ? '发表回复' : '发表评论' }}
                </el-button>
              </div>
            </div>
          </template>
        </div>
      </section>
    </dialog>
  </div>
</template>

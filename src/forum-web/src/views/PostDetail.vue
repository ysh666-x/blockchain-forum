<script setup>
import { computed, nextTick, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import {
  CONTRACT_ADDRESS,
  addCommentOnChain,
  chainErrorMessage,
  fetchPostFromChain,
  reactCommentOnChain,
  reactPostOnChain,
  verifyPostOnChain,
  voteOnChain,
} from '../chain/forum'
import { currentUser, isLoggedIn } from '../currentUser'
import ReportDialog from '../components/ReportDialog.vue'
import { formatDateTime, hasAdminBadge, utf8Bytes } from '../utils/format'
import AppIcon from '../components/AppIcon.vue'

const route = useRoute()
const router = useRouter()
const fromMessages = computed(() => route.query.from === 'messages')
const fromAdmin = computed(() => route.query.from === 'admin')
const backTarget = computed(() => {
  if (fromMessages.value) return { path: '/messages', query: { tab: 'replies' } }
  if (fromAdmin.value) return { path: '/admin' }
  return '/'
})
const backLabel = computed(() => {
  if (fromMessages.value) return '返回消息'
  if (fromAdmin.value) return '返回管理后台'
  return '返回讨论广场'
})
const post = ref(null)
const loading = ref(true)
const error = ref('')

const commentText = ref('')
const submitting = ref(false)
const replyTarget = ref(null)
const actionBusy = ref('')
const reportVisible = ref(false)
const reportTarget = ref(null)
const verifying = ref(false)
const verifyResult = ref(null)
const overLimit = computed(() => utf8Bytes(commentText.value) > 1500)
const canSubmit = computed(
  () =>
    commentText.value.trim().length > 0 &&
    !overLimit.value &&
    !submitting.value,
)

async function load() {
  loading.value = true
  error.value = ''
  post.value = null
  verifyResult.value = null
  replyTarget.value = null
  try {
    post.value = await fetchPostFromChain(route.params.id, currentUser.value?.walletAddress || '')
  } catch (e) {
    error.value = chainErrorMessage(e, '无法从区块链读取帖子')
  } finally {
    loading.value = false
  }
}

function pollPercent(idx) {
  const p = post.value?.poll
  if (!p || !p.totalVotes) return 0
  return Math.round((Number(p.results[idx] || 0) * 100) / p.totalVotes)
}

async function handleVote(idx) {
  const p = post.value?.poll
  if (!p || p.ended || p.myChoice >= 0 || actionBusy.value) return
  if (!isLoggedIn.value) {
    ElMessage.warning('请先登录后再投票')
    goLogin()
    return
  }
  actionBusy.value = `vote-${idx}`
  try {
    await voteOnChain(post.value.id, idx)
    ElMessage.success('投票成功')
    await load()
  } catch (e) {
    ElMessage.error(chainErrorMessage(e, '投票失败'))
  } finally {
    actionBusy.value = ''
  }
}

async function handlePostReaction(reaction) {
  if (!isLoggedIn.value) {
    ElMessage.warning('请先登录后再操作')
    goLogin()
    return
  }
  if (actionBusy.value) return
  actionBusy.value = reaction === 1 ? 'post-like' : 'post-dislike'
  const wasSame = post.value?.myReaction === reaction
  try {
    await reactPostOnChain(post.value.id, reaction)
    ElMessage.success(wasSame ? (reaction === 1 ? '已取消点赞' : '已取消点踩') : (reaction === 1 ? '点赞成功' : '点踩成功'))
    await load()
  } catch (e) {
    ElMessage.error(chainErrorMessage(e, '操作失败'))
  } finally {
    actionBusy.value = ''
  }
}

async function handleCommentReaction(item, reaction) {
  if (!isLoggedIn.value) {
    ElMessage.warning('请先登录后再操作')
    goLogin()
    return
  }
  if (actionBusy.value) return
  actionBusy.value = `comment-${item.id}-${reaction}`
  const wasSame = item.myReaction === reaction
  try {
    await reactCommentOnChain(item.id, reaction)
    ElMessage.success(wasSame ? (reaction === 1 ? '已取消点赞' : '已取消点踩') : (reaction === 1 ? '点赞成功' : '点踩成功'))
    await load()
  } catch (e) {
    ElMessage.error(chainErrorMessage(e, '操作失败'))
  } finally {
    actionBusy.value = ''
  }
}

function openReport(target) {
  if (!isLoggedIn.value) {
    ElMessage.warning('请先登录后再举报')
    goLogin()
    return
  }
  reportTarget.value = target
  reportVisible.value = true
}

function replyParent(item) {
  if (!item?.replyToId) return null
  return (post.value?.comments || []).find((c) => c.id === item.replyToId) || null
}

function replyPreview(text) {
  const flat = String(text || '').replace(/\s+/g, ' ').trim()
  return flat.length > 52 ? `${flat.slice(0, 52)}…` : flat
}

function goLogin() {
  router.push({ path: '/login', query: { redirect: route.fullPath } })
}

function startReply(item) {
  if (!isLoggedIn.value) {
    ElMessage.warning('请先登录后再回复')
    goLogin()
    return
  }
  replyTarget.value = item
  commentText.value = ''
  nextTick(() => {
    const el = document.querySelector('#comment-input')
    if (el) {
      el.focus()
      el.scrollIntoView({ behavior: 'smooth', block: 'center' })
    }
  })
}

function cancelReply() {
  replyTarget.value = null
}

async function submitComment() {
  if (!isLoggedIn.value) {
    ElMessage.warning('请先登录后再发表评论')
    goLogin()
    return
  }
  if (!canSubmit.value) return
  submitting.value = true
  try {
    const targetId = replyTarget.value?.id || 0
    await addCommentOnChain(post.value.id, commentText.value.trim(), targetId)
    ElMessage.success(targetId ? '回复已写入区块链' : '评论已写入区块链')
    commentText.value = ''
    replyTarget.value = null
    await load()
  } catch (e) {
    ElMessage.error(chainErrorMessage(e, '评论上链失败'))
  } finally {
    submitting.value = false
  }
}

async function runVerify() {
  if (!post.value || verifying.value) return
  verifying.value = true
  verifyResult.value = null
  try {
    const chain = await verifyPostOnChain(post.value.id)
    const ok =
      chain.title === post.value.title &&
      chain.content === post.value.content &&
      chain.authorAddress.toLowerCase() === post.value.author.walletAddress.toLowerCase()
    verifyResult.value = ok
      ? { ok: true, checkedAt: new Date() }
      : { ok: false, error: '链上标题、正文或作者与页面展示不一致' }
  } catch (e) {
    verifyResult.value = { ok: false, error: chainErrorMessage(e, '链上核验失败') }
  } finally {
    verifying.value = false
  }
}

watch(() => route.params.id, load, { immediate: true })

watch(() => currentUser.value?.walletAddress, (val, old) => {
  if (val && val !== old && post.value) load()
})
</script>

<template>
  <div class="detail-wrap">
    <RouterLink :to="backTarget" class="back-link">
      <AppIcon name="arrow-left" />
      <span>{{ backLabel }}</span>
    </RouterLink>

    <div v-if="loading" class="state-block">正在从区块链读取帖子</div>

    <div v-else-if="error" class="state-block error">
      <p>{{ error }}</p>
      <RouterLink :to="backTarget">
        <el-button type="primary">{{ backLabel }}</el-button>
      </RouterLink>
    </div>

    <div v-else-if="post" class="detail-grid">
      <div class="detail-main">
        <article class="paper article-card">
          <div class="article-kicker post-top">
            <span class="crumb">
              <span v-if="post.pinned" class="pin-mark">
                <AppIcon name="pin" size="14" />
                <span>置顶</span>
              </span>
              <span v-if="post.isPoll" class="poll-tag">投票</span>
              <span class="b">{{ post.boardName }}</span>
              <span class="sep" aria-hidden="true">·</span>
              <span class="mono">#{{ post.id }}</span>
            </span>
            <time class="post-time" :datetime="post.createdAt">{{ formatDateTime(post.createdAt) }}</time>
          </div>

          <h1 class="article-title post-h1">{{ post.title }}</h1>

          <div class="author-row">
            <RouterLink
              v-if="post.author.id"
              :to="`/user/${post.author.id}`"
              class="avatar-link"
              aria-label="查看作者主页"
            >
              <span class="avatar avatar-post">{{ post.author.name.slice(0, 1) }}</span>
            </RouterLink>
            <span v-else class="avatar avatar-post">{{ post.author.name.slice(0, 1) }}</span>
            <RouterLink
              v-if="post.author.id"
              :to="`/user/${post.author.id}`"
              class="author-name author-link"
            >
              {{ post.author.name }}
            </RouterLink>
            <span v-else class="author-name">{{ post.author.name }}</span>
            <span v-if="hasAdminBadge(post.author.role)" class="admin-mark">管理员</span>
          </div>

          <div class="divider" role="presentation"></div>
          <div class="article-body">{{ post.content }}</div>

          <div v-if="post.poll" class="poll-box">
            <div class="poll-head">
              <span class="poll-title-label">社区投票</span>
              <span class="poll-meta">
                已投 {{ post.poll.totalVotes }} 票 · {{ post.poll.ended ? '已结束' : `截止 ${formatDateTime(new Date(post.poll.endTime * 1000).toISOString())}` }}
              </span>
            </div>
            <div class="poll-options">
              <button
                v-for="(opt, idx) in post.poll.options"
                :key="idx"
                type="button"
                class="poll-option"
                :class="{ selected: post.poll.myChoice === idx, ended: post.poll.ended }"
                :disabled="post.poll.ended || post.poll.myChoice >= 0 || actionBusy === `vote-${idx}`"
                @click="handleVote(idx)"
              >
                <span
                  class="poll-bar-fill"
                  :style="{ transform: `scaleX(${pollPercent(idx) / 100})` }"
                  aria-hidden="true"
                ></span>
                <span class="poll-option-name">
                  <span v-if="post.poll.myChoice === idx" class="poll-choice-dot" aria-hidden="true"></span>
                  <span>{{ opt }}</span>
                </span>
                <span class="poll-option-count">{{ post.poll.results[idx] }} 票 · {{ pollPercent(idx) }}%</span>
              </button>
            </div>
            <p class="poll-tip">
              {{ post.poll.ended ? '投票已结束' : post.poll.myChoice >= 0 ? `你已投票：${post.poll.options[post.poll.myChoice]}` : '每个账号只能投一次，点击选项即可投票' }}
            </p>
          </div>

          <div class="post-actions">
            <button
              type="button"
              class="reaction-btn"
              :class="{ active: post.myReaction === 1 }"
              :disabled="!!actionBusy"
              @click="handlePostReaction(1)"
            >
              <AppIcon name="thumb-up" size="16" />
              <span>赞</span>
              <span class="react-n">{{ post.likeCount }}</span>
            </button>
            <button
              type="button"
              class="reaction-btn dislike"
              :class="{ active: post.myReaction === 2 }"
              :disabled="!!actionBusy"
              @click="handlePostReaction(2)"
            >
              <AppIcon name="thumb-down" size="16" />
              <span>踩</span>
              <span class="react-n">{{ post.dislikeCount }}</span>
            </button>
            <button type="button" class="report-link-btn" @click="openReport({ targetType: 'POST', postId: post.id, label: post.title })">
              举报
            </button>
          </div>
        </article>

        <section class="paper comment-card" aria-label="评论">
          <div class="section-head c-head">
            <h2>评论</h2>
            <span class="section-count count">{{ post.commentCount }}</span>
          </div>

          <p v-if="post.comments.length === 0" class="comment-empty">暂无评论</p>

          <div v-else class="comment-list">
            <div v-for="item in post.comments" :key="item.id" class="comment-item c-item">
              <RouterLink
                v-if="item.author.id"
                :to="`/user/${item.author.id}`"
                class="avatar-link"
                aria-label="查看评论者主页"
              >
                <span class="avatar avatar-post">{{ item.author.name.slice(0, 1) }}</span>
              </RouterLink>
              <span v-else class="avatar avatar-post">{{ item.author.name.slice(0, 1) }}</span>
              <div class="comment-main c-main">
                <div class="comment-head c-top">
                  <RouterLink
                    v-if="item.author.id"
                    :to="`/user/${item.author.id}`"
                    class="author-name author-link"
                  >
                    {{ item.author.name }}
                  </RouterLink>
                  <span v-else class="author-name">{{ item.author.name }}</span>
                  <span v-if="hasAdminBadge(item.author.role)" class="admin-mark">管理员</span>
                  <time class="post-time" :datetime="item.createdAt">{{ formatDateTime(item.createdAt) }}</time>
                </div>
                <div v-if="replyParent(item)" class="reply-quote">
                  <span class="reply-quote-label">回复 @{{ replyParent(item).author.name }}</span>
                  <span class="reply-quote-text">{{ replyPreview(replyParent(item).content) }}</span>
                </div>
                <p class="comment-text c-body">{{ item.content }}</p>
                <div class="comment-actions c-acts">
                  <button
                    type="button"
                    class="comment-action-btn"
                    :class="{ active: item.myReaction === 1 }"
                    :disabled="!!actionBusy"
                    @click="handleCommentReaction(item, 1)"
                  >
                    <AppIcon name="thumb-up" size="14" />
                    <span>赞 {{ item.likeCount }}</span>
                  </button>
                  <button
                    type="button"
                    class="comment-action-btn dislike"
                    :class="{ active: item.myReaction === 2 }"
                    :disabled="!!actionBusy"
                    @click="handleCommentReaction(item, 2)"
                  >
                    <AppIcon name="thumb-down" size="14" />
                    <span>踩 {{ item.dislikeCount }}</span>
                  </button>
                  <button type="button" class="comment-action-btn" @click="startReply(item)">回复</button>
                  <button type="button" class="comment-action-btn report" @click="openReport({ targetType: 'COMMENT', postId: post.id, commentId: item.id, label: `#${item.id}` })">举报</button>
                </div>
              </div>
            </div>
          </div>

          <div v-if="isLoggedIn" class="comment-form">
            <div v-if="replyTarget" class="post-modal-reply-banner comment-reply-banner">
              <span class="reply-banner-text">回复 @{{ replyTarget.author.name }}：{{ replyPreview(replyTarget.content) }}</span>
              <button type="button" class="reply-cancel" @click="cancelReply">取消回复</button>
            </div>
            <label class="field-label" for="comment-input">{{ replyTarget ? '发表回复' : '发表评论' }}</label>
            <el-input
              id="comment-input"
              v-model="commentText"
              type="textarea"
              :rows="3"
              resize="vertical"
              :placeholder="replyTarget ? `回复 @${replyTarget.author.name}...` : '写下你的评论，发布时由钱包签名写入链上'"
            />
            <p v-if="overLimit" class="field-error" role="alert">评论不能超过 1500 字节</p>
            <div class="form-actions">
              <el-button type="primary" :loading="submitting" :disabled="!canSubmit" @click="submitComment">
                {{ replyTarget ? '签名并回复' : '签名并发表' }}
              </el-button>
            </div>
          </div>

          <div v-else class="comment-login-tip c-login">
            <span>登录后即可使用钱包签名发表评论</span>
            <el-button type="primary" size="small" @click="goLogin">去登录</el-button>
          </div>
        </section>
      </div>

      <aside class="rail" aria-label="链上存证与作者">
        <div class="plate">
          <div class="plate-head">
            <span class="live-dot" :class="{ fail: verifyResult && !verifyResult.ok }" aria-hidden="true"></span>
            <span class="plate-title">链上存证</span>
            <span class="plate-sub">{{ verifyResult ? (verifyResult.ok ? '核验通过' : '核验未通过') : '已写入智能合约' }}</span>
            <button type="button" class="plate-btn" :disabled="verifying" @click="runVerify">
              {{ verifying ? '核验中…' : verifyResult ? '重新核验' : '核验' }}
            </button>
          </div>
          <p v-if="verifyResult" class="plate-result" :class="verifyResult.ok ? 'ok' : 'fail'" role="status">
            {{ verifyResult.ok ? '标题、正文、作者与链上一致' : `核验未通过：${verifyResult.error}` }}
          </p>
          <div class="plate-rows">
            <div class="kv">
              <span class="k">交易哈希</span>
              <span class="v" :title="post.txHash || ''">{{ post.txHash || '—' }}</span>
            </div>
            <div class="kv">
              <span class="k">区块高度</span>
              <span class="v">{{ post.blockNumber ? `#${post.blockNumber}` : '—' }}</span>
            </div>
            <div class="kv">
              <span class="k">Forum 合约</span>
              <span class="v" :title="CONTRACT_ADDRESS">{{ CONTRACT_ADDRESS }}</span>
            </div>
          </div>
        </div>
        <p class="plate-note">数据直读 Hardhat 本地链（chainId 31337），不经过中心化数据库。点「核验」会重新读取合约里的标题、正文与作者。</p>

        <div class="paper author-card">
          <RouterLink
            v-if="post.author.id"
            :to="`/user/${post.author.id}`"
            class="avatar-link"
            aria-label="查看作者主页"
          >
            <span class="avatar avatar-post">{{ post.author.name.slice(0, 1) }}</span>
          </RouterLink>
          <span v-else class="avatar avatar-post">{{ post.author.name.slice(0, 1) }}</span>
          <div class="ac-main">
            <div class="ac-k">作者</div>
            <div class="ac-n">{{ post.author.name }}</div>
          </div>
          <RouterLink v-if="post.author.id" :to="`/user/${post.author.id}`" class="ac-go">
            <span>个人主页</span>
            <AppIcon name="chevron-right" size="14" />
          </RouterLink>
        </div>
      </aside>
    </div>

    <ReportDialog v-model="reportVisible" :target="reportTarget" />
  </div>
</template>
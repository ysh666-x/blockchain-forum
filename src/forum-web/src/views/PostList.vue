<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { BOARDS, CONTRACT_ADDRESS, chainErrorMessage, fetchBoardCounts, fetchPostsFromChain } from '../chain/forum'
import { formatDateTime, hasAdminBadge } from '../utils/format'
import AppIcon from '../components/AppIcon.vue'

const router = useRouter()
const posts = ref([])
const total = ref(0)
const page = ref(1)
const size = 10
const selectedCategory = ref(0)
const loading = ref(true)
const switching = ref(false)
const viewTick = ref(0)
const error = ref('')
const boardCounts = ref(null)

const pinnedPosts = computed(() => posts.value.filter((p) => p.pinned))
const regularPosts = computed(() => posts.value.filter((p) => !p.pinned))
const boardTabs = computed(() => BOARDS.filter((b) => b.id !== 5))
const noticeBoard = computed(() => BOARDS.find((b) => b.id === 5))

function rowIndex(i) {
  const n = (page.value - 1) * size + pinnedPosts.value.length + i + 1
  return String(n).padStart(2, '0')
}

async function load(initial = false) {
  if (initial) {
    loading.value = true
  } else {
    switching.value = true
  }
  error.value = ''
  try {
    const data = await fetchPostsFromChain({ page: page.value, size, category: selectedCategory.value })
    posts.value = data.records
    total.value = data.total
    viewTick.value += 1
  } catch (e) {
    error.value = chainErrorMessage(e, '无法从区块链读取帖子')
  } finally {
    loading.value = false
    switching.value = false
  }
}

function onPageChange(nextPage) {
  page.value = nextPage
  load()
}

function selectCategory(id) {
  if (selectedCategory.value === id) return
  selectedCategory.value = id
  page.value = 1
  load()
}

function retry() {
  load(posts.value.length === 0)
  loadBoardCounts()
}

async function loadBoardCounts() {
  try {
    boardCounts.value = await fetchBoardCounts()
  } catch (e) {
    boardCounts.value = null
  }
}

onMounted(() => {
  load(true)
  loadBoardCounts()
})
</script>

<template>
  <header class="masthead">
    <div class="masthead-copy">
      <h1 class="mast-title">讨论广场</h1>
      <p class="mast-sub">发帖、评论、赞踩与投票全部写入 Forum 智能合约，页面直接读取链上数据。</p>
    </div>
    <el-button type="primary" size="large" class="mast-action" @click="router.push('/new')">
      <AppIcon name="plus" />
      <span>发布新帖</span>
    </el-button>
  </header>

  <div class="boardbar" role="tablist" aria-label="帖子板块">
    <div class="board-tabs">
      <button
        type="button"
        role="tab"
        class="board-tab"
        :class="{ active: selectedCategory === 0 }"
        :aria-selected="selectedCategory === 0"
        @click="selectCategory(0)"
      >
        全部
        <span v-if="boardCounts" class="tab-count mono">{{ boardCounts.total }}</span>
      </button>
      <button
        v-for="b in boardTabs"
        :key="b.id"
        type="button"
        role="tab"
        class="board-tab"
        :class="{ active: selectedCategory === b.id }"
        :aria-selected="selectedCategory === b.id"
        :title="b.desc"
        @click="selectCategory(b.id)"
      >
        {{ b.name }}
        <span v-if="boardCounts" class="tab-count mono">{{ boardCounts.byBoard[b.id] ?? 0 }}</span>
      </button>
    </div>
    <button
      v-if="noticeBoard"
      type="button"
      role="tab"
      class="board-tab board-notice"
      :class="{ active: selectedCategory === noticeBoard.id }"
      :aria-selected="selectedCategory === noticeBoard.id"
      :title="noticeBoard.desc"
      @click="selectCategory(noticeBoard.id)"
    >
      {{ noticeBoard.name }}
      <span v-if="boardCounts" class="tab-count mono">{{ boardCounts.byBoard[noticeBoard.id] ?? 0 }}</span>
    </button>
  </div>

  <div v-if="loading" class="sheet sk-sheet" role="status" aria-live="polite">
    <span class="visually-hidden">正在从区块链读取帖子</span>
    <div v-for="n in 4" :key="n" class="sk-row" aria-hidden="true">
      <span class="sk sk-idx"></span>
      <div class="sk-body">
        <span class="sk sk-meta"></span>
        <span class="sk sk-title"></span>
        <span class="sk sk-text"></span>
        <span class="sk sk-foot"></span>
      </div>
    </div>
  </div>

  <div v-else-if="error" class="state-block error">
    <p>{{ error }}</p>
    <el-button type="primary" @click="retry">重试</el-button>
  </div>

  <Transition v-else name="board-swap" mode="out-in">
    <div
      :key="`${selectedCategory}-${page}-${viewTick}`"
      class="board-stage"
      :class="{ 'is-switching': switching }"
    >
      <div v-if="posts.length === 0" class="empty-block">
        <p>{{ selectedCategory === 0 ? '链上还没有帖子' : '这个板块还没有帖子，来发第一篇吧' }}</p>
        <el-button type="primary" @click="router.push('/new')">
          <AppIcon name="plus" />
          <span>发布第一篇</span>
        </el-button>
      </div>

      <div v-else class="feed post-feed">
        <div v-if="pinnedPosts.length > 0" class="post-pinned-list">
          <article v-for="post in pinnedPosts" :key="post.id" class="post-card is-pinned">
            <div class="post-meta">
              <div class="post-meta-left">
                <span class="pin-mark">
                  <AppIcon name="pin" size="14" />
                  <span>置顶</span>
                </span>
                <span class="board-tag">{{ post.boardName }}</span>
                <span v-if="post.isPoll" class="poll-tag">投票</span>
              </div>
              <time class="post-time" :datetime="post.createdAt">{{ formatDateTime(post.createdAt) }}</time>
            </div>

            <RouterLink :to="`/post/${post.id}`" class="post-card-link">
              <h2 class="post-title">{{ post.title }}</h2>
            </RouterLink>
            <p class="post-excerpt">{{ post.excerpt }}</p>

            <div class="post-foot">
              <div class="post-meta-left">
                <RouterLink
                  v-if="post.author.id"
                  :to="`/user/${post.author.id}`"
                  class="avatar-link"
                  aria-label="查看作者主页"
                >
                  <span class="avatar avatar-xs">{{ post.author.name.slice(0, 1) }}</span>
                </RouterLink>
                <span v-else class="avatar avatar-xs">{{ post.author.name.slice(0, 1) }}</span>
                <span class="author-name">{{ post.author.name }}</span>
                <span v-if="hasAdminBadge(post.author.role)" class="admin-mark">管理员</span>
              </div>
              <span class="post-foot-right">
                <span class="stat like-count" :aria-label="`${post.likeCount} 个赞`">
                  <AppIcon name="thumb-up" size="14" />
                  <span class="mono">{{ post.likeCount }}</span>
                </span>
                <span class="stat comment-count" :aria-label="`${post.commentCount} 条评论`">
                  <AppIcon name="message" size="14" />
                  <span class="mono">{{ post.commentCount }}</span>
                </span>
              </span>
            </div>
          </article>
        </div>

        <div v-if="regularPosts.length > 0" class="sheet post-group-list">
          <article v-for="(post, i) in regularPosts" :key="post.id" class="row post-card">
            <div class="idx" aria-hidden="true">{{ rowIndex(i) }}</div>
            <div class="row-body">
              <div class="row-meta post-meta">
                <div class="row-meta-left post-meta-left">
                  <RouterLink
                    v-if="post.author.id"
                    :to="`/user/${post.author.id}`"
                    class="avatar-link"
                    aria-label="查看作者主页"
                  >
                    <span class="avatar avatar-xs">{{ post.author.name.slice(0, 1) }}</span>
                  </RouterLink>
                  <span v-else class="avatar avatar-xs">{{ post.author.name.slice(0, 1) }}</span>
                  <span class="author-name">{{ post.author.name }}</span>
                  <span v-if="hasAdminBadge(post.author.role)" class="admin-mark">管理员</span>
                  <span class="meta-sep" aria-hidden="true">·</span>
                  <span class="board-tag">{{ post.boardName }}</span>
                  <span v-if="post.isPoll" class="poll-tag">投票</span>
                </div>
                <time class="post-time" :datetime="post.createdAt">{{ formatDateTime(post.createdAt) }}</time>
              </div>

              <RouterLink :to="`/post/${post.id}`" class="post-card-link">
                <h2 class="row-title post-title">{{ post.title }}</h2>
              </RouterLink>
              <p class="row-excerpt post-excerpt">{{ post.excerpt }}</p>

              <div class="row-foot post-foot">
                <span class="stat like-count" :aria-label="`${post.likeCount} 个赞`">
                  <AppIcon name="thumb-up" size="14" />
                  <span class="mono">{{ post.likeCount }}</span>
                </span>
                <span class="stat comment-count" :aria-label="`${post.commentCount} 条评论`">
                  <AppIcon name="message" size="14" />
                  <span class="mono">{{ post.commentCount }}</span>
                </span>
              </div>
            </div>
          </article>
        </div>
      </div>

      <div v-if="posts.length > 0" class="pager">
        <span class="pager-total">共 <span class="mono">{{ total }}</span> 篇</span>
        <el-pagination
          v-if="total > size"
          layout="prev, pager, next"
          :total="total"
          :page-size="size"
          :current-page="page"
          @current-change="onPageChange"
        />
      </div>
    </div>
  </Transition>

  <footer class="foot">
    <span>链上社区 · Forum 合约 <span class="mono">{{ CONTRACT_ADDRESS }}</span></span>
    <span class="mono">Hardhat 本地链 · chainId 31337</span>
  </footer>
</template>
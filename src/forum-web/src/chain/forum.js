import { Contract, JsonRpcProvider, Wallet } from 'ethers'
import artifact from './Forum.abi.json'
import { fetchUserByWallet } from '../api/forum'

export const RPC_URL = import.meta.env.VITE_CHAIN_RPC_URL || 'http://127.0.0.1:8545'
export const CHAIN_ID = 31337
export const CONTRACT_ADDRESS =
  import.meta.env.VITE_FORUM_CONTRACT_ADDRESS || '0x5FbDB2315678afecb367f032d93F642f64180aa3'
export const SIGN_KEY_STORAGE = 'forum_sign_key'

export const BOARDS = [
  { id: 1, name: '区块链技术', desc: '智能合约、钱包与链上存储' },
  { id: 2, name: '项目开发', desc: '需求、设计、接口与联调' },
  { id: 3, name: '学习交流', desc: '课程笔记、技术分享与问答' },
  { id: 4, name: '校园生活', desc: '校园活动与日常交流' },
  { id: 6, name: '闲聊灌水', desc: '轻松话题自由讨论' },
  { id: 5, name: '公告通知', desc: '课程与小组公告' },
]

export const ADMIN_ADDRESS = '0xf39fd6e51aad88f6f4ce6ab8827279cfffb92266'

export function boardName(id) {
  return BOARDS.find((b) => b.id === Number(id))?.name || '未分类'
}

export const provider = new JsonRpcProvider(RPC_URL, CHAIN_ID, { staticNetwork: true })
export const readContract = new Contract(CONTRACT_ADDRESS, artifact.abi, provider)

const authorCache = new Map()

export function shortWallet(address) {
  if (!address) return ''
  return `${address.slice(0, 6)}…${address.slice(-4)}`
}

export async function resolveAuthor(address) {
  if (!address) {
    return { id: null, name: '未知用户', role: '', walletAddress: '' }
  }
  const key = address.toLowerCase()
  if (authorCache.has(key)) {
    return authorCache.get(key)
  }
  let author
  try {
    const user = await fetchUserByWallet(address)
    author = {
      id: user.id,
      name: user.name,
      role: user.role,
      walletAddress: user.walletAddress || address,
    }
  } catch (e) {
    if (address.toLowerCase() === ADMIN_ADDRESS) {
      author = { id: null, name: '系统管理员', role: '管理员', walletAddress: address }
    } else {
      author = {
        id: null,
        name: shortWallet(address),
        role: '',
        walletAddress: address,
      }
    }
  }
  authorCache.set(key, author)
  return author
}

function isoFromSec(value) {
  return new Date(Number(value) * 1000).toISOString()
}

function buildExcerpt(content) {
  const flat = String(content || '').replace(/\s+/g, ' ').trim()
  return flat.length > 90 ? `${flat.slice(0, 90)}…` : flat
}

function buildPost(row, author, commentCount, meta = {}) {
  const content = String(row.content || '')
  return {
    id: Number(row.id),
    category: Number(row.category || 0),
    boardName: boardName(row.category),
    title: String(row.title || ''),
    content,
    excerpt: buildExcerpt(content),
    createdAt: isoFromSec(row.createdAt),
    author: {
      id: author.id,
      name: author.name,
      role: author.role,
      walletAddress: author.walletAddress,
    },
    commentCount,
    pinned: Boolean(row.pinned),
    likeCount: Number(meta.likeCount || 0),
    dislikeCount: Number(meta.dislikeCount || 0),
    myReaction: Number(meta.myReaction || 0),
    isPoll: Boolean(meta.isPoll),
    poll: meta.poll || null,
    txHash: meta.txHash || '',
    blockNumber: meta.blockNumber || 0,
  }
}

export async function fetchBoardCounts() {
  const [total, ...counts] = await Promise.all([
    readContract.postCount(),
    ...BOARDS.map((b) => readContract.categoryPostCount(b.id)),
  ])
  const byBoard = {}
  BOARDS.forEach((b, i) => {
    byBoard[b.id] = Number(counts[i])
  })
  return { total: Number(total), byBoard }
}

export async function fetchPostsFromChain({ page = 1, size = 10, category = 0 } = {}) {
  const categoryId = Number(category) || 0
  const totalAll = categoryId > 0
    ? Number(await readContract.categoryPostCount(categoryId))
    : Number(await readContract.postCount())
  if (totalAll === 0) {
    return { records: [], total: 0 }
  }
  const rows = categoryId > 0
    ? await readContract.getPostsByCategory(categoryId, 0, totalAll)
    : await readContract.getPosts(0, totalAll)
  // 置顶优先，其余按最新在前
  const sorted = [...rows].sort((a, b) => Number(Boolean(b.pinned)) - Number(Boolean(a.pinned)) || Number(b.id) - Number(a.id))
  const total = sorted.length
  const offset = (page - 1) * size
  const pageRows = sorted.slice(offset, offset + size)
  const records = []
  for (const row of pageRows) {
    const author = await resolveAuthor(row.author)
    const [commentCount, likes, dislikes] = await Promise.all([
      readContract.commentCountByPost(row.id),
      readContract.postLikes(row.id),
      readContract.postDislikes(row.id),
    ])
    let isPoll = false
    try { isPoll = Boolean(await readContract.isPollPost(row.id)) } catch (e) { isPoll = false }
    records.push(buildPost(row, author, Number(commentCount), {
      likeCount: Number(likes),
      dislikeCount: Number(dislikes),
      isPoll,
    }))
  }
  return { records, total }
}

export async function fetchAdminPosts() {
  const total = Number(await readContract.postCount())
  if (total === 0) return []
  const rows = await readContract.getPosts(0, total)
  const posts = []
  for (const row of rows) {
    const author = await resolveAuthor(row.author)
    posts.push(buildPost(row, author, Number(await readContract.commentCountByPost(row.id))))
  }
  return posts.sort((a, b) => Number(b.pinned) - Number(a.pinned) || b.id - a.id)
}

export async function fetchPostsByAuthor(address, limit = 5) {
  if (!address) return []
  const rows = await readContract.getPostsByAuthor(address)
  const author = await resolveAuthor(address)
  const posts = []
  for (const row of rows.slice(0, limit)) {
    const commentCount = Number(await readContract.commentCountByPost(row.id))
    posts.push(buildPost(row, author, commentCount))
  }
  return posts
}

export async function fetchPostFromChain(id, viewerAddress = '') {
  const postId = Number(id)
  if (!Number.isInteger(postId) || postId <= 0) {
    throw new Error('帖子不存在')
  }
  let raw
  try {
    raw = await readContract.getPost(postId)
  } catch (e) {
    throw new Error('帖子不存在')
  }
  const author = await resolveAuthor(raw.author)

  const [postEvents, commentEvents, rawComments, postLikes, postDislikes] = await Promise.all([
    readContract.queryFilter(readContract.filters.PostCreated()),
    readContract.queryFilter(readContract.filters.CommentAdded()),
    readContract.getComments(postId),
    readContract.postLikes(postId),
    readContract.postDislikes(postId),
  ])
  const postMeta = new Map(
    postEvents.map((log) => [
      Number(log.args.id),
      { txHash: log.transactionHash, blockNumber: log.blockNumber },
    ]),
  )
  const commentMeta = new Map(
    commentEvents.map((log) => [
      Number(log.args.id),
      { txHash: log.transactionHash, blockNumber: log.blockNumber },
    ]),
  )

  const viewer = viewerAddress && /^0x[0-9a-fA-F]{40}$/.test(viewerAddress) ? viewerAddress : ''
  let myReaction = 0
  if (viewer) {
    try { myReaction = Number(await readContract.postReaction(postId, viewer)) } catch (e) { myReaction = 0 }
  }

  let poll = null
  try {
    const isPoll = Boolean(await readContract.isPollPost(postId))
    if (isPoll) {
      const [pollData, results] = await Promise.all([
        readContract.getPoll(postId),
        readContract.getPollResults(postId),
      ])
      const options = Array.from(pollData.options).map((v) => String(v))
      const counts = Array.from(results).map((v) => Number(v))
      let myChoice = -1
      if (viewer) {
        try {
          const choice = Number(await readContract.getPollVoterChoice(postId, viewer))
          myChoice = choice > 0 ? choice - 1 : -1
        } catch (e) { myChoice = -1 }
      }
      const endTime = Number(pollData.endTime)
      poll = {
        options,
        results: counts,
        totalVotes: Number(pollData.totalVotes),
        endTime,
        ended: Math.floor(Date.now() / 1000) > endTime,
        myChoice,
      }
    }
  } catch (e) {
    poll = null
  }

  const comments = []
  for (const row of rawComments) {
    const commentAuthor = await resolveAuthor(row.author)
    const meta = commentMeta.get(Number(row.id)) || {}
    const [likes, dislikes] = await Promise.all([
      readContract.commentLikes(row.id),
      readContract.commentDislikes(row.id),
    ])
    let commentReaction = 0
    if (viewer) {
      try { commentReaction = Number(await readContract.commentReaction(row.id, viewer)) } catch (e) { commentReaction = 0 }
    }
    comments.push({
      id: Number(row.id),
      postId: Number(row.postId),
      content: String(row.content || ''),
      replyToId: Number(row.replyToId || 0),
      createdAt: isoFromSec(row.createdAt),
      author: {
        id: commentAuthor.id,
        name: commentAuthor.name,
        role: commentAuthor.role,
        walletAddress: commentAuthor.walletAddress,
      },
      likeCount: Number(likes),
      dislikeCount: Number(dislikes),
      myReaction: commentReaction,
      txHash: meta.txHash || '',
      blockNumber: meta.blockNumber || 0,
    })
  }

  const meta = postMeta.get(postId) || {}
  return {
    ...buildPost(raw, author, comments.length, {
      ...meta,
      likeCount: Number(postLikes),
      dislikeCount: Number(postDislikes),
      myReaction,
      poll,
    }),
    comments,
  }
}

function getSigningWallet() {
  const privateKey = sessionStorage.getItem(SIGN_KEY_STORAGE) || ''
  if (!privateKey) {
    throw new Error('当前会话缺少签名私钥，请退出后重新登录')
  }
  return new Wallet(privateKey, provider)
}

export async function createPostOnChain(category, title, content) {
  const wallet = getSigningWallet()
  const contract = readContract.connect(wallet)
  const tx = await contract.createPost(Number(category), title, content)
  const receipt = await tx.wait()
  let postId = 0
  for (const log of receipt.logs) {
    try {
      const parsed = contract.interface.parseLog(log)
      if (parsed?.name === 'PostCreated') {
        postId = Number(parsed.args.id)
        break
      }
    } catch (e) {
      // 跳过非本合约事件
    }
  }
  if (!postId) {
    postId = Number(await readContract.postCount())
  }
  return { id: postId, txHash: receipt.hash, blockNumber: receipt.blockNumber }
}

export async function addCommentOnChain(postId, content, replyToId = 0) {
  const wallet = getSigningWallet()
  const contract = readContract.connect(wallet)
  const targetId = Number(replyToId) || 0
  const tx = targetId > 0
    ? await contract.addCommentWithReply(Number(postId), content, targetId)
    : await contract.addComment(Number(postId), content)
  const receipt = await tx.wait()
  let commentId = 0
  for (const log of receipt.logs) {
    try {
      const parsed = contract.interface.parseLog(log)
      if (parsed?.name === 'CommentAdded') {
        commentId = Number(parsed.args.id)
        break
      }
    } catch (e) {
      // 跳过非本合约事件
    }
  }
  return { id: commentId, txHash: receipt.hash, blockNumber: receipt.blockNumber }
}

export async function reactPostOnChain(postId, reaction) {
  const wallet = getSigningWallet()
  const contract = readContract.connect(wallet)
  const tx = Number(reaction) === 1
    ? await contract.likePost(Number(postId))
    : await contract.dislikePost(Number(postId))
  const receipt = await tx.wait()
  return { txHash: receipt.hash }
}

export async function reactCommentOnChain(commentId, reaction) {
  const wallet = getSigningWallet()
  const contract = readContract.connect(wallet)
  const tx = Number(reaction) === 1
    ? await contract.likeComment(Number(commentId))
    : await contract.dislikeComment(Number(commentId))
  const receipt = await tx.wait()
  return { txHash: receipt.hash }
}

export async function voteOnChain(postId, optionIndex) {
  const wallet = getSigningWallet()
  const contract = readContract.connect(wallet)
  const tx = await contract.vote(Number(postId), Number(optionIndex))
  const receipt = await tx.wait()
  return { txHash: receipt.hash }
}

export async function verifyPostOnChain(postId) {
  const raw = await readContract.getPost(Number(postId))
  const author = await resolveAuthor(raw.author)
  return {
    id: Number(raw.id),
    title: String(raw.title || ''),
    content: String(raw.content || ''),
    createdAt: isoFromSec(raw.createdAt),
    authorAddress: raw.author,
    authorName: author.name,
  }
}

export function chainErrorMessage(error, fallback = '链上操作失败') {
  const code = error?.code || ''
  const message = error?.shortMessage || error?.reason || error?.message || ''
  if (code === 'ACTION_REJECTED' || /user rejected|user denied/i.test(message)) {
    return '已取消签名'
  }
  if (/not registered/i.test(message)) {
    return '当前钱包未加入链上白名单，无法发帖或评论'
  }
  if (/post too frequent/i.test(message)) {
    return '发帖太频繁了，请稍后再试（每 30 秒最多发 1 篇）'
  }
  if (/comment too frequent/i.test(message)) {
    return '评论太频繁了，请稍后再试（每 10 秒最多发 1 条）'
  }
  if (/invalid reply target/i.test(message)) {
    return '被回复的评论不存在，请刷新后重试'
  }
  if (/already voted/i.test(message)) {
    return '你已经投过票了'
  }
  if (/poll ended/i.test(message)) {
    return '投票已结束'
  }
  if (/poll not found/i.test(message)) {
    return '投票不存在'
  }
  if (/invalid option/i.test(message)) {
    return '投票选项无效'
  }
  if (/comment not found/i.test(message)) {
    return '评论不存在，请刷新后重试'
  }
  if (/invalid category/i.test(message)) {
    return '请选择帖子板块'
  }
  if (/title length/i.test(message)) {
    return '标题不能为空且不能超过 150 字节'
  }
  if (/content length/i.test(message)) {
    return '正文不能为空且不能超过 4500 字节'
  }
  if (/comment length/i.test(message)) {
    return '评论不能为空且不能超过 1500 字节'
  }
  if (/post not found/i.test(message)) {
    return '帖子不存在或尚未上链'
  }
  if (/could not connect|fetch failed|ECONNREFUSED|network/i.test(message)) {
    return '无法连接区块链节点，请先启动 Hardhat 节点并部署合约'
  }
  return message || fallback
}

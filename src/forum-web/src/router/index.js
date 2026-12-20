import { createRouter, createWebHashHistory } from 'vue-router'
import PostList from '../views/PostList.vue'
import PostDetail from '../views/PostDetail.vue'
import NewPost from '../views/NewPost.vue'
import UserPage from '../views/UserPage.vue'
import MessagesPage from '../views/MessagesPage.vue'
import ChatPage from '../views/ChatPage.vue'
import LoginPage from '../views/LoginPage.vue'
import RegisterPage from '../views/RegisterPage.vue'
import FeedbackPage from '../views/FeedbackPage.vue'
import AdminLoginPage from '../views/AdminLoginPage.vue'
import AdminDashboard from '../views/AdminDashboard.vue'

const routes = [
  { path: '/', name: 'post-list', component: PostList, meta: { depth: 0, title: '讨论广场' } },
  { path: '/post/:id', name: 'post-detail', component: PostDetail, meta: { depth: 2, title: '帖子详情' } },
  { path: '/new', name: 'new-post', component: NewPost, meta: { depth: 1, requiresAuth: true, title: '发布帖子' } },
  { path: '/user/:id', name: 'user-page', component: UserPage, meta: { depth: 1, title: '个人主页' } },
  { path: '/messages', name: 'messages', component: MessagesPage, meta: { depth: 1, requiresAuth: true, title: '消息' } },
  { path: '/feedback', name: 'feedback', component: FeedbackPage, meta: { depth: 1, requiresAuth: true, title: '意见反馈' } },
  { path: '/messages/:peerId', name: 'chat', component: ChatPage, meta: { depth: 2, requiresAuth: true, title: '私信对话' } },
  { path: '/login', name: 'login', component: LoginPage, meta: { depth: 1, title: '钱包登录' } },
  { path: '/register', name: 'register', component: RegisterPage, meta: { depth: 1, title: '白名单注册' } },
  { path: '/admin/login', name: 'admin-login', component: AdminLoginPage, meta: { depth: 1, title: '管理员登录' } },
  { path: '/admin', name: 'admin-dashboard', component: AdminDashboard, meta: { depth: 1, requiresAdmin: true, title: '管理工作台' } },
  { path: '/:pathMatch(.*)*', redirect: '/' },
]

const router = createRouter({
  history: createWebHashHistory(),
  routes,
  scrollBehavior() {
    return { top: 0 }
  },
})

router.beforeEach((to) => {
  if (to.meta.requiresAdmin && !localStorage.getItem('forum_admin_token')) {
    return { path: '/admin/login' }
  }
  if (to.meta.requiresAuth && !localStorage.getItem('forum_auth_token')) {
    return { path: '/login', query: { redirect: to.fullPath } }
  }
  return true
})

router.afterEach((to) => {
  document.title = to.meta?.title ? `${to.meta.title} · 链上社区` : '链上社区'
})

export default router

import axios from 'axios'

const adminHttp = axios.create({
  baseURL: '/api',
  timeout: 20000,
})

adminHttp.interceptors.request.use((config) => {
  const token = localStorage.getItem('forum_admin_token')
  if (token) {
    config.headers = config.headers || {}
    config.headers.Authorization = `Bearer ${token}`
  }
  return config
})

adminHttp.interceptors.response.use(
  (response) => {
    const body = response.data
    if (body && body.code === 0) {
      return body.data
    }
    return Promise.reject(new Error(body?.message || '请求失败'))
  },
  (error) => {
    let message = '网络异常，请确认后端服务已启动'
    if (error.code === 'ECONNABORTED') {
      message = '请求超时，请稍后重试'
    } else if (error.response?.data?.message) {
      message = error.response.data.message
    }
    return Promise.reject(new Error(message))
  },
)

export const adminLogin = (data) => adminHttp.post('/admin/login', data)

export const adminMe = () => adminHttp.get('/admin/me')

export const adminLogoutApi = () => adminHttp.post('/admin/logout')

export const adminFetchUsers = () => adminHttp.get('/admin/users')

export const adminUpdateUser = (id, data) => adminHttp.put(`/admin/users/${id}`, data)

export const adminUpdateAllInviteCodes = (inviteCode) =>
  adminHttp.post('/admin/invite-code', { inviteCode })

export const adminPublishAnnouncement = (data) => adminHttp.post('/admin/announcements', data)

export const adminSetPostPin = (postId, pinned) => adminHttp.put(`/admin/posts/${postId}/pin`, { pinned })

export const adminAddWhitelist = (data) => adminHttp.post('/admin/whitelist', data)

export const adminDeleteWhitelist = (customerId) => adminHttp.delete(`/admin/whitelist/${customerId}`)

export const adminAddComment = (postId, content, replyToId = 0) =>
  adminHttp.post(`/admin/posts/${postId}/comments`, { content, replyToId })

export const adminCreatePoll = (data) => adminHttp.post('/admin/polls', data)

export const adminFetchReports = () => adminHttp.get('/admin/reports')

export const adminUpdateReportStatus = (id, status) => adminHttp.put(`/admin/reports/${id}`, { status })

export const adminFetchFeedback = () => adminHttp.get('/admin/feedback')

export const adminReplyFeedback = (id, reply) => adminHttp.put(`/admin/feedback/${id}/reply`, { reply })

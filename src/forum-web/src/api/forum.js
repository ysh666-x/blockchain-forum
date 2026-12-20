import http from './http'

export const registerWallet = (data) => http.post('/auth/register', data)

export const fetchNonce = (walletAddress) => http.post('/auth/nonce', { walletAddress })

export const loginWithSignature = (data) => http.post('/auth/login', data)

export const fetchMe = () => http.get('/auth/me')

export const logoutRequest = () => http.post('/auth/logout')

export const fetchUser = (id) => http.get(`/users/${id}`)

export const fetchUserByWallet = (address) => http.get('/users/by-wallet', { params: { address } })

export const fetchConversations = (userId) => http.get('/messages/conversations', { params: { userId } })

export const fetchChat = (userId, peerId) => http.get(`/messages/${peerId}`, { params: { userId } })

export const sendMessage = (peerId, data) => http.post(`/messages/${peerId}`, data)

export const fetchUnread = (userId) => http.get('/messages/unread', { params: { userId } })

export const fetchNotifications = (userId) => http.get('/notifications', { params: { userId } })

export const readNotification = (id, userId) => http.post(`/notifications/${id}/read`, { userId })

export const readAllNotifications = (userId) => http.post('/notifications/read-all', { userId })

export const submitReport = (data) => http.post('/reports', data)

export const submitFeedback = (data) => http.post('/feedback', data)

export const fetchMyFeedback = () => http.get('/feedback/mine')

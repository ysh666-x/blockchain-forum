function parseDate(value) {
  if (!value) return null
  if (typeof value === 'number') {
    const ms = value < 1e12 ? value * 1000 : value
    const date = new Date(ms)
    return Number.isNaN(date.getTime()) ? null : date
  }
  const date = new Date(String(value).replace(' ', 'T'))
  return Number.isNaN(date.getTime()) ? null : date
}

export function formatDateTime(value) {
  if (!value) return ''
  const date = parseDate(value)
  if (!date) return String(value)
  const pad = (n) => String(n).padStart(2, '0')
  return `${date.getFullYear()}-${pad(date.getMonth() + 1)}-${pad(date.getDate())} ${pad(date.getHours())}:${pad(date.getMinutes())}`
}

export function formatShortTime(value) {
  if (!value) return ''
  const date = parseDate(value)
  if (!date) return String(value)
  const now = new Date()
  const pad = (n) => String(n).padStart(2, '0')
  const sameDay =
    date.getFullYear() === now.getFullYear() &&
    date.getMonth() === now.getMonth() &&
    date.getDate() === now.getDate()
  if (sameDay) return `${pad(date.getHours())}:${pad(date.getMinutes())}`
  const yesterday = new Date(now)
  yesterday.setDate(now.getDate() - 1)
  const isYesterday =
    date.getFullYear() === yesterday.getFullYear() &&
    date.getMonth() === yesterday.getMonth() &&
    date.getDate() === yesterday.getDate()
  if (isYesterday) return `昨天 ${pad(date.getHours())}:${pad(date.getMinutes())}`
  return `${pad(date.getMonth() + 1)}-${pad(date.getDate())}`
}

export function formatDate(value) {
  if (!value) return ''
  const date = parseDate(value)
  if (!date) return String(value)
  const pad = (n) => String(n).padStart(2, '0')
  return `${date.getFullYear()}-${pad(date.getMonth() + 1)}-${pad(date.getDate())}`
}

export function shortAddress(address) {
  if (!address) return '未绑定钱包地址'
  return address.length > 14 ? `${address.slice(0, 8)}…${address.slice(-4)}` : address
}

export function utf8Bytes(text) {
  return new TextEncoder().encode(text || '').length
}

export function hasAdminBadge(role) {
  return role === '甲方评审人员' || role === '管理员'
}

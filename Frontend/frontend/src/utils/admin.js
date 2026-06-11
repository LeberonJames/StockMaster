export const getAdminUserId = () => sessionStorage.getItem('user_id') || ''

export const isAdminUser = () => sessionStorage.getItem('user_role') === 'ADMIN'

export const formatDateTime = (time) => {
  if (!time) return ''
  return String(time).replace('T', ' ').substring(0, 19)
}

export const formatNumber = (value) => {
  if (value == null || value === '') return '0'
  return Number(value).toLocaleString()
}

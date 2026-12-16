import upload from '@/utils/upload'
import request from '@/utils/request'

// 用户密码重置
export function updateUserPwd(oldPassword, newPassword) {
  const data = {
    oldPassword,
    newPassword
  }
  return request({
    url: '/system/user/profile/updatePwd',
    method: 'put',
    data: data
  })
}

// 查询用户个人信息
export function getUserProfile() {
  return request({
    url: '/system/user/profile',
    method: 'get'
  })
}

// 修改用户个人信息
export function updateUserProfile(data) {
  return request({
    url: '/system/user/profile',
    method: 'put',
    data: data
  })
}

// 用户头像上传
export async function uploadAvatar(filePath) {
  const { data: token } = await request({
    url: '/common/uploadToken',
    method: 'post',
    data: { fileName: 'avatar.png', avatar: true }
  })
  await upload(token, filePath)
  return request({
    url: '/system/user/profile/avatar',
    method: 'post',
    data: { key: token.key }
  })
}

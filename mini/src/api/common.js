import request from '@/utils/request'
import upload from '@/utils/upload'

// 每个文件单独申请签名，文件内容只发送给当前存储服务。
export async function uploadFile(filePath, fileName, avatar) {
    const {data: token} = await request({
        url: '/common/uploadToken',
        method: 'post',
        data: {fileName, sourceKey: avatar ? 'avatar' : 'notice'}
    })
    await upload(token, filePath)
    return {key: token.key, url: token.url}
}

export function regionOptions() {
    return request({url: '/system/region/options'})
}

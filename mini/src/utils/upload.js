import {guardRequest} from './version'

// 上传时只发送签名表单，不携带应用登录令牌。
export default function upload(token, filePath) {
    return guardRequest(() => new Promise((resolve, reject) => {
        const formData = {}
        for (const {name, value} of token.fields) formData[name] = value
        uni.uploadFile({
            url: token.host,
            filePath,
            name: 'file',
            formData,
            timeout: 120000,
            success: res => {
                if (res.statusCode === Number(token.successActionStatus)) return resolve()
                reject(res.statusCode)
            },
            fail: reject
        })
    }))
}

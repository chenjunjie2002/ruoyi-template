import {guardRequest} from './version'

// OSS 直传只发送签名表单，不携带应用登录令牌。
export default function upload(token, filePath) {
    return guardRequest(() => new Promise((resolve, reject) => {
        uni.uploadFile({
            url: token.host,
            filePath,
            name: 'file',
            formData: {
                'key': token.key,
                'x-oss-signature-version': token.signatureVersion,
                'x-oss-credential': token.credential,
                'x-oss-date': token.ossDate,
                'success_action_status': token.successActionStatus,
                'x-oss-content-type': token.contentType,
                'x-oss-forbid-overwrite': token.forbidOverwrite,
                'policy': token.policy,
                'x-oss-signature': token.signature
            },
            timeout: 120000,
            success: res => {
                if (res.statusCode === Number(token.successActionStatus)) return resolve()
                reject(res.statusCode)
            },
            fail: reject
        })
    }))
}

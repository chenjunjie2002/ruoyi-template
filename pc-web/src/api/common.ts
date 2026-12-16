import {guardRequest} from '@/utils/version'
import request from '@/utils/request'
import axios from 'axios'
import type {UploadFileResult} from '@/types/api/common'

interface OssUploadToken {
    host: string
    url: string
    key: string
    signatureVersion: string
    credential: string
    ossDate: string
    successActionStatus: string
    contentType: string
    forbidOverwrite: string
    policy: string
    signature: string
}

export async function uploadFile({file}: { file: File }, avatar = false): Promise<UploadFileResult> {
    const {data: token}: { data: OssUploadToken } = await request({
        url: '/common/uploadToken',
        method: 'post',
        headers: {repeatSubmit: false},
        data: {fileName: file.name, avatar}
    })
    const body = new FormData()
    body.append('key', token.key)
    body.append('x-oss-signature-version', token.signatureVersion)
    body.append('x-oss-credential', token.credential)
    body.append('x-oss-date', token.ossDate)
    body.append('success_action_status', token.successActionStatus)
    body.append('x-oss-content-type', token.contentType)
    body.append('x-oss-forbid-overwrite', token.forbidOverwrite)
    body.append('policy', token.policy)
    body.append('x-oss-signature', token.signature)
    // OSS 要求 file 最后提交。独立发送，避免将应用的 Authorization 传给 OSS。
    body.append('file', file)
    await guardRequest(() => axios.post(token.host, body, {
        timeout: 120000,
        validateStatus: (status: number) => status === Number(token.successActionStatus)
    }))
    return {url: token.url, key: token.key}
}

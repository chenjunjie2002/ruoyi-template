import type {UploadTask} from '../types/system/file'
import {MAX_UPLOAD_BYTES} from '../constants/request'

/** 上传队列接受的文件扩展名，使用不带点的小写形式。 */
export const allowedExtensions: string[] = ['bmp', 'gif', 'jpg', 'jpeg', 'png', 'doc', 'docx', 'xls', 'xlsx', 'ppt', 'pptx',
    'txt', 'rar', 'zip', 'gz', 'bz2', 'mp4', 'avi', 'rmvb', 'pdf']
/**
 * 判断上传任务是否仍在队列中。
 *
 * @param task - 上传任务
 * @returns 等待上传或正在上传时为 true
 */
export function isUploading(task: UploadTask): boolean {
    return task.status === 'waiting' || task.status === 'uploading'
}

/**
 * 计算文件上传进度，等待存储确认时最多显示 99%。
 *
 * @param task - 上传任务
 * @returns 整数百分比，已完成时为 100
 */
export function uploadPercent(task: UploadTask): number {
    return task.status === 'done' ? 100 : Math.min(99, Math.floor(100 * task.loaded / Math.max(1, task.size)))
}

/**
 * 根据传输速度估算剩余时间。
 *
 * @param task - 上传任务
 * @returns 剩余时间、等待确认提示或占位符
 */
export function uploadTimeLeft(task: UploadTask): string {
    if (task.status !== 'uploading' || !task.speed) return '—'
    if (task.loaded === task.size) return '等待确认'
    const seconds: number = Math.ceil((task.size - task.loaded) / task.speed)
    return seconds < 60 ? seconds + ' 秒' : Math.floor(seconds / 60) + ' 分 ' + seconds % 60 + ' 秒'
}

/**
 * 校验文件的字节数、文件名和允许的扩展名，不符合时抛出错误。
 *
 * @param file - 待入队文件
 */
export function validateFile(file: {name: string; size: number}): void {
    if (!Number.isSafeInteger(file.size) || file.size <= 0) throw new Error('不能上传空文件')
    if (file.size > MAX_UPLOAD_BYTES) throw new Error('文件大小不能超过 10 MB')
    if (file.name.length > 255 || /[\/\\:*?"<>|\x00-\x1f]/.test(file.name)) throw new Error('文件名不正确')
    if (!file.name.includes('.') || !allowedExtensions.includes(file.name.split('.').pop()!.toLowerCase())) {
        throw new Error('文件格式不正确')
    }
}

import {MAX_UPLOAD_BYTES, UPLOAD_TIMEOUT} from '@shared/constants/request'
import type {R} from '@shared/types'
import {isNotified} from '@shared/error-code'
import {apiClient, requestSheet} from '@/utils/request'
import {workPages, type WorkPage} from '@/utils/constant'
import {ask} from '@/plugins/modal'
import type {Filters} from './work'

/** 导出白名单，路径与 PC 同模块对应。 */
export const sheetPaths: Partial<Record<WorkPage, string>> = {
    user: '/system/user/export', role: '/system/role/export', post: '/system/post/export',
    dict: '/system/dict/type/export', data: '/system/dict/data/export', config: '/system/config/export',
    operlog: '/monitor/operlog/export', logininfor: '/monitor/logininfor/export'
}

/**
 * POST 下载业务工作簿或用户模板 /system/user/importTemplate。
 *
 * @param type - 已获导出权限的工作台模块
 * @param template - 是否仅下载用户导入模板
 * @param filters - 当前生效的筛选条件
 * @returns H5 发起下载或小程序打开工作簿后的任务
 */
export async function downloadSheet(type: WorkPage, template: boolean, filters: Filters): Promise<void> {
    const url: string | undefined = template && type === 'user' ? '/system/user/importTemplate' : sheetPaths[type]
    if (!url) return
    const bytes: ArrayBuffer = await requestSheet(url, template ? {} : filters)
    const name: string = (template ? '用户导入模板' : workPages[type].name) + '.xlsx'
    // #ifdef H5
    const link: HTMLAnchorElement = document.createElement('a')
    link.href = URL.createObjectURL(new Blob([bytes]))
    link.download = name
    link.click()
    setTimeout((): void => URL.revokeObjectURL(link.href), 60000)
    // #endif
    // #ifdef MP-WEIXIN
    const filePath: string = wx.env.USER_DATA_PATH + '/' + name
    wx.getFileSystemManager().writeFileSync(filePath, bytes)
    try {
        await uni.openDocument({filePath, fileType: 'xlsx', showMenu: true})
    } finally {
        wx.getFileSystemManager().unlinkSync(filePath)
    }
    // #endif
}

/**
 * 选择单个非空工作簿并读取不含数据 URL 前缀的内容。
 *
 * @returns 文件内容，取消时为空
 */
async function selectSheet(): Promise<string> {
    // #ifdef H5
    return new Promise<string>((resolve: (value: string) => void, reject: (reason: Error) => void): void => {
        const input: HTMLInputElement = document.createElement('input')
        input.type = 'file'
        input.accept = '.xlsx,.xls'
        input.oncancel = (): void => resolve('')
        input.onchange = (): void => {
            const file: File | undefined = input.files?.[0]
            if (!file) return resolve('')
            if (!validSheet(file.name, file.size)) return reject(new Error('请选择不超过 10 MiB 的非空 Excel 文件'))
            const reader: FileReader = new FileReader()
            reader.onload = (): void => resolve(String(reader.result).split(',')[1])
            reader.onerror = (): void => reject(new Error('读取工作簿失败'))
            reader.readAsDataURL(file)
        }
        input.click()
    })
    // #endif
    // #ifdef MP-WEIXIN
    const result: WechatMiniprogram.ChooseMessageFileSuccessCallbackResult = await wx.chooseMessageFile({
        type: 'file', count: 1, extension: ['xls', 'xlsx']
    })
    const file: typeof result.tempFiles[number] = result.tempFiles[0]
    if (!file) return ''
    if (!validSheet(file.name, file.size)) throw new Error('请选择不超过 10 MiB 的非空 Excel 文件')
    return String(wx.getFileSystemManager().readFileSync(file.path, 'base64'))
    // #endif
}

/**
 * 校验文件扩展名和原始字节数。
 *
 * @param name - 工作簿文件名
 * @param size - 上传前的文件大小
 * @returns 是否满足用户导入限制
 */
function validSheet(name: string, size: number): boolean {
    return /\.xlsx?$/i.test(name) && size > 0 && size <= MAX_UPLOAD_BYTES
}

/**
 * POST /system/user/importData，允许新增或按账号覆盖，逐行失败后仍须刷新列表。
 *
 * @returns 已向服务器提交过导入时返回 true
 */
export async function importUsers(): Promise<boolean> {
    let file: string
    try {
        file = await selectSheet()
    } catch (error: unknown) {
        if (typeof error === 'object' && error && 'errMsg' in error && String(error.errMsg).includes('cancel')) return false
        throw error
    }
    if (!file) return false
    const updateSupport: boolean = await ask('遇到已存在的账号时如何处理？', '用户导入', true, '更新已有账号', '仅新增')
    if (!await ask(updateSupport ? '确认导入并覆盖已有账号的资料？' : '确认仅导入新账号？', '用户导入', true, '导入')) return false
    let message: string
    try {
        const result: R<void> = await apiClient().post<R<void>>('/system/user/importData', {file, updateSupport},
            {timeout: UPLOAD_TIMEOUT, silentError: true})
        message = result.msg
    } catch (error: unknown) {
        if (isNotified(error)) return false
        message = error instanceof Error ? error.message : '导入失败'
    }
    await ask(message.replace(/<br\s*\/?>/gi, '\n'), '导入结果', false)
    return true
}

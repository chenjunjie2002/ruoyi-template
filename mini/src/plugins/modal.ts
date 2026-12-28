import {createErrorFilter, ERROR_WINDOW} from '@shared/utils/messages'
import {ref, shallowRef, type Ref, type ShallowRef} from 'vue'

/**
 * 移动端短消息类型，success 成功，info 提示，warning 警告，error 错误。
 *
 * @see {@link notify}
 */
type MessageType = 'success' | 'info' | 'warning' | 'error'
/** 移动端确认弹窗的展示信息及决策回调。 */
export interface Prompt {
    /** 弹窗标题 */
    title: string
    /** 待确认的提示内容 */
    content: string
    /** 是否突出显示有风险的操作 */
    danger: boolean
    /** 是否显示取消按钮 */
    showCancel: boolean
    /** 确认按钮文案 */
    confirmText: string
    /** 取消按钮文案 */
    cancelText: string
    /** 接收用户确认或取消结果的回调 */
    resolve: (value: boolean) => void
}

/** 移动端消息提示的共享状态。 */
export const messages: Ref<{id: number; title: string; type: MessageType}[]> = ref<{id: number; title: string; type: MessageType}[]>([])
/** 当前移动端确认框的显示状态及回调。 */
export const prompt: ShallowRef<Prompt | null> = shallowRef<Prompt | null>(null)
/** 当前消息入口独立的重复错误过滤器。 */
const shouldReport: (message: string) => boolean = createErrorFilter()
let messageId: number = 0

/**
 * 在移动端消息列表中添加限时提示，过滤空文本及重复错误。
 *
 * @param title - 消息正文
 * @param type - 提示类型
 * @param duration - 展示时长，单位为毫秒
 * @returns 主动关闭该消息的函数，未展示时返回 undefined
 */
function notify(title: string, type: MessageType = 'info', duration: number = ERROR_WINDOW): (() => void) | undefined {
    if (!title) return
    if (type === 'error' && !shouldReport(title)) return
    const id: number = ++messageId
    messages.value.push({id, title, type})
    const dismiss: () => void = (): void => {
        messages.value = messages.value.filter((message: { id: number; title: string; type: MessageType }): boolean => message.id !== id)
    }
    setTimeout(dismiss, duration)
    return dismiss
}

// 连续点击只允许最先发起确认的操作获得肯定结果。
/**
 * 请求移动端用户确认，同一时刻只保留一个确认框。
 *
 * @param content - 提示正文
 * @param title - 标题
 * @param showCancel - 是否显示取消按钮
 * @param confirmText - 确认按钮文案
 * @param cancelText - 取消按钮文案
 * @returns 用户确认时为 true，取消或已有弹窗时为 false
 */
export function ask(content: string, title: string = '系统提示', showCancel: boolean = true, confirmText: string = '确定', cancelText: string = '取消'): Promise<boolean> {
    if (prompt.value) return Promise.resolve(false)
    const danger: boolean = /删除|清空|强退|取消授权|彻底删除|停用|移除|注销|放弃修改/.test(content)
    return new Promise<boolean>((resolve: (value: boolean) => void): void => {
        prompt.value = {title, content, danger, showCancel, confirmText, cancelText, resolve}
    })
}

/**
 * 关闭当前确认框并将选择返回给发起方。
 *
 * @param confirmed - 用户是否确认
 */
export function decide(confirmed: boolean): void {
    const current: Prompt | null = prompt.value
    prompt.value = null
    current?.resolve(confirmed)
}

export default {
    /**
     * 展示普通短消息。
     *
     * @param content - 提示内容
     * @returns 关闭该消息的函数，未展示时为 undefined
     */
    msg: (content: string): (() => void) | undefined => notify(content),
    /**
     * 展示警告短消息。
     *
     * @param content - 警告内容
     * @returns 关闭该消息的函数，未展示时为 undefined
     */
    msgWarning: (content: string): (() => void) | undefined => notify(content, 'warning'),
    /**
     * 展示错误短消息并过滤相同错误。
     *
     * @param content - 错误内容
     * @returns 关闭该消息的函数，未展示时为 undefined
     */
    msgError: (content: string): (() => void) | undefined => notify(content, 'error'),
    /**
     * 展示操作成功短消息。
     *
     * @param content - 成功提示
     * @returns 关闭该消息的函数，未展示时为 undefined
     */
    msgSuccess: (content: string): (() => void) | undefined => notify(content, 'success'),
    /**
     * 清空当前展示的短消息。
     */
    hideMsg(): void {
        messages.value = []
    },
    /**
     * 打开仅带确认按钮的移动端提示。
     *
     * @param content - 提示内容
     * @param title - 可选的提示标题
     * @returns 用户是否确认
     */
    alert: (content: string, title?: string): Promise<boolean> => ask(content, title, false),
    /**
     * 通过移动端弹窗确认当前操作。
     *
     * @param content - 确认正文
     * @param title - 可选的提示标题
     * @returns 用户确认时为 true
     */
    confirm: (content: string, title?: string): Promise<boolean> => ask(content, title),
    /**
     * 按字符串或消息配置显示移动端轻提示。
     *
     * @param option - 提示文案或包含图标和时长的配置
     * @returns 传入字符串时可返回关闭函数，其余情况返回 undefined
     */
    showToast(option: string | {title: string; icon: 'none' | MessageType; duration?: number}): (() => void) | undefined {
        if (typeof option === 'string') return notify(option)
        notify(option.title, option.icon === 'none' ? 'info' : option.icon, option.duration)
    },
    /**
     * 打开移动端加载提示。
     *
     * @param content - 加载状态文字
     */
    loading(content: string): void {
        uni.showLoading({title: content, mask: true})
    },
    /**
     * 关闭移动端加载提示。
     */
    closeLoading(): void {
        uni.hideLoading()
    }
}

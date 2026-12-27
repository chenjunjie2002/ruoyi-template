import {ref, shallowRef, type Ref, type ShallowRef} from 'vue'

type MessageType = 'success' | 'info' | 'warning' | 'error'
export interface Prompt {
    title: string
    content: string
    danger: boolean
    showCancel: boolean
    confirmText: string
    cancelText: string
    resolve: (value: boolean) => void
}

export const messages: Ref<{id: number; title: string; type: MessageType}[]> = ref<{id: number; title: string; type: MessageType}[]>([])
export const prompt: ShallowRef<Prompt | null> = shallowRef<Prompt | null>(null)
const ERROR_WINDOW: number = 2500
const recentErrors: Map<string, number> = new Map<string, number>()
let messageId: number = 0

function notify(title: string, type: MessageType = 'info', duration: number = ERROR_WINDOW): (() => void) | undefined {
    if (!title) return
    if (type === 'error') {
        const now: number = Date.now()
        for (const [key, time] of recentErrors) if (now - time >= ERROR_WINDOW) recentErrors.delete(key)
        if (recentErrors.has(title)) return
        recentErrors.set(title, now)
    }
    const id: number = ++messageId
    messages.value.push({id, title, type})
    const dismiss: () => void = (): void => {
        messages.value = messages.value.filter((message: { id: number; title: string; type: MessageType }): boolean => message.id !== id)
    }
    setTimeout(dismiss, duration)
    return dismiss
}

// 连续点击只允许最先发起确认的操作获得肯定结果。
export function ask(content: string, title: string = '系统提示', showCancel: boolean = true, confirmText: string = '确定', cancelText: string = '取消'): Promise<boolean> {
    if (prompt.value) return Promise.resolve(false)
    const danger: boolean = /删除|清空|停用|移除|注销|放弃修改/.test(content)
    return new Promise<boolean>((resolve: (value: boolean) => void): void => {
        prompt.value = {title, content, danger, showCancel, confirmText, cancelText, resolve}
    })
}

export function decide(confirmed: boolean): void {
    const current: Prompt | null = prompt.value
    prompt.value = null
    current?.resolve(confirmed)
}

export default {
    msg: (content: string): (() => void) | undefined => notify(content),
    msgWarning: (content: string): (() => void) | undefined => notify(content, 'warning'),
    msgError: (content: string): (() => void) | undefined => notify(content, 'error'),
    msgSuccess: (content: string): (() => void) | undefined => notify(content, 'success'),
    hideMsg(): void {
        messages.value = []
    },
    alert: (content: string, title?: string): Promise<boolean> => ask(content, title, false),
    confirm: (content: string, title?: string): Promise<boolean> => ask(content, title),
    showToast(option: string | {title: string; icon: 'none' | MessageType; duration?: number}): (() => void) | undefined {
        if (typeof option === 'string') return notify(option)
        notify(option.title, option.icon === 'none' ? 'info' : option.icon, option.duration)
    },
    loading(content: string): void {
        uni.showLoading({title: content, mask: true})
    },
    closeLoading(): void {
        uni.hideLoading()
    }
}

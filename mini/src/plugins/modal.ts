import {ref, shallowRef} from 'vue'

type MessageType = 'success' | 'info' | 'warning' | 'error'

interface Prompt {
    title: string
    content: string
    danger: boolean
    showCancel: boolean
    confirmText: string
    cancelText: string
    resolve: (value: boolean) => void
}

export const messages = ref<{ id: number; title: string; type: MessageType }[]>([])
export const prompt = shallowRef<Prompt | null>(null)
const ERROR_WINDOW = 2500
const recentErrors = new Map<string, number>()
let messageId = 0

function notify(title: string, type: MessageType = 'info', duration = ERROR_WINDOW) {
    if (!title) return
    if (type === 'error') {
        const now = Date.now()
        for (const [key, time] of recentErrors) if (now - time >= ERROR_WINDOW) recentErrors.delete(key)
        if (recentErrors.has(title)) return
        recentErrors.set(title, now)
    }
    const id = ++messageId
    messages.value.push({id, title, type})
    const dismiss = () => {
        messages.value = messages.value.filter(message => message.id !== id)
    }
    setTimeout(dismiss, duration)
    return dismiss
}

// 连续点击只允许最先发起确认的操作获得肯定结果。
export function ask(content: string, title = '系统提示', showCancel = true, confirmText = '确定', cancelText = '取消') {
    if (prompt.value) return Promise.resolve(false)
    const danger = /删除|清空|停用|移除|注销|放弃修改/.test(content)
    return new Promise<boolean>(resolve => {
        prompt.value = {title, content, danger, showCancel, confirmText, cancelText, resolve}
    })
}

export function decide(confirmed: boolean) {
    const current = prompt.value
    prompt.value = null
    current?.resolve(confirmed)
}

export default {
    msg: (content: string) => notify(content),
    msgWarning: (content: string) => notify(content, 'warning'),
    msgError: (content: string) => notify(content, 'error'),
    msgSuccess: (content: string) => notify(content, 'success'),
    hideMsg() {
        messages.value = []
    },
    alert: (content: string, title?: string) => ask(content, title, false),
    confirm: (content: string, title?: string) => ask(content, title),
    showToast(option: string | { title: string; icon: 'none' | MessageType; duration?: number }) {
        if (typeof option === 'string') return notify(option)
        notify(option.title, option.icon === 'none' ? 'info' : option.icon, option.duration)
    },
    loading(content: string) {
        uni.showLoading({title: content, mask: true})
    },
    closeLoading() {
        uni.hideLoading()
    }
}

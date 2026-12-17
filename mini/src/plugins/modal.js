import {ref, shallowRef} from 'vue'

export const messages = ref([])
export const prompt = shallowRef(null)
const ERROR_WINDOW = 2500
const recentErrors = new Map()
let messageId = 0

function notify(title, type = 'info', duration = ERROR_WINDOW) {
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
export function ask(content, title = '系统提示', showCancel = true, confirmText = '确定') {
    if (prompt.value) return Promise.resolve(false)
    const danger = /删除|清空|停用|移除|注销|放弃修改/.test(content)
    return new Promise(resolve => {
        prompt.value = {title, content, danger, showCancel, confirmText, resolve}
    })
}

export function decide(confirmed) {
    const current = prompt.value
    prompt.value = null
    current?.resolve(confirmed)
}

export default {
    msg: content => notify(content),
    msgWarning: content => notify(content, 'warning'),
    msgError: content => notify(content, 'error'),
    msgSuccess: content => notify(content, 'success'),
    hideMsg() {
        messages.value = []
    },
    alert: (content, title) => ask(content, title, false),
    confirm: (content, title) => ask(content, title),
    showToast(option) {
        if (typeof option === 'string') return notify(option)
        notify(option.title, option.icon === 'none' ? 'info' : option.icon, option.duration)
    },
    loading(content) {
        uni.showLoading({title: content, mask: true})
    },
    closeLoading() {
        uni.hideLoading()
    }
}

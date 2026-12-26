import {onBeforeRouteLeave, onBeforeRouteUpdate} from 'vue-router'
import {ElLoading, ElMessage, ElMessageBox, ElNotification} from 'element-plus'

let loadingInstance: ReturnType<typeof ElLoading.service> | undefined

export default {
    // 消息提示
    msg(content: string) {
        ElMessage.info(content)
    },
    // 错误消息
    msgError(content: string) {
        reportError(content)
    },
    // 成功消息
    msgSuccess(content: string) {
        ElMessage.success(content)
    },
    // 警告消息
    msgWarning(content: string) {
        ElMessage.warning(content)
    },
    // 弹出提示
    alert(content: string) {
        ElMessageBox.alert(content, "系统提示")
    },
    // 错误提示
    alertError(content: string) {
        ElMessageBox.alert(content, "系统提示", {type: 'error'})
    },
    // 成功提示
    alertSuccess(content: string) {
        ElMessageBox.alert(content, "系统提示", {type: 'success'})
    },
    // 警告提示
    alertWarning(content: string) {
        ElMessageBox.alert(content, "系统提示", {type: 'warning'})
    },
    // 通知提示
    notify(content: string) {
        ElNotification.info(content)
    },
    // 错误通知
    notifyError(content: string) {
        ElNotification.error(content)
    },
    // 成功通知
    notifySuccess(content: string) {
        ElNotification.success(content)
    },
    // 警告通知
    notifyWarning(content: string) {
        ElNotification.warning(content)
    },
    // 确认窗体
    confirm(content: string, confirmButtonText = '确定') {
        return confirmAction(content, "系统提示", {
            confirmButtonText,
            cancelButtonText: '取消',
            type: "warning",
        })
    },
    // 提交内容
    prompt(content: string) {
        return ElMessageBox.prompt(content, "系统提示", {
            confirmButtonText: '确定',
            cancelButtonText: '取消',
            type: "warning",
        })
    },
    // 打开遮罩层
    loading(content: string) {
        loadingInstance = ElLoading.service({
            lock: true,
            text: content,
            customClass: "admin-loading-mask",
        })
    },
    // 关闭遮罩层
    closeLoading() {
        loadingInstance?.close()
        loadingInstance = undefined
    }
}


let pendingDiscard: Promise<boolean> | undefined

export function allowDiscard(): Promise<boolean> {
    if (!pendingDiscard) {
        pendingDiscard = confirmAction('放弃修改后，本次编辑的内容将丢失。', '有未保存的修改', {
            confirmButtonText: '放弃修改', cancelButtonText: '继续编辑', type: 'warning'
        }, true).then(() => true, () => false).finally(() => { pendingDiscard = undefined })
    }
    return pendingDiscard!
}

export function confirmAction(content: string, title: string, options: Record<string, any>, danger = /删除|清空|移除|移入回收站|停用|强退|强制退出|注销|取消授权|重置密码/.test(content)) {
    if (!danger) return ElMessageBox.confirm(content, title, options)
    const decision = ElMessageBox.confirm(content, title, {
        ...options, customClass: 'danger-confirm', confirmButtonClass: 'confirm-danger',
        cancelButtonClass: 'cancel-danger', autofocus: false
    })
    nextTick(() => requestAnimationFrame(() => {
        document.querySelector<HTMLElement>('.danger-confirm .cancel-danger')?.focus()
    }))
    return decision
}

// 一个编辑会话只有一处离开检查。保持登录失效和强制版本重载的原路径。
export function protectEditor(changed: () => boolean, busy: () => boolean, discard: () => void) {
    const guard = async (to: {path: string}) => {
        if (to.path === '/login') return true
        if (busy()) return false
        if (changed() && !await allowDiscard()) return false
        discard()
        return true
    }
    onBeforeRouteLeave(guard)
    onBeforeRouteUpdate(guard)
}

export function submitOnEnter(event: KeyboardEvent) {
    if (event.defaultPrevented || event.key !== 'Enter' || event.repeat || event.isComposing || event.keyCode === 229) return false
    const target = event.target
    if (!(target instanceof HTMLInputElement) || target.readOnly || target.disabled
        || !['text', 'email', 'password', 'number', 'tel', 'url'].includes(target.type)
        || target.closest('.el-select, .el-cascader, .el-date-editor, .el-autocomplete, [role="combobox"], [contenteditable]')) return false
    event.preventDefault()
    return true
}

export async function validForm(form: {validate: () => Promise<boolean>, $el: HTMLElement} | null) {
    if (!form) return false
    try {
        return await form.validate()
    } catch {
        await nextTick()
        const first = form.$el.querySelector<HTMLElement>('.el-form-item.is-error')
        const panel = first?.closest<HTMLElement>('[role="tabpanel"]')
        if (panel?.getAttribute('aria-hidden') === 'true') {
            document.getElementById(panel.getAttribute('aria-labelledby') || '')?.click()
            await nextTick()
        }
        // 等待提交按钮结束等待，表单解除 inert 后再定位。
        requestAnimationFrame(() => {
            if (!first?.isConnected) return
            // 错误文本可能在表单项边界之外，居中为多行提示和固定底栏留出空间。
            first.scrollIntoView({block: 'center'})
            const content = first.querySelector('.el-form-item__content') ?? first
            const controls = Array.from(content.querySelectorAll<HTMLElement>(
                'input,textarea,select,button,[tabindex="0"],[contenteditable="true"]'
            )).filter(el => el.getClientRects().length && getComputedStyle(el).visibility === 'visible'
                && !el.matches(':disabled,[tabindex="-1"],.field-help')
                && !el.closest('[inert],[aria-disabled="true"]'))
            // 数字框的增减按钮早于输入框。只读的下拉选择器仍需接收键盘操作。
            const target = controls.find(el => el.matches('input:not([readonly]),textarea:not([readonly]),select,[role="combobox"],[contenteditable="true"]'))
                ?? controls.find(el => !el.matches('[readonly]'))
            target?.focus({preventScroll: true})
        })
        return false
    }
}

const recentErrors = new Map<string, number>()
const ERROR_WINDOW = 2500
export function reportError(message: string) {
    const now = Date.now()
    for (const [text, time] of recentErrors) if (now - time >= ERROR_WINDOW) recentErrors.delete(text)
    if (!message || recentErrors.has(message)) return
    recentErrors.set(message, now)
    ElMessage.error(message)
}

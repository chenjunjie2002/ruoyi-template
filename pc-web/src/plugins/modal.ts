import type {MessageBoxData} from 'element-plus'
import {onBeforeRouteLeave, onBeforeRouteUpdate} from 'vue-router'
import {ElLoading, ElMessage, ElMessageBox, ElNotification} from 'element-plus'

let loadingInstance: ReturnType<typeof ElLoading.service> | undefined

export default {
    // 消息提示
    msg(content: string): void {
        ElMessage.info(content)
    },
    // 错误消息
    msgError(content: string): void {
        reportError(content)
    },
    // 成功消息
    msgSuccess(content: string): void {
        ElMessage.success(content)
    },
    // 警告消息
    msgWarning(content: string): void {
        ElMessage.warning(content)
    },
    // 弹出提示
    alert(content: string): void {
        ElMessageBox.alert(content, "系统提示")
    },
    // 错误提示
    alertError(content: string): void {
        ElMessageBox.alert(content, "系统提示", {type: 'error'})
    },
    // 成功提示
    alertSuccess(content: string): void {
        ElMessageBox.alert(content, "系统提示", {type: 'success'})
    },
    // 警告提示
    alertWarning(content: string): void {
        ElMessageBox.alert(content, "系统提示", {type: 'warning'})
    },
    // 通知提示
    notify(content: string): void {
        ElNotification.info(content)
    },
    // 错误通知
    notifyError(content: string): void {
        ElNotification.error(content)
    },
    // 成功通知
    notifySuccess(content: string): void {
        ElNotification.success(content)
    },
    // 警告通知
    notifyWarning(content: string): void {
        ElNotification.warning(content)
    },
    // 确认窗体
    confirm(content: string, confirmButtonText: string = '确定'): Promise<MessageBoxData> {
        return confirmAction(content, "系统提示", {
            confirmButtonText,
            cancelButtonText: '取消',
            type: 'warning',
        })
    },
    // 提交内容
    prompt(content: string): Promise<MessageBoxData> {
        return ElMessageBox.prompt(content, "系统提示", {
            confirmButtonText: '确定',
            cancelButtonText: '取消',
            type: 'warning',
        })
    },
    // 打开遮罩层
    loading(content: string): void {
        loadingInstance = ElLoading.service({
            lock: true,
            text: content,
            customClass: 'admin-loading-mask',
        })
    },
    // 关闭遮罩层
    closeLoading(): void {
        loadingInstance?.close()
        loadingInstance = undefined
    }
}


let pendingDiscard: Promise<boolean> | undefined

export function allowDiscard(): Promise<boolean> {
    if (!pendingDiscard) {
        pendingDiscard = confirmAction('放弃修改后，本次编辑的内容将丢失。', '有未保存的修改', {
            confirmButtonText: '放弃修改', cancelButtonText: '继续编辑', type: 'warning'
        }, true).then((): boolean => true, (): boolean => false).finally((): void => { pendingDiscard = undefined })
    }
    return pendingDiscard!
}

export function confirmAction(content: string, title: string, options: import('element-plus').ElMessageBoxOptions, danger: boolean = /删除|清空|移除|移入回收站|停用|强退|强制退出|注销|取消授权|重置密码/.test(content)): Promise<MessageBoxData> {
    if (!danger) return ElMessageBox.confirm(content, title, options)
    const decision: Promise<MessageBoxData> = ElMessageBox.confirm(content, title, {
        ...options, customClass: 'danger-confirm', confirmButtonClass: 'confirm-danger',
        cancelButtonClass: 'cancel-danger', autofocus: false
    })
    nextTick((): number => requestAnimationFrame((): void => {
        document.querySelector<HTMLElement>('.danger-confirm .cancel-danger')?.focus()
    }))
    return decision
}

// 一个编辑会话只有一处离开检查。保持登录失效和强制版本重载的原路径。
export function protectEditor(changed: () => boolean, busy: () => boolean, discard: () => void): void {
    const guard: (to: { path: string }) => Promise<boolean> = async (to: {path: string}): Promise<boolean> => {
        if (to.path === '/login') return true
        if (busy()) return false
        if (changed() && !await allowDiscard()) return false
        discard()
        return true
    }
    onBeforeRouteLeave(guard)
    onBeforeRouteUpdate(guard)
}

export function submitOnEnter(event: KeyboardEvent): boolean {
    if (event.defaultPrevented || event.key !== 'Enter' || event.repeat || event.isComposing || event.keyCode === 229) return false
    const target: EventTarget | null = event.target
    if (!(target instanceof HTMLInputElement) || target.readOnly || target.disabled
        || !['text', 'email', 'password', 'number', 'tel', 'url'].includes(target.type)
        || target.closest('.el-select, .el-cascader, .el-date-editor, .el-autocomplete, [role="combobox"], [contenteditable]')) return false
    event.preventDefault()
    return true
}

export async function validForm(form: {validate: () => Promise<boolean>, $el: HTMLElement} | null): Promise<boolean> {
    if (!form) return false
    try {
        return await form.validate()
    } catch {
        await nextTick()
        const first: HTMLElement | null = form.$el.querySelector<HTMLElement>('.el-form-item.is-error')
        const panel: HTMLElement | null | undefined = first?.closest<HTMLElement>('[role="tabpanel"]')
        if (panel?.getAttribute('aria-hidden') === 'true') {
            document.getElementById(panel.getAttribute('aria-labelledby') || '')?.click()
            await nextTick()
        }
        // 等待提交按钮结束等待，表单解除 inert 后再定位。
        requestAnimationFrame((): void => {
            if (!first?.isConnected) return
            // 错误文本可能在表单项边界之外，居中为多行提示和固定底栏留出空间。
            first.scrollIntoView({block: 'center'})
            const content: Element = first.querySelector('.el-form-item__content') ?? first
            const controls: HTMLElement[] = Array.from(content.querySelectorAll<HTMLElement>(
                'input,textarea,select,button,[tabindex="0"],[contenteditable="true"]'
            )).filter((el: HTMLElement): boolean | 0 => el.getClientRects().length && getComputedStyle(el).visibility === 'visible'
                && !el.matches(':disabled,[tabindex="-1"],.field-help')
                && !el.closest('[inert],[aria-disabled="true"]'))
            // 数字框的增减按钮早于输入框。只读的下拉选择器仍需接收键盘操作。
            const target: HTMLElement | undefined = controls.find((el: HTMLElement): boolean => el.matches('input:not([readonly]),textarea:not([readonly]),select,[role="combobox"],[contenteditable="true"]'))
                ?? controls.find((el: HTMLElement): boolean => !el.matches('[readonly]'))
            target?.focus({preventScroll: true})
        })
        return false
    }
}

const recentErrors: Map<string, number> = new Map<string, number>()
const ERROR_WINDOW: number = 2500
export function reportError(message: string): void {
    const now: number = Date.now()
    for (const [text, time] of recentErrors) if (now - time >= ERROR_WINDOW) recentErrors.delete(text)
    if (!message || recentErrors.has(message)) return
    recentErrors.set(message, now)
    ElMessage.error(message)
}

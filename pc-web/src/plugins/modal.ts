import {createErrorFilter} from '@shared/utils/messages'
import type {MessageBoxData} from 'element-plus'
import {onBeforeRouteLeave, onBeforeRouteUpdate} from 'vue-router'
import {ElLoading, ElMessage, ElMessageBox, ElNotification} from 'element-plus'

let loadingInstance: ReturnType<typeof ElLoading.service> | undefined

export default {
    // 消息提示
    /**
     * 展示普通短消息。
     *
     * @param content - 提示内容
     */
    msg(content: string): void {
        ElMessage.info(content)
    },
    // 错误消息
    /**
     * 展示错误短消息，过滤短时间内重复的错误。
     *
     * @param content - 错误内容
     */
    msgError(content: string): void {
        reportError(content)
    },
    // 成功消息
    /**
     * 展示操作成功的短消息。
     *
     * @param content - 成功提示
     */
    msgSuccess(content: string): void {
        ElMessage.success(content)
    },
    // 警告消息
    /**
     * 展示警告短消息。
     *
     * @param content - 警告内容
     */
    msgWarning(content: string): void {
        ElMessage.warning(content)
    },
    // 弹出提示
    /**
     * 弹出需要用户确认阅读的提示。
     *
     * @param content - 提示内容
     */
    alert(content: string): void {
        ElMessageBox.alert(content, "系统提示")
    },
    // 错误提示
    /**
     * 弹出错误说明。
     *
     * @param content - 错误内容
     */
    alertError(content: string): void {
        ElMessageBox.alert(content, "系统提示", {type: 'error'})
    },
    /**
     * 弹出操作成功提示。
     *
     * @param content - 成功提示
     */
    alertSuccess(content: string): void {
        ElMessageBox.alert(content, "系统提示", {type: 'success'})
    },
    // 警告提示
    /**
     * 弹出警告说明。
     *
     * @param content - 警告内容
     */
    alertWarning(content: string): void {
        ElMessageBox.alert(content, "系统提示", {type: 'warning'})
    },
    // 通知提示
    /**
     * 在通知区域展示普通消息。
     *
     * @param content - 通知内容
     */
    notify(content: string): void {
        ElNotification.info(content)
    },
    // 错误通知
    /**
     * 在通知区域展示错误消息。
     *
     * @param content - 错误内容
     */
    notifyError(content: string): void {
        ElNotification.error(content)
    },
    // 成功通知
    /**
     * 在通知区域展示成功消息。
     *
     * @param content - 成功提示
     */
    notifySuccess(content: string): void {
        ElNotification.success(content)
    },
    // 警告通知
    /**
     * 在通知区域展示警告消息。
     *
     * @param content - 警告内容
     */
    notifyWarning(content: string): void {
        ElNotification.warning(content)
    },
    // 确认窗体
    /**
     * 以统一系统提示弹窗请求用户确认。
     *
     * @param content - 确认提示
     * @param confirmButtonText - 确认按钮文案
     * @returns 确认操作的结果，取消时拒绝任务
     */
    confirm(content: string, confirmButtonText: string = '确定'): Promise<MessageBoxData> {
        return confirmAction(content, "系统提示", {
            confirmButtonText,
            cancelButtonText: '取消',
            type: 'warning',
        })
    },
    // 提交内容
    /**
     * 要求用户输入文本并确认。
     *
     * @param content - 输入提示
     * @returns 包含输入内容的确认结果，取消时拒绝任务
     */
    prompt(content: string): Promise<MessageBoxData> {
        return ElMessageBox.prompt(content, "系统提示", {
            confirmButtonText: '确定',
            cancelButtonText: '取消',
            type: 'warning',
        })
    },
    // 打开遮罩层
    /**
     * 打开带操作遮罩的加载提示。
     *
     * @param content - 加载期间显示的文字
     */
    loading(content: string): void {
        loadingInstance = ElLoading.service({
            lock: true,
            text: content,
            customClass: 'admin-loading-mask',
        })
    },
    // 关闭遮罩层
    /**
     * 关闭当前加载遮罩。
     */
    closeLoading(): void {
        loadingInstance?.close()
        loadingInstance = undefined
    }
}


let pendingDiscard: Promise<boolean> | undefined

/**
 * 确认是否放弃未保存的编辑，同时发起的确认共用一个弹窗。
 *
 * @returns 用户选择放弃时为 true
 */
export function allowDiscard(): Promise<boolean> {
    if (!pendingDiscard) {
        pendingDiscard = confirmAction('放弃修改后，本次编辑的内容将丢失。', '有未保存的修改', {
            confirmButtonText: '放弃修改', cancelButtonText: '继续编辑', type: 'warning'
        }, true).then((): boolean => true, (): boolean => false).finally((): void => { pendingDiscard = undefined })
    }
    return pendingDiscard!
}

/**
 * 按操作风险展示确认框，高风险操作避免默认聚焦确认按钮。
 *
 * @param content - 确认正文
 * @param title - 提示标题
 * @param options - 按钮、图标等弹窗配置
 * @param danger - 是否按高风险操作处理，默认按提示内容判断
 * @returns 确认后的弹窗结果，取消时拒绝任务
 */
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
/**
 * 注册路由离开和更新守卫，提交中阻止跳转，存在修改时先确认。
 *
 * @param changed - 检查当前表单是否已修改
 * @param busy - 判断提交是否仍在进行
 * @param discard - 允许离开后清理本次编辑的回调
 */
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

/**
 * 判断回车是否应触发表单提交，排除输入法组合和选择类控件。
 *
 * @param event - 键盘事件
 * @returns 允许提交时为 true
 */
export function submitOnEnter(event: KeyboardEvent): boolean {
    if (event.defaultPrevented || event.key !== 'Enter' || event.repeat || event.isComposing || event.keyCode === 229) return false
    const target: EventTarget | null = event.target
    if (!(target instanceof HTMLInputElement) || target.readOnly || target.disabled
        || !['text', 'email', 'password', 'number', 'tel', 'url'].includes(target.type)
        || target.closest('.el-select, .el-cascader, .el-date-editor, .el-autocomplete, [role="combobox"], [contenteditable]')) return false
    event.preventDefault()
    return true
}

/**
 * 校验表单并在失败时定位首个无效字段。
 *
 * @param form - 待校验的表单实例
 * @returns 表单存在且校验通过时为 true
 */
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

/** 当前消息入口独立的重复错误过滤器。 */
const shouldReport: (message: string) => boolean = createErrorFilter()

/**
 * 在当前提示时间窗口内只展示一次同文错误。
 *
 * @param message - 需要展示的错误消息
 */
export function reportError(message: string): void {
    if (shouldReport(message)) ElMessage.error(message)
}

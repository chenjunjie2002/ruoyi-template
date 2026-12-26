export {parseTime, fileSizeLabel, formatAmount, formatPhone, formatPercent} from '@shared/ui-fields'

import {ref, watch, nextTick} from 'vue'
import {FORBIDDEN_CODE} from '@shared/error-code'
import {onResize, onUnload} from '@dcloudio/uni-app'
import modal, {ask, prompt, decide} from '@/plugins/modal'

export const toast = modal.msgError
export const environments: Record<string, string> = {development: '开发环境', test: '测试环境'}
export const environment = environments[import.meta.env.VITE_APP_ENV]

export async function showConfirm(content: string, confirmText = '确定') {
    return {confirm: await ask(content, '提示', true, confirmText)}
}

export function loadFailure(error: unknown) {
    return Number((error as {code?: number})?.code) === FORBIDDEN_CODE ? 'forbidden' : 'failed'
}

export async function locateField(key: string) {
    if (!key) return
    await nextTick()
    uni.pageScrollTo({selector: '#field-' + key, duration: 0})
}

export function pageTop() {
    const visible = ref(false)
    let height = uni.getSystemInfoSync().windowHeight
    onResize(({size}) => { if (size) height = size.windowHeight })
    const scroll = ({scrollTop}: {scrollTop: number}) => { visible.value = scrollTop > height }
    return {visible, scroll}
}

// #ifdef H5
// 在 uni-app 安装路由监听之前注册，避免 onUnload 先于表单放弃确认执行。
let beforeHistory: ((event: PopStateEvent) => void) | undefined
window.addEventListener('popstate', event => beforeHistory?.(event), true)
// #endif

const discardMessage = '当前修改尚未保存，是否放弃修改？'

// 只在数据和关联项回显完成后记录初值。保存成功后先解除提醒，再返回原页面。
export function protectEditor(snapshot: () => string, busy: () => boolean) {
    const original = ref<string>()
    const dirty = () => original.value !== undefined && snapshot() !== original.value
    const begin = () => { original.value = snapshot() }
    const finish = () => { original.value = undefined }
    async function leave() {
        if (original.value === undefined) return true
        if (busy()) return false
        if (dirty() && !await ask(discardMessage, '系统提示', true, '放弃修改')) return false
        finish()
        return true
    }
    // #ifdef H5
    // uni-app 在 history 的回退监听器里先执行 onUnload，路由守卫已经来不及保留编辑页。
    // 捕获阶段先回到当前历史位置，确认后才让原来的后退/前进事件交给 uni-app。
    const router = (getApp() as { $router: {currentRoute: {value: {fullPath: string}}} }).$router
    const current = router.currentRoute.value.fullPath
    const position = window.history.state?.position
    let restoring = false
    function historyChange(event: PopStateEvent) {
        if (router.currentRoute.value.fullPath !== current || position == null || event.state?.position == null) return
        const delta = event.state.position - position
        if (restoring && !delta) {
            restoring = false
            event.stopImmediatePropagation()
            return
        }
        if (!delta || original.value === undefined || (!busy() && !dirty() && !prompt.value)) return
        event.stopImmediatePropagation()
        restoring = true
        window.history.go(-delta)
        if (prompt.value) {
            decide(false)
            return
        }
        leave().then(allowed => { if (allowed) window.history.go(delta) })
    }
    beforeHistory = historyChange
    onUnload(() => { if (beforeHistory === historyChange) beforeHistory = undefined })
    // #endif
    // #ifdef MP-WEIXIN
    watch(dirty, changed => {
        if (changed) wx.enableAlertBeforeUnload?.({message: discardMessage})
        else wx.disableAlertBeforeUnload?.()
    }, {flush: 'sync'})
    // #endif
    onUnload(finish)
    return {begin, finish, leave}
}

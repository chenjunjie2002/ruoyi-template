export {parseTime, fileSizeLabel, formatAmount, formatPhone, formatPercent} from '@shared/ui-fields'

import {computed, ref, watch, nextTick} from 'vue'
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
    const selector = '#field-' + key
    // #ifdef H5
    const field = Array.from(document.querySelectorAll<HTMLElement>(selector)).find(el => el.getClientRects().length)
    field?.scrollIntoView({block: 'start', inline: 'nearest'})
    // #endif
    // #ifdef MP-WEIXIN
    const capsule = uni.getMenuButtonBoundingClientRect()
    const header = capsule?.bottom || (uni.getWindowInfo().statusBarHeight || 0) + 44
    uni.pageScrollTo({selector, offsetTop: -header - 16, duration: 0})
    // #endif
}

export function pageTop() {
    const visible = ref(false)
    let height = uni.getSystemInfoSync().windowHeight
    onResize(({size}) => { if (size) height = size.windowHeight })
    const scroll = ({scrollTop}: {scrollTop: number}) => { visible.value = scrollTop > height }
    return {visible, scroll}
}

// #ifdef H5
import type {Router} from 'vue-router'

const appRouter = () => (getApp() as {$router: Router}).$router
// 在 uni-app 安装路由监听之前注册，避免 onUnload 先于表单放弃确认执行。
let beforeHistory: ((event: PopStateEvent) => void) | undefined
let leaveEditor: (() => Promise<boolean>) | undefined
let pendingAddress = ''
window.addEventListener('popstate', async event => {
    if (pendingAddress) {
        event.stopImmediatePropagation()
        const url = pendingAddress
        pendingAddress = ''
        if (!leaveEditor) uni.navigateTo({url})
        else if (await leaveEditor()) {
            if (appRouter().resolve(url).meta.isTabBar) uni.switchTab({url})
            else uni.redirectTo({url})
        }
        return
    }
    // 地址栏直接修改 hash 时没有页面编号，uni 会复用同路径下另一条记录的表单。
    // 编辑期间手输其他页面地址也需要先回到原位置，再确认是否放弃草稿。
    const url = location.hash.slice(1)
    if (event.state === null && (leaveEditor || /^\/pages\/work\/(list|edit)\?/.test(url))) {
        event.stopImmediatePropagation()
        pendingAddress = url
        window.history.back()
        return
    }
    beforeHistory?.(event)
}, true)
// #endif

const discardMessage = '当前修改尚未保存，是否放弃修改？'

// 只在数据和关联项回显完成后记录初值。保存成功后先解除提醒，再返回原页面。
export function protectEditor(snapshot: () => string, busy: () => boolean) {
    const original = ref<string>()
    const dirty = computed(() => original.value !== undefined && snapshot() !== original.value)
    const begin = () => { original.value = snapshot() }
    const finish = () => { original.value = undefined }
    async function leave() {
        if (original.value === undefined) return true
        if (busy()) return false
        if (dirty.value && !await ask('放弃修改后，本次编辑的内容将丢失。', '有未保存的修改', true, '放弃修改', '继续编辑')) return false
        finish()
        return true
    }
    // #ifdef H5
    // uni-app 在 history 的回退监听器里先执行 onUnload，路由守卫已经来不及保留编辑页。
    // 捕获阶段先回到当前历史位置，确认后才让原来的后退/前进事件交给 uni-app。
    const router = appRouter()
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
        if (!delta || original.value === undefined || (!busy() && !dirty.value && !prompt.value)) return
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
    leaveEditor = leave
    onUnload(() => {
        if (beforeHistory === historyChange) beforeHistory = undefined
        if (leaveEditor === leave) leaveEditor = undefined
    })
    // #endif
    // #ifdef MP-WEIXIN
    watch(dirty, changed => {
        if (changed) wx.enableAlertBeforeUnload?.({message: discardMessage})
        else wx.disableAlertBeforeUnload?.()
    }, {flush: 'sync'})
    // #endif
    onUnload(finish)
    return {begin, finish, leave, dirty}
}

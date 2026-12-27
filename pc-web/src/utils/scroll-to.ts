declare global {
    /** 平滑滚动读取的浏览器帧调度接口。 */
    interface Window {
        /** WebKit 的动画帧调度方法 */
        webkitRequestAnimationFrame?: typeof requestAnimationFrame
        /** Mozilla 的动画帧调度方法 */
        mozRequestAnimationFrame?: typeof requestAnimationFrame
    }
    /** 滚动位置计算所用的缓动函数。 */
    interface Math {
        /**
         * 先加速再减速，计算滚动动画在当前时刻的位置。
         *
         * @param t - 已播放时长
         * @param b - 起始滚动位置
         * @param c - 总滚动距离，可为负数
         * @param d - 动画总时长
         * @returns 当前的垂直滚动位置
         */
        easeInOutQuad(t: number, b: number, c: number, d: number): number
    }
}

/** {@inheritDoc Math.easeInOutQuad} */
Math.easeInOutQuad = function (t: number, b: number, c: number, d: number): number {
    t /= d / 2
    if (t < 1) {
        return c / 2 * t * t + b
    }
    t--
    return -c / 2 * (t * (t - 2) - 1) + b
}

// requestAnimationFrame for Smart Animating http://goo.gl/sx5sts
/** 供平滑滚动使用的帧调度函数，浏览器缺少动画帧接口时使用定时器。 */
const requestAnimFrame: (callback: FrameRequestCallback) => void = (function (): (callback: FrameRequestCallback) => void {
    return window.requestAnimationFrame || window.webkitRequestAnimationFrame || window.mozRequestAnimationFrame || function (callback: FrameRequestCallback): void {
        window.setTimeout(callback, 1000 / 60)
    }
})()

/**
 * 将工作区域滚动至指定位置，用户偏好减少动效时立即定位。
 *
 * @param to - 目标垂直位置，单位为像素
 * @param duration - 动画时长，单位为毫秒，默认 500
 * @param callback - 滚动结束后执行的回调
 */
export function scrollTo(to: number, duration?: number, callback?: () => void): void {
    const container: HTMLElement = document.querySelector<HTMLElement>('.workspace-viewport') || document.documentElement
    if (window.matchMedia('(prefers-reduced-motion: reduce)').matches) {
        container.scrollTop = to
        callback?.()
        return
    }
    const start: number = container.scrollTop
    const change: number = to - start
    const increment: number = 20
    let currentTime: number = 0
    duration = (typeof (duration) === 'undefined') ? 500 : duration
    const animateScroll: () => void = function (): void {
        // increment the time
        currentTime += increment
        // find the value with the quadratic in-out easing function
        const val: number = Math.easeInOutQuad(currentTime, start, change, duration!)
        container.scrollTop = val
        // do the animation unless its over
        if (currentTime < duration) {
            requestAnimFrame(animateScroll)
        } else {
            if (callback && typeof (callback) === 'function') {
                // the animation is done so lets callback
                callback()
            }
        }
    }
    animateScroll()
}

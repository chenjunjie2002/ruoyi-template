declare global {
    interface Window {
        webkitRequestAnimationFrame?: typeof requestAnimationFrame
        mozRequestAnimationFrame?: typeof requestAnimationFrame
    }
    interface Math {
        easeInOutQuad(t: number, b: number, c: number, d: number): number
    }
}

Math.easeInOutQuad = function (t: number, b: number, c: number, d: number): number {
    t /= d / 2
    if (t < 1) {
        return c / 2 * t * t + b
    }
    t--
    return -c / 2 * (t * (t - 2) - 1) + b
}

// requestAnimationFrame for Smart Animating http://goo.gl/sx5sts
const requestAnimFrame: (callback: FrameRequestCallback) => void = (function (): (callback: FrameRequestCallback) => void {
    return window.requestAnimationFrame || window.webkitRequestAnimationFrame || window.mozRequestAnimationFrame || function (callback: FrameRequestCallback): void {
        window.setTimeout(callback, 1000 / 60)
    }
})()

/**
 * @param to
 * @param duration
 * @param callback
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

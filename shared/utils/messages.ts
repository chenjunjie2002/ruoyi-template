/** 同一提示入口过滤重复错误的时间窗口，单位为毫秒。 */
export const ERROR_WINDOW: number = 2500

// 每个消息入口独立记录去重窗口，失败提示不会在并发响应中重复弹出。
/**
 * 为一个提示入口创建独立的重复错误过滤器。
 *
 * @returns 判断是否应展示消息的函数，在时间窗口内过滤相同文本及空消息
 */
export function createErrorFilter(): (message: string) => boolean {
    const recent: Map<string, number> = new Map<string, number>()
    return (message: string): boolean => {
        const now: number = Date.now()
        for (const [text, time] of recent) if (now - time >= ERROR_WINDOW) recent.delete(text)
        if (!message || recent.has(message)) return false
        recent.set(message, now)
        return true
    }
}

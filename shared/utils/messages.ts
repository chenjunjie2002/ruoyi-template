export const ERROR_WINDOW: number = 2500

// 每个消息入口独立记录去重窗口，失败提示不会在并发响应中重复弹出。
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

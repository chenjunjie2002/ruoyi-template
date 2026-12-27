/** 可配置复制内容、成功回调和监听清理函数的指令宿主元素。 */
interface CopyElement extends HTMLElement {
    /** 复制操作结束时通知调用方的回调 */
    $copyCallback?: (text: string) => void
    /** 点击元素时复制的文本 */
    $copyValue: string
    /** 解除复制事件监听的清理函数 */
    $destroyCopy?: () => void
}

export default {
    /**
     * 给宿主元素绑定需复制的内容或复制结果回调。
     *
     * @param el - 承载复制指令的元素
     * @param options - 指令值及区分回调与文本的参数
     */
    beforeMount(el: CopyElement, {value, arg}: DirectiveBinding): void {
        if (arg === "callback") {
            el.$copyCallback = value
        } else {
            el.$copyValue = value
            const handler: () => void = (): void => {
                copyTextToClipboard(el.$copyValue)
                if (el.$copyCallback) {
                    el.$copyCallback(el.$copyValue)
                }
            }
            el.addEventListener("click", handler)
            el.$destroyCopy = (): void => el.removeEventListener("click", handler)
        }
    }
}

/**
 * 通过临时文本框复制内容，操作后恢复原焦点和选择范围。
 *
 * @param input - 待复制的文本
 * @param options - 临时文本框的挂载容器，默认使用 document.body
 * @returns 浏览器是否报告复制成功
 */
function copyTextToClipboard(input: string, {target = document.body}: { target?: HTMLElement } = {}): boolean {
    const element: HTMLTextAreaElement = document.createElement('textarea')
    const previouslyFocusedElement: HTMLElement = document.activeElement as HTMLElement

    element.value = input

    // Prevent keyboard from showing on mobile
    element.setAttribute('readonly', '')

    element.style.contain = 'strict'
    element.style.position = 'absolute'
    element.style.left = '-9999px'
    element.style.fontSize = '12pt' // Prevent zooming on iOS

    const selection: Selection | null = document.getSelection()
    const originalRange: Range | null = selection && selection.rangeCount > 0 ? selection.getRangeAt(0) : null

    target.append(element)
    element.select()

    // Explicit selection workaround for iOS
    element.selectionStart = 0
    element.selectionEnd = input.length

    let isSuccess: boolean = false
    try {
        isSuccess = document.execCommand('copy')
    } catch {
    }

    element.remove()

    if (originalRange && selection) {
        selection.removeAllRanges()
        selection.addRange(originalRange)
    }

    // Get the focus back on the previously focused element, if any
    if (previouslyFocusedElement) {
        previouslyFocusedElement.focus()
    }

    return isSuccess
}

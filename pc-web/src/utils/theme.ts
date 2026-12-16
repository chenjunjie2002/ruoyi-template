export const DEFAULT_THEME = '#0066ce'

export function handleThemeStyle(theme: string): void {
    const root = document.documentElement
    const custom = Boolean(theme && theme.toLowerCase() !== DEFAULT_THEME)
    root.toggleAttribute('data-custom-primary', custom)
    if (custom) {
        root.style.setProperty('--admin-primary', theme)
    } else {
        root.style.removeProperty('--admin-primary')
    }
}

// 委托到文档，弹出的菜单和虚拟表格复用的行都不需要单独绑定事件。
const targets = [
    'button', 'a[href]', '[role="button"]', '.el-menu-item', '.el-sub-menu__title',
    '.el-tabs__item', '.tags-view-item', '.right-menu-item.hover-effect', '.hamburger-container',
    '.el-dropdown-menu__item', '.el-select-dropdown__item', '.el-pager li', '.search-item',
    '.el-radio', '.el-radio-button__inner', '.el-checkbox', '.el-switch', '.el-tree-node__content',
    '.el-table-v2__row', '.el-table-v2__expand-icon', '.el-table-v2__header-cell.is-sortable',
    '.el-input__wrapper', '.el-select__wrapper', '.el-textarea__inner', '.el-card'
].join(',')
const disabled = ':disabled, [aria-disabled="true"], .is-disabled, .is-loading, .disabled'
const fields = '.el-input__wrapper, .el-select__wrapper, .el-textarea__inner'

export function enableGlassMotion() {
    const reduced = window.matchMedia('(prefers-reduced-motion: reduce)')
    const controller = new AbortController()
    const options = {capture: true, passive: true, signal: controller.signal}
    let hovered: HTMLElement | null = null
    let timer: number | undefined
    let lift: Animation | undefined

    function resetLift() {
        window.clearTimeout(timer)
        hovered = null
        if (!lift) return
        const previous = lift
        lift = undefined
        if (reduced.matches) previous.cancel()
        else {
            previous.onfinish = () => previous.cancel()
            previous.reverse()
        }
    }

    function onOver(event: PointerEvent) {
        if (event.pointerType !== 'mouse' || event.buttons || reduced.matches) return
        const item = event.target instanceof Element ? event.target.closest<HTMLElement>(targets) : null
        if (item === hovered) return
        resetLift()
        if (!item || item.closest(disabled)) return
        hovered = item
        timer = window.setTimeout(() => {
            if (!item.matches(':hover') || item.matches(':active') || item.closest(disabled) || reduced.matches) return
            if (item.matches(fields) && item.matches(':focus-within')) return
            // 单独使用 translate，不覆盖虚拟行定位或已有的 transform。
            lift = item.animate([
                {translate: '0 0', filter: 'drop-shadow(0 0 0 transparent)'},
                {translate: '0 -4px', filter: 'drop-shadow(0 4px 5px rgb(15 49 95 / 18%))'}
            ], {id: 'mac-lift', duration: 240, easing: 'cubic-bezier(.2,.78,.28,1)', fill: 'forwards'})
        }, 500)
    }

    function onPress(event: PointerEvent) {
        // 保持抬起位置直到指针离开，避免按住上边缘时按钮回落导致点击落空。
        if (!event.isPrimary || event.button !== 0 || reduced.matches || !CSS.registerProperty) return
        if (!(event.target instanceof Element) || event.target.closest('input, textarea, select, [contenteditable]')) return
        const item = event.target.closest<HTMLElement>(targets)
        if (!item || item.matches(fields + ', .el-card') || item.closest(disabled)) return
        const rect = item.getBoundingClientRect()
        if (!rect.width || !rect.height) return
        const x = event.clientX - rect.left
        const y = event.clientY - rect.top
        // 在原有渐变上叠加一层瞬时背景，不插入遮挡文字或接收点击的节点。
        item.getAnimations().find(a => a.id === 'mac-ripple')?.cancel()
        const ink = item.matches('.el-button, .el-radio-button__inner') ? 'currentColor' : 'var(--mac-blue)'
        const glow = `color-mix(in srgb, ${ink} var(--wave-ink), transparent)`
        const center = `color-mix(in srgb, ${ink} calc(var(--wave-ink) * .45), transparent)`
        const backgroundImage = `radial-gradient(circle farthest-corner at ${x}px ${y}px,
            ${center} calc(var(--wave-size) - 12%), ${glow} var(--wave-size),
            transparent calc(var(--wave-size) + 10%)), ${getComputedStyle(item).backgroundImage}`
        item.animate([
            {backgroundImage, '--wave-size': '0%', '--wave-ink': '24%'},
            {backgroundImage, '--wave-size': '108%', '--wave-ink': '0%'}
        ], {id: 'mac-ripple', duration: 540, easing: 'cubic-bezier(.25,.42,.34,1)'})
    }

    document.addEventListener('pointerover', onOver, options)
    document.addEventListener('pointerout', event => {
        if (!(event.relatedTarget instanceof Node) || !hovered?.contains(event.relatedTarget)) resetLift()
    }, options)
    document.addEventListener('pointerdown', onPress, options)
    document.addEventListener('focusin', event => {
        if (!hovered || !(event.target instanceof Node)) return
        if (hovered.matches(fields) || !hovered.contains(event.target)) resetLift()
    }, options)
    document.addEventListener('scroll', resetLift, options)
    window.addEventListener('blur', resetLift, {signal: controller.signal})
    reduced.addEventListener('change', resetLift, {signal: controller.signal})
    return () => {
        controller.abort()
        resetLift()
    }
}

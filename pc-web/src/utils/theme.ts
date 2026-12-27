import {animate} from 'motion/mini'
import {playGlassRipple} from '@shared/liquid-metal'

/** PC 未指定自定义主题色时使用的默认颜色。 */
export const DEFAULT_THEME: string = '#272729'

/**
 * 将自定义主题色应用到文档根节点，使用默认颜色时清除覆盖值。
 *
 * @param theme - 目标主题颜色
 */
export function handleThemeStyle(theme: string): void {
    const root: HTMLElement = document.documentElement
    const custom: boolean = Boolean(theme && theme.toLowerCase() !== DEFAULT_THEME)
    root.toggleAttribute('data-custom-primary', custom)
    if (custom) {
        root.style.setProperty('--admin-primary', theme)
    } else {
        root.style.removeProperty('--admin-primary')
    }
}

// 委托到文档，弹出的菜单和虚拟表格复用的行都不需要单独绑定事件。
/** 支持指针悬停和点击效果的元素选择器。 */
const targets: string = [
    'button', 'a[href]:not(.tag-link)', '[role="button"]', '.el-menu-item', '.el-sub-menu__title',
    '.el-tabs__item', '.tags-view-item', '.right-menu-item.hover-effect', '.hamburger-container',
    '.el-dropdown-menu__item', '.el-select-dropdown__item:not(.el-tree-node__content > *)', '.el-cascader-node', '.el-pager li', '.search-item',
    '.el-radio', '.el-radio-button', '.el-checkbox', '.el-switch', '.el-tree-node__content',
    '.el-table-v2__row', '.el-table-v2__expand-icon', '.el-table-v2__header-cell.is-sortable',
    '.el-input__wrapper', '.el-select__wrapper', '.el-textarea__inner', '.el-card', '.thumbnail-grid article'
].join(',')
/** 需要跳过动效的禁用、加载状态选择器。 */
const disabled: ":disabled, [aria-disabled=\"true\"], .is-disabled, .is-loading, .disabled" = ':disabled, [aria-disabled="true"], .is-disabled, .is-loading, .disabled'
/** 需要特殊处理的输入控件外层选择器。 */
const fields: string = '.el-input__wrapper, .el-select__wrapper, .el-textarea__inner'

/**
 * 统一监听页面内的指针操作，为可交互元素应用反馈。
 *
 * @returns 停止事件监听并清理动效的函数
 */
export function enableGlassMotion(): () => void {
    const reduced: MediaQueryList = window.matchMedia('(prefers-reduced-motion: reduce)')
    const controller: AbortController = new AbortController()
    const options: { capture: boolean; passive: boolean; signal: AbortSignal } = {capture: true, passive: true, signal: controller.signal}

    // 只观察实际选中态，避免列表滚动、移入行或整页刷新时循环播放。
    const selected: string = [
        '.el-menu-item.is-active', '.el-menu--collapse .el-sub-menu.is-active > .el-sub-menu__title',
        '.el-menu--horizontal .el-sub-menu.is-active > .el-sub-menu__title',
        '.el-menu--popup .el-sub-menu.is-active > .el-sub-menu__title', '.tags-view-item.active', '.el-pager li.is-active',
        '.el-tabs__item.is-active', '.el-tree-node.is-current > .el-tree-node__content',
        '.el-radio.is-checked', '.el-radio-button.is-active', '.el-table-v2__row.is-selected',
        '.search-item.is-active:not(:hover)', '.el-select-dropdown__item.is-selected:not(.el-tree-node__content > *)', '.el-tree-node__content:has(> .el-select-dropdown__item.is-selected)',
        '.el-cascader-node.is-active', '.period.active',
        '.library-navigation button[aria-pressed=true]', '.thumbnail-grid .selected', '.active-from-item > .el-form-item',
        '.day[aria-pressed=true]', '.icon-item[aria-pressed=true]', '.icon-ul button[aria-pressed=true]',
        '.el-checkbox__input.is-checked .el-checkbox__inner', '.el-date-table td:is(.current,.start-date,.end-date) .el-date-table-cell__text',
        '.holiday-presets button[aria-pressed=true]'
    ].join(',')
    const selectionClass: RegExp = /(?:^|\s)(?:active|is-active|is-checked|is-current|is-selected|selected|current|start-date|end-date|active-from-item)(?:\s|$)/
    const reflections: Map<Element, ReturnType<typeof animate>> = new Map<Element, ReturnType<typeof animate>>()

    function cancelReflections(): void {
        reflections.forEach((flow: ReturnType<typeof animate>): void => flow.cancel())
        reflections.clear()
    }

    function reflect(item: Element): void {
        if (reduced.matches || !item.animate || reflections.has(item) || item.closest(disabled)) return
        const flow: ReturnType<typeof animate> = item.matches('.el-switch__action')
            ? animate(item, {transform: ['scale(1)', 'scale(1.16, .87)', 'scale(.95, 1.05)', 'scale(1)']},
                {duration: .36, times: [0, .35, .74, 1], ease: 'easeInOut'})
            : animate(item, {
                '--liquid-x': ['0%', '71%', '100%', '87%'],
                '--liquid-y': ['82%', '14%', '62%', '46%']
            }, {duration: 1.16, times: [0, .53, .81, 1], ease: 'easeInOut'})
        reflections.set(item, flow)
        flow.then((): void => {
            if (reflections.get(item) === flow) reflections.delete(item)
        })
    }

    // 异步确认后，值更新可能早于 loading 解除。跟随滑块实际位移，取消和首次挂载不会触发。
    document.addEventListener('transitionrun', (event: TransitionEvent): void => {
        const knob: EventTarget | null = event.target
        if (event.propertyName === 'left' && knob instanceof HTMLElement && knob.matches('.el-switch__action')) reflect(knob)
    }, options)

    const selections: MutationObserver = new MutationObserver((records: MutationRecord[]): void => {
        for (const {target, oldValue, attributeName} of records) {
            if (!(target instanceof HTMLElement)) continue
            if (attributeName === 'class' && selectionClass.test(target.className) === selectionClass.test(oldValue || '')) continue
            let item: Element | null = target
            if (target.matches('.el-tree-node')) item = target.querySelector(':scope > .el-tree-node__content')
            else if (target.matches('.el-tree-node__content > .el-select-dropdown__item')) item = target.parentElement
            else if (target.matches('.el-sub-menu')) item = target.querySelector(':scope > .el-sub-menu__title')
            else if (target.matches('.el-checkbox__input')) item = target.querySelector('.el-checkbox__inner')
            else if (target.matches('.el-date-table td')) item = target.querySelector('.el-date-table-cell__text')
            else if (target.closest('.form-builder')) item = target.querySelector(':scope > .el-form-item') || target
            if (!item) continue
            if (item.matches(selected)) reflect(item)
            else {
                reflections.get(item)?.cancel()
                reflections.delete(item)
            }
        }
    })
    selections.observe(document.body, {attributeOldValue: true, attributeFilter: ['class', 'aria-pressed'], subtree: true})
    document.querySelectorAll(selected).forEach(reflect)
    reduced.addEventListener('change', cancelReflections, {signal: controller.signal})

    // 悬停只抬升容器。露珠纹理保持静止，扫光仍由上面的选中态变化触发。
    let hovered: HTMLElement | null = null
    let timer: number | undefined
    let lift: Animation | undefined

    function resetLift(): void {
        window.clearTimeout(timer)
        hovered = null
        if (!lift) return
        const previous: Animation = lift
        lift = undefined
        if (reduced.matches) previous.cancel()
        else {
            previous.onfinish = (): void => previous.cancel()
            previous.reverse()
        }
    }

    function onOver(event: PointerEvent): void {
        if (event.pointerType !== 'mouse' || event.buttons || reduced.matches) return
        const item: HTMLElement | null = event.target instanceof Element ? event.target.closest<HTMLElement>(targets) : null
        if (item === hovered) return
        resetLift()
        if (!item || !item.animate || item.closest(disabled)) return
        hovered = item
        timer = window.setTimeout((): void => {
            if (!item.isConnected || !item.matches(':hover') || item.matches(':active') || item.closest(disabled) || reduced.matches) return
            if (item.matches(fields) && item.matches(':focus-within')) return
            // 虚拟行只抬升 2px，保留行缝和本身的玻璃投影，不给整行文字叠加模糊阴影。
            const frames: { translate: string }[] | { translate: string; filter: string }[] = item.matches('.el-table-v2__row')
                ? [{translate: '0 0'}, {translate: '0 -2px'}]
                : [{translate: '0 0', filter: 'drop-shadow(0 0 0 transparent)'},
                   {translate: '0 -4px', filter: 'drop-shadow(0 4px 5px rgb(16 16 17 / 18%))'}]
            lift = item.animate(frames, {id: 'mac-lift', duration: 240, easing: 'cubic-bezier(.2,.78,.28,1)', fill: 'forwards'})
        }, 500)
    }

    function onPress(event: PointerEvent): void {
        if (!event.isPrimary || event.button !== 0 || reduced.matches) return
        if (!(event.target instanceof Element) || event.target.closest('input, textarea, select, [contenteditable]')) return
        const item: HTMLElement | null = event.target.closest<HTMLElement>(targets)
        if (!item || item.matches(fields + ', .el-card, .thumbnail-grid article') || item.closest(disabled)) return
        playGlassRipple(item, event)
    }

    document.addEventListener('pointerover', onOver, options)
    document.addEventListener('pointerout', (event: PointerEvent): void => {
        if (!(event.relatedTarget instanceof Node) || !hovered?.contains(event.relatedTarget)) resetLift()
    }, options)
    document.addEventListener('pointerdown', onPress, options)
    document.addEventListener('focusin', (event: FocusEvent): void => {
        if (!hovered || !(event.target instanceof Node)) return
        if (hovered.matches(fields) || !hovered.contains(event.target)) resetLift()
    }, options)
    document.addEventListener('scroll', resetLift, options)
    window.addEventListener('blur', resetLift, {signal: controller.signal})
    reduced.addEventListener('change', resetLift, {signal: controller.signal})
    return (): void => {
        selections.disconnect()
        cancelReflections()
        controller.abort()
        resetLift()
    }
}

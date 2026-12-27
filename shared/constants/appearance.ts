/**
 * 外观偏好，auto 跟随系统，light 浅色，dark 深色。
 *
 * @see {@link appearanceModes}
 */
export type AppearanceMode = 'auto' | 'light' | 'dark'

/** 系统跟随、浅色和深色的可选外观及显示名称。 */
export const appearanceModes: readonly {value: AppearanceMode, label: string}[] = [
    {value: 'auto', label: '跟随系统'},
    {value: 'light', label: '浅色'},
    {value: 'dark', label: '深色'}
]

/**
 * 校验已保存的外观值能否用于当前应用。
 *
 * @param value - 待校验的外观值
 * @returns 是否为 auto、light 或 dark
 */
export function isAppearanceMode(value: unknown): value is AppearanceMode {
    return value === 'auto' || value === 'light' || value === 'dark'
}

/**
 * 根据当前实际配色切换到另一种固定外观。
 *
 * @param dark - 当前是否以深色显示
 * @returns 应写入的浅色或深色偏好
 */
export function oppositeTheme(dark: boolean): AppearanceMode {
    return dark ? 'light' : 'dark'
}

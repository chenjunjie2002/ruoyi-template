export type AppearanceMode = 'auto' | 'light' | 'dark'

export const appearanceModes: readonly {value: AppearanceMode, label: string}[] = [
    {value: 'auto', label: '跟随系统'},
    {value: 'light', label: '浅色'},
    {value: 'dark', label: '深色'}
]

export function isAppearanceMode(value: unknown): value is AppearanceMode {
    return value === 'auto' || value === 'light' || value === 'dark'
}

export function oppositeTheme(dark: boolean): AppearanceMode {
    return dark ? 'light' : 'dark'
}

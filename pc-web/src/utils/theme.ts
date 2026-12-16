export const DEFAULT_THEME = '#2456db'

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

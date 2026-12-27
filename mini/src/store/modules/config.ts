import {isAppearanceMode, oppositeTheme, type AppearanceMode} from '@shared/constants/appearance'
export {appearanceModes} from '@shared/constants/appearance'
import initialConfig, {type AppConfig} from '@/config'
import {defineStore, type SetupStoreDefinition} from 'pinia'
import {computed, ref, watch, type Ref, type ComputedRef} from 'vue'

const themeKey: string = 'appearance-mode'

function systemIsDark(): boolean {
    // #ifdef H5
    return window.matchMedia('(prefers-color-scheme: dark)').matches
    // #endif
    // #ifdef MP-WEIXIN
    return (uni.getAppBaseInfo?.().theme || uni.getSystemInfoSync().theme) === 'dark'
    // #endif
}

interface ConfigStore {
    config: Ref<AppConfig>
    setConfig(value: AppConfig): void
    mode: Ref<AppearanceMode>
    dark: ComputedRef<boolean>
    navigationColor: ComputedRef<string>
    pageStyle: ComputedRef<string>
    applyTheme(): void
    followSystem(): () => void
    toggleTheme(value?: string): void
}

export const useConfigStore: SetupStoreDefinition<'config', ConfigStore> = defineStore<'config', ConfigStore>('config', (): ConfigStore => {
    const config: Ref<AppConfig> = ref<AppConfig>(initialConfig)
    function setConfig(value: typeof initialConfig): void {
        config.value = value
    }

    const saved: string = uni.getStorageSync<string>(themeKey)
    const mode: Ref<AppearanceMode> = ref<AppearanceMode>(isAppearanceMode(saved) ? saved : 'auto')
    const systemDark: Ref<boolean> = ref<boolean>(systemIsDark())
    const dark: ComputedRef<boolean> = computed<boolean>((): boolean => mode.value === 'auto' ? systemDark.value : mode.value === 'dark')
    const navigationColor: ComputedRef<string> = computed<string>((): string => dark.value ? '#101116' : '#e9e9e9')
    const pageStyle: ComputedRef<string> = computed<string>((): string => 'background-color:' + navigationColor.value)

    function applyTheme(): void {
        systemDark.value = systemIsDark()
    }

    function followSystem(): () => void {
        // #ifdef H5
        const media: MediaQueryList = window.matchMedia('(prefers-color-scheme: dark)')
        const sync: (event: MediaQueryListEvent) => void = (event: MediaQueryListEvent): void => { systemDark.value = event.matches }
        media.addEventListener('change', sync)
        return (): void => media.removeEventListener('change', sync)
        // #endif
        // #ifdef MP-WEIXIN
        const syncTheme: (event: { theme: string }) => void = (event: {theme: string}): void => { systemDark.value = event.theme === 'dark' }
        uni.onThemeChange?.(syncTheme)
        return (): void => uni.offThemeChange?.(syncTheme)
        // #endif
    }

    // H5 的选择器、日期弹层可能挂在页面根节点之外。
    // #ifdef H5
    watch(dark, (value: boolean): void => {
        document.body.classList.toggle('platinum-dark', value)
        document.body.style.colorScheme = value ? 'dark' : 'light'
    }, {immediate: true})
    // #endif

    function toggleTheme(value?: string): void {
        mode.value = isAppearanceMode(value) ? value : oppositeTheme(dark.value)
        uni.setStorageSync(themeKey, mode.value)
    }

    return {config, setConfig, mode, dark, navigationColor, pageStyle, applyTheme, followSystem, toggleTheme}
})

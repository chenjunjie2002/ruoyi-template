import {isAppearanceMode, oppositeTheme, type AppearanceMode} from '@shared/constants/appearance'
export {appearanceModes} from '@shared/constants/appearance'
import initialConfig, {type AppConfig} from '@/config'
import {defineStore, type SetupStoreDefinition} from 'pinia'
import {computed, ref, watch, type Ref, type ComputedRef} from 'vue'

/** 移动端外观偏好的本地存储键。 */
const themeKey: string = 'appearance-mode'

/**
 * 读取浏览器或微信当前系统配色。
 *
 * @returns 系统处于深色模式时为 true
 */
function systemIsDark(): boolean {
    // #ifdef H5
    return window.matchMedia('(prefers-color-scheme: dark)').matches
    // #endif
    // #ifdef MP-WEIXIN
    return (uni.getAppBaseInfo?.().theme || uni.getSystemInfoSync().theme) === 'dark'
    // #endif
}

/** 移动端应用配置和外观偏好，供小程序与 H5 共用。 */
interface ConfigStore {
    /** 应用信息及 API 基础地址 */
    config: Ref<AppConfig>
    /**
     * 替换当前应用配置。
     *
     * @param value - 包含应用信息与接口地址的配置
     */
    setConfig(value: AppConfig): void
    /**
     * 外观偏好，auto 跟随系统，light 浅色，dark 深色
     *
     * @see {@link AppearanceMode}
     */
    mode: Ref<AppearanceMode>
    /** 当前实际使用的配色是否为深色 */
    dark: ComputedRef<boolean>
    /** 原生导航栏背景色 */
    navigationColor: ComputedRef<string>
    /** 供页面根节点绑定的主题样式 */
    pageStyle: ComputedRef<string>
    /**
     * 将当前外观应用到页面和导航区域。
     */
    applyTheme(): void
    /**
     * 监听浏览器或小程序的系统配色变化。
     *
     * @returns 停止监听的清理函数
     */
    followSystem(): () => void
    /**
     * 应用指定外观，未提供有效模式时切换深浅配色。
     *
     * @param value - 可选的外观模式
     */
    toggleTheme(value?: string): void
}

/** 管理移动端的应用配置和外观偏好。 */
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

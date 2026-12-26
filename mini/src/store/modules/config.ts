import initialConfig from '@/config'
import {defineStore} from 'pinia'
import {computed, ref, watch} from 'vue'

const themeKey = 'appearance-mode'
export const appearanceModes = [
    {value: 'auto', label: '跟随系统'},
    {value: 'light', label: '浅色'},
    {value: 'dark', label: '深色'}
]

function systemIsDark() {
    // #ifdef H5
    return window.matchMedia('(prefers-color-scheme: dark)').matches
    // #endif
    // #ifdef MP-WEIXIN
    return (uni.getAppBaseInfo?.().theme || uni.getSystemInfoSync().theme) === 'dark'
    // #endif
}

export const useConfigStore = defineStore('config', () => {
    const config = ref(initialConfig)

    function setConfig(value: typeof initialConfig) {
        config.value = value
    }

    const mode = ref<string>(uni.getStorageSync(themeKey) || 'auto')
    const systemDark = ref(systemIsDark())
    const dark = computed(() => mode.value === 'auto' ? systemDark.value : mode.value === 'dark')
    const navigationColor = computed(() => dark.value ? '#101116' : '#e8eaf0')
    const pageStyle = computed(() => 'background-color:' + navigationColor.value)

    function applyTheme() {
        systemDark.value = systemIsDark()
    }

    function followSystem() {
        // #ifdef H5
        const media = window.matchMedia('(prefers-color-scheme: dark)')
        const sync = (event: MediaQueryListEvent) => {
            systemDark.value = event.matches
        }
        media.addEventListener('change', sync)
        return () => media.removeEventListener('change', sync)
        // #endif
        // #ifdef MP-WEIXIN
        const syncTheme = (event: { theme: string }) => {
            systemDark.value = event.theme === 'dark'
        }
        uni.onThemeChange?.(syncTheme)
        return () => uni.offThemeChange?.(syncTheme)
        // #endif
    }

    // H5 的选择器、日期弹层可能挂在页面根节点之外。
    // #ifdef H5
    watch(dark, value => {
        document.body.classList.toggle('platinum-dark', value)
        document.body.style.colorScheme = value ? 'dark' : 'light'
    }, {immediate: true})

    // #endif

    function toggleTheme(value?: string) {
        mode.value = value || (dark.value ? 'light' : 'dark')
        uni.setStorageSync(themeKey, mode.value)
    }

    return {config, setConfig, mode, dark, navigationColor, pageStyle, applyTheme, followSystem, toggleTheme}
})

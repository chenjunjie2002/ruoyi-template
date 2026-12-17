import {defineStore} from 'pinia'
import {computed, nextTick, ref} from 'vue'

const themeKey = 'appearance-mode'
const night = {
    '--admin-primary': '#97caff',
    '--admin-active': '#2b415b',
    '--mac-blue': '#9ed0ff',
    '--field-focus': '#77abe3',
    '--mac-violet': '#c6abff',
    '--mac-teal': '#6de7c6',
    '--mac-orange': '#ffbc71',
    '--mac-pink': '#ffa0cb',
    '--mac-blue-fill': 'linear-gradient(#384f69, #24394f)',
    '--mac-violet-fill': 'linear-gradient(#50416b, #392e4d)',
    '--mac-red-fill': 'linear-gradient(#604047, #45252a)',
    '--record-surface': 'rgba(19,27,44,.30)',
    '--record-heading': 'linear-gradient(110deg,rgba(87,133,191,.26),rgba(100,104,165,.26) 62%,rgba(68,137,162,.25))',
    '--record-fill': 'rgba(14,19,32,.35)',
    '--record-stripe': 'rgba(43,52,69,.25)',
    '--record-active': 'rgba(47,68,102,.6)',
    '--admin-fg': '#f6f7fb',
    '--admin-muted': '#cfd9e9',
    '--admin-border': 'rgba(255,255,255,.15)',
    '--admin-danger': '#ff9d9a',
    '--admin-success': '#83e7bc',
    '--admin-success-bg': 'rgba(22,136,88,.28)',
    '--admin-panel': '#303238',
    '--admin-nav': 'rgba(37,39,45,.87)',
    '--admin-wallpaper': 'var(--night-wallpaper)',
    '--window-tint': 'radial-gradient(ellipse at 90% 8%,rgba(82,107,182,.39),transparent 60%),linear-gradient(133deg,rgba(16,23,39,.64),rgba(23,24,39,.4),rgba(13,24,41,.67))',
    '--glass-edge': 'rgba(255,255,255,.26)',
    '--glass-panel': 'rgba(36,39,49,.4)',
    '--glass-sheen': 'linear-gradient(124deg,rgba(255,255,255,.09),transparent 43%,rgba(199,216,255,.04))',
    '--glass-line': 'rgba(229,241,255,.13)',
    '--glass-inset': 'rgba(7,13,24,.29)',
    '--glass-dense': 'rgba(35,37,42,.9)',
    '--glass-shadow': 'inset 0 1px rgba(255,255,255,.16),0 10px 32px rgba(0,0,0,.18)',
    '--control-fill': 'linear-gradient(rgba(255,255,255,.18),rgba(255,255,255,.11))',
    '--control-pressed': 'rgba(0,0,0,.26)',
    '--control-shadow': 'inset 0 1px rgba(255,255,255,.12),0 1px 2px rgba(0,0,0,.18)'
}

export const useConfigStore = defineStore('config', () => {
    const config = ref()
    const setConfig = (val) => {
        config.value = val
    }
    const dark = ref(uni.getStorageSync(themeKey) === 'dark')
    const pageStyle = computed(() => dark.value
        ? Object.entries(night).map(([key, value]) => key + ':' + value).join(';')
        : '')
    const navigationColor = computed(() => dark.value ? '#25272d' : '#f5faff')

    function applyTheme() {
        // #ifdef H5
        for (const [key, value] of Object.entries(night)) {
            if (dark.value) document.body.style.setProperty(key, value)
            else document.body.style.removeProperty(key)
        }
        document.body.style.colorScheme = dark.value ? 'dark' : 'light'
        // #endif
    }

    function toggleTheme(mode) {
        dark.value = mode ? mode === 'dark' : !dark.value
        uni.setStorageSync(themeKey, dark.value ? 'dark' : 'light')
        applyTheme()
    }

    async function updateTabBar() {
        // H5 从列表返回工作台时，onShow 早于页面栈切换完成。
        // #ifdef H5
        await nextTick()
        const pages = getCurrentPages()
        const current = pages[pages.length - 1]
        if (!current?.$page?.meta?.isTabBar) return
        // #endif
        uni.setTabBarStyle({
            backgroundColor: navigationColor.value,
            color: dark.value ? '#d4d8df' : '#51647d',
            selectedColor: dark.value ? '#97caff' : '#0066ce',
            borderStyle: dark.value ? 'black' : 'white'
        })
    }

    return {
        config, setConfig, dark, navigationColor, pageStyle, applyTheme, toggleTheme, updateTabBar
    }
})
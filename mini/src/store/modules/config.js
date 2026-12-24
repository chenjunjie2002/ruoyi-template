import {defineStore} from 'pinia'
import {computed, nextTick, ref} from 'vue'

const themeKey = 'appearance-mode'
const night = {
    '--admin-primary': '#97caff',
    '--primary-fill': '#1264c2',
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
    '--record-surface': 'rgba(16,24,40,.44)',
    '--record-heading': 'linear-gradient(106deg,rgba(100,128,176,.24),rgba(118,127,180,.21))',
    '--record-fill': 'rgba(25,33,48,.49)',
    '--record-stripe': 'rgba(57,64,92,.26)',
    '--record-active': 'rgba(71,93,126,.46)',
    '--admin-fg': '#f6f7fb',
    '--admin-muted': '#bcc9de',
    '--admin-border': 'rgba(219,231,255,.12)',
    '--admin-danger': '#ff9d9a',
    '--admin-success': '#83e7bc',
    '--admin-success-bg': 'rgba(22,136,88,.28)',
    '--admin-panel': '#283043',
    '--admin-nav': 'rgba(26,33,49,.88)',
    '--admin-wallpaper': 'var(--night-wallpaper)',
    '--window-tint': 'linear-gradient(126deg,rgba(13,20,34,.6),rgba(13,20,34,.54))',
    '--glass-edge': 'rgba(217,231,255,.18)',
    '--glass-panel': 'rgba(22,29,45,.6)',
    '--glass-sheen': 'linear-gradient(124deg,rgba(255,255,255,.09),transparent 43%,rgba(199,216,255,.04))',
    '--glass-line': 'rgba(229,241,255,.13)',
    '--glass-inset': 'rgba(11,17,31,.35)',
    '--glass-dense': 'rgba(26,33,51,.92)',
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
            selectedColor: dark.value ? '#a7d3ff' : '#175fc4',
            borderStyle: dark.value ? 'black' : 'white'
        })
    }

    return {
        config, setConfig, dark, navigationColor, pageStyle, applyTheme, toggleTheme, updateTabBar
    }
})
import {defineStore} from 'pinia'
import {computed, ref} from 'vue'

const themeKey = 'appearance-mode'
const night = {
    '--admin-primary': '#97caff',
    '--admin-active': '#2b415b',
    '--mac-blue': '#8cc5ff',
    '--field-focus': '#77abe3',
    '--mac-violet': '#c6abff',
    '--mac-teal': '#6de7c6',
    '--mac-orange': '#ffbc71',
    '--mac-pink': '#ffa0cb',
    '--mac-blue-fill': 'linear-gradient(#384f69, #24394f)',
    '--mac-violet-fill': 'linear-gradient(#50416b, #392e4d)',
    '--mac-red-fill': 'linear-gradient(#604047, #45252a)',
    '--record-fill': 'rgba(20,23,31,.58)',
    '--record-stripe': 'rgba(35,41,55,.58)',
    '--admin-fg': '#f6f7fb',
    '--admin-muted': '#c9cdd6',
    '--admin-border': 'rgba(255,255,255,.15)',
    '--admin-danger': '#ff9d9a',
    '--admin-success': '#83e7bc',
    '--admin-success-bg': 'rgba(22,136,88,.28)',
    '--admin-panel': '#303238',
    '--admin-nav': 'rgba(37,39,45,.87)',
    '--admin-wallpaper': 'var(--night-wallpaper)',
    '--glass-edge': 'rgba(255,255,255,.26)',
    '--glass-panel': 'rgba(44,46,51,.6)',
    '--glass-inset': 'rgba(10,11,14,.34)',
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

    function updateTabBar() {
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
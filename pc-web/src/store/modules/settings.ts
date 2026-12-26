import defaultSettings from '@/settings'
import {useColorMode} from '@vueuse/core'
import {useDynamicTitle} from '@/utils/dynamicTitle'
import {DEFAULT_THEME, handleThemeStyle} from '@/utils/theme'

const appearance = useColorMode()

const {
    sideTheme,
    showSettings,
    navType,
    tagsView,
    tagsViewPersist,
    tagsIcon,
    tagsViewStyle,
    fixedHeader,
    sidebarLogo,
    dynamicTitle,
    footerVisible,
    footerContent
} = defaultSettings

const storageSetting = JSON.parse(localStorage.getItem('layout-setting') || '{}') || {}

interface SettingsState {
    title: string
    theme: string
    sideTheme: string
    showSettings: boolean
    navType: number
    tagsView: boolean
    tagsViewPersist: boolean
    tagsViewStyle: string
    tagsIcon: boolean
    fixedHeader: boolean
    sidebarLogo: boolean
    dynamicTitle: boolean
    footerVisible: boolean
    footerContent: string
}

const useSettingsStore = defineStore('settings', () => {
    const state = reactive<SettingsState>({
        title: '',
        theme: storageSetting.theme || DEFAULT_THEME,
        sideTheme: storageSetting.sideTheme || sideTheme,
        showSettings: showSettings,
        navType: storageSetting.navType === undefined ? navType : storageSetting.navType,
        tagsView: storageSetting.tagsView === undefined ? tagsView : storageSetting.tagsView,
        tagsViewPersist: storageSetting.tagsViewPersist === undefined ? tagsViewPersist : storageSetting.tagsViewPersist,
        tagsIcon: storageSetting.tagsIcon === undefined ? tagsIcon : storageSetting.tagsIcon,
        tagsViewStyle: storageSetting.tagsViewStyle === undefined ? tagsViewStyle : storageSetting.tagsViewStyle,
        fixedHeader: storageSetting.fixedHeader === undefined ? fixedHeader : storageSetting.fixedHeader,
        sidebarLogo: storageSetting.sidebarLogo === undefined ? sidebarLogo : storageSetting.sidebarLogo,
        dynamicTitle: storageSetting.dynamicTitle === undefined ? dynamicTitle : storageSetting.dynamicTitle,
        footerVisible: storageSetting.footerVisible === undefined ? footerVisible : storageSetting.footerVisible,
        footerContent: footerContent
    })
    const isDark = computed(() => appearance.value === 'dark')
    const appearanceMode = computed(() => appearance.store.value)

    // 设置网页标题
    function setTitle(title: string) {
        state.title = title
        useDynamicTitle()
    }

    function setAppearance(mode: 'light' | 'dark' | 'auto') {
        appearance.store.value = mode
    }

    function toggleTheme() {
        setAppearance(isDark.value ? 'light' : 'dark')
        nextTick(() => {
            handleThemeStyle(state.theme)
        })
    }

    return {
        ...toRefs(state), isDark, appearanceMode, setTitle, setAppearance, toggleTheme
    }
})

export default useSettingsStore

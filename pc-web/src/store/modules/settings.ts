import {oppositeTheme, type AppearanceMode} from '@shared/constants/appearance'
import type {ToRefs, ComputedRef} from 'vue'
import type {SetupStoreDefinition} from 'pinia'
import defaultSettings from '@/settings'
import {useColorMode} from '@vueuse/core'
import {useDynamicTitle} from '@/utils/dynamicTitle'
import {DEFAULT_THEME, handleThemeStyle} from '@/utils/theme'

const appearance: ReturnType<typeof useColorMode<AppearanceMode>> = useColorMode<AppearanceMode>()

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
}: typeof defaultSettings = defaultSettings

const storageSetting: Partial<SettingsState> = JSON.parse(localStorage.getItem('layout-setting') || '{}') || {}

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

type SettingsSetup = ToRefs<SettingsState> & {
    isDark: ComputedRef<boolean>
    appearanceMode: ComputedRef<AppearanceMode>
    setTitle(title: string): void
    setAppearance(mode: AppearanceMode): void
    toggleTheme(): void
}

const useSettingsStore: SetupStoreDefinition<'settings', SettingsSetup> = defineStore<'settings', SettingsSetup>('settings', (): SettingsSetup => {
    const state: SettingsState = reactive<SettingsState>({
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
    const isDark: ComputedRef<boolean> = computed<boolean>((): boolean => appearance.value === 'dark')
    const appearanceMode: ComputedRef<AppearanceMode> = computed<AppearanceMode>((): AppearanceMode => appearance.store.value)

    // 设置网页标题
    function setTitle(title: string): void {
        state.title = title
        useDynamicTitle()
    }

    function setAppearance(mode: AppearanceMode): void {
        appearance.store.value = mode
    }

    function toggleTheme(): void {
        setAppearance(oppositeTheme(isDark.value))
        nextTick((): void => {
            handleThemeStyle(state.theme)
        })
    }

    return {
        ...toRefs(state), isDark, appearanceMode, setTitle, setAppearance, toggleTheme
    }
})

export default useSettingsStore

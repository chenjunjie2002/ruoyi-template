import {oppositeTheme, type AppearanceMode} from '@shared/constants/appearance'
import type {ToRefs, ComputedRef} from 'vue'
import type {SetupStoreDefinition} from 'pinia'
import defaultSettings from '@/settings'
import {useColorMode} from '@vueuse/core'
import {useDynamicTitle} from '@/utils/dynamicTitle'
import {DEFAULT_THEME, handleThemeStyle} from '@/utils/theme'

/** PC 端外观模式与系统配色的响应式绑定。 */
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

/** 浏览器中上次保存的布局偏好，未设置的字段使用默认值。 */
const storageSetting: Partial<SettingsState> = JSON.parse(localStorage.getItem('layout-setting') || '{}') || {}

/** PC 布局、主题和导航偏好。 */
interface SettingsState {
    /** 当前页面的标题 */
    title: string
    /** 主题主色 */
    theme: string
    /**
     * 侧栏主题，theme-dark 深色，theme-light 浅色
     *
     * @see [布局默认配置](../../settings.ts)
     */
    sideTheme: string
    /** 是否开放布局设置入口 */
    showSettings: boolean
    /**
     * 导航模式，1 左侧，2 顶部和左侧混合，3 顶部
     *
     * @see [布局默认配置](../../settings.ts)
     */
    navType: number
    /** 是否显示已访问页面的标签栏 */
    tagsView: boolean
    /** 是否按登录用户恢复上次打开的标签 */
    tagsViewPersist: boolean
    /**
     * 标签样式，card 卡片，chrome 浏览器风格
     *
     * @see [布局默认配置](../../settings.ts)
     */
    tagsViewStyle: string
    /** 是否在标签上显示页面图标 */
    tagsIcon: boolean
    /** 是否固定顶部栏 */
    fixedHeader: boolean
    /** 是否显示侧栏标志 */
    sidebarLogo: boolean
    /** 是否将当前页面名称加入浏览器标题 */
    dynamicTitle: boolean
    /** 是否展示页脚 */
    footerVisible: boolean
    /** 页脚版权信息 */
    footerContent: string
}

/** PC 布局偏好及外观切换操作。 */
type SettingsSetup = ToRefs<SettingsState> & {
    /** 当前是否应用深色模式 */
    isDark: ComputedRef<boolean>
    /**
     * 外观偏好，auto 跟随系统，light 浅色，dark 深色
     *
     * @see {@link AppearanceMode}
     */
    appearanceMode: ComputedRef<AppearanceMode>
    /**
     * 更新当前页面标题。
     *
     * @param title - 需要显示的页面标题
     */
    setTitle(title: string): void
    /**
     * 应用新的外观偏好。
     *
     * @param mode - 跟随系统、浅色或深色模式
     */
    setAppearance(mode: AppearanceMode): void
    /**
     * 依据当前实际配色切换到相反的固定外观。
     */
    toggleTheme(): void
}

/** 管理 PC 端布局、主题和应用偏好。 */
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

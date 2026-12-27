import defaultSettings from '@/settings'
import useSettingsStore from '@/store/modules/settings'

/**
 * 根据动态标题开关更新浏览器标题，关闭时仅显示系统名称。
 */
export function useDynamicTitle(): void {
    const settingsStore: ReturnType<typeof useSettingsStore> = useSettingsStore()
    if (settingsStore.dynamicTitle) {
        document.title = settingsStore.title + ' - ' + defaultSettings.title
    } else {
        document.title = defaultSettings.title
    }
}

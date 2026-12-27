import {createSSRApp, type App as VueApp} from 'vue'
import App from './App.vue'
// #ifdef H5
import '@fontsource-variable/noto-sans-sc'
// #endif
import '@shared/assets/fonts/jetbrains-mono.css'
import {bindSession} from '@/utils/request'
import store, {useConfigStore, useUserStore} from './store'

/**
 * 创建移动端应用并注册插件和全局配置。
 *
 * @returns 供 uni-app 挂载的应用实例对象
 */
export function createApp(): { app: VueApp<Element> } {
    const app: VueApp<Element> = createSSRApp(App)
    app.use(store)
    bindSession(useUserStore(store))
    app.config.globalProperties.$appearance = useConfigStore(store)
    return {app}
}

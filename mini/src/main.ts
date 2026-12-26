import {createSSRApp} from 'vue'
import App from './App.vue'
// #ifdef H5
import '@fontsource-variable/noto-sans-sc'
// #endif
import {bindSessionCleanup} from '@/utils/request'
import store, {useConfigStore, useUserStore} from './store'

export function createApp() {
    const app = createSSRApp(App)
    app.use(store)
    bindSessionCleanup(() => useUserStore(store).clearSession())
    app.config.globalProperties.$appearance = useConfigStore(store)
    return {app}
}

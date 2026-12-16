import {createSSRApp} from 'vue'
import App from './App'
// #ifdef H5
import '@fontsource-variable/noto-sans-sc'
// #endif
import store, {useConfigStore} from './store'
import {install} from './plugins' // plugins
import {useDict} from '@/utils/dict'

export function createApp() {
    const app = createSSRApp(App)
    app.use(store)
    app.config.globalProperties.$appearance = useConfigStore(store)
    app.config.globalProperties.useDict = useDict
    install(app)
    return {
        app
    }
}

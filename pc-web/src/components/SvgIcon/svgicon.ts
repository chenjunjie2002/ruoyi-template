import type {App, Component} from 'vue'
import * as components from '@element-plus/icons-vue'

export default {
    install: (app: App): void => {
        Object.values(components).forEach((icon: Component): void => {
            if (icon.name) app.component(icon.name, icon)
        })
    }
}

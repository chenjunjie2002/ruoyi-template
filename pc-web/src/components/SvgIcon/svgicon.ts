import type {App, Component} from 'vue'
import * as components from '@element-plus/icons-vue'

export default {
    /**
     * 注册具有组件名称的 Element Plus 图标。
     *
     * @param app - 接收图标组件的 Vue 应用实例
     */
    install: (app: App): void => {
        Object.values(components).forEach((icon: Component): void => {
            if (icon.name) app.component(icon.name, icon)
        })
    }
}

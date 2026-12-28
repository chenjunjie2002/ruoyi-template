import type {useConfigStore} from './store'

declare global {
    /** 当前构建注入的 Vite 环境变量。 */
    interface ImportMetaEnv {
        /** 公开的应用标题，本地未指定时采用默认名称。 */
        readonly VITE_APP_TITLE?: string
        /** 关于页使用的官方网站。 */
        readonly VITE_SITE_URL?: string
        /** 登录页打开的隐私政策。 */
        readonly VITE_PRIVACY_URL?: string
        /** 登录页打开的用户服务协议。 */
        readonly VITE_AGREEMENT_URL?: string
        /** 业务接口基础地址 */
        readonly VITE_APP_BASE_API: string
        /** 当前构建环境的标识 */
        readonly VITE_APP_ENV: string
        /** 客户端资源构建版本，用于检测可用更新 */
        readonly VITE_RESOURCE_VERSION: string
    }
}

declare module 'vue' {
    /** 移动端注入 Vue 组件实例的全局属性。 */
    interface ComponentCustomProperties {
        /** 当前应用的配置及外观偏好存储 */
        $appearance: ReturnType<typeof useConfigStore>
    }
}

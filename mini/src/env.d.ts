import type {useConfigStore} from './store'

declare global {
    interface ImportMetaEnv {
        readonly VITE_APP_BASE_API: string
        readonly VITE_APP_ENV: string
        readonly VITE_RESOURCE_VERSION: string
    }
}

declare module 'vue' {
    interface ComponentCustomProperties {
        $appearance: ReturnType<typeof useConfigStore>
    }
}

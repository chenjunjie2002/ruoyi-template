import type {useConfigStore} from './store'

declare module 'vue' {
    interface ComponentCustomProperties {
        $appearance: ReturnType<typeof useConfigStore>
    }
}

import {createPinia} from 'pinia'
import {useUserStore} from './modules/user'
import {useConfigStore} from './modules/config'

const pinia: ReturnType<typeof createPinia> = createPinia()

export default pinia

export {useUserStore, useConfigStore}

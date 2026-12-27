import {createPinia} from 'pinia'
import {useUserStore} from './modules/user'
import {useConfigStore} from './modules/config'

/** 移动端应用共用的 Pinia 实例。 */
const pinia: ReturnType<typeof createPinia> = createPinia()

export default pinia

export {useUserStore, useConfigStore}

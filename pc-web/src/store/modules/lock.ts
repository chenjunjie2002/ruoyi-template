import type {ToRefs} from 'vue'
import type {SetupStoreDefinition} from 'pinia'
/** 锁屏状态的存储键。 */
const LOCK_KEY: string = 'screen-lock'
/** 解锁后恢复原页面的路径存储键。 */
const LOCK_PATH_KEY: string = 'screen-lock-path'

/** PC 浏览器本地记录的锁屏状态及返回位置。 */
interface LockState {
    /** 是否处于锁屏状态 */
    isLock: boolean
    /** 解锁后要恢复的路由路径 */
    lockPath: string
}

/** 锁屏状态和锁定、解锁操作。 */
type LockSetup = ToRefs<LockState> & {
    /**
     * 保存当前路径并锁定页面。
     *
     * @param currentPath - 解锁后恢复的路由路径
     */
    lockScreen(currentPath: string): void
    /**
     * 解除锁屏并清理持久化的锁定状态。
     */
    unlockScreen(): void
}

/** 维护当前用户锁屏状态及解锁后的返回地址。 */
export const useLockStore: SetupStoreDefinition<'lock', LockSetup> = defineStore<'lock', LockSetup>('lock', (): LockSetup => {
    const state: LockState = reactive<LockState>({
        isLock: JSON.parse(localStorage.getItem(LOCK_KEY) || 'false'),
        lockPath: localStorage.getItem(LOCK_PATH_KEY) || '/index'
    })

    // 锁定屏幕，同时记录当前路径
    function lockScreen(currentPath: string): void {
        state.lockPath = currentPath || '/index'
        localStorage.setItem(LOCK_PATH_KEY, state.lockPath)
        state.isLock = true
        localStorage.setItem(LOCK_KEY, 'true')
    }

    // 解锁屏幕，清除路径
    function unlockScreen(): void {
        state.isLock = false
        localStorage.setItem(LOCK_KEY, 'false')
        state.lockPath = '/index'
        localStorage.setItem(LOCK_PATH_KEY, '/index')
    }

    return {
        ...toRefs(state), lockScreen, unlockScreen
    }
})

export default useLockStore

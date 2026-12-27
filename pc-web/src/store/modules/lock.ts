import type {ToRefs} from 'vue'
import type {SetupStoreDefinition} from 'pinia'
const LOCK_KEY: string = 'screen-lock'
const LOCK_PATH_KEY: string = 'screen-lock-path'

interface LockState {
    isLock: boolean
    lockPath: string
}

type LockSetup = ToRefs<LockState> & {
    lockScreen(currentPath: string): void
    unlockScreen(): void
}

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

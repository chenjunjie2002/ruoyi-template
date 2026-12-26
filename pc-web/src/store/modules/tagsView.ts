import cache from '@/plugins/cache'
import router from '@/router'
import useSettingsStore from '@/store/modules/settings'
import useUserStore from '@/store/modules/user'

const PERSIST_KEY = 'tags-view-visited'

function saveVisitedViews(views: View[]) {
    const userId = useUserStore().id
    if (!userId || !useSettingsStore().tagsViewPersist) return
    const toSave = views.filter(v => !v.meta?.affix).map(v => ({
        path: v.path,
        fullPath: v.fullPath,
        name: v.name,
        title: v.title,
        query: v.query,
        meta: v.meta
    }))
    cache.local.setJSON(PERSIST_KEY, {userId, views: toSave})
}

function clearVisitedViews() {
    cache.local.remove(PERSIST_KEY)
}

interface ViewMeta {
    title?: string
    noCache?: boolean
    affix?: boolean
    link?: string

    [key: string]: any
}

export interface View {
    path: string
    name?: string | symbol | null
    meta: ViewMeta

    [key: string]: any
}

const useTagsViewStore = defineStore('tags-view', () => {
    const state = reactive({
        visitedViews: [] as View[],
        cachedViews: [] as string[],
        iframeViews: [] as View[]
    })

    function addIframeView(view: View) {
        if (!state.iframeViews.some(v => v.path === view.path)) {
            state.iframeViews.push({...view, title: view.meta?.title || 'no-name'})
        }
    }

    function addVisitedView(view: View) {
        if (state.visitedViews.some(v => v.path === view.path)) return
        state.visitedViews.push({...view, title: view.meta?.title || 'no-name'})
        saveVisitedViews(state.visitedViews)
    }

    function addAffixView(view: View) {
        if (!state.visitedViews.some(v => v.path === view.path)) {
            state.visitedViews.unshift({...view, title: view.meta?.title || 'no-name'})
        }
    }

    function addView(view: View) {
        addVisitedView(view)
        if (typeof view.name === 'string' && !view.meta?.noCache && !state.cachedViews.includes(view.name)) {
            state.cachedViews.push(view.name)
        }
    }

    function updateVisitedView(view: View) {
        const item = state.visitedViews.find(v => v.path === view.path)
        if (item) {
            Object.assign(item, view)
            saveVisitedViews(state.visitedViews)
        }
    }

    async function delCachedView(view: View) {
        state.cachedViews = state.cachedViews.filter(name => name !== view.name)
        return [...state.cachedViews]
    }

    async function delIframeView(view: View) {
        state.iframeViews = state.iframeViews.filter(item => item.path !== view.path)
        return [...state.iframeViews]
    }

    function snapshot() {
        return {visitedViews: [...state.visitedViews], cachedViews: [...state.cachedViews]}
    }

    async function delView(view: View) {
        state.visitedViews = state.visitedViews.filter(item => item.path !== view.path)
        void delIframeView(view)
        void delCachedView(view)
        saveVisitedViews(state.visitedViews)
        return snapshot()
    }

    async function delOthersViews(view: View) {
        state.visitedViews = state.visitedViews.filter(item => item.meta?.affix || item.path === view.path)
        state.iframeViews = state.iframeViews.filter(item => item.path === view.path)
        state.cachedViews = state.cachedViews.filter(name => name === view.name)
        saveVisitedViews(state.visitedViews)
        return snapshot()
    }

    async function delAllViews() {
        state.visitedViews = state.visitedViews.filter(view => view.meta?.affix)
        state.iframeViews = []
        state.cachedViews = []
        clearVisitedViews()
        return snapshot()
    }

    async function delSideTags(view: View, right: boolean) {
        const index = state.visitedViews.findIndex(v => v.path === view.path)
        if (index === -1) return [...state.visitedViews]
        state.visitedViews = state.visitedViews.filter((item, position) => {
            if (item.meta?.affix || (right ? position <= index : position >= index)) return true
            void delCachedView(item)
            if (item.meta?.link) void delIframeView(item)
            return false
        })
        saveVisitedViews(state.visitedViews)
        return [...state.visitedViews]
    }

    function loadPersistedViews() {
        const saved = cache.local.getJSON(PERSIST_KEY)
        if (saved?.userId !== useUserStore().id || !Array.isArray(saved.views)) return
        // 权限或菜单变化后，不再恢复已无法访问的路由。
        for (const view of saved.views) {
            if (view?.name && typeof view.path === 'string' && router.resolve(view.path).name === view.name) {
                addVisitedView(view)
            }
        }
    }

    function persistViews() {
        if (useSettingsStore().tagsViewPersist) saveVisitedViews(state.visitedViews)
        else clearVisitedViews()
    }

    return {
        ...toRefs(state), addIframeView, addView, addAffixView, updateVisitedView, delCachedView, delIframeView,
        delView, delOthersViews, delAllViews, loadPersistedViews, persistViews, clearVisitedViews,
        delLeftTags: (view: View) => delSideTags(view, false),
        delRightTags: (view: View) => delSideTags(view, true)
    }
})

export default useTagsViewStore

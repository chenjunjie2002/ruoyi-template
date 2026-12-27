import type {ToRefs} from 'vue'
import type {SetupStoreDefinition} from 'pinia'
import type {LocationQueryRaw} from 'vue-router'
import cache from '@/plugins/cache'
import router from '@/router'
import useSettingsStore from '@/store/modules/settings'
import useUserStore from '@/store/modules/user'

const PERSIST_KEY: string = 'tags-view-visited'

function saveVisitedViews(views: View[]): void {
    const userId: string = useUserStore().id
    if (!userId || !useSettingsStore().tagsViewPersist) return
    const toSave: View[] = views.filter((v: View): boolean => !v.meta?.affix).map((v: View): View => ({
        path: v.path,
        fullPath: v.fullPath,
        name: v.name,
        title: v.title,
        query: v.query,
        meta: v.meta
    }))
    cache.local.setJSON(PERSIST_KEY, {userId, views: toSave})
}

function clearVisitedViews(): void {
    cache.local.remove(PERSIST_KEY)
}

interface ViewMeta {
    icon?: string
    title?: string
    noCache?: boolean
    affix?: boolean
    link?: string

    [key: string]: unknown
}

export interface View {
    path: string
    name?: string | symbol | null
    meta: ViewMeta

    title?: string
    fullPath?: string
    query?: LocationQueryRaw
}

type TabSnapshot = {visitedViews: View[], cachedViews: string[]}
type TagsViewState = TabSnapshot & {iframeViews: View[]}

type TagsViewSetup = ToRefs<TagsViewState> & {
    addIframeView(view: View): void
    addView(view: View): void
    addAffixView(view: View): void
    updateVisitedView(view: View): void
    delCachedView(view: View): Promise<string[]>
    delIframeView(view: View): Promise<View[]>
    delView(view: View): Promise<TabSnapshot>
    delOthersViews(view: View): Promise<TabSnapshot>
    delAllViews(): Promise<TabSnapshot>
    delLeftTags(view: View): Promise<View[]>
    delRightTags(view: View): Promise<View[]>
    loadPersistedViews(): void
    persistViews(): void
    clearVisitedViews(): void
}

const useTagsViewStore: SetupStoreDefinition<'tags-view', TagsViewSetup> = defineStore<'tags-view', TagsViewSetup>('tags-view', (): TagsViewSetup => {
    const state: TagsViewState = reactive<TagsViewState>({
        visitedViews: [] as View[],
        cachedViews: [] as string[],
        iframeViews: [] as View[]
    })

    function addIframeView(view: View): void {
        if (!state.iframeViews.some((v: View): boolean => v.path === view.path)) {
            state.iframeViews.push({...view, title: view.meta?.title || 'no-name'})
        }
    }

    function addVisitedView(view: View): void {
        if (state.visitedViews.some((v: View): boolean => v.path === view.path)) return
        state.visitedViews.push({...view, title: view.meta?.title || 'no-name'})
        saveVisitedViews(state.visitedViews)
    }

    function addAffixView(view: View): void {
        if (!state.visitedViews.some((v: View): boolean => v.path === view.path)) {
            state.visitedViews.unshift({...view, title: view.meta?.title || 'no-name'})
        }
    }

    function addView(view: View): void {
        addVisitedView(view)
        if (typeof view.name === 'string' && !view.meta?.noCache && !state.cachedViews.includes(view.name)) {
            state.cachedViews.push(view.name)
        }
    }

    function updateVisitedView(view: View): void {
        const item: View | undefined = state.visitedViews.find((v: View): boolean => v.path === view.path)
        if (item) {
            Object.assign(item, view)
            saveVisitedViews(state.visitedViews)
        }
    }

    async function delCachedView(view: View): Promise<string[]> {
        state.cachedViews = state.cachedViews.filter((name: string): boolean => name !== view.name)
        return [...state.cachedViews]
    }

    async function delIframeView(view: View): Promise<View[]> {
        state.iframeViews = state.iframeViews.filter((item: View): boolean => item.path !== view.path)
        return [...state.iframeViews]
    }

    function snapshot(): TabSnapshot {
        return {visitedViews: [...state.visitedViews], cachedViews: [...state.cachedViews]}
    }

    async function delView(view: View): Promise<TabSnapshot> {
        state.visitedViews = state.visitedViews.filter((item: View): boolean => item.path !== view.path)
        void delIframeView(view)
        void delCachedView(view)
        saveVisitedViews(state.visitedViews)
        return snapshot()
    }

    async function delOthersViews(view: View): Promise<TabSnapshot> {
        state.visitedViews = state.visitedViews.filter((item: View): boolean => item.meta?.affix || item.path === view.path)
        state.iframeViews = state.iframeViews.filter((item: View): boolean => item.path === view.path)
        state.cachedViews = state.cachedViews.filter((name: string): boolean => name === view.name)
        saveVisitedViews(state.visitedViews)
        return snapshot()
    }

    async function delAllViews(): Promise<TabSnapshot> {
        state.visitedViews = state.visitedViews.filter((view: View): boolean | undefined => view.meta?.affix)
        state.iframeViews = []
        state.cachedViews = []
        clearVisitedViews()
        return snapshot()
    }

    async function delSideTags(view: View, right: boolean): Promise<View[]> {
        const index: number = state.visitedViews.findIndex((v: View): boolean => v.path === view.path)
        if (index === -1) return [...state.visitedViews]
        state.visitedViews = state.visitedViews.filter((item: View, position: number): boolean => {
            if (item.meta?.affix || (right ? position <= index : position >= index)) return true
            void delCachedView(item)
            if (item.meta?.link) void delIframeView(item)
            return false
        })
        saveVisitedViews(state.visitedViews)
        return [...state.visitedViews]
    }

    function loadPersistedViews(): void {
        const saved: { userId: string; views: View[] } | null = cache.local.getJSON<{userId: string, views: View[]}>(PERSIST_KEY)
        if (saved?.userId !== useUserStore().id || !Array.isArray(saved.views)) return
        // 权限或菜单变化后，不再恢复已无法访问的路由。
        for (const view of saved.views) {
            if (view?.name && typeof view.path === 'string' && router.resolve(view.path).name === view.name) {
                addVisitedView(view)
            }
        }
    }

    function persistViews(): void {
        if (useSettingsStore().tagsViewPersist) saveVisitedViews(state.visitedViews)
        else clearVisitedViews()
    }

    return {
        ...toRefs(state), addIframeView, addView, addAffixView, updateVisitedView, delCachedView, delIframeView,
        delView, delOthersViews, delAllViews, loadPersistedViews, persistViews, clearVisitedViews,
        delLeftTags: (view: View): ReturnType<typeof delSideTags> => delSideTags(view, false),
        delRightTags: (view: View): ReturnType<typeof delSideTags> => delSideTags(view, true)
    }
})

export default useTagsViewStore

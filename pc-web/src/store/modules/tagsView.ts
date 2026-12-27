import type {ToRefs} from 'vue'
import type {SetupStoreDefinition} from 'pinia'
import type {LocationQueryRaw} from 'vue-router'
import cache from '@/plugins/cache'
import router from '@/router'
import useSettingsStore from '@/store/modules/settings'
import useUserStore from '@/store/modules/user'

/** 恢复标签页快照使用的存储键。 */
const PERSIST_KEY: string = 'tags-view-visited'

/**
 * 持久化当前用户打开的非固定标签，未开启持久化时跳过。
 *
 * @param views - 当前访问过的页面
 */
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

/**
 * 删除浏览器中保存的标签快照。
 */
function clearVisitedViews(): void {
    cache.local.remove(PERSIST_KEY)
}

/** 标签页的标题、图标、缓存和外链配置。 */
interface ViewMeta {
    /** 标签使用的页面图标 */
    icon?: string
    /** 页面显示标题 */
    title?: string
    /** 是否禁止缓存页面组件 */
    noCache?: boolean
    /** 是否为固定标签 */
    affix?: boolean
    /** 内嵌页面的外部地址 */
    link?: string

    /** 路由提供的附加元信息 */
    [key: string]: unknown
}

/** 标签栏维护的可访问页面及路由参数。 */
export interface View {
    /** 不含查询参数的路由路径 */
    path: string
    /** 路由名称，也用于匹配组件缓存 */
    name?: string | symbol | null
    /** 标签页展示与缓存配置 */
    meta: ViewMeta

    /** 页面显示标题 */
    title?: string
    /** 包含查询参数和锚点的完整路径 */
    fullPath?: string
    /** 还原标签页时使用的查询参数 */
    query?: LocationQueryRaw
}

/** 标签更新后的可见页面与缓存名称快照。 */
type TabSnapshot = {
    /** 当前显示的页面标签列表 */
    visitedViews: View[],
    /** 允许保留实例的组件名称列表 */
    cachedViews: string[]
}
/** 已访问、已缓存及内嵌页面集合。 */
type TagsViewState = TabSnapshot & {
    /** 当前已打开的内嵌页面 */
    iframeViews: View[]
}

/** 标签页状态、关闭操作与按用户恢复的持久化方法。 */
type TagsViewSetup = ToRefs<TagsViewState> & {
    /**
     * 将外部页面加入内嵌页面列表。
     *
     * @param view - 待打开的页面信息
     */
    addIframeView(view: View): void
    /**
     * 记录已访问的页面并按页面配置更新缓存。
     *
     * @param view - 待打开的页面
     */
    addView(view: View): void
    /**
     * 将固定页面加入标签栏。
     *
     * @param view - 需要固定的页面
     */
    addAffixView(view: View): void
    /**
     * 按路径更新已打开的页面标签。
     *
     * @param view - 携带最新标题和路由参数的页面
     */
    updateVisitedView(view: View): void
    /**
     * 移除指定页面的组件缓存。
     *
     * @param view - 目标页面
     * @returns 更新后的缓存组件名称列表
     */
    delCachedView(view: View): Promise<string[]>
    /**
     * 移除指定的内嵌页面。
     *
     * @param view - 目标页面
     * @returns 剩余内嵌页面列表
     */
    delIframeView(view: View): Promise<View[]>
    /**
     * 关闭指定标签并清理对应缓存。
     *
     * @param view - 要关闭的页面
     * @returns 关闭后的标签和缓存快照
     */
    delView(view: View): Promise<TabSnapshot>
    /**
     * 关闭当前标签和固定标签以外的页面。
     *
     * @param view - 需要保留的页面
     * @returns 剩余标签和缓存快照
     */
    delOthersViews(view: View): Promise<TabSnapshot>
    /**
     * 清理可移除的标签和页面缓存。
     *
     * @returns 剩余标签和缓存快照
     */
    delAllViews(): Promise<TabSnapshot>
    /**
     * 移除目标左侧的非固定标签。
     *
     * @param view - 作为边界的页面
     * @returns 保留的标签列表
     */
    delLeftTags(view: View): Promise<View[]>
    /**
     * 移除目标右侧的非固定标签。
     *
     * @param view - 作为边界的页面
     * @returns 保留的标签列表
     */
    delRightTags(view: View): Promise<View[]>
    /**
     * 恢复当前用户保存且当前仍可访问的页面。
     */
    loadPersistedViews(): void
    /**
     * 保存当前用户的非固定标签。
     */
    persistViews(): void
    /**
     * 移除已保存的标签快照。
     */
    clearVisitedViews(): void
}

/** 管理可见、缓存和待恢复的页面标签。 */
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

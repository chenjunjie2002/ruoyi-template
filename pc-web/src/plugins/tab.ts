import type {NavigationFailure, RouteLocationNormalizedLoadedGeneric} from 'vue-router'
import useTagsViewStore, {type View} from '@/store/modules/tagsView'
import router from '@/router'

export default {
    // 刷新当前tab页签
    refreshPage(obj?: View): Promise<void> {
        const {path, query, matched}: typeof router.currentRoute.value = router.currentRoute.value
        // 防止在重定向过程中重复刷新
        if (path.startsWith('/redirect/')) {
            return Promise.resolve()
        }
        if (obj === undefined) {
            matched.forEach((m: import('vue-router').RouteRecordNormalized): void => {
                if (m.components && m.components.default && m.components.default.name) {
                    if (!['Layout', 'ParentView'].includes(m.components.default.name)) {
                        obj = {name: m.components.default.name, path, query, meta: {}}
                    }
                }
            })
        }
        const target: View = obj ?? router.currentRoute.value
        return useTagsViewStore().delCachedView(target).then((): void => {
            const {path, query}: typeof target = target
            router.replace({
                path: '/redirect' + path,
                query: query
            })
        })
    },
    // 关闭当前tab页签，打开新页签
    async closeOpenPage(obj?: import('vue-router').RouteLocationRaw): Promise<void> {
        const current: RouteLocationNormalizedLoadedGeneric = router.currentRoute.value
        if (obj !== undefined && await router.push(obj)) return
        await useTagsViewStore().delView(current)
    },
    // 等待路由守卫确认离开后再移除页签与缓存，取消离开时保留当前表单。
    async closePage(obj?: View): Promise<{visitedViews: View[], cachedViews: string[]}> {
        const store: ReturnType<typeof useTagsViewStore> = useTagsViewStore()
        const current: RouteLocationNormalizedLoadedGeneric = router.currentRoute.value
        if (obj && obj.path !== current.path) return store.delView(obj)
        const latest: View | undefined = store.visitedViews.filter((item: View): boolean => item.path !== current.path).slice(-1)[0]
        if (await router.push(latest?.fullPath || '/')) {
            return {visitedViews: store.visitedViews, cachedViews: store.cachedViews}
        }
        return store.delView(current)
    },
    // 关闭所有tab页签
    closeAllPage(): Promise<{visitedViews: View[], cachedViews: string[]}> {
        return useTagsViewStore().delAllViews()
    },
    // 关闭左侧tab页签
    closeLeftPage(obj?: View): Promise<View[]> {
        return useTagsViewStore().delLeftTags(obj || router.currentRoute.value)
    },
    // 关闭右侧tab页签
    closeRightPage(obj?: View): Promise<View[]> {
        return useTagsViewStore().delRightTags(obj || router.currentRoute.value)
    },
    // 关闭其他tab页签
    closeOtherPage(obj?: View): Promise<{visitedViews: View[], cachedViews: string[]}> {
        return useTagsViewStore().delOthersViews(obj || router.currentRoute.value)
    },
    // 打开tab页签
    openPage(title: string, url: string, params?: import('vue-router').LocationQueryRaw): Promise<void | NavigationFailure | undefined> {
        const obj: View = {path: url, meta: {title}}
        useTagsViewStore().addView(obj)
        return router.push({path: url, query: params})
    },
    // 修改tab页签
    updatePage(obj: View): void {
        return useTagsViewStore().updateVisitedView(obj)
    }
}

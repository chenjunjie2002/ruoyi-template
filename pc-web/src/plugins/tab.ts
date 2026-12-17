import useTagsViewStore, {type View} from '@/store/modules/tagsView'
import router from '@/router'

export default {
    // 刷新当前tab页签
    refreshPage(obj?: any) {
        const {path, query, matched} = router.currentRoute.value
        // 防止在重定向过程中重复刷新
        if (path.startsWith('/redirect/')) {
            return Promise.resolve()
        }
        if (obj === undefined) {
            matched.forEach((m: any) => {
                if (m.components && m.components.default && m.components.default.name) {
                    if (!['Layout', 'ParentView'].includes(m.components.default.name)) {
                        obj = {name: m.components.default.name, path: path, query: query}
                    }
                }
            })
        }
        return useTagsViewStore().delCachedView(obj).then(() => {
            const {path, query} = obj
            router.replace({
                path: '/redirect' + path,
                query: query
            })
        })
    },
    // 关闭当前tab页签，打开新页签
    async closeOpenPage(obj?: any) {
        const current = router.currentRoute.value
        if (obj !== undefined && await router.push(obj)) return
        await useTagsViewStore().delView(current)
    },
    // 等待路由守卫确认离开后再移除页签与缓存，取消离开时保留当前表单。
    async closePage(obj?: any) {
        const store = useTagsViewStore()
        const current = router.currentRoute.value
        if (obj && obj.path !== current.path) return store.delView(obj)
        const latest = store.visitedViews.filter((item: View) => item.path !== current.path).slice(-1)[0]
        if (await router.push(latest?.fullPath || '/')) {
            return {visitedViews: store.visitedViews, cachedViews: store.cachedViews}
        }
        return store.delView(current)
    },
    // 关闭所有tab页签
    closeAllPage() {
        return useTagsViewStore().delAllViews()
    },
    // 关闭左侧tab页签
    closeLeftPage(obj?: any) {
        return useTagsViewStore().delLeftTags(obj || router.currentRoute.value)
    },
    // 关闭右侧tab页签
    closeRightPage(obj?: any) {
        return useTagsViewStore().delRightTags(obj || router.currentRoute.value)
    },
    // 关闭其他tab页签
    closeOtherPage(obj?: any) {
        return useTagsViewStore().delOthersViews(obj || router.currentRoute.value)
    },
    // 打开tab页签
    openPage(title: string, url: string, params?: any) {
        const obj = {path: url, meta: {title: title}} as any
        useTagsViewStore().addView(obj)
        return router.push({path: url, query: params})
    },
    // 修改tab页签
    updatePage(obj: any) {
        return useTagsViewStore().updateVisitedView(obj)
    }
}

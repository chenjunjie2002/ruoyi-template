// 每一列代表一级祖先。后面还有同级项时，穿过子树保留竖线。
// 先按可见节点计算，再交给虚拟滚动或分页，连线不依赖相邻 DOM。
type BranchLine = 'fork' | 'end' | 'rail' | 'gap'

export interface TreeRow<T, K = string> {
    node: T
    parents: K[]
    lines: BranchLine[]
    open: boolean
}

export function treeRows<T, K extends string | number = string>(roots: T[], keyOf: (node: T) => K,
                                                                childrenOf: (node: T) => T[] | undefined) {
    const rows: TreeRow<T, K>[] = []

    function visit(nodes: T[], parents: K[], rails: BranchLine[]) {
        nodes.forEach((node, index) => {
            const more = index < nodes.length - 1
            const children = childrenOf(node)
            const lines: BranchLine[] = parents.length ? [...rails, more ? 'fork' : 'end'] : []
            const open = !!children?.length
            rows.push({node, parents, lines, open})
            if (open) visit(children, [...parents, keyOf(node)], parents.length ? [...rails, more ? 'rail' : 'gap'] : rails)
        })
    }

    visit(roots, [], [])
    return rows
}

// 菜单、部门接口返回平铺记录。保留同级顺序，筛选后没有可见父级的记录独立显示。
export function listedTreeRows<K extends string, T extends Record<K, string> & {
    parentId?: string
}>(list: T[], id: K) {
    const ids = new Set<string>(list.map(node => node[id]))
    const roots: T[] = []
    const children = new Map<string, T[]>()
    for (const node of list) {
        const parent = node.parentId
        if (parent === undefined || !ids.has(parent) || node[id] === parent) roots.push(node)
        else {
            if (!children.has(parent)) children.set(parent, [])
            children.get(parent)!.push(node)
        }
    }
    const rows = treeRows<T>(roots, node => node[id], node => children.get(node[id]))
    // 环形数据没有根节点，单独保留，避免隐藏记录或画出错误关系。
    if (rows.length !== list.length) {
        const visible = new Set(rows.map(row => row.node))
        for (const node of list) {
            if (!visible.has(node)) rows.push({node, parents: [], lines: [], open: false})
        }
    }
    return rows
}

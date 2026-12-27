// 每一列代表一级祖先。后面还有同级项时，穿过子树保留竖线。
// 先按可见节点计算，再交给虚拟滚动或分页，连线不依赖相邻 DOM。
/**
 * 树表格中的祖先连线类型，分别表示分叉、末项、竖线和空白。
 *
 * @see {@link treeRows}
 */
type BranchLine = 'fork' | 'end' | 'rail' | 'gap'
/** 平铺后的业务树节点及其祖先、连线和展开状态。 */
export interface TreeRow<T, K = string> {
    /** 当前业务节点 */
    node: T
    /** 从根到直接上级的祖先标识，根节点为空数组 */
    parents: K[]
    /**
     * 展示祖先层级时各列使用的连线
     *
     * @see {@link BranchLine}
     */
    lines: BranchLine[]
    /** 节点当前是否展开 */
    open: boolean
}

/**
 * 按深度优先顺序展开可见业务树，预先计算各行的祖先和连线。
 *
 * @param roots - 按展示顺序排列的根节点
 * @param keyOf - 提取节点标识的函数
 * @param childrenOf - 获取当前可见子节点的函数
 * @returns 供虚拟表格或分页直接使用的平铺记录
 */
export function treeRows<T, K extends string | number = string>(roots: T[], keyOf: (node: T) => K,
                                                               childrenOf: (node: T) => T[] | undefined): TreeRow<T, K>[] {
    const rows: TreeRow<T, K>[] = []
    function visit(nodes: T[], parents: K[], rails: BranchLine[]): void {
        nodes.forEach((node: T, index: number): void => {
            const more: boolean = index < nodes.length - 1
            const children: T[] | undefined = childrenOf(node)
            const lines: BranchLine[] = parents.length ? [...rails, more ? 'fork' : 'end'] : []
            const open: boolean = !!children?.length
            rows.push({node, parents, lines, open})
            if (open) visit(children!, [...parents, keyOf(node)], parents.length ? [...rails, more ? 'rail' : 'gap'] : rails)
        })
    }
    visit(roots, [], [])
    return rows
}

// 菜单、部门接口返回平铺记录。保留同级顺序，筛选后没有可见父级的记录独立显示。
/**
 * 将菜单或部门的平铺查询结果还原为树形行，无法连接的记录独立展示。
 *
 * @param list - 带上级编号的查询结果
 * @param id - 记录主键字段名
 * @returns 保持同级相对顺序的树形行列表
 */
export function listedTreeRows<K extends string, T extends Record<K, string> & {parentId?: string}>(list: T[], id: K): TreeRow<T, string>[] {
    const ids: Set<string> = new Set<string>(list.map((node: T): T[K] => node[id]))
    const roots: T[] = []
    const children: Map<string, T[]> = new Map<string, T[]>()
    for (const node of list) {
        const parent: string | undefined = node.parentId
        if (parent === undefined || !ids.has(parent) || node[id] === parent) roots.push(node)
        else {
            if (!children.has(parent)) children.set(parent, [])
            children.get(parent)!.push(node)
        }
    }
    const rows: TreeRow<T, string>[] = treeRows<T, string>(roots, (node: T): T[K] => node[id], (node: T): T[] | undefined => children.get(node[id]))
    // 环形数据没有根节点，单独保留，避免隐藏记录或画出错误关系。
    if (rows.length !== list.length) {
        const visible: Set<T> = new Set<T>(rows.map((row: TreeRow<T, string>): T => row.node))
        for (const node of list) {
            if (!visible.has(node)) rows.push({node, parents: [], lines: [], open: false})
        }
    }
    return rows
}

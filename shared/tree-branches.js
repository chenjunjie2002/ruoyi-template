// 每一列代表一级祖先。后面还有同级项时，穿过子树保留竖线。
// 先按可见节点计算，再交给虚拟滚动或分页，连线不依赖相邻 DOM。
/**
 * @template T
 * @param {T[]} roots
 * @param {(node: T) => string | number} keyOf
 * @param {(node: T) => T[] | undefined} childrenOf
 */
export function treeRows(roots, keyOf, childrenOf) {
    const rows = []
    function visit(nodes, parents, rails) {
        nodes.forEach((node, index) => {
            const more = index < nodes.length - 1
            const children = childrenOf(node)
            const lines = parents.length ? [...rails, more ? 'fork' : 'end'] : []
            const open = !!children?.length
            rows.push({node, parents, lines, open})
            if (open) visit(children, [...parents, keyOf(node)], parents.length ? [...rails, more ? 'rail' : 'gap'] : rails)
        })
    }
    visit(roots, [], [])
    return rows
}

// 菜单、部门接口返回平铺记录。保留同级顺序，筛选后没有可见父级的记录独立显示。
export function listedTreeRows(list, id) {
    const ids = new Set(list.map(node => node[id]))
    const roots = []
    const children = new Map()
    for (const node of list) {
        const parent = node.parentId
        if (!ids.has(parent) || node[id] === parent) roots.push(node)
        else {
            if (!children.has(parent)) children.set(parent, [])
            children.get(parent).push(node)
        }
    }
    const rows = treeRows(roots, node => node[id], node => children.get(node[id]))
    // 环形数据没有根节点，单独保留，避免隐藏记录或画出错误关系。
    if (rows.length !== list.length) {
        const visible = new Set(rows.map(row => row.node))
        for (const node of list) {
            if (!visible.has(node)) rows.push({node, parents: [], lines: [], open: false})
        }
    }
    return rows
}

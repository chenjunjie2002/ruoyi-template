import {strict as assert} from 'node:assert'
import type {Page} from 'playwright-core'
import {VERSION_CONFLICT_CODE} from '../../../shared/error-code.ts'
import {active, api, field, Resource, run, tag} from './support.ts'

async function saveSort(tree: Resource, name: string, id: string, version: number, value: number, conflict = false) {
    const order = tree.row(name).locator('.el-input-number input')
    await order.fill(String(value))
    await order.blur()
    const refreshed = await api(tree.page, tree.list, async () => {
        const result = await api(tree.page, tree.root + '/updateSort', () => tree.bar('saveOrder').click(), {
            fail: conflict,
            inspect: body => {
                assert.deepEqual(body[tree.key + 's'], [id])
                assert.deepEqual(body.orderNums, [String(value)])
                assert.deepEqual(body.versions, [version])
            }
        })
        if (conflict) assert.equal(result.code, VERSION_CONFLICT_CODE)
    })
    const current = refreshed.data.find((row: Record<string, unknown>) => row[tree.key] === id)
    assert.equal(current.version, version + 1)
    assert.equal(current.orderNum, conflict ? 40 : value)
    await tree.row(name).locator('.el-input-number input:not(:disabled)').waitFor()
    assert.equal(await order.inputValue(), String(current.orderNum))
}

async function exercise(page: Page, name: 'menu' | 'dept') {
    const tree = new Resource(page, name)
    const seed = await tree.open()
    const isMenu = name === 'menu'
    const key = isMenu ? '菜单名称' : '部门名称'
    const parent = tag + name
    const child = parent + 'child'
    const edited = parent + 'edit'
    const leaf = parent + 'button'
    await tree.bar('expand').click()
    await tree.bar('expand').click()
    await tree.add()
    await tree.fill({[key]: parent, '显示排序': '352'})
    if (isMenu) {
        await tree.fill({'路由地址': tag})
        await field(tree.dialog, '显示状态').getByText('隐藏', {exact: true}).click()
    } else {
        const root = seed.find(item => item.parentId === '0')!
        await field(tree.dialog, '上级部门').locator('.el-select__wrapper').click()
        await page.locator('.el-select-dropdown:visible').getByText(root.deptName, {exact: true}).first().click()
        await tree.fill({'负责人': tag, '邮箱': tag + '@example.org'})
    }
    await tree.submit('add')
    const parentRows = await tree.search(key, parent)
    assert.equal(parentRows.length, 1)
    const first = await tree.detail(parent)
    assert.equal(typeof first[tree.key], 'string')
    assert.equal(first.orderNum, 352)
    await tree.command(parent, 'add', '新增')
    await tree.fill({[key]: child, '显示排序': '1'})
    if (isMenu) {
        await field(tree.dialog, '菜单类型').getByText('菜单', {exact: true}).click()
        await tree.fill({
            '路由地址': tag + 'x',
            '组件路径': 'system/user/index',
            '权限字符': tag + ':view',
            '路由参数': '{"tab":"qa"}'
        })
    }
    await tree.submit('add')
    if (!await tree.row(child).isVisible()) await tree.bar('expand').click()
    await tree.row(child).waitFor()
    await tree.remove(parent, true)
    await tree.search(key, child)
    const before = await tree.edit(child)
    assert.equal(before.parentId, first[tree.key])
    await tree.fill({[key]: edited})
    if (!isMenu) await tree.fill({'负责人': '负责人' + tag})
    await tree.submit('edit')
    const rows = await tree.search(key, edited)
    assert.equal(rows.length, 1)
    assert.equal(rows[0][tree.key], before[tree.key])
    assert.equal(rows[0].version, before.version + 1)
    const other = await page.context().newPage()
    try {
        const editor = new Resource(other, name)
        await editor.open()
        await editor.search(key, edited)
        await saveSort(editor, edited, before[tree.key], rows[0].version, 40)
    } finally {
        await other.close()
    }
    await saveSort(tree, edited, before[tree.key], rows[0].version, 39, true)
    await saveSort(tree, edited, before[tree.key], rows[0].version + 1, 41)
    await tree.search(key, edited)
    const sorted = await tree.detail(edited)
    assert.equal(sorted.orderNum, 41)
    assert.equal(sorted.version, rows[0].version + 2)
    console.log('  并发排序被拒绝，刷新后重新提交成功')
    if (isMenu) {
        assert.equal(sorted.query, '{"tab":"qa"}')
        await tree.command(edited, 'add', '新增')
        await field(tree.dialog, '菜单类型').getByText('按钮', {exact: true}).click()
        await tree.fill({[key]: leaf, '显示排序': '11', '权限字符': tag + ':click'})
        await tree.submit('add')
        await tree.search(key, leaf)
        const button = await tree.detail(leaf)
        assert.equal(button.menuType, 'F')
        assert.equal(button.parentId, before[tree.key])
        await tree.remove(leaf)
        await tree.search(key, edited)
    }
    await tree.history(edited)
    await tree.search(key, edited)
    await tree.remove(edited)
    await tree.search(key, parent)
    await tree.remove(parent)
    assert.equal((await tree.search(key, parent)).length, 0)
    await tree.reset()
}

await run(async page => {
    for (const name of ['dept', 'menu'] as const) {
        if (process.env.CASE && name !== process.env.CASE) continue
        if (active(name)) await exercise(page, name)
    }
})

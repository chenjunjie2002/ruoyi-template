import {strict as assert} from 'node:assert'
import {action, active, api, field, Resource, run, tag} from './support.ts'

await run(async page => {
    if (!active('user') || !active('dict')) return
    const user = new Resource(page, 'user')
    const type = new Resource(page, 'dict/type', '/system/dict', 'dictId')
    const menu = (name: string) => page.locator('.sidebar-container:visible').getByText(name, {exact: true}).first().click()
    const verifyOptions = async (expected: boolean) => {
        await user.add()
        const dropdown = field(user.dialog, '用户性别')
        await dropdown.locator('.el-select__wrapper').click()
        const list = page.locator('.el-select-dropdown:visible').last()
        await list.getByText('男', {exact: true}).waitFor()
        if (expected) await list.getByText(tag, {exact: true}).waitFor()
        else assert.equal(await list.getByText(tag, {exact: true}).count(), 0)
        await user.dialog.locator('.el-dialog__header').click()
        await action(user.dialog, 'cancel').click()
        await user.dialog.waitFor({state: 'hidden'})
        console.log('  用户性别选项', expected ? '新增可见' : '无临时选项')
    }
    await user.open()
    await verifyOptions(false)
    await api(page, type.list, () => menu('字典管理'))
    const list = await type.search('字典类型', 'sys_user_sex')
    assert.equal(list.length, 1)
    const data = new Resource(page, 'dict/data', '/system/dict-data/index/' + list[0].dictId, 'dictCode')
    const existing = await api(page, data.list, () => type.command('sys_user_sex', 'dictData', '字典数据'))
    const value = ['3', '4', '5', '6', '7', '8', '9'].find(value => !existing.data.some((item: {
        dictValue: string
    }) => item.dictValue === value))
    assert(value)
    await data.add()
    await data.fill({'数据标签': tag, '数据键值': value})
    await api(page, data.root + '/type', () => data.submit('add'))
    await menu('用户管理')
    await page.waitForURL('**/system/user')
    await verifyOptions(true)
    await page.locator('.tags-view-container:visible').getByText('字典数据', {exact: true}).first().click()
    await data.row(tag).waitFor()
    await api(page, data.root + '/type', () => data.remove(tag))
    await menu('用户管理')
    await page.waitForURL('**/system/user')
    await verifyOptions(false)
})

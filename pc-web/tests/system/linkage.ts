import type {Page, Locator} from 'playwright-core'
import type {JsonRow, JsonResult} from './support.ts'
import {strict as assert} from 'node:assert'
import {action, active, api, field, Resource, run, tag} from './support.ts'

await run(async (page: Page): Promise<void> => {
  if (!active('user') || !active('dict')) return
  const user: Resource = new Resource(page, 'user')
  const type: Resource = new Resource(page, 'dict/type', '/system/dict', 'dictId')
  const menu: (name: string) => Promise<void> = (name: string): Promise<void> => page.locator('.sidebar-container:visible').getByText(name, {exact: true}).first().click()
  const verifyOptions: (expected: boolean) => Promise<void> = async (expected: boolean): Promise<void> => {
    await user.add()
    const dropdown: Locator = field(user.dialog, '用户性别')
    await dropdown.locator('.el-select__wrapper').click()
    const list: Locator = page.locator('.el-select-dropdown:visible').last()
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
  await api(page, type.list, (): Promise<void> => menu('字典管理'))
  const list: JsonRow[] = await type.search('字典类型', 'sys_user_sex')
  assert.equal(list.length, 1)
  const data: Resource = new Resource(page, 'dict/data', '/system/dict-data/index/' + list[0].dictId, 'dictCode')
  const existing: JsonResult<{dictValue: string}[]> = await api<{dictValue: string}[]>(page, data.list, (): Promise<void> => type.command('sys_user_sex', 'dictData', '字典数据'))
  const value: string | undefined = ['3', '4', '5', '6', '7', '8', '9'].find((value: string): boolean => !existing.data.some((item: {dictValue: string}): boolean => item.dictValue === value))
  assert(value)
  await data.add()
  await data.fill({'数据标签': tag, '数据键值': value})
  await api(page, data.root + '/type', (): Promise<JsonRow[] | JsonResult> => data.submit('add'))
  await menu('用户管理')
  await page.waitForURL('**/system/user')
  await verifyOptions(true)
  await page.locator('.tags-view-container:visible').getByText('字典数据', {exact: true}).first().click()
  await data.row(tag).waitFor()
  await api(page, data.root + '/type', (): Promise<JsonResult | undefined> => data.remove(tag))
  await menu('用户管理')
  await page.waitForURL('**/system/user')
  await verifyOptions(false)
})

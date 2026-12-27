import type {Page, Locator} from 'playwright-core'
import type {JsonRow, JsonResult} from './support.ts'
import {strict as assert} from 'node:assert'
import {run, active, tag, Resource, action, api, closeModal, field, input} from './support.ts'

async function records(page: Page, kind: 'post' | 'config'): Promise<void> {
  const record: Resource = new Resource(page, kind)
  const isPost: boolean = kind === 'post'
  const name: '岗位名称' | '参数名称' = isPost ? '岗位名称' : '参数名称'
  const code: '岗位编码' | '参数键名' = isPost ? '岗位编码' : '参数键名'
  const label: string = tag + kind
  const seed: JsonRow[] = await record.open()
  if (!isPost) {
    const builtin: JsonRow | undefined = seed.find((item: JsonRow): boolean => item.configType === 'Y')
    if (builtin && typeof builtin.configName === 'string' && await record.row(builtin.configName).count()) {
      assert.equal(await action(record.row(builtin.configName), 'remove').count(), 0)
    }
  }
  await record.search(name, label)
  for (const suffix of ['a', 'b', 'c']) {
    await record.add()
    if (suffix === 'a') {
      await action(record.dialog, 'confirm').click()
      await record.dialog.locator('.el-form-item__error').first().waitFor()
    }
    await record.fill({[name]: label + suffix, [code]: suffix === 'b' ? label + 'a' : label + suffix, '备注': tag})
    if (!isPost) {
      await record.fill({'参数键值': 'value1'})
      await field(record.dialog, '系统内置').getByText('否', {exact: true}).click()
    }
    if (suffix === 'b') {
      await record.submit('add', true)
      await record.fill({[code]: label + suffix})
    }
    await record.submit('add')
    await record.row(label + suffix).waitFor()
  }
  const selected: JsonRow[] = await record.search(code, label + 'a')
  assert.equal(selected.length, 1)
  const first: JsonRow = await record.detail(label + 'a')
  assert.equal(first.version, 0)
  // 用两个标签页打开同一岗位，确认旧表单不会覆盖先提交的修改。
  const stale: Resource | undefined = isPost ? new Resource(await page.context().browser()!.newPage({storageState: await page.context().storageState()}), kind) : undefined
  if (stale) {
    await stale.open()
    await stale.search(code, label + 'a')
    await stale.edit(label + 'a')
    await stale.fill({'备注': '旧版本'})
  }
  await record.edit(label + 'a')
  await record.fill({[name]: label + 'z', '备注': '已修改'})
  if (!isPost) await record.fill({'参数键值': 'value2'})
  await record.submit('edit')
  if (stale) {
    const conflict: JsonResult = await api(stale.page, stale.root + '/edit', (): Promise<void> => action(stale.dialog, 'confirm').click(), {fail: true})
    assert.equal(conflict.code, 100002)
    assert(await stale.dialog.isVisible())
    await stale.page.close()
  }
  const updated: JsonRow = await record.detail(label + 'z')
  assert.equal(updated.version, 1)
  assert.equal(updated.remark, '已修改')
  if (!isPost) {
    assert.equal(updated.configValue, 'value2')
    await api(page, record.root + '/refreshCache', (): Promise<void> => record.bar('refresh').click())
  }
  await record.export(label + 'z')
  await record.history(label + 'z')
  await record.search(name, label)
  await record.remove(label + 'z')
  await record.batchRemove([label + 'b', label + 'c'])
  assert.equal((await record.search(name, label)).length, 0)
  assert((await record.reset()).length > 0)
}

async function dictionary(page: Page): Promise<void> {
  const type: Resource = new Resource(page, 'dict/type', '/system/dict', 'dictId')
  const code: string = tag + '_code', renamed: string = code + '_new', name: string = tag + 'name', value: string = tag + 'val'
  await type.open()
  await type.search('字典名称', name)
  await type.add()
  await type.fill({'字典名称': name, '字典类型': code})
  await type.submit('add')
  const original: JsonRow = await type.detail(name)
  assert.equal(typeof original.dictId, 'string')
  assert.equal(original.dictType, code)
  await type.export(name)
  const data: Resource = new Resource(page, 'dict/data', '/system/dict-data/index/' + original.dictId, 'dictCode')
  await api(page, data.list, (): Promise<void> => type.command(name, 'dictData', '字典数据'))
  for (const suffix of ['a', 'b', 'c']) {
    await data.add()
    await data.fill({'数据标签': value + suffix, '数据键值': suffix === 'b' ? 'a' : suffix})
    if (suffix === 'a') {
      const order: Locator = input(data.dialog, '显示排序')
      await order.clear()
      await action(data.dialog, 'confirm').click()
      await field(data.dialog, '显示排序').locator('.el-form-item__error').waitFor()
      assert.equal(await input(data.dialog, '数据标签').inputValue(), value + suffix)
      await order.fill('0')
    }
    if (suffix === 'b') {
      await data.submit('add', true)
      await data.fill({'数据键值': suffix})
    }
    await data.submit('add')
  }
  await data.search('字典标签', value + 'a')
  const first: JsonRow = await data.detail(value + 'a')
  assert.equal(first.dictSort, 0)
  await data.edit(value + 'a')
  await data.fill({'数据标签': value + 'x', '样式属性': 'qa-label', '备注': tag})
  await data.submit('edit')
  const results: JsonRow[] = await data.reset()
  assert.equal(results.length, 3)
  const edited: JsonRow = await data.detail(value + 'x')
  assert.equal(edited.dictCode, first.dictCode)
  assert.equal(edited.dictType, code)
  assert(typeof first.version === 'number')
  assert.equal(edited.version, first.version + 1)
  await data.export(value + 'x')
  await data.history(value + 'x')
  await api(page, type.list, (): Promise<void> => page.locator('.sidebar-container:visible').getByText('字典管理', {exact: true}).first().click())
  await type.search('字典类型', code)
  await type.remove(name, true)
  await type.edit(name)
  await type.fill({'字典类型': renamed})
  await type.submit('edit')
  await api(page, type.root + '/refreshCache', (): Promise<void> => type.bar('refresh').click())
  await type.search('字典类型', renamed)
  const after: JsonRow = await type.detail(name)
  assert.equal(after.dictId, original.dictId)
  assert.equal(after.dictType, renamed)
  await api(page, data.list, (): Promise<void> => type.row(name).getByText(renamed, {exact: true}).click())
  await type.dialog.locator('.dict-item').filter({hasText: value + 'x'}).waitFor()
  await closeModal(page)
  await page.locator('.tags-view-container:visible').getByText('字典数据', {exact: true}).first().click()
  await data.add()
  assert.equal(await field(data.dialog, '字典类型').locator('input').inputValue(), renamed)
  await action(data.dialog, 'cancel').click()
  await data.dialog.waitFor({state: 'hidden'})
  await data.bar('close').click()
  await page.waitForURL('**/system/dict')
  await type.history(name)
  const items: JsonRow[] = await data.open()
  assert.equal(items.length, 3)
  assert(items.every((item: JsonRow): boolean => item.dictType === renamed))
  await data.remove(value + 'x')
  await data.batchRemove([value + 'b', value + 'c'])
  assert.equal((await data.reset()).length, 0)
  await type.open()
  await type.search('字典名称', name)
  await type.remove(name)
  assert.equal((await type.search('字典类型', renamed)).length, 0)
}

await run(async (page: Page): Promise<void> => {
  for (const kind of ['post', 'config', 'dict'] as const) {
    if (process.env.CASE && process.env.CASE !== kind) continue
    if (!active(kind)) continue
    if (kind === 'dict') await dictionary(page)
    else await records(page, kind)
  }
})

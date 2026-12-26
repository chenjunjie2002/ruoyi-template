import {strict as assert} from 'node:assert'
import {run, active, Resource, api, action, closeModal} from './support.ts'

async function organization(user: Resource) {
  const {page, main} = user
  const panel = main.locator('.tree-sidebar')
  const byLabel = (label: string) => panel.getByRole('button', {name: label, exact: true})
  await byLabel('收起').click()
  await byLabel('展开').click()
  await byLabel('收起全部').click()
  await byLabel('展开全部').click()
  const result = await api(page, user.root + '/deptTree', () => byLabel('刷新').click())
  const parent = result.data.find((item: {disabled: boolean}) => !item.disabled)
  assert(parent)
  const keyword = panel.getByPlaceholder('请输入部门名称')
  await keyword.fill(parent.label)
  await api(page, user.list, () => panel.locator('.node-label').getByText(parent.label, {exact: true}).first().click(), {
    inspect: body => assert.equal(body.deptId, parent.id)
  })
  await keyword.clear()
  await user.reset()
  const name = process.env.RUOYI_USER!
  const account = (await user.search('用户名称', name)).find(row => row.userName === name)
  assert(account)
  const filters = main.locator('.table-filters')
  await action(filters, 'filter').click()
  await filters.getByPlaceholder('请输入用户编号').fill(account.userId)
  const result2 = await api(page, user.list, () => action(filters, 'search').click(), {
    inspect: body => assert.equal(body.filterUserId, account.userId)
  })
  assert.deepEqual(result2.data.map((row: {userId: string}) => row.userId), [account.userId])
  await api(page, user.root + '/detail', () => user.row(name).getByText(name, {exact: true}).first().click())
  await user.dialog.getByText(name, {exact: true}).first().waitFor()
  await closeModal(page)
  if (await action(filters, 'collapse').isVisible()) await action(filters, 'collapse').click()
  await user.reset()
  console.log('  部门树展开、筛选、重置、用户高级搜索和账号查看通过')
}

async function toolbar(resource: Resource) {
  const {main, page} = resource
  const tools = main.locator('.table-tool-actions:visible').first()
  await action(tools, 'search').click()
  await main.locator('.table-filters').waitFor({state: 'hidden'})
  await action(tools, 'search').click()
  await main.locator('.table-filters').waitFor()
  await action(tools, 'columns').click()
  const pop = page.locator('.table-columns-popover:visible')
  const item = pop.locator('.el-checkbox.is-checked:not(.is-disabled)').first()
  await item.waitFor()
  const count = await pop.locator('.el-checkbox.is-checked').count()
  await item.click()
  assert.equal(await pop.locator('.el-checkbox.is-checked').count(), count - 1)
  await pop.getByText('恢复默认').click()
  assert.equal(await pop.locator('.el-checkbox.is-checked').count(), count)
  await action(tools, 'columns').click()
  await pop.waitFor({state: 'hidden'})
  return api(page, resource.list, () => action(tools, 'refresh').click())
}

async function scope(resource: Resource, source: string) {
  const {page, main} = resource
  const path = '/monitor/operlog/changes'
  const result = await api(page, path, () => resource.bar('changes').click(), {
    inspect: body => assert.equal(body.sourceKey, source)
  })
  if (result.data.length) {
    await api(page, path, () => action(main, 'detail').first().click(), {inspect: body => assert(body.eventId)})
    await resource.dialog.locator('.event-summary').waitFor()
    await closeModal(page)
  }
  await action(main, 'back').click()
  await page.waitForURL('**' + resource.url)
  await main.locator('.table-filters').waitFor()
  console.log('  工具栏、变更日志、详情和返回通过')
}

async function pager(resource: Resource) {
  const {main, page} = resource
  const pager = main.locator('.el-pagination:visible').first()
  const next = pager.locator('.btn-next')
  if (await next.isEnabled()) {
    const second = await api(page, resource.list, () => next.click())
    assert.equal(second.pageNum, 2)
    assert(second.data.length)
    const first = await api(page, resource.list, () => pager.locator('.btn-prev').click())
    assert.equal(first.pageNum, 1)
    assert.notDeepEqual(first.data, second.data)
    console.log('  跨页通过')
  }
  await pager.locator('.el-select__wrapper').click()
  const changed = await api(page, resource.list, () => page.locator('.el-select-dropdown:visible .el-select-dropdown__item').filter({hasText: /^20/}).click())
  assert.equal(changed.pageSize, 20)
}

await run(async page => {
  for (const name of ['user', 'role', 'menu', 'dept', 'post', 'dict', 'config', 'notice']) {
    if (process.env.CASE && name !== process.env.CASE) continue
    if (!active(name)) continue
    const resource = name === 'dict' ? new Resource(page, 'dict/type', '/system/dict', 'dictId') : new Resource(page, name)
    await resource.open()
    if (name === 'user') await organization(resource)
    const result = await toolbar(resource)
    if (result.total && result.pageSize) await pager(resource)
    await scope(resource, name)
  }
})

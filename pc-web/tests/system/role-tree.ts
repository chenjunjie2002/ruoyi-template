/** 只创建并删除本轮临时角色。用另一个窗口真实保存权限，不替换任何接口数据。 */
import type {Page, Locator, Route} from 'playwright-core'
import type {JsonRow, JsonResult} from './support.ts'
import {strict as assert} from 'node:assert'
import {VERSION_CONFLICT_CODE} from '../../../shared/error-code.ts'
import {action, active, api, choose, field, Resource, run, tag} from './support.ts'

type Permission = 'menu' | 'dept'
type Node = {id: string, disabled?: boolean, children?: Node[]}
const roleName: string = tag + 'tree'
const issues: string[] = []
const treePath: (type: Permission) => '/system/menu/roleMenuTreeselect' | '/system/role/deptTree' = (type: Permission): '/system/menu/roleMenuTreeselect' | '/system/role/deptTree' => type === 'menu' ? '/system/menu/roleMenuTreeselect' : '/system/role/deptTree'
const report: (valid: boolean, message: string) => void = (valid: boolean, message: string): void => {
  if (valid) return
  issues.push(message)
  console.log('  未通过', message)
}

// 找到至少两个可选直接子项的分组，确保仅勾一个子项时父级为半选。
function group(nodes: Node[]): [string, string] | undefined {
  for (const node of nodes) {
    const enabled: Node[] = node.children?.filter((child: Node): boolean => !child.disabled) ?? []
    const child: Node | undefined = enabled.find((item: Node): boolean => !item.children?.length)
    if (!node.disabled && enabled.length > 1 && child) return [node.id, child.id]
    const nested: [string, string] | undefined = group(enabled)
    if (nested) return nested
  }
}

interface RoleTree {
  parent: string
  child: string
  keys: string[]
  half(): Promise<number>
  toggle(id?: string): Promise<void>
  check(id: string): Promise<boolean>
  linked(): Promise<boolean>
  all(): Promise<boolean>
  toggleAll(): Promise<void>
  connect(): Promise<void>
}
type PermissionTree = {checkedKeys: string[]} & ({menus: Node[]} | {depts: Node[]})

async function openTree(role: Resource, type: Permission): Promise<RoleTree> {
  const {page, dialog}: typeof role = role
  const menu: boolean = type === 'menu'
  const result: JsonResult<PermissionTree> = await api<PermissionTree>(page, treePath(type), (): Promise<void> => menu
    ? role.command(roleName, 'edit')
    : role.command(roleName, 'scope', '数据权限'))
  await dialog.waitFor()
  if (!menu && !await field(dialog, '数据权限').isVisible()) await choose(page, '权限范围', '自定数据权限')
  const tree: Locator = dialog.locator('.tree-border:visible')
  const label: (text: string) => Locator = (text: string): Locator => dialog.locator('.permission-field:visible').getByText(text, {exact: true})
  const expand: Locator = label('展开/折叠')
  const checked: (text: string) => Promise<boolean> = (text: string): Promise<boolean> => label(text).locator('xpath=ancestor::label[1]').locator('input').isChecked()
  if (!await checked('展开/折叠')) await expand.click()
  const pair: [string, string] | undefined = group('menus' in result.data ? result.data.menus : result.data.depts)
  assert(pair, '测试环境需要一组带两个可选子项的树节点')
  const [parent, child]: typeof pair = pair
  const box: (id: string) => Locator = (id: string): Locator => tree.locator('.el-tree-node[data-key="' + id + '"] > .el-tree-node__content .el-checkbox')
  await box(child).waitFor()
  return {
    parent, child, keys: result.data.checkedKeys,
    half: (): Promise<number> => box(parent).locator('.is-indeterminate').count(),
    toggle: (id: string = child): Promise<void> => box(id).click(),
    check: (id: string): Promise<boolean> => box(id).locator('input').isChecked(),
    linked: (): Promise<boolean> => checked('父子联动'),
    all: (): Promise<boolean> => checked('全选/全不选'),
    toggleAll: (): Promise<void> => label('全选/全不选').click(),
    connect: (): Promise<void> => label('父子联动').click()
  }
}

async function save(role: Resource, type: Permission): Promise<string[]> {
  const menu: boolean = type === 'menu'
  let selected: string[] = []
  await api(role.page, role.list, (): Promise<JsonResult> => api(role.page, role.root + (menu ? '/edit' : '/dataScope'),
    (): Promise<void> => action(role.dialog, 'confirm').click(), {
      inspect: (body: JsonRow): void => {
        const ids: unknown = menu ? body.menuIds : body.deptIds
        assert(Array.isArray(ids) && ids.every((id: unknown): id is string => typeof id === 'string'))
        selected = ids
      }
    }))
  await role.dialog.waitFor({state: 'hidden'})
  return selected
}

async function switchMode(role: Resource, type: Permission): Promise<void> {
  const tree: RoleTree = await openTree(role, type)
  assert(await tree.linked())
  await tree.toggleAll()
  await tree.toggle()
  report(!await tree.all(), type + ' 手动取消单项后全选仍为勾选')
  await tree.toggle()
  report(await tree.all(), type + ' 手动补齐全部后全选未勾选')
  if (type === 'dept') {
    await choose(role.page, '权限范围', '本部门数据权限')
    await choose(role.page, '权限范围', '自定数据权限')
    report(!await tree.all() && !await tree.check(tree.child), type + ' 切换范围后未清空全选')
  }
  if (await tree.all()) await tree.toggleAll()
  await tree.toggle()
  assert.equal(await tree.half(), 1)
  await tree.connect()
  await tree.toggle()
  const cleared: string[] = await save(role, type)
  report(cleared.length === 0, type + ' 关闭联动取消唯一子项后仍提交 ' + JSON.stringify(cleared))
  const independent: RoleTree = await openTree(role, type)
  assert(!await independent.linked())
  report(!independent.keys.length && !await independent.check(tree.parent), type + ' 再打开仍勾选原半选父项')
  // 无论前一断言如何，先清空再构造单个独立选项。
  if (!await independent.all()) await independent.toggleAll()
  await independent.toggleAll()
  await independent.toggle()
  assert.deepEqual(await save(role, type), [tree.child])
  const linked: RoleTree = await openTree(role, type)
  assert.deepEqual(linked.keys, [tree.child])
  assert(await linked.check(tree.child))
  await linked.connect()
  report(await linked.half() === 1, type + ' 重新启用联动未计算父项')
  const withParents: string[] = await save(role, type)
  report(withParents.includes(tree.parent) && withParents.includes(tree.child), type + ' 重新联动后提交缺少上级')
  console.log('  ' + type + ' 切换父子联动、全选和重开请求核验完成')
}

async function concurrent(role: Resource, type: Permission): Promise<void> {
  const {page}: typeof role = role
  const peer: Resource = new Resource(await page.context().newPage(), 'role')
  try {
    await peer.open()
    await peer.search('角色名称', roleName)
    const other: RoleTree = await openTree(peer, type)
    assert(await other.check(other.child))
    await other.toggle()
    const detail: string = '**/system/role/detail'
    const update: string = '/system/role/' + (type === 'menu' ? 'edit' : 'dataScope')
    // A 点编辑时先发出的树请求将读到旧授权，B 在 A 的角色详情读取前完成修改。
    await page.route(detail, async (route: Route): Promise<void> => {
      await api(peer.page, update, (): Promise<void> => action(peer.dialog, 'confirm').click())
      await route.continue()
    }, {times: 1})
    const current: RoleTree = await openTree(role, type)
    report(!await current.check(current.child), type + ' 窗口 A 详情读取前窗口 B 撤销的项仍被选中')
    if (type === 'menu') await role.fill({'备注': '仅改备注'})
    const submitted: string[] = await save(role, type)
    report(!submitted.includes(current.child), type + ' 窗口 A 提交覆盖了窗口 B 的修改')
    const reopened: RoleTree = await openTree(role, type)
    report(!reopened.keys.includes(current.child) && !await reopened.check(current.child), type + ' 重新打开后授权被覆盖')
    await action(role.dialog, 'cancel').click()
    await role.dialog.waitFor({state: 'hidden'})
    // 反向时序。A 已读取版本，B 在 A 读树之前保存，A 的旧版本应被拒绝。
    await peer.dialog.waitFor({state: 'hidden'})
    const fresh: RoleTree = await openTree(peer, type)
    await fresh.toggle()
    await page.route('**' + treePath(type), async (route: Route): Promise<void> => {
      await api(peer.page, update, (): Promise<void> => action(peer.dialog, 'confirm').click())
      await route.continue()
    }, {times: 1})
    const stale: RoleTree = await openTree(role, type)
    assert(await stale.check(stale.child))
    const conflict: JsonResult = await api(page, update, (): Promise<void> => action(role.dialog, 'confirm').click(), {fail: true})
    assert.equal(conflict.code, VERSION_CONFLICT_CODE)
    assert(await stale.check(stale.child))
    await action(role.dialog, 'cancel').click()
    await role.dialog.waitFor({state: 'hidden'})
    console.log('  ' + type + ' 两窗口交错读写、旧版本冲突和重开核验完成')
  } finally {
    await peer.page.close()
  }
}

async function parentOnly(role: Resource, type: Permission): Promise<void> {
  const tree: RoleTree = await openTree(role, type)
  await tree.toggle()
  await tree.connect()
  await tree.toggle(tree.parent)
  await tree.connect()
  assert(await tree.check(tree.parent) && !await tree.check(tree.child), '切回联动不能扩大选择范围')
  const keys: string[] = await save(role, type)
  assert(keys.includes(tree.parent) && !keys.includes(tree.child))
  const reopened: RoleTree = await openTree(role, type)
  assert(await reopened.check(tree.parent) && !await reopened.check(tree.child), '回填父项不能额外授权子项')
  await action(role.dialog, 'cancel').click()
  await role.dialog.waitFor({state: 'hidden'})
  console.log('  ' + type + ' 父项单独勾选，切回联动保存重开无额外子项')
}

await run(async (page: Page): Promise<void> => {
  if (!active('role')) return
  const role: Resource = new Resource(page, 'role')
  await role.open()
  await role.search('角色名称', roleName)
  await role.add()
  await role.fill({'角色名称': roleName, '权限字符': tag})
  await role.submit('add')
  try {
    for (const type of ['dept', 'menu'] as const) {
      if (process.env.CASE && process.env.CASE !== type) continue
      await switchMode(role, type)
      await concurrent(role, type)
      await parentOnly(role, type)
    }
  } finally {
    await role.open()
    await role.search('角色名称', roleName)
    await role.remove(roleName)
  }
  assert.deepEqual(issues, [])
})

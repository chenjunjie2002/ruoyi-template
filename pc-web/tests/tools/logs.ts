/** 只在可清理的隔离库上执行，额外设置 RUOYI_CLEAR_LOGS=isolated 才会执行删除和清空。 */
import type {Download, Page, Locator, Route, Response, APIResponse} from 'playwright-core'
import type {WorkBook} from '@e965/xlsx'
import type {JsonRow, JsonResult} from '../system/support.ts'
import {strict as assert} from 'node:assert'
import {readFile} from 'node:fs/promises'
import {run, tag, hasRoute, api, action, Resource, accept, closeModal, field, findRow, modal, xlsx} from '../system/support.ts'

type ChangeRecord = {eventId: string, actorId: string}
type LogRecord = {operId?: string, infoId?: string, traceId?: string, clearable?: boolean}

const changes: string = '/monitor/operlog/changes'
const changePath: string = '/system/log/changes'
const list: string = '/monitor/operlog/list'
const operPath: string = '/system/log/operlog'
const button: (target: Page | Locator, name: string) => Locator = (target: Page|Locator, name: string): Locator => target.getByRole('button',{name,exact:true})
const visit: (page: Page, path: string, endpoint: string) => Promise<JsonResult<LogRecord[]>> = (page: Page, path: string, endpoint: string): Promise<JsonResult<LogRecord[]>> => api(page,endpoint,(): Promise<Response | null>=>page.goto(new URL(path,page.url()).href))

async function interruptedDetail<T = unknown>(page: Page, endpoint: string, open: () => Promise<void>, expected: Record<string,string>): Promise<JsonResult<T>> {
  const dialog: Locator = modal(page)
  await page.route('**'+endpoint,(route: Route): Promise<void>=>route.fulfill({json:{code:403}}),{times:1})
  await api(page,endpoint,open,{fail:true})
  await dialog.getByText('无权限访问',{exact:true}).waitFor({timeout:5000})
  assert.equal(await action(dialog,'refresh').count(),0)
  assert.equal(await action(dialog,'retry').count(),0)
  await closeModal(page)
  // 同一条记录关闭重开，第一次打开时的错误回执不能覆盖新结果。
  const release: PromiseWithResolvers<void> = Promise.withResolvers<void>()
  let count: number = 0
  const delay: (route: Route) => Promise<void> = async (route: Route): Promise<void> => {
    count++
    if (count === 1) {
      await release.promise
      return route.fulfill({json:{code:403}})
    }
    return count === 2 ? route.abort('failed') : route.continue()
  }
  await page.route('**'+endpoint,delay)
  await Promise.all([page.waitForRequest('**'+endpoint),open()])
  await closeModal(page)
  await open()
  await dialog.getByText('加载失败',{exact:true}).waitFor({timeout:5000})
  assert.equal(await dialog.getByText('暂无数据',{exact:true}).count(),0)
  const result: JsonResult<T> = await api<T>(page,endpoint,(): Promise<void>=>action(dialog,'retry').click(), {
    inspect: (body: JsonRow): void => { for (const [key,val] of Object.entries(expected)) assert.equal(body[key],val) }
  })
  await api(page,endpoint,async(): Promise<void>=>release.resolve(),{fail:true})
  await page.unroute('**'+endpoint,delay)
  await page.evaluate((): Promise<number> => new Promise<number>((resolve: (value: number) => void): number=>requestAnimationFrame((): number=>requestAnimationFrame(resolve))))
  assert.equal(await dialog.getByText('无权限访问',{exact:true}).count(),0)
  return result
}

async function filter<T = unknown>(page: Page, endpoint: string, label: string, value: string): Promise<JsonResult<T>> {
  const input: Locator = page.getByPlaceholder('请输入'+label,{exact:true})
  if (!await input.isVisible()) await action(page.locator('main'),'filter').click()
  await input.fill(value)
  return api<T>(page,endpoint,(): Promise<void>=>button(page,'搜索').click())
}

async function history(page: Page): Promise<void> {
  const config: Resource = new Resource(page,'config')
  await config.open()
  await config.search('参数名称',tag)
  await config.add()
  await config.fill({'参数名称':tag,'参数键名':tag,'参数键值':'before'+tag})
  await field(config.dialog,'系统内置').getByText('否',{exact:true}).click()
  await config.submit('add')
  await config.edit(tag)
  await config.fill({'参数键值':'after'+tag})
  await config.submit('edit')
  await config.remove(tag)
  const main: Locator = page.locator('main')
  await visit(page,changePath,changes)
  const result: JsonResult<ChangeRecord[]> = await filter<ChangeRecord[]>(page,changes,'记录名称',tag)
  assert.equal(result.total,3)
  const item: ChangeRecord = result.data[1]
  const row: Locator = findRow(main,tag)
  await api(page,changes,(): Promise<void>=>row.locator('button[title^="操作人编号"]').click(),{
    inspect:(body: JsonRow): void=>assert.equal(body.actorId,item.actorId)
  })
  await api(page,changes,(): Promise<void>=>main.locator('.change-scope .el-tag__close').click(),{
    inspect:(body: JsonRow): void=>assert(!body.actorId)
  })
  const detail: JsonResult<ChangeRecord[]> = await interruptedDetail<ChangeRecord[]>(page,changes,(): Promise<void>=>action(main,'detail').nth(1).click(),{eventId:item.eventId})
  assert.equal(detail.data[0].eventId,item.eventId)
  assert.equal(detail.pageSize,1)
  await modal(page).locator('.value-before').filter({hasText:'before'+tag}).waitFor()
  await modal(page).locator('.value-after').filter({hasText:'after'+tag}).waitFor()
  await closeModal(page)
  await api(page,changes,(): Promise<void>=>action(main,'reset').click())
  console.log('变更筛选、操作人、变更前后值已核验')
  if (!hasRoute(operPath)) return
  await visit(page,operPath,list)
  const logged: JsonResult<{operId: string}[]> = await filter<{operId: string}[]>(page,list,'变更操作编号',item.eventId)
  assert.equal(logged.total,1)
  const record: {operId: string} = logged.data[0]
  await interruptedDetail(page,'/monitor/operlog/detail',(): Promise<void>=>action(findRow(main,record.operId),'detail').click(),{operId:record.operId})
  const dialog: Locator = modal(page)
  const tab: (name: string) => Locator = (name:string): Locator => dialog.getByRole('tab',{name,exact:true})
  await button(dialog,'复制 Trace ID').click()
  await page.getByText('已复制',{exact:true}).first().waitFor()
  for(const [label,parts] of [['请求信息',['请求参数','请求头','请求体']],['响应信息',['响应头','响应体']]] as const) {
    await tab(label).click()
    for (const part of parts) {
      await dialog.getByText(part,{exact:true}).click()
      const text: string = await dialog.locator('.payload pre').innerText()
      if (part === '请求体') {
        assert(text.includes('after'+tag))
        await button(dialog,'复制').click()
      }
    }
  }
  await tab('基本信息').click()
  const linked: JsonResult<ChangeRecord[]> = await api<ChangeRecord[]>(page,changes,(): Promise<void>=>action(dialog,'history').click())
  assert.equal(linked.total,1)
  assert.equal(linked.data[0].eventId,item.eventId)
  await api(page,changes,(): Promise<void>=>main.locator('.change-scope .el-tag__close').click())
  await page.waitForURL((url: URL): boolean=>!url.searchParams.has('operationId'))
  console.log('操作详情、复制、请求和响应、跳转变更日志与移除条件通过')
}

async function logs(page: Page, kind: 'operlog' | 'logininfor'): Promise<void> {
  const operation: boolean = kind==='operlog'
  const key: 'operId' | 'infoId' = operation ? 'operId' : 'infoId'
  const title: '日志编号' | '访问编号' = operation ? '日志编号' : '访问编号'
  const path: string = '/system/log/'+kind
  const root: string = '/monitor/'+kind
  const endpoint: string = root+'/list'
  const main: Locator = page.locator('main')
  const row: (id: string) => Locator = (id:string): Locator => findRow(main,id)
  const reset: () => Promise<JsonResult<LogRecord[]>> = (): Promise<JsonResult<LogRecord[]>> => api(page,endpoint,(): Promise<void>=>button(main,'重置').click())
  const seed: JsonResult<LogRecord[]> = await visit(page,path,endpoint)
  assert(seed.total)
  if (seed.pages! > 1) {
    const next: JsonResult = await api(page,endpoint,(): Promise<void>=>button(main,'下一页').click())
    assert.equal(next.pageNum,2)
    await api(page,endpoint,(): Promise<void>=>button(main,'上一页').click())
  }
  // 列图标放在表头，不能在每行重复。减少动态效果时仍需保留静态悬停高光。
  const symbolColumn: 'title' | 'userName' = operation ? 'title' : 'userName'
  const heading: Locator = main.locator('.el-table-v2__header-cell[data-key="' + symbolColumn + '"]')
  await heading.locator('.column-symbol').waitFor()
  const firstRow: Locator = main.locator('.el-table-v2__row').first()
  await firstRow.hover()
  assert.equal(await firstRow.locator('.' + symbolColumn + ' .svg-icon, .column-symbol').count(), 0)
  assert(await firstRow.evaluate((row: HTMLElement | SVGElement): boolean => getComputedStyle(row).backgroundImage.includes('gradient(')))
  const sort: string[] = operation ? ['operName','operTime','costTime'] : ['userName','loginTime']
  for (const column of sort) {
    const head: Locator=main.locator('.el-table-v2__header-cell[data-key="'+column+'"]')
    const sortButton: Locator = head.getByRole('button', {name: /排序$/})
    const orders: Set<string> = new Set<string>()
    for(let i: number=0; i<2; i++){
      const trigger: () => Promise<void> = (): Promise<void> => i === 0 ? sortButton.click() : sortButton.press(column.endsWith('Time') ? 'Enter' : 'Space')
      const pageData: JsonResult<Record<string,string>[]> = await api<Record<string,string>[]>(page, endpoint, trigger, {
        inspect: (body: JsonRow): void => { assert.equal(body.orderByColumn, column); assert(typeof body.isAsc === 'string'); orders.add(body.isAsc) }
      })
      assert.equal(await head.getAttribute('aria-sort'), [...orders][i])
      assert.equal(await main.locator('.is-sortable[aria-sort="none"]').count(), sort.length - 1)
      if (column.endsWith('Time')) {
        const values: string[] = pageData.data.map((item:Record<string,string>): string=>item[column])
        const expected: string[] = [...values].sort((a: string, b: string): 0 | 1 | -1=>a>b ? 1 : a<b ? -1 : 0)
        if ([...orders][i] === 'descending') expected.reverse()
        assert.deepEqual(values,expected)
      }
    }
    assert.deepEqual(orders,new Set<string>(['ascending','descending']))
  }
  await reset()
  const id: string | undefined = seed.data[0][key]
  assert(id)
  assert.equal((await filter(page,endpoint,title,id)).total,1)
  const [download, response]: [Download, Response, void] = await Promise.all([
    page.waitForEvent('download'),page.waitForResponse((r: Response): boolean=>r.url().endsWith(root+'/export')),action(main,'export').click()
  ])
  const body: JsonRow = response.request().postDataJSON()
  assert(!('pageNum' in body || 'pageSize' in body))
  const book: WorkBook=xlsx.read(await readFile(await download.path()))
  const rows: string[][]=xlsx.utils.sheet_to_json<string[]>(book.Sheets[book.SheetNames[0]],{header:1})
  assert.equal(rows.length,2)
  assert.equal(rows[1][0],id)
  await download.delete()
  if (operation) {
    const trace: string = '/monitor/operlog/trace'
    assert(seed.data[0].traceId)
    const graph: JsonResult<LogRecord[]> = await interruptedDetail<LogRecord[]>(page,trace,(): Promise<void>=>action(row(id),'topology').click(),{traceId:seed.data[0].traceId})
    assert(graph.data.length)
    const dialog: Locator = modal(page)
    await api(page,trace,(): Promise<void>=>action(dialog,'refresh').click())
    const detail: JsonResult<{operId: string}> = await api<{operId: string}>(page,'/monitor/operlog/detail',(): Promise<void>=>dialog.locator('.node.selected').press('Enter'))
    assert.equal(detail.data.operId,id)
  } else {
    await action(row(id),'detail').click()
    await page.getByText('登录日志详情',{exact:true}).waitFor()
  }
  await closeModal(page)
  console.log(kind,'分页、排序、详情、筛选和 XLSX 编号核验通过')
  if (process.env.RUOYI_CLEAR_LOGS !== 'isolated') return
  let protectedId: string | undefined
  if (operation) {
    await reset()
    const option: Locator = main.locator('.table-filters').getByText('不可清除',{exact:true})
    if (!await option.isVisible()) await action(main,'filter').click()
    await option.click()
    const protectedRows: JsonResult<LogRecord[]> = await api<LogRecord[]>(page,endpoint,(): Promise<void>=>button(main,'搜索').click())
    protectedId = protectedRows.data[0]?.operId
    if (protectedId) {
      assert.equal(await action(row(protectedId),'remove').count(),0)
      assert(await row(protectedId).locator('.el-checkbox input').isDisabled())
    } else {
      // 空白隔离库通常没有禁止清理的记录。只替换一次查询回执，不对模拟记录发起写操作。
      await page.route('**'+endpoint,async (route: Route): Promise<void>=>{
        const response: APIResponse<JsonResult<LogRecord[]>> = await route.fetch()
        const data: JsonResult<LogRecord[]> = await response.json()
        data.data[0].clearable = false
        await route.fulfill({response,json:data})
      },{times:1})
      const example: JsonResult<LogRecord[]> = await reset()
      assert(example.data[0].operId)
      const locked: Locator = row(example.data[0].operId)
      await locked.getByLabel('不可清除').waitFor()
      assert.equal(await action(locked,'remove').count(),0)
      assert(await locked.locator('.el-checkbox input').isDisabled())
      console.log('模拟不可清除标记，行删除及选择均不可用')
    }
  }
  const remove: (ids: string[]) => Promise<void> = async (ids:string[]): Promise<void> => {
    if (ids.length>1) {
      for(const item of ids) await row(item).locator('.el-checkbox').click()
      await action(main,'batchRemove').click()
    } else await action(row(ids[0]),'remove').click()
    await api(page,endpoint,(): Promise<JsonResult>=>api(page,root+'/remove',(): Promise<void>=>accept(page),{
      inspect: (body: JsonRow): void => {
        const submitted: unknown = body[key + 's']
        assert(Array.isArray(submitted))
        assert.deepEqual(new Set<unknown>(submitted), new Set<string>(ids))
      }
    }))
    for (const item of ids) await row(item).waitFor({state:'hidden'})
  }
  const removable: () => Promise<string[]> = async (): Promise<string[]> => (await reset()).data
      .filter((item:{clearable?:boolean}): boolean=>item.clearable!==false)
      .map((item: LogRecord): string => {
        const value: string | undefined = item[key]
        assert(value)
        return value
      })
  const eligible: string[] = await removable()
  if (eligible.length) await remove(eligible.slice(0,1))
  const batch: string[] = await removable()
  if (batch.length>=2) await remove(batch.slice(0,2))
  const before: string[] = await removable()
  if (before.length) {
    await action(main,'clear').click()
    await api(page,endpoint,(): Promise<JsonResult>=>api(page,root+'/clean',(): Promise<void>=>accept(page)))
    assert.equal((await filter(page,endpoint,title,before[0])).total,0)
    if (protectedId) {
      assert.equal((await filter(page,endpoint,title,protectedId)).total,1)
      console.log('不可清除记录被正确保留')
    }
  }
  console.log(kind,'删除、批量、清理可用样本数',eligible.length,batch.length,before.length)
}

await run(async (page: Page): Promise<void>=>{
  if(hasRoute(changePath)&&hasRoute('/system/config')) await history(page)
  for(const kind of ['logininfor','operlog'] as const) if(hasRoute('/system/log/'+kind)) await logs(page,kind)
})

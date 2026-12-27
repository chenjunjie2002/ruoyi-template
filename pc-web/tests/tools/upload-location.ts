/** 隔离环境内验证上传历史与文件管理的关联，配置说明见 ../system/support.ts。 */
import type {FileChooser, Page, Locator, Route, Request, Response} from 'playwright-core'
import type {FileResource} from '../../src/types/api/common.ts'
import type {JsonRow, JsonResult} from '../system/support.ts'
import {strict as assert} from 'node:assert'
import {accept, action, api, findRow, hasRoute, modal, run, tag} from '../system/support.ts'

const root: string = '/system/file/'
await run(async (page: Page): Promise<void> => {
  if (!hasRoute('/tool/files') || !hasRoute('/tool/uploads')) return
  const origin: string = new URL(page.url()).origin
  const main: Locator = page.locator('main.app-main')
  const row: (name: string) => Locator = (name: string): Locator => findRow(main, name)
  const button: (name: string) => Locator = (name: string): Locator => main.getByRole('button', {name, exact:true})
  const original: string = tag+'.txt'
  const renamed: string = tag+'-已改名.txt'
  const ready: () => Promise<void> = async (): Promise<void> => {
    await main.getByText('正在读取文件目录',{exact:true}).waitFor({state:'hidden'})
    await main.locator('.table-filters[aria-busy="false"]').waitFor()
  }
  const upload: (contents: string) => Promise<string> = async (contents: string): Promise<string> => {
    const [picker]: [FileChooser, void] = await Promise.all([page.waitForEvent('filechooser'), button('上传文件').click()])
    const result: JsonResult<FileResource[]> = await api<FileResource[]>(page,root+'list',(): Promise<void>=>picker.setFiles({name:original,mimeType:'text/plain',buffer:Buffer.from(contents)}))
    const file: FileResource | undefined = result.data.find((item:{fileName:string}): boolean=>item.fileName===original)
    assert(file && typeof file.fileId === 'string')
    await row(original).waitFor()
    await ready()
    return file.fileId
  }
  const task: (index: number) => Promise<Locator> = async (index:number): Promise<Locator> => {
    await page.goto(origin+'/tool/uploads')
    const rows: Locator = main.locator('.el-table-v2__row:visible').filter({hasText:original})
    await rows.nth(1).waitFor()
    return action(rows.nth(index),'detail')
  }
  const verifyLocation: (fileId: string, name: string, trash?: boolean) => Promise<void> = async (fileId:string, name:string, trash: boolean=false): Promise<void> => {
    await page.waitForURL((url: URL): boolean=>url.pathname==='/tool/files')
    const params: URLSearchParams = new URL(page.url()).searchParams
    assert.equal(params.get('fileId'),fileId, name+' 应指向上传时的文件编号，实际参数 '+params)
    assert.equal(params.has('fileName'),false)
    await row(name).locator('button.file-identity').waitFor()
    await ready()
    assert.equal(await main.locator('button.file-identity:visible').count(),1)
    assert.equal(await button(trash?'回收站':'全部文件').getAttribute('aria-pressed'),'true')
  }
  const locate: (index: number, fileId: string, name: string, trash?: boolean) => Promise<void> = async (index:number, fileId:string, name:string, trash: boolean=false): Promise<void> => {
    await (await task(index)).click()
    await verifyLocation(fileId,name,trash)
  }

  await api(page,root+'sync',(): Promise<Response | null>=>page.goto(origin+'/tool/files'))
  await ready()
  const first: string = await upload('file 1')
  await action(row(original),'rename').click()
  await modal(page).locator('input:visible').first().fill(renamed)
  await api(page,root+'list',(): Promise<JsonResult>=>api(page,root+'rename',(): Promise<void>=>action(modal(page),'confirm').click()))
  await row(renamed).waitFor()
  const second: string = await upload('file 2')
  assert.notEqual(first,second)
  const earlier: Locator = await task(1)
  await page.route('**'+root+'list',(route: Route): Promise<void>=>route.abort('failed'),{times:1})
  await earlier.click()
  await page.getByText('后端接口连接异常',{exact:true}).waitFor()
  assert.equal(new URL(page.url()).pathname,'/tool/uploads')
  const found: JsonResult<FileResource[]> = await api<FileResource[]>(page,root+'list',(): Promise<void>=>earlier.click(),{inspect:(body: JsonRow): void=>{
    assert.equal(body.uploadName,original)
    assert.equal(body.uploadSize,Buffer.byteLength('file 1'))
    assert(typeof body.uploadId === 'string')
    assert.match(body.uploadId,/^[a-f\d]{32}$/)
    assert.equal(body.scope,'mine')
    assert.equal(body.fileName,undefined)
  }})
  assert.equal(found.total,1)
  assert.equal(found.data[0].fileId,first)
  assert.equal(found.data[0].ownerName,process.env.RUOYI_USER)
  await verifyLocation(first,renamed)
  await page.reload()
  await row(renamed).waitFor()
  await ready()
  assert.equal(await row(original).count(),0)
  await api(page,root+'list',(): Promise<void>=>action(main,'reset').click())
  await row(original).waitFor()
  assert.equal(new URL(page.url()).searchParams.has('fileId'),false)
  const delayed: Locator = await task(1)
  await page.route('**'+root+'list',(): void=>{},{times:1})
  const [pending]: [Request, void] = await Promise.all([page.waitForRequest('**'+root+'list'),delayed.click()])
  await Promise.all([
    page.waitForEvent('requestfailed',(request: Request): boolean=>request===pending),
    action(row(original),'detail').click()
  ])
  await verifyLocation(second,original)
  console.log('同名同大小、改名、失败重试、切换任务撤销旧请求、刷新和重置定位通过')

  await locate(1,first,renamed)
  await row(renamed).locator('.el-checkbox').click()
  await button('移入回收站').first().click()
  await api(page,root+'list',(): Promise<JsonResult>=>api(page,root+'trash',(): Promise<void>=>accept(page)))
  await locate(1,first,renamed,true)
  await row(renamed).locator('.el-checkbox').click()
  await button('彻底删除').first().click()
  await api(page,root+'list',(): Promise<JsonResult>=>api(page,root+'remove',(): Promise<void>=>accept(page)))
  const missing: Locator = await task(1)
  await missing.click()
  await page.getByText('文件已删除或无权查看',{exact:true}).waitFor()
  assert.equal(new URL(page.url()).pathname,'/tool/uploads')
  await locate(0,second,original)
  await row(original).locator('.el-checkbox').click()
  await button('移入回收站').first().click()
  await api(page,root+'list',(): Promise<JsonResult>=>api(page,root+'trash',(): Promise<void>=>accept(page)))
  await api(page,root+'list',(): Promise<void>=>button('回收站').click())
  await row(original).locator('.el-checkbox').click()
  await button('彻底删除').first().click()
  await api(page,root+'list',(): Promise<JsonResult>=>api(page,root+'remove',(): Promise<void>=>accept(page)))
  console.log('回收站精确定位、彻底删除不误跳同名文件、其余任务可继续查看通过')
})

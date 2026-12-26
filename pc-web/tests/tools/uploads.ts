/** 仅在隔离的本地存储实例执行。丢弃一次成功回执，检验重试查重、重选与队列切换。 */
import {strict as assert} from 'node:assert'
import {accept, action, api, confirmBox, findRow, hasRoute, run, tag} from '../system/support.ts'

await run(async page => {
  if (!hasRoute('/tool/uploads') || !hasRoute('/tool/files')) return
  const origin = new URL(page.url()).origin
  const files = origin+'/tool/files'
  const root = '/system/file/'
  const main = page.locator('main.app-main')
  const row = (name:string) => findRow(main,name)
  const button = (name:string) => main.getByRole('button',{name,exact:true})
  const file = (name:string) => ({name:tag+name+'.txt',mimeType:'text/plain',buffer:Buffer.from(tag+' 文件')})
  const pick = async (items:ReturnType<typeof file>[]) => {
    const [chooser] = await Promise.all([page.waitForEvent('filechooser'),button('上传文件').click()])
    await chooser.setFiles(items)
  }
  const openTasks = async () => {
    await page.locator('.upload-indicator').click()
    await page.locator('.transfer-popover:visible').getByText('查看全部').click()
    await page.waitForURL(origin+'/tool/uploads')
  }
  const token = '/common/uploadToken'
  const storage = '/common/storage/upload'
  const uploads:string[] = []
  let transfers = 0
  page.on('request',request=>{
    if (request.url().endsWith(token)) uploads.push(request.postDataJSON().fileName)
    if (request.url().endsWith(storage) && request.method()==='POST') transfers++
  })
  const sync = await api(page,root+'sync',()=>page.goto(files))
  assert(sync.data.configured)
  const empty = {...file('空'),buffer:Buffer.alloc(0)}
  const invalid = {...file('无效'),name:tag+'.invalid'}
  const large = {...file('超限'),buffer:Buffer.alloc(10*1024*1024+1)}
  await pick([empty,invalid,large])
  for(const message of ['不能上传空文件','文件格式不正确','文件大小不能超过 10 MB']) {
    await page.getByText(message,{exact:true}).waitFor()
  }
  assert.equal(uploads.length,0)

  const samples = [file('重试'),file('重选')]
  let writes = 0
  await page.route('**'+storage,async route=>{
    assert.equal(route.request().headers().authorization,undefined)
    const saved = await route.fetch()
    assert.equal(saved.status(),204)
    writes++
    await route.abort('failed')
  },{times:samples.length})
  await pick(samples)
  await openTasks()
  for(const item of samples) await row(item.name).getByText('上传失败').waitFor()
  assert.equal(writes,samples.length)
  await api(page,'/common/storage/probe',()=>row(samples[0].name).getByRole('button',{name:'重试'}).click())
  await row(samples[0].name).getByText('已完成').waitFor()
  await row(samples[0].name).getByRole('button',{name:'查看'}).waitFor()
  await page.reload()
  const retry = row(samples[1].name).getByRole('button',{name:'重选文件'})
  await retry.waitFor()
  const reselect = async (buffer:Buffer) => {
    const [chooser] = await Promise.all([page.waitForEvent('filechooser'),retry.click()])
    await chooser.setFiles({...samples[1],buffer})
  }
  await reselect(Buffer.alloc(samples[1].buffer.length))
  await page.getByText('请选择原文件',{exact:true}).waitFor()
  assert.equal(uploads.length,3)
  await api(page,'/common/storage/probe',()=>reselect(samples[1].buffer))
  await row(samples[1].name).getByText('已完成').waitFor()
  assert.equal(uploads.length,4)
  assert.equal(transfers,samples.length,'探测命中后不能再传输文件')
  console.log('空文件、超限、格式、上传成功丢回执、探测重试及重选原件通过')

  const unregistered = await api(page,root+'list',()=>action(row(samples[0].name),'detail').click(),{
    inspect:body=>{
      assert.equal(body.uploadName,samples[0].name)
      assert.equal(body.uploadSize,samples[0].buffer.length)
      assert.match(body.uploadId,/^[a-zA-Z0-9_-]+$/)
      assert.equal(body.fileName,undefined)
    }
  })
  assert.equal(unregistered.total,0,'在上传任务页完成的文件尚未同步到目录')
  await page.waitForURL(url=>url.pathname==='/tool/files' && !!url.searchParams.get('fileId'))
  await row(samples[0].name).waitFor()
  await main.getByText('正在读取文件目录',{exact:true}).waitFor({state:'hidden'})
  await main.locator('.table-filters[aria-busy="false"]').waitFor()
  await api(page,root+'list',()=>action(main,'reset').click())
  await row(samples[1].name).waitFor()
  console.log('上传任务完成后首次查看自动同步目录并按文件编号定位通过')
  const queued = [1,2,3,4].map(n=>file('排队'+n))
  queued[0].buffer = Buffer.alloc(10*1024*1024)
  // 拦住签名请求，等待应用从队列取消，浏览器自行终止全部在途请求。
  const cancelled = new Set<string>()
  page.on('requestfailed',request=>{
    if (request.url().endsWith(token)) cancelled.add(request.postDataJSON().fileName)
  })
  await page.route('**'+token,()=>{})
  const limit = page.waitForRequest(request=>request.url().endsWith(token)
    && request.postDataJSON().fileName===queued[0].name)
  await pick(queued)
  assert.equal((await limit).postDataJSON().fileSize,queued[0].buffer.length)
  await openTasks()
  await row(queued[3].name).getByText('等待上传').waitFor()
  assert.equal(uploads.length,7)
  await row(queued[3].name).getByRole('button',{name:'取消上传'}).click()
  await row(queued[3].name).getByText('已取消').waitFor()
  for (const item of queued.slice(0,3)) await row(item.name).locator('.el-checkbox').click()
  const cancel = action(main.locator('.mb8'),'cancelUpload')
  await cancel.click()
  for (const item of queued) await row(item.name).getByText('已取消').waitFor()
  await page.unroute('**'+token)
  assert(await cancel.isDisabled())
  assert.deepEqual(cancelled,new Set(queued.slice(0,3).map(item=>item.name)))
  const filter = main.getByPlaceholder('请输入文件名称')
  await filter.fill('不存在'+tag)
  await filter.press('Enter')
  await main.getByText('重置筛选',{exact:true}).click()
  await button('清空已完成').click()
  await confirmBox(page).getByText('取消',{exact:true}).click()
  await confirmBox(page).waitFor({state:'hidden'})
  await row(samples[0].name).waitFor()
  await button('清空已完成').click()
  await accept(page)
  await row(samples[0].name).waitFor({state:'hidden'})
  await page.reload()
  await row(queued[0].name).getByText('已取消').waitFor()
  for (const item of samples) assert.equal(await row(item.name).count(),0)
  assert(await button('清空已完成').isDisabled())
  console.log('排队并发、跨菜单、单个与批量取消、筛选、清空确认及持久化通过')

  await api(page,root+'sync',()=>page.goto(files))
  await main.getByText('正在读取文件目录',{exact:true}).waitFor({state:'hidden'})
  await main.locator('.table-filters[aria-busy="false"]').waitFor()
  const name = main.getByPlaceholder('请输入文件名称')
  await name.fill(tag)
  const result = await api(page,root+'list',()=>name.press('Enter'),{
    inspect:body=>assert.equal(body.fileName,tag)
  })
  assert.equal(result.total,samples.length,'重试不得重复上传')
  for (const item of samples) await row(item.name).locator('.el-checkbox').click()
  await button('移入回收站').first().click()
  await api(page,root+'list',()=>api(page,root+'trash',()=>accept(page)))
  await api(page,root+'list',()=>button('回收站').click())
  for (const item of samples) {
    await row(item.name).locator('.el-checkbox').click()
    await button('彻底删除').first().click()
    await api(page,root+'list',()=>api(page,root+'remove',()=>accept(page)))
  }
})

/** 运行在 PC 生产构建预览上。仅在独立浏览器中模拟版本号变化。 */
import assert from 'node:assert/strict'
import {action, api, hasRoute, Resource, run, tag} from './system/support.ts'

await run(async page => {
  const origin = new URL(page.url()).origin
  const prompt = page.locator('.version-prompt')
  const getToken = async () => (await page.context().cookies(origin)).find(c=>c.name==='Admin-Token')?.value
  const token = await getToken()
  assert.ok(token)
  const profile = origin+'/user/profile?from=verify'
  for (const resource of [true,false]) {
    const version = await api(page,'/system/version',()=>page.goto(profile))
    assert.ok(version.data.serverVersion)
    await page.locator('.profile-tabs').waitFor()
    const url = resource ? '**/version.json?*' : '**/system/version'
    const json = resource ? {version:'test-resource'} : {code:200,data:{serverVersion:'test-server'}}
    await page.route(url,route=>route.fulfill({json}),{times:1})
    await page.evaluate(()=>document.dispatchEvent(new Event('visibilitychange')))
    await prompt.getByText(resource?'更新资源':'强制更新',{exact:true}).waitFor()
    await page.keyboard.press('Escape')
    assert.ok(await prompt.isVisible())
    await api(page,'/getInfo',()=>prompt.getByRole('button',{name:'重新加载'}).click())
    await page.locator('.profile-tabs').waitFor()
    const current = new URL(page.url())
    assert.equal(current.pathname,'/user/profile')
    assert.equal(current.searchParams.get('from'),'verify')
    assert.ok(current.searchParams.has('_reload'))
    assert.ok(await getToken()===token)
    console.log(resource?'前端更新确认及会话保留通过':'后端版本更新确认及会话保留通过')
  }

  if (!hasRoute('/system/post')) return
  const post = new Resource(page, 'post')
  await post.open()
  await post.add()
  await post.fill({'岗位名称': tag, '岗位编码': tag})
  const started = Promise.withResolvers<void>()
  const resume = Promise.withResolvers<void>()
  // 在浏览器发起写入后暂缓放行，期间触发版本变更。提交仍由真实服务处理。
  await page.route('**/version.json?*', route => route.fulfill({json: {version: 'after-write'}}), {times: 1})
  let submissions = 0
  await page.route('**/system/post/add', async route => {
    submissions++
    started.resolve()
    await resume.promise
    await route.continue()
  })
  const adding = api(page, '/system/post/add', () => action(post.dialog, 'confirm').click())
  try {
    await Promise.race([started.promise, adding.then(() => assert.fail('未能暂缓写入回执'))])
    await Promise.all([
      page.waitForResponse(r => new URL(r.url()).pathname.endsWith('/version.json')),
      api(page, '/system/version', () => page.evaluate(() => window.dispatchEvent(new Event('online'))))
    ])
    await page.evaluate(() => new Promise<void>(resolve => requestAnimationFrame(() => requestAnimationFrame(() => resolve()))))
    assert(!await prompt.isVisible(), '提交未返回时不允许刷新')
  } finally {
    resume.resolve()
    await adding
  }
  await prompt.getByText('更新资源', {exact: true}).waitFor()
  await api(page, '/system/post/list', () => prompt.getByRole('button', {name: '重新加载'}).click())
  assert.equal((await post.search('岗位编码', tag)).length, 1)
  assert.equal(submissions, 1)
  await post.remove(tag)
  assert.ok(await getToken() === token)
  console.log('强制刷新等待在途写入、保留登录且只创建一条记录通过')
})

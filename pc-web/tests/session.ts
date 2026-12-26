/**
 * 用系统管理测试的隔离环境变量启动。在浏览器中验证令牌过期后的首次加载、操作中断和锁屏。
 * node --experimental-strip-types tests/session.ts
 */
import assert from 'node:assert/strict'
import {createRequire} from 'node:module'
import {api, accept, confirmBox, login as loginInTab} from './system/support.ts'

const {chromium} = createRequire(import.meta.url)('playwright-core') as typeof import('playwright-core')
const {RUOYI_WEB: base, RUOYI_USER: account, RUOYI_PASS: password} = process.env
const origin = new URL(base!).origin
const browser = await chromium.launch({channel: 'chrome'})
const context = await browser.newContext({locale: 'zh-CN', reducedMotion: 'reduce'})
const page = await context.newPage()
const errors: string[] = []
page.on('pageerror', e => errors.push(e.message))
page.setDefaultTimeout(45_000)

const avatar = page.locator('.avatar-wrapper')
const username = page.getByPlaceholder('账号', {exact: true})
const passwordInput = page.getByPlaceholder('密码', {exact: true})
const cookie = async (name: string) => (await context.cookies(origin)).find(item => item.name === name)
async function expectLogin() {
  await page.waitForURL(url => url.pathname === '/login')
  await username.waitFor()
  await page.getByPlaceholder('验证码', {exact: true}).waitFor({state: 'hidden'})
  assert.equal(await cookie('Admin-Token'), undefined)
  assert.equal((await cookie('test-preference'))?.value, 'keep')
}
async function login(enter = false) {
  await username.fill(account!)
  await passwordInput.fill(password!)
  await api(page, '/login', () => enter
    ? passwordInput.press('Enter')
    : page.getByRole('button', {name: /登\s*录/}).click())
  await avatar.waitFor()
  assert.ok((await cookie('Admin-Token'))?.value)
}
async function expire() {
  const token = (await cookie('Admin-Token'))!.value
  const root = new URL(apiBase)
  root.pathname = root.pathname.replace(/\/getInfo$/, '/logout')
  const response = await context.request.post(root.href, {headers: {Authorization: 'Bearer ' + token}, data: {}})
  assert.equal((await response.json()).code, 200)
}
async function verifyLogout(click: () => Promise<unknown>) {
  const token = (await cookie('Admin-Token'))!.value
  const [response] = await Promise.all([
    page.waitForResponse(r => r.request().method() === 'POST' && new URL(r.url()).pathname.endsWith('/logout')),
    click()
  ])
  assert.ok(response.ok())
  await expectLogin()
  // 页面已跳转，直接核实原令牌在服务端确实已失效。
  const check = await context.request.post(apiBase, {headers: {Authorization: 'Bearer ' + token}, data: {}})
  assert.equal((await check.json()).code, 401)
}
const locked = page.getByPlaceholder('请输入登录密码')
async function command(name: string) {
  await avatar.click()
  await page.locator('.el-dropdown-menu:visible').getByText(name, {exact: true}).click()
}
let apiBase = ''
let logoutCalls = 0
page.on('request', req => {
  const url = new URL(req.url())
  if (url.pathname.endsWith('/getInfo')) apiBase = url.href
  if (url.pathname.endsWith('/logout')) logoutCalls++
})

async function verifySessionSwitch() {
  const other = await context.newPage()
  const pending = Promise.withResolvers<void>()
  let previousCode: number | undefined
  try {
    // 旧窗口的首次请求已经发出，等新窗口登录成功后再交付旧响应。
    await context.addCookies([{name: 'Admin-Token', value: 'expired', url: origin}])
    await other.route('**/getInfo', async route => {
      const response = await route.fetch()
      previousCode = (await response.json()).code
      await pending.promise
      await route.fulfill({response})
    }, {times: 1})
    await Promise.all([other.waitForRequest('**/getInfo'), other.goto(origin + '/index')])
    await login()
    const fresh = (await cookie('Admin-Token'))!.value
    const response = other.waitForResponse('**/getInfo')
    pending.resolve()
    await response
    assert.equal(previousCode, 401)
    const otherAvatar = other.locator('.avatar-wrapper')
    await otherAvatar.or(other.getByPlaceholder('账号', {exact: true})).first().waitFor()
    assert.ok((await cookie('Admin-Token'))?.value === fresh, '迟到的 401 不应清除新令牌')
    await otherAvatar.waitFor()

    // 打开注销确认框以后，另一个窗口已结束原会话并再次登录。
    await command('退出登录')
    await expire()
    await context.clearCookies({name: 'Admin-Token'})
    await loginInTab(other)
    const replacement = (await cookie('Admin-Token'))!.value
    const before = logoutCalls
    await api(page, '/getInfo', () => accept(page))
    await avatar.waitFor()
    assert.equal(logoutCalls, before, '旧页面不能注销新会话')
    assert.ok((await cookie('Admin-Token'))?.value === replacement)
    await other.reload()
    await otherAvatar.waitFor()
    await expire()
    console.log('双窗口延迟 401 和旧窗口确认退出通过')
  } finally {
    pending.resolve()
    await other.close()
  }
}

try {
  await context.addCookies([{name: 'Admin-Token', value: 'expired', url: origin},
    {name: 'test-preference', value: 'keep', url: origin}])
  await api(page, '/captchaImage', () => page.goto(origin + '/index'))
  await expectLogin()
  assert.equal(logoutCalls, 0)
  await page.getByRole('button', {name: /登\s*录/}).click()
  await page.getByText('请输入您的账号').waitFor()
  for (const path of ['/getInfo', '/getRouters']) {
    await page.route('**' + path, route => route.fulfill({json: {code: 500, msg: '测试初始化失败'}}), {times: 1})
    await username.fill(account!)
    await passwordInput.fill(password!)
    await api(page, path, () => api(page, '/login', () => passwordInput.press('Enter')), {fail: true})
    await page.waitForFunction(() => !document.cookie.split(';').some(item => item.trim().startsWith('Admin-Token=')))
    await expectLogin()
    assert.equal(logoutCalls, 0)
    await api(page, '/captchaImage', () => page.reload())
    await expectLogin()
  }
  console.log('登录成功后用户信息或菜单失败，清理未完成会话、刷新和重试通过')
  await username.fill(account!)
  await passwordInput.fill(password!)
  await page.getByText('是', {exact: true}).click()
  let lockedForm = false
  await page.route('**/login', async route => {
    lockedForm = await username.isDisabled() && await passwordInput.isDisabled()
    await route.continue()
  }, {times: 1})
  await api(page, '/login', () => passwordInput.press('Enter'))
  assert(lockedForm, '等待登录时不能切换账号和密码')
  await avatar.waitFor()
  assert.equal((await cookie('rememberMe'))?.value, 'true')
  console.log('过期 Cookie、空表单、回车登录、记住密码通过')

  await expire()
  await api(page, '/captchaImage', () => page.goto(origin + '/user/profile?from=home&section=account'))
  await expectLogin()
  assert.equal(logoutCalls, 0)
  assert.equal(await username.inputValue(), account)
  assert.ok((await passwordInput.inputValue()) === password)
  await page.getByText('否', {exact: true}).click()
  await login()
  await page.locator('.profile-tabs').waitFor()
  assert.equal(await cookie('password'), undefined)
  assert.equal(new URL(page.url()).searchParams.get('section'), 'account')
  console.log('服务端注销、失效会话刷新、重新登录回原页面通过')

  await command('锁定屏幕')
  await locked.waitFor()
  await page.reload()
  await locked.waitFor()
  await page.getByLabel('解锁', {exact: true}).click()
  await page.getByText('请输入密码', {exact: true}).waitFor()
  await locked.fill('wrong-test-password')
  await api(page, '/unlockscreen', () => locked.press('Enter'), {fail: true})
  await page.locator('.error-msg').waitFor()
  await locked.fill(password!)
  await api(page, '/unlockscreen', () => locked.press('Enter'))
  await page.locator('.profile-tabs').waitFor()
  console.log('锁屏刷新、空密码、错误密码及正确解锁通过')

  await expire()
  await command('锁定屏幕')
  await locked.fill(password!)
  await api(page, '/unlockscreen', () => locked.press('Enter'), {fail: true})
  await confirmBox(page).waitFor()
  await accept(page)
  await expectLogin()
  assert.equal(logoutCalls, 0)
  await login()
  await command('锁定屏幕')
  await verifyLogout(() => page.getByText('退出重新登录').click())
  assert.equal(logoutCalls, 1)
  console.log('操作中失效、锁屏重新登录通过')

  await login()
  await command('退出登录')
  await confirmBox(page).getByText('取消').click()
  await avatar.waitFor()
  await command('退出登录')
  await verifyLogout(() => accept(page))
  assert.equal(logoutCalls, 2)
  console.log('确认及取消退出通过')

  await page.route('**/captchaImage', route=>route.abort('failed'), {times:1})
  await page.reload()
  const retry = page.getByRole('button',{name:'重新加载登录配置'})
  await retry.waitFor()
  await username.fill(account!)
  await api(page,'/captchaImage',()=>retry.click())
  assert.equal(await username.inputValue(),account)
  await login()
  await expire()
  await command('退出登录')
  await accept(page)
  await expectLogin()
  await login()
  await context.clearCookies({name:'Admin-Token'})
  await api(page,'/captchaImage',()=>command('个人中心'))
  await expectLogin()
  await login()
  await page.locator('.profile-tabs').waitFor()
  await command('锁定屏幕')
  await page.route('**/logout', route=>route.abort('failed'), {times:1})
  await page.getByText('退出重新登录').click()
  await expectLogin()
  await verifySessionSwitch()
  assert.deepEqual(errors, [])
  console.log('登录配置重试、过期退出、浏览器清除令牌和注销断网通过')
} finally {
  await browser.close()
}

import {chromium} from 'playwright-core'
import assert from 'node:assert/strict'
import {resolve} from 'node:path'

const browser = await chromium.launch({
  executablePath: process.env.CHROME_PATH,
  args: ['--no-sandbox', '--disable-gpu'],
})
try {
  const page = await browser.newPage({viewport: {width: 390, height: 238}, isMobile: true, hasTouch: true})
  page.setDefaultTimeout(3000)
  const errors = []
  page.on('pageerror', (error) => {
    console.error(error)
    errors.push(error.message)
  })
  await page.route('**/*', (r) => {
    const url = new URL(r.request().url())
    if (
      url.origin === 'https://keyboard.invalid' &&
      ['/index.html', '/main.js', '/keyboard.css'].includes(url.pathname)
    )
      return r.fulfill({path: resolve('app/build/keyboard' + url.pathname)})
    errors.push(url.href)
    return r.abort()
  })
  await page.goto('https://keyboard.invalid/index.html')
  await page.evaluate(() => {
    const pair = new MessageChannel()
    window.commands = []
    window.port = pair.port1
    window.port.onmessage = (e) => {
      if (e.data === 'ready') window.ready = true
      else window.commands.push(JSON.parse(e.data))
    }
    window.dispatchEvent(new MessageEvent('message', {data: 'reflex-keyboard', origin: 'null', ports: [pair.port2]}))
  })
  await page.waitForFunction(() => window.ready)
  const session = async (id, privateInput = false, active = true, theme = 'dark', scale = 'normal') => {
    await page.evaluate((state) => window.port.postMessage(JSON.stringify(state)), {
      id,
      active,
      privateInput,
      enter: 'Search',
      prefs: {
        scale,
        theme,
        delay: '350',
        rate: '60',
        hold: '400',
        slide: '18',
        privateMode: false,
        sound: false,
        motion: true,
        paste: true,
        preview: true,
        dynamic: true,
        haptics: true,
        repeat: true,
      },
    })
    await page.waitForFunction(
      ({active, privateInput, theme}) =>
        active
          ? document.querySelector('main')?.dataset.theme === theme &&
            document.querySelector('main')?.dataset.private === String(privateInput)
          : !document.querySelector('main'),
      {active, privateInput, theme},
    )
  }
  const key = (id) => page.locator('[data-key-id="' + id + '"]')
  const tap = async (...keys) => {
    for (const id of keys) await key(id).tap()
  }
  const take = async () => {
    await page.waitForTimeout(60)
    return page.evaluate(() =>
      window.commands
        .splice(0)
        .filter((x) => x.kind !== 'haptic')
        .map((x) => [x.kind, x.value ?? '', x.id]),
    )
  }
  const down = async (id) => {
    const {x, y, width, height} = await key(id).boundingBox()
    await page.mouse.move(x + width / 2, y + height / 2)
    await page.mouse.down()
    return [x + width / 2, y + height / 2]
  }
  const slide = async (id, dx, dy) => {
    const [x, y] = await down(id)
    await page.mouse.move(x + dx, y + dy, {steps: 3})
    await page.mouse.up()
  }
  const check = async (name) => {
    const boxes = await page
      .locator('.rkbd-key')
      .evaluateAll((keys) => keys.map((k) => k.getBoundingClientRect().toJSON()))
    assert.equal(boxes.length, 42)
    const {width, height} = page.viewportSize()
    if (process.env.SUPERCOMPUTER_OUTPUT_DIR)
      await page.screenshot({path: resolve(process.env.SUPERCOMPUTER_OUTPUT_DIR, name + '.png')})
    assert.equal(await page.locator('header').count(), 0)
    assert(boxes[0].y < 6)
    for (const b of boxes)
      assert(b.x >= 0 && b.y >= 0 && b.right <= width && b.bottom <= height && b.height >= 18, JSON.stringify(b))
  }
  await session(1)
  await check('keyboard')
  assert.equal(await key('4-3').innerText(), 'Search')
  await tap('3-0', '1-0', '1-0', '4-0', '3-3', '4-3')
  assert.deepEqual(await take(), [
    ['text', 'Q', 1],
    ['text', 'q', 1],
    ['edit', 'copy', 1],
    ['enter', '', 1],
  ])
  await slide('0-0', 19, -19)
  await slide('4-2', 32, 0)
  assert.deepEqual(await take(), [
    ['text', '!', 1],
    ['key', 'RIGHT', 1],
  ])
  await slide('4-0', 18, -18)
  await slide('4-2', -32, 0)
  assert.deepEqual(await take(), [['key', 'HOME', 1]])
  await slide('4-0', -16, 16)
  await slide('4-3', 16, 16)
  assert.deepEqual(await take(), [
    ['picker', '', 1],
    ['hide', '', 1],
  ])
  await down('3-8')
  await page.waitForTimeout(720)
  await page.mouse.up()
  const repeated = await take()
  assert(repeated.length > 1 && repeated.every((x) => x[0] === 'delete'))
  await slide('4-1', -16, 16)
  await page.getByText('Paste', {exact: true}).tap()
  assert.deepEqual(await take(), [['edit', 'paste', 1]])
  await slide('4-1', -16, 16)
  await page.getByText('Terminal mode', {exact: true}).tap()
  await page.getByText('Done').tap()
  await key('4-2').getByText('›_ Terminal').waitFor()
  await tap('4-0', '3-3')
  assert.deepEqual(await take(), [['text', '\x03', 1]])
  await down('1-0')
  await session(2, true)
  await page.mouse.up()
  assert.deepEqual(await take(), [])
  await key('4-2').getByText('Private').waitFor()
  await down('1-0')
  assert.equal(await page.locator('.rkbd-callout').count(), 0)
  await page.mouse.up()
  assert.deepEqual(await take(), [['text', 'q', 2]])
  await slide('4-1', -15, 15)
  await page.getByText('compact', {exact: true}).tap()
  assert.deepEqual(await take(), [['settings', '', 2]])
  await page.getByText('Done').tap()
  await page.setViewportSize({width: 360, height: 192})
  await session(3, false, true, 'light', 'compact')
  await check('compact')
  await slide('4-1', -15, 15)
  await page.getByText('Always private', {exact: false}).first().tap()
  await page.getByText('Paste button', {exact: false}).first().tap()
  await page.getByText('Done').tap()
  await slide('4-1', -15, 15)
  await page.getByText('Done').waitFor()
  assert.equal(await page.getByText('Terminal mode', {exact: true}).count(), 0)
  assert.equal(await page.getByText('Paste', {exact: true}).count(), 0)
  await page.getByText('Done').tap()
  await take()
  await page.setViewportSize({width: 780, height: 162})
  await check('landscape')
  await down('3-8')
  await session(4, false, false)
  await page.mouse.up()
  await take()
  await page.waitForTimeout(700)
  assert.deepEqual(await take(), [])
  assert.deepEqual(errors, [])
  console.log('Browser keyboard smoke passed')
} finally {
  await browser.close()
}

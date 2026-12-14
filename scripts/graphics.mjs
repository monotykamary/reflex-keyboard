// Produce Play artwork from the Android vector and a capture of the production web bundle.
import {readFile} from 'node:fs/promises'
import {resolve} from 'node:path'
import {pathToFileURL} from 'node:url'
import {chromium} from 'playwright-core'

const output = process.env.SUPERCOMPUTER_OUTPUT_DIR || 'store'
const browser = await chromium.launch({executablePath:process.env.CHROME_PATH,args:['--disable-gpu']})
try {
  const page=await browser.newPage({viewport:{width:1024,height:500}})
  await page.goto(pathToFileURL(resolve('store/feature.html')).href)
  await page.waitForFunction(()=>document.images[0].naturalWidth > 0)
  await page.screenshot({path:resolve(output,'feature.png')})
  const icon=await readFile('app/src/main/res/drawable/icon.xml','utf8')
  const paths=Array.from(icon.matchAll(/android:fillColor="([^"]+)" android:pathData="([^"]+)"/g),
    ([,color,d])=>'<path fill="'+color+'" d="'+d+'"/>')
  if(paths.length!==3)throw new Error('Check icon paths')
  await page.setViewportSize({width:512,height:512})
  await page.setContent('<body style="margin:0"><svg viewBox="0 0 108 108">'+paths.join('')+'</svg></body>')
  await page.screenshot({path:resolve(output,'icon.png')})
} finally {
  await browser.close()
}

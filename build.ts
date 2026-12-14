import {mkdir} from 'node:fs/promises'
const dir = 'app/build/keyboard'
await mkdir(dir, {recursive: true})
const result = await Bun.build({
  entrypoints: ['src/main.tsx'],
  outdir: dir,
  target: 'browser',
  format: 'iife',
  minify: true,
  define: {'process.env.NODE_ENV': '"production"'},
})
if (!result.success) throw new AggregateError(result.logs, 'Keyboard bundle failed')
await Promise.all(['index.html', 'keyboard.css'].map((name) => Bun.write(dir + '/' + name, Bun.file('src/' + name))))

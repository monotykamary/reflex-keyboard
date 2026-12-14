import {test, expect} from 'bun:test'
import {actionFor} from '../src/actions'
import {LAYOUT, buildCharOutput, buildSpecialOutput, computeSlideTarget, type Mods} from '../src/keyboard/layout'

function send(output: string, mods: Mods = {}, terminal = false) {
  const glyph = {output, label: output}
  return actionFor(glyph, mods, buildCharOutput(glyph, mods), terminal)
}
test('every printable ASCII character is reachable', () => {
  const chars = new Set<string>()
  for (const {cells} of LAYOUT.rows)
    for (const cell of cells) {
      for (const glyph of [cell.type === 'char' ? cell.center : null, ...Object.values(cell.alternates ?? {})]) {
        if (!glyph || glyph.action) continue
        for (const mods of [{}, {shift: 'oneShot'}] as const) {
          const command = send(glyph.output, mods)
          if (command.kind === 'text') chars.add(command.value)
        }
      }
    }
  for (let code = 32; code <= 126; code++) expect(chars.has(String.fromCharCode(code))).toBe(true)
})
test('preserves Ctrl+I and Ctrl+H separately from Tab and deletion', () => {
  const mods = {control: 'locked'} as const
  for (const value of ['i', 'h']) expect(send(value, mods)).toMatchObject({kind: 'key', value, ctrl: true})
  expect(send('\t')).toMatchObject({kind: 'key', value: 'TAB'})
  expect(actionFor('backspace', {}, '\x7f')).toEqual({kind: 'delete'})
  expect(send('i', mods, true)).toEqual({kind: 'text', value: '\t'})
})
test('navigation and editing respect mode', () => {
  const fn = {function: 'oneShot'} as const
  expect(send('\x1b[D', fn)).toMatchObject({kind: 'key', value: 'HOME'})
  expect(send('\x1b[D', fn, true)).toEqual({kind: 'text', value: '\x1b[H'})
  expect(actionFor('backspace', fn, buildSpecialOutput('backspace', fn))).toMatchObject({kind: 'key', value: 'DELETE'})
  expect(send('z', {control: 'oneShot', shift: 'locked'})).toEqual({kind: 'edit', value: 'redo'})
  expect(send('c', {control: 'locked'}, true)).toEqual({kind: 'text', value: '\x03'})
})
test('corner swipes require direction and distance', () => {
  const options = LAYOUT.rows[0].cells[0].alternates
  expect(computeSlideTarget(5, -5, 12, options)).toBeNull()
  expect(computeSlideTarget(21, 0, 12, options)).toBeNull()
  expect(computeSlideTarget(21, -21, 12, options)?.glyph.output).toBe('!')
})

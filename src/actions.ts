import {isOn, type Mods, type Glyph} from './keyboard/layout'

export type Key =
  | {kind: 'text'; value: string}
  | {kind: 'key'; value: string; shift: boolean; ctrl: boolean; alt: boolean; meta: boolean}
  | {kind: 'edit'; value: 'selectAll' | 'cut' | 'copy' | 'paste' | 'undo' | 'redo'}
  | {kind: 'delete' | 'enter' | 'picker' | 'hide' | 'haptic'}

const arrows: Record<string, string> = {'\x1b[A': 'UP', '\x1b[B': 'DOWN', '\x1b[C': 'RIGHT', '\x1b[D': 'LEFT'}
const fn: Record<string, string> = {UP: 'PAGE_UP', DOWN: 'PAGE_DOWN', LEFT: 'HOME', RIGHT: 'END', BACKSPACE: 'DELETE'}
const edits: Record<string, 'selectAll' | 'cut' | 'copy' | 'paste' | 'undo'> = {
  a: 'selectAll',
  c: 'copy',
  v: 'paste',
  x: 'cut',
  z: 'undo',
}

// Preserve the physical gesture for Android. Terminal encoding alone loses
// distinctions like Ctrl+H vs Backspace and Ctrl+I vs Tab.
export function actionFor(key: Glyph | 'enter' | 'backspace', mods: Mods, encoded: string, terminal = false): Key {
  if (terminal) return {kind: 'text', value: encoded}
  const shift = isOn(mods.shift),
    ctrl = isOn(mods.control),
    alt = isOn(mods.alternate),
    meta = isOn(mods.command)
  const keyEvent = (value: string): Key => ({kind: 'key', value, shift, ctrl, alt, meta})
  const raw = typeof key === 'string' ? key : key.output
  const name =
    arrows[raw] ??
    (raw === '\x1b'
      ? 'ESCAPE'
      : raw === '\t'
        ? 'TAB'
        : raw === 'enter'
          ? 'ENTER'
          : raw === 'backspace'
            ? 'BACKSPACE'
            : '')
  if (isOn(mods.function) && fn[name]) return keyEvent(fn[name])
  if (!ctrl && !alt && !meta && !shift) {
    if (name === 'ENTER') return {kind: 'enter'}
    if (name === 'BACKSPACE') return {kind: 'delete'}
  }
  if (name) return keyEvent(name)
  if ((ctrl || meta) && !alt && edits[raw] && (!shift || raw === 'z'))
    return {kind: 'edit', value: shift ? 'redo' : edits[raw]}
  if (ctrl || meta || alt) return keyEvent(raw)
  return {kind: 'text', value: encoded}
}

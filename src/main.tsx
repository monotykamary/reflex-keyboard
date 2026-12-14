import {useLayoutEffect, useRef, useState} from 'react'
import {createRoot} from 'react-dom/client'
import {create, type Scale} from './keyboard/controller'
import {actionFor, type Key} from './actions'

type Preferences = {
  scale: Scale
  theme: 'auto' | 'light' | 'dark'
  preview: boolean
  repeat: boolean
  haptics: boolean
  dynamic: boolean
  sound: boolean
  paste: boolean
  motion: boolean
  privateMode: boolean
  delay: string
  rate: string
  slide: string
  hold: string
}
type Session = {id: number; active: boolean; privateInput: boolean; enter: string; prefs: Preferences}
type Command = Key | {kind: 'settings'; prefs: Preferences}
type Send = (command: Command) => void
function Keys({
  state,
  send,
  settings,
  terminal,
}: {
  state: Session
  send: Send
  settings: () => void
  terminal: boolean
}) {
  const host = useRef<HTMLDivElement>(null)
  useLayoutEffect(() => {
    if (!host.current) return
    const {prefs, privateInput} = state
    const keyboard = create(host.current, {
      onData: (key, mods, out) => send(actionFor(key, mods, out, terminal)),
      onSettings: settings,
      onDismiss: () => send({kind: 'hide'}),
      onPicker: () => send({kind: 'picker'}),
      privateInput,
      getDynamicZones: () => !privateInput && prefs.dynamic,
      getPreview: () => !privateInput && prefs.preview,
      getRepeat: () => prefs.repeat,
      getHaptics: () => prefs.haptics || (prefs.sound && !privateInput),
      delay: Number(prefs.delay),
      rate: Number(prefs.rate),
      slide: Number(prefs.slide),
      hold: Number(prefs.hold),
      onHaptic: () => send({kind: 'haptic'}),
    })
    keyboard.setScale(prefs.scale)
    const enter = host.current.querySelector('.primary .main')
    if (enter && !terminal && state.enter) {
      enter.textContent = state.enter
      enter.parentElement?.setAttribute('aria-label', state.enter)
    }
    return () => keyboard.destroy()
  }, [state, settings, send, terminal])
  return <div ref={host} />
}

function Options({
  prefs,
  update,
  close,
}: {
  prefs: Preferences
  update: (prefs: Preferences) => void
  close: () => void
}) {
  return (
    <section aria-label="Keyboard settings">
      <header>
        <strong>Reflex Keyboard</strong>
        <button onClick={close}>Done</button>
      </header>
      <div className="options">
        <div className="choice">
          Height{' '}
          {(['compact', 'normal', 'tall'] as const).map((scale) => (
            <button key={scale} aria-pressed={prefs.scale === scale} onClick={() => update({...prefs, scale})}>
              {scale}
            </button>
          ))}
        </div>
        <div className="choice">
          Theme{' '}
          {(['auto', 'light', 'dark'] as const).map((theme) => (
            <button key={theme} aria-pressed={prefs.theme === theme} onClick={() => update({...prefs, theme})}>
              {theme}
            </button>
          ))}
        </div>
        <div className="toggles">
          {(
            [
              ['preview', 'Key previews'],
              ['dynamic', 'Adaptive taps'],
              ['repeat', 'Hold to repeat'],
              ['haptics', 'Haptics'],
              ['sound', 'Key sounds'],
              ['paste', 'Paste button'],
              ['motion', 'Animations'],
              ['privateMode', 'Always private'],
            ] as const
          ).map(([name, label]) => (
            <button key={name} aria-pressed={prefs[name]} onClick={() => update({...prefs, [name]: !prefs[name]})}>
              {label} · {prefs[name] ? 'On' : 'Off'}
            </button>
          ))}
        </div>
        {(
          [
            ['delay', 'Repeat delay (ms)', ['350', '500', '700']],
            ['rate', 'Interval (ms)', ['40', '60', '100']],
            ['slide', 'Slide (dp)', ['12', '18', '25']],
            ['hold', 'Shift lock (ms)', ['400', '600', '800']],
          ] as const
        ).map(([name, label, values]) => (
          <div className="choice" key={name}>
            {label}
            {values.map((value) => (
              <button
                key={value}
                aria-pressed={prefs[name] === value}
                onClick={() => update({...prefs, [name]: value})}
              >
                {value}
              </button>
            ))}
          </div>
        ))}
        <p>
          Private mode turns off previews, adaptive taps, sounds and terminal mode. Restore defaults in the Android
          settings screen for Reflex Keyboard.
        </p>
      </div>
    </section>
  )
}

function Keyboard({initial, send}: {initial: Session; send: Send}) {
  const [state, setState] = useState({...initial, privateInput: initial.privateInput || initial.prefs.privateMode})
  const [settings, setSettings] = useState(false)
  const [terminal, setTerminal] = useState(false)
  const update = (prefs: Preferences) => {
    if (prefs.privateMode) setTerminal(false)
    setState({...state, prefs, privateInput: initial.privateInput || prefs.privateMode})
    send({kind: 'settings', prefs})
  }
  return (
    <main data-theme={state.prefs.theme} data-motion={state.prefs.motion}>
      {settings ? (
        <Options prefs={state.prefs} update={update} close={() => setSettings(false)} />
      ) : (
        <>
          <header>
            <button aria-label="Switch keyboard" onClick={() => send({kind: 'picker'})}>
              <svg
                width="23"
                height="23"
                viewBox="0 0 24 24"
                fill="none"
                stroke="currentColor"
                strokeWidth="1.7"
                aria-hidden="true"
              >
                <circle cx="12" cy="12" r="9" />
                <ellipse cx="12" cy="12" rx="4" ry="9" />
                <path d="M3 12h18" />
              </svg>
            </button>
            {state.privateInput ? (
              <strong>Private</strong>
            ) : (
              <button aria-label="Terminal mode" aria-pressed={terminal} onClick={() => setTerminal(!terminal)}>
                {terminal ? '›_ Terminal' : 'Aa Text'}
              </button>
            )}
            {state.prefs.paste && <button onClick={() => send({kind: 'edit', value: 'paste'})}>Paste</button>}
            <button onClick={() => setSettings(true)}>Settings</button>
            <button aria-label="Hide keyboard" onClick={() => send({kind: 'hide'})}>
              <svg
                width="23"
                height="23"
                viewBox="0 0 24 24"
                fill="none"
                stroke="currentColor"
                strokeWidth="2"
                aria-hidden="true"
              >
                <path d="m5 9 7 7 7-7" />
              </svg>
            </button>
          </header>
          <Keys state={state} terminal={terminal} send={send} settings={() => setSettings(true)} />
        </>
      )}
    </main>
  )
}

const root = createRoot(document.getElementById('root')!)
window.addEventListener(
  'message',
  (event) => {
    // Android's native sender has no source window and an opaque origin.
    const native = event.source === null && (event.origin === '' || event.origin === 'null')
    if (!native && (event.origin !== location.origin || event.source !== window)) return
    const port = event.ports[0]
    if (event.data !== 'reflex-keyboard' || !port) return
    port.onmessage = ({data}) => {
      const state: Session = JSON.parse(data)
      const send: Send = (command) => port.postMessage(JSON.stringify({...command, id: state.id}))
      root.render(state.active ? <Keyboard key={state.id} initial={state} send={send} /> : null)
    }
    port.postMessage('ready')
  },
  {once: true},
)

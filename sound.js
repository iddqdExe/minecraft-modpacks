// Each phrase draws from one voicing. Times are in seconds, pitches in MIDI.
const worlds = [
  { // Dawn
    chords: [[50, 57, 62, 64, 66], [47, 54, 57, 62, 66], [43, 50, 57, 59, 62]],
    wind: [[370, .13], [1140, .046]], attack: .09, tail: 4.8, overtone: 2, color: .16
  },
  { // Nether
    chords: [[38, 45, 50, 53], [39, 46, 50, 55], [41, 48, 53, 56]],
    wind: [[165, .24], [625, .073]], attack: .48, tail: 5.2, overtone: 3, color: .23
  },
  { // Aether
    chords: [[53, 60, 64, 67, 69], [48, 55, 62, 64, 67], [50, 57, 60, 65, 69]],
    wind: [[520, .075], [1480, .026]], attack: .15, tail: 6, overtone: 2.01, color: .21
  },
  { // End
    chords: [[40, 47, 54, 55, 59], [36, 43, 50, 54, 59], [43, 50, 57, 59, 62]],
    wind: [[225, .12], [770, .034]], attack: 1.45, tail: 8, overtone: 1.502, color: .28
  }
]

let engine
const random = (a, b) => a + Math.random() * (b - a)

function createEngine() {
  const ctx = new (window.AudioContext || window.webkitAudioContext)()
  function noise(seconds, decay) {
    const buffer = ctx.createBuffer(2, Math.floor(ctx.sampleRate * seconds), ctx.sampleRate)
    for (let channel = 0; channel < 2; channel++) {
      const data = buffer.getChannelData(channel)
      for (let i = 0; i < data.length; i++) {
        data[i] = random(-1, 1) * (decay ? (1 - i / data.length) ** 4 : 1)
      }
    }
    return buffer
  }
  return { ctx, air: noise(9, false), room: noise(3, true), layers: new Set(), request: 0 }
}

function soundscape(e, index) {
  const { ctx, layers } = e
  const world = worlds[index]
  const output = ctx.createGain()
  output.gain.value = 0
  output.connect(ctx.destination)
  const room = ctx.createConvolver()
  room.buffer = e.room
  const wet = ctx.createGain()
  wet.gain.value = index === 3 ? .75 : .46
  room.connect(wet).connect(output)

  const sources = new Set()
  function track(source) {
    sources.add(source)
    source.onended = () => {
      source.disconnect()
      sources.delete(source)
      if (sources.size) return
      output.disconnect()
      room.disconnect()
      layers.delete(fade)
      if (!layers.size && engine !== e && ctx.state !== 'closed') ctx.close()
    }
    return source
  }

  // Soften the upper edge of the wind, leaving space for the notes.
  const breeze = ctx.createBiquadFilter()
  breeze.type = 'lowpass'
  breeze.frequency.value = [1850, 1300, 2400, 1100][index]
  breeze.Q.value = -4
  breeze.connect(output)
  let embers
  for (const [frequency, level] of world.wind) {
    const air = track(ctx.createBufferSource())
    air.buffer = e.air
    air.loop = true
    const filter = ctx.createBiquadFilter()
    filter.type = 'bandpass'
    filter.frequency.value = frequency
    filter.Q.value = .85
    const wave = track(ctx.createOscillator())
    wave.frequency.value = random(.036, .094) * (index === 1 ? 2 : 1)
    const depth = ctx.createGain()
    depth.gain.value = frequency * .39
    wave.connect(depth).connect(filter.frequency)
    const volume = ctx.createGain()
    volume.gain.value = .62 * level * Math.sqrt(ctx.sampleRate / 48000)
    air.connect(filter).connect(volume).connect(breeze)
    if (index === 1) embers = volume.gain
    wave.start()
    air.start(0, random(0, e.air.duration))
  }

  function tone(time, hz, level, attack, tail, pan, bend = 1) {
    const osc = track(ctx.createOscillator())
    osc.frequency.setValueAtTime(hz, time)
    osc.frequency.exponentialRampToValueAtTime(hz * bend, time + attack + tail * .55)
    const envelope = ctx.createGain()
    const end = time + attack + tail
    envelope.gain.setValueAtTime(0, time)
    envelope.gain.linearRampToValueAtTime(level, time + attack)
    envelope.gain.exponentialRampToValueAtTime(.00001, end)
    const position = ctx.createStereoPanner()
    position.pan.value = pan
    osc.connect(envelope).connect(position)
    position.connect(output)
    position.connect(room)
    osc.start(time)
    osc.stop(end)
  }

  let chord = Math.floor(random(0, world.chords.length))
  let timer
  function phrase() {
    if (ctx.state !== 'running') {
      timer = setTimeout(phrase, 1000)
      return
    }
    const { chords, attack, tail, color, overtone } = world
    chord = (chord + (Math.random() < .5 ? 1 : 2)) % chords.length
    const notes = [...chords[chord]]
    let time = ctx.currentTime + random(.35, 1.1)
    const count = Math.floor(random(2, 4.4))
    for (let i = 0; i < count; i++) {
      const [midi] = notes.splice(Math.floor(random(0, notes.length)), 1)
      const hz = 440 * 2 ** ((midi - 69) / 12)
      const pan = random(-.54, .54)
      const level = random(.031, .051)
      tone(time, hz, level, attack, tail, pan, index === 3 ? .994 : 1)
      tone(time, hz * overtone, level * color, attack, tail * .53, -pan)
      time += random(.48, 1.65) + attack * .6
    }
    if (index === 0 && Math.random() < .32) {
      const side = random(-.75, .75)
      tone(time + 1, 660, .008, .073, .32, side, 1.29)
      tone(time + 1.29, 780, .006, .06, .38, side, .86)
    }
    if (embers) {
      // Small, uneven flares in the brighter noise band.
      const base = embers.value
      let spark = ctx.currentTime + random(.2, 1.8)
      while (spark < time + 3) {
        embers.setValueAtTime(base, spark)
        embers.linearRampToValueAtTime(base * random(1.3, 2.2), spark + .055)
        embers.exponentialRampToValueAtTime(base, spark + random(.18, .42))
        spark += random(.48, 2.3)
      }
    }
    timer = setTimeout(phrase, (time - ctx.currentTime + random(4, 9)) * 1000)
  }

  function fade(stopping) {
    clearTimeout(timer)
    const now = ctx.currentTime
    output.gain.setTargetAtTime(0, now, stopping ? .014 : .72)
    for (const source of sources) source.stop(now + (stopping ? .12 : 5.5))
  }
  layers.add(fade)
  output.gain.setTargetAtTime(1, ctx.currentTime, .85)
  phrase()
  return { index, fade }
}

export async function playWorld(index) {
  if (!Number.isInteger(index) || !worlds[index]) throw new RangeError('Invalid world index')
  const e = engine ??= createEngine()
  const request = ++e.request
  if (e.ctx.state !== 'running') {
    try {
      await e.ctx.resume()
    } catch (error) {
      if (engine !== e || request !== e.request) return
      stopWorld()
      throw error
    }
  }
  if (engine !== e || request !== e.request || e.current?.index === index) return
  e.current?.fade(false)
  e.current = soundscape(e, index)
}

export function stopWorld() {
  const e = engine
  if (!e) return
  engine = undefined
  for (const fade of e.layers) fade(true)
  if (!e.layers.size || e.ctx.state !== 'running') e.ctx.close()
}

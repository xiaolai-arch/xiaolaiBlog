// Lightweight Web Audio procedural micro-sound synthesizer (inspired by SuperCollider synthesis graphs).
// Disabled by default and lazily allocates AudioContext only after explicit user opt-in.

let ctx: AudioContext | null = null
let enabled = false
let lastCollisionAt = 0

function getContext(): AudioContext | null {
  if (!enabled || typeof window === 'undefined') return null
  try {
    if (!ctx) {
      const AudioCtor = window.AudioContext || (window as unknown as { webkitAudioContext?: typeof AudioContext }).webkitAudioContext
      if (!AudioCtor) return null
      ctx = new AudioCtor()
    }
    if (ctx.state === 'suspended') {
      void ctx.resume().catch(() => {})
    }
    return ctx
  } catch {
    return null
  }
}

export function isSynthAudioEnabled(): boolean {
  return enabled
}

export function setSynthAudioEnabled(next: boolean): void {
  enabled = next
  if (next) {
    getContext()
    playClick()
  }
}

export function playClick(): void {
  const audio = getContext()
  if (!audio) return
  try {
    const now = audio.currentTime
    const osc = audio.createOscillator()
    const gain = audio.createGain()
    osc.type = 'sine'
    osc.frequency.setValueAtTime(520, now)
    osc.frequency.exponentialRampToValueAtTime(190, now + 0.045)
    gain.gain.setValueAtTime(0.06, now)
    gain.gain.exponentialRampToValueAtTime(0.0001, now + 0.05)
    osc.connect(gain)
    gain.connect(audio.destination)
    osc.start(now)
    osc.stop(now + 0.055)
  } catch {
    // Ignore audio errors on restricted environments
  }
}

export function playCollision(intensity = 0.5): void {
  const audio = getContext()
  if (!audio) return
  const ms = performance.now()
  if (ms - lastCollisionAt < 45) return
  lastCollisionAt = ms
  const amp = Math.max(0.05, Math.min(1, intensity))
  try {
    const now = audio.currentTime
    const osc = audio.createOscillator()
    const gain = audio.createGain()
    // Pentatonic-ish frequency mapping for pleasant glassy taps
    const baseFreqs = [261.63, 293.66, 329.63, 392.0, 440.0, 523.25, 587.33]
    const pick = baseFreqs[Math.floor(amp * (baseFreqs.length - 1))]
    osc.type = 'triangle'
    osc.frequency.setValueAtTime(pick * (0.98 + Math.random() * 0.04), now)
    osc.frequency.exponentialRampToValueAtTime(pick * 0.72, now + 0.09)
    gain.gain.setValueAtTime(0.045 * amp, now)
    gain.gain.exponentialRampToValueAtTime(0.0001, now + 0.11)
    osc.connect(gain)
    gain.connect(audio.destination)
    osc.start(now)
    osc.stop(now + 0.12)
  } catch {
    // Ignore audio errors
  }
}

export function playChime(): void {
  const audio = getContext()
  if (!audio) return
  try {
    const now = audio.currentTime
    const freqs = [523.25, 659.25]
    freqs.forEach((f, idx) => {
      const osc = audio.createOscillator()
      const gain = audio.createGain()
      osc.type = 'sine'
      osc.frequency.setValueAtTime(f, now + idx * 0.045)
      gain.gain.setValueAtTime(0.0001, now + idx * 0.045)
      gain.gain.linearRampToValueAtTime(0.04, now + idx * 0.045 + 0.015)
      gain.gain.exponentialRampToValueAtTime(0.0001, now + idx * 0.045 + 0.28)
      osc.connect(gain)
      gain.connect(audio.destination)
      osc.start(now + idx * 0.045)
      osc.stop(now + idx * 0.045 + 0.3)
    })
  } catch {
    // Ignore audio errors
  }
}

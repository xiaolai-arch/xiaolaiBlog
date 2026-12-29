import Lenis from 'lenis'

export interface ScrollFrameState {
  scrollY: number
  progress: number
  velocity: number
  time: number
}

export type ScrollFrameCallback = (state: ScrollFrameState) => void

const subscribers = new Set<ScrollFrameCallback>()
let lenis: Lenis | null = null
let rafId = 0
let active = false
let paused = false
let reducedMotion = false
let lastScrollY = 0
let smoothedVelocity = 0
let fallbackScrollListener: (() => void) | null = null

function getDocProgress(scrollY: number) {
  const max = Math.max(1, document.documentElement.scrollHeight - window.innerHeight)
  return Math.max(0, Math.min(1, scrollY / max))
}

function clampVelocity(raw: number) {
  return Math.max(-1, Math.min(1, raw))
}

function notify(time: number) {
  const scrollY = lenis ? lenis.scroll : window.scrollY
  const rawVel = lenis ? lenis.velocity / 40 : (scrollY - lastScrollY) / 36
  lastScrollY = scrollY
  smoothedVelocity += (clampVelocity(rawVel) - smoothedVelocity) * 0.22
  if (Math.abs(smoothedVelocity) < 0.0005) smoothedVelocity = 0

  const progress = getDocProgress(scrollY)
  document.documentElement.style.setProperty('--scroll-velocity', smoothedVelocity.toFixed(4))

  const state: ScrollFrameState = {
    scrollY,
    progress,
    velocity: smoothedVelocity,
    time,
  }
  subscribers.forEach((cb) => cb(state))
}

function loop(time: number) {
  if (!active) return
  if (lenis && !paused) {
    lenis.raf(time)
  }
  notify(time)
  rafId = requestAnimationFrame(loop)
}

export function initSmoothScroll() {
  if (typeof window === 'undefined' || active) return
  active = true
  reducedMotion = window.matchMedia('(prefers-reduced-motion: reduce)').matches
  lastScrollY = window.scrollY

  if (!reducedMotion) {
    lenis = new Lenis({
      lerp: 0.085,
      wheelMultiplier: 0.92,
      smoothWheel: true,
      touchMultiplier: 1.5,
      syncTouch: false,
    })
  } else {
    fallbackScrollListener = () => notify(performance.now())
    window.addEventListener('scroll', fallbackScrollListener, { passive: true })
  }

  if (paused && lenis) {
    lenis.stop()
  }

  notify(performance.now())
  rafId = requestAnimationFrame(loop)
}

export function destroySmoothScroll() {
  active = false
  if (rafId) {
    cancelAnimationFrame(rafId)
    rafId = 0
  }
  if (fallbackScrollListener) {
    window.removeEventListener('scroll', fallbackScrollListener)
    fallbackScrollListener = null
  }
  if (lenis) {
    lenis.destroy()
    lenis = null
  }
  document.documentElement.style.removeProperty('--scroll-velocity')
}

export function pauseSmoothScroll() {
  paused = true
  lenis?.stop()
}

export function resumeSmoothScroll() {
  paused = false
  lenis?.start()
}

export function scrollToInstant(y = 0) {
  if (typeof window === 'undefined') return
  if (lenis) {
    lenis.scrollTo(y, { immediate: true, force: true })
  }
  window.scrollTo({ top: y, behavior: 'instant' as ScrollBehavior })
  lastScrollY = y
  smoothedVelocity = 0
  notify(performance.now())
}

export function scrollToTop(immediate = false) {
  if (typeof window === 'undefined') return
  if (immediate || !lenis) {
    if (immediate) {
      scrollToInstant(0)
    } else {
      window.scrollTo({ top: 0, behavior: 'smooth' })
    }
    return
  }
  lenis.scrollTo(0, { duration: 1.05 })
}

export function onScrollFrame(callback: ScrollFrameCallback): () => void {
  subscribers.add(callback)
  if (typeof window !== 'undefined') {
    callback({
      scrollY: lenis ? lenis.scroll : window.scrollY,
      progress: getDocProgress(lenis ? lenis.scroll : window.scrollY),
      velocity: smoothedVelocity,
      time: performance.now(),
    })
  }
  return () => {
    subscribers.delete(callback)
  }
}

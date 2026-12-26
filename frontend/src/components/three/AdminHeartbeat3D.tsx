import React, { useEffect, useMemo, useRef, useState } from 'react';
import * as THREE from 'three';
import { Activity, ShieldCheck, ShieldAlert, AlertTriangle, Volume2, VolumeX, Radio } from 'lucide-react';

export interface LiveFeedEvent {
  event_id?: string | number;
  event_type?: string;
  action?: string;
  severity?: string;
  source?: string;
  indicator?: string;
  detected_at?: string;
  timestamp?: string;
  [key: string]: unknown;
}

export interface LiveSummarySnapshot {
  blocked_total?: number;
  blocked_today?: number;
  warnings_today?: number;
  total_scans?: number;
  active_threat_indicators?: number;
  supported_languages_count?: number;
  updated_at?: string;
}

interface AdminHeartbeat3DProps {
  events: LiveFeedEvent[];
  summary?: LiveSummarySnapshot | null;
  lastUpdated?: string | null;
  isPolling?: boolean;
  onOpenFeed?: () => void;
}

type HeartState = 'calm' | 'elevated' | 'critical';

/**
 * Simulation Parameter Mapping (strictly real-data driven — zero fake vitals):
 * - eventsPerMin: real count of events within the trailing 5-minute window / 5.
 * - visualBpm: mapped from eventsPerMin -> calm baseline 58 BPM when 0 events,
 *   ramping linearly with activity up to cap 140 BPM. Labelled honestly as
 *   "Pulse <N> | <X> events/min" (NOT a medical measurement).
 * - heartState: CRITICAL event in window -> 'critical' (red/pink/orange);
 *   HIGH event or >= 3 events/min -> 'elevated' (amber/orange/gold);
 *   otherwise 'calm' (emerald/cyan/teal).
 * - ecgAmplitude: scaled by severity mix (calm 0.55, elevated 0.85, critical 1.25).
 * - particleSpeed: scales with eventsPerMin (calm slow drift -> faster active flow).
 */
function deriveVitals(events: LiveFeedEvent[]) {
  const now = Date.now();
  const windowMs = 5 * 60 * 1000;
  let recentCount = 0;
  let highCount = 0;
  let criticalCount = 0;

  for (const ev of events) {
    const rawTs = (ev.detected_at || ev.timestamp) as string | undefined;
    const ts = rawTs ? Date.parse(rawTs) : NaN;
    const inWindow = Number.isFinite(ts) ? now - ts <= windowMs && now - ts >= -60_000 : false;
    const sev = String(ev.severity || '').toUpperCase();
    if (inWindow) {
      recentCount += 1;
      if (sev === 'CRITICAL') criticalCount += 1;
      else if (sev === 'HIGH') highCount += 1;
    }
  }

  const eventsPerMin = Number((recentCount / 5).toFixed(1));
  const visualBpm = recentCount === 0
    ? 58
    : Math.min(140, Math.round(62 + eventsPerMin * 8 + criticalCount * 6 + highCount * 2));

  const state: HeartState =
    criticalCount > 0 ? 'critical' : highCount > 0 || eventsPerMin >= 2.5 ? 'elevated' : 'calm';

  const ecgAmplitude = state === 'critical' ? 1.28 : state === 'elevated' ? 0.88 : 0.55;
  const particleSpeed = state === 'critical' ? 1.8 : state === 'elevated' ? 1.25 : 0.65;

  return { recentCount, eventsPerMin, visualBpm, state, criticalCount, highCount, ecgAmplitude, particleSpeed };
}

/** Smooth lub-dub double-pulse waveform in [0, 1] for phase in [0, 1). */
function lubDub(phase: number): number {
  const p = ((phase % 1) + 1) % 1;
  const lub = Math.exp(-Math.pow((p - 0.14) / 0.048, 2));
  const dub = 0.68 * Math.exp(-Math.pow((p - 0.32) / 0.055, 2));
  return Math.min(1.15, lub + dub);
}

/** Realistic P-QRS-T ECG sample in [-0.45, 1.0]. */
function ecgSample(phase: number): number {
  const p = ((phase % 1) + 1) % 1;
  const pWave = 0.18 * Math.exp(-Math.pow((p - 0.16) / 0.04, 2));
  const qDip = -0.22 * Math.exp(-Math.pow((p - 0.27) / 0.015, 2));
  const rSpike = 1.0 * Math.exp(-Math.pow((p - 0.31) / 0.017, 2));
  const sDip = -0.35 * Math.exp(-Math.pow((p - 0.355) / 0.018, 2));
  const tWave = 0.28 * Math.exp(-Math.pow((p - 0.56) / 0.065, 2));
  return pWave + qDip + rSpike + sDip + tWave;
}

const STATE_PALETTE: Record<HeartState, { label: string; coreHex: number; ringHex: number; chip: string; text: string; Icon: typeof ShieldCheck }> = {
  calm: {
    label: 'SHIELDS CALM',
    coreHex: 0x10b981,
    ringHex: 0x00f0ff,
    chip: 'border-emerald-400/40 bg-emerald-500/15 text-emerald-200',
    text: 'text-emerald-300',
    Icon: ShieldCheck,
  },
  elevated: {
    label: 'ELEVATED ACTIVITY',
    coreHex: 0xf59e0b,
    ringHex: 0xfb923c,
    chip: 'border-amber-400/50 bg-amber-500/15 text-amber-200',
    text: 'text-amber-300',
    Icon: AlertTriangle,
  },
  critical: {
    label: 'CRITICAL INCIDENT',
    coreHex: 0xf43f5e,
    ringHex: 0xfb7185,
    chip: 'border-rose-400/60 bg-rose-500/20 text-rose-100',
    text: 'text-rose-300',
    Icon: ShieldAlert,
  },
};

export const AdminHeartbeat3D: React.FC<AdminHeartbeat3DProps> = ({
  events,
  summary,
  lastUpdated,
  isPolling = false,
  onOpenFeed,
}) => {
  const containerRef = useRef<HTMLDivElement | null>(null);
  const mountRef = useRef<HTMLDivElement | null>(null);
  const [webglError, setWebglError] = useState<string | null>(null);
  const [spikeBanner, setSpikeBanner] = useState<{ label: string; severity: string } | null>(null);
  const [soundEnabled, setSoundEnabled] = useState<boolean>(() => {
    try {
      return localStorage.getItem('cyber_raksha_heartbeat_sound') === '1';
    } catch {
      return false;
    }
  });
  const soundEnabledRef = useRef(soundEnabled);
  soundEnabledRef.current = soundEnabled;

  const vitals = useMemo(() => deriveVitals(events), [events]);
  const vitalsRef = useRef(vitals);
  vitalsRef.current = vitals;

  const seenIdsRef = useRef<Set<string>>(new Set());
  const pendingSpikeRef = useRef<{ intensity: number; color: number } | null>(null);
  const audioCtxRef = useRef<AudioContext | null>(null);

  // Trigger visible beat spike when genuinely new live event arrives
  useEffect(() => {
    if (!events || events.length === 0) return;
    let firstRun = seenIdsRef.current.size === 0;
    let newestNew: LiveFeedEvent | null = null;
    for (const ev of events) {
      const key = String(ev.event_id ?? `${ev.event_type}-${ev.detected_at ?? ev.timestamp}-${ev.indicator ?? ''}`);
      if (!seenIdsRef.current.has(key)) {
        seenIdsRef.current.add(key);
        if (!firstRun && !newestNew) newestNew = ev;
      }
    }
    if (newestNew) {
      const sev = String(newestNew.severity || 'INFO').toUpperCase();
      const action = String(newestNew.action || 'LOGGED').toUpperCase();
      const evType = String(newestNew.event_type || 'SECURITY_EVENT');
      const color = sev === 'CRITICAL' ? 0xf43f5e : action === 'BLOCKED' ? 0x10b981 : 0xf59e0b;
      pendingSpikeRef.current = { intensity: sev === 'CRITICAL' ? 1.5 : 1.0, color };
      setSpikeBanner({ label: `${evType} · ${action}`, severity: sev });
      const timer = setTimeout(() => setSpikeBanner(null), 4500);
      return () => clearTimeout(timer);
    }
  }, [events]);

  const toggleSound = () => {
    const next = !soundEnabled;
    setSoundEnabled(next);
    try {
      localStorage.setItem('cyber_raksha_heartbeat_sound', next ? '1' : '0');
    } catch {
      // ignore storage errors
    }
    if (next && typeof window !== 'undefined' && !audioCtxRef.current) {
      const AudioCtor = window.AudioContext || (window as unknown as { webkitAudioContext?: typeof AudioContext }).webkitAudioContext;
      if (AudioCtor) audioCtxRef.current = new AudioCtor();
    }
  };

  useEffect(() => {
    const mount = mountRef.current;
    const host = containerRef.current;
    if (!mount || !host) return;

    const reducedMotion =
      typeof window !== 'undefined' &&
      window.matchMedia?.('(prefers-reduced-motion: reduce)').matches;

    let renderer: THREE.WebGLRenderer;
    try {
      renderer = new THREE.WebGLRenderer({ antialias: true, alpha: true, powerPreference: 'low-power' });
    } catch {
      setWebglError('WebGL unavailable — live SVG heartbeat fallback active.');
      return;
    }

    const getSize = () => ({
      w: Math.max(260, mount.clientWidth || 540),
      h: Math.max(260, mount.clientHeight || 340),
    });
    const init = getSize();
    renderer.setPixelRatio(Math.min(window.devicePixelRatio || 1, 2));
    renderer.setSize(init.w, init.h);
    mount.innerHTML = '';
    mount.appendChild(renderer.domElement);

    const scene = new THREE.Scene();
    const camera = new THREE.PerspectiveCamera(42, init.w / init.h, 0.1, 100);
    camera.position.set(0, 0.35, 6.2);

    // Full-spectrum lighting (nebula magenta/violet/cyan/gold)
    const ambient = new THREE.AmbientLight(0xdbeafe, 0.6);
    const keyLight = new THREE.PointLight(0xff4d6d, 22, 26);
    keyLight.position.set(3.2, 3.0, 4.2);
    const rimCyan = new THREE.PointLight(0x00f0ff, 16, 26);
    rimCyan.position.set(-4.0, 1.5, 3.0);
    const rimViolet = new THREE.PointLight(0x8b5cf6, 14, 24);
    rimViolet.position.set(0, -3.2, 3.5);
    scene.add(ambient, keyLight, rimCyan, rimViolet);

    // 3D Heart-Shield Core (sculpted icosahedron + inner glow + wireframe shell)
    const coreGroup = new THREE.Group();
    const coreGeo = new THREE.IcosahedronGeometry(1.08, 2);
    const coreMat = new THREE.MeshPhysicalMaterial({
      color: 0xf43f5e,
      emissive: 0xff2d55,
      emissiveIntensity: 0.42,
      metalness: 0.45,
      roughness: 0.18,
      clearcoat: 0.85,
      transparent: true,
      opacity: 0.92,
    });
    const coreMesh = new THREE.Mesh(coreGeo, coreMat);
    coreGroup.add(coreMesh);

    const shellGeo = new THREE.IcosahedronGeometry(1.36, 1);
    const shellMat = new THREE.MeshBasicMaterial({
      color: 0x00f0ff,
      wireframe: true,
      transparent: true,
      opacity: 0.34,
    });
    const shellMesh = new THREE.Mesh(shellGeo, shellMat);
    coreGroup.add(shellMesh);

    // Inner heartbeat glow sphere
    const innerGeo = new THREE.SphereGeometry(0.62, 20, 20);
    const innerMat = new THREE.MeshBasicMaterial({ color: 0xffb703, transparent: true, opacity: 0.65 });
    const innerMesh = new THREE.Mesh(innerGeo, innerMat);
    coreGroup.add(innerMesh);

    scene.add(coreGroup);

    // Expanding shockwave ring per beat
    const waveGeo = new THREE.RingGeometry(1.42, 1.52, 64);
    const waveMat = new THREE.MeshBasicMaterial({
      color: 0x00f0ff,
      side: THREE.DoubleSide,
      transparent: true,
      opacity: 0.0,
    });
    const waveRing = new THREE.Mesh(waveGeo, waveMat);
    scene.add(waveRing);

    // Circular Rainbow-Spectrum ECG Ring (per-vertex HSL spectrum, zero per-frame alloc)
    const ecgSegments = 180;
    const ecgPositions = new Float32Array((ecgSegments + 1) * 3);
    const ecgColors = new Float32Array((ecgSegments + 1) * 3);
    const tmpColor = new THREE.Color();
    for (let i = 0; i <= ecgSegments; i++) {
      const hue = (i / ecgSegments) % 1;
      tmpColor.setHSL(hue, 0.92, 0.62);
      ecgColors[i * 3] = tmpColor.r;
      ecgColors[i * 3 + 1] = tmpColor.g;
      ecgColors[i * 3 + 2] = tmpColor.b;
    }
    const ecgGeo = new THREE.BufferGeometry();
    ecgGeo.setAttribute('position', new THREE.BufferAttribute(ecgPositions, 3));
    ecgGeo.setAttribute('color', new THREE.BufferAttribute(ecgColors, 3));
    const ecgMat = new THREE.LineBasicMaterial({ vertexColors: true, transparent: true, opacity: 0.92 });
    const ecgLine = new THREE.Line(ecgGeo, ecgMat);
    ecgLine.rotation.x = Math.PI * 0.18;
    scene.add(ecgLine);

    // Multi-colour orbital threat-flow particles (capped at 72 for battery/CPU budget)
    const particleCount = 72;
    const pPositions = new Float32Array(particleCount * 3);
    const pColors = new Float32Array(particleCount * 3);
    const pAngles = new Float32Array(particleCount);
    const pRadii = new Float32Array(particleCount);
    const spectrum = [0x00f0ff, 0x8b5cf6, 0xec4899, 0xfbbf24, 0x10b981, 0x38bdf8];
    for (let i = 0; i < particleCount; i++) {
      const ang = (i / particleCount) * Math.PI * 2;
      const rad = 2.0 + (i % 5) * 0.28;
      pAngles[i] = ang;
      pRadii[i] = rad;
      pPositions[i * 3] = Math.cos(ang) * rad;
      pPositions[i * 3 + 1] = ((i % 7) - 3) * 0.24;
      pPositions[i * 3 + 2] = Math.sin(ang) * rad;
      tmpColor.setHex(spectrum[i % spectrum.length]);
      pColors[i * 3] = tmpColor.r;
      pColors[i * 3 + 1] = tmpColor.g;
      pColors[i * 3 + 2] = tmpColor.b;
    }
    const pGeo = new THREE.BufferGeometry();
    pGeo.setAttribute('position', new THREE.BufferAttribute(pPositions, 3));
    pGeo.setAttribute('color', new THREE.BufferAttribute(pColors, 3));
    const pMat = new THREE.PointsMaterial({ size: 0.085, vertexColors: true, transparent: true, opacity: 0.85 });
    const particles = new THREE.Points(pGeo, pMat);
    scene.add(particles);

    // Smooth pointer parallax
    let targetRotX = 0;
    let targetRotY = 0;
    const onPointerMove = (e: MouseEvent) => {
      targetRotY = (e.clientX / window.innerWidth - 0.5) * 0.65;
      targetRotX = (e.clientY / window.innerHeight - 0.5) * 0.4;
    };
    const onResize = () => {
      const s = getSize();
      camera.aspect = s.w / s.h;
      camera.updateProjectionMatrix();
      renderer.setSize(s.w, s.h);
    };
    if (!reducedMotion) window.addEventListener('mousemove', onPointerMove, { passive: true });
    window.addEventListener('resize', onResize);

    // Pause when tab hidden or off-screen (battery/CPU budget)
    let isVisible = true;
    let isIntersecting = true;
    const onVis = () => { isVisible = !document.hidden; };
    document.addEventListener('visibilitychange', onVis);
    const io = new IntersectionObserver(
      (entries) => { isIntersecting = entries[0]?.isIntersecting ?? true; },
      { threshold: 0.05 }
    );
    io.observe(host);

    const playThump = () => {
      if (!soundEnabledRef.current || !audioCtxRef.current) return;
      try {
        const ctx = audioCtxRef.current;
        if (ctx.state === 'suspended') ctx.resume();
        const osc = ctx.createOscillator();
        const gain = ctx.createGain();
        osc.type = 'sine';
        osc.frequency.setValueAtTime(72, ctx.currentTime);
        osc.frequency.exponentialRampToValueAtTime(38, ctx.currentTime + 0.14);
        gain.gain.setValueAtTime(0.06, ctx.currentTime);
        gain.gain.exponentialRampToValueAtTime(0.001, ctx.currentTime + 0.16);
        osc.connect(gain);
        gain.connect(ctx.destination);
        osc.start();
        osc.stop(ctx.currentTime + 0.17);
      } catch {
        // ignore audio errors
      }
    };

    const targetCoreColor = new THREE.Color();
    const targetRingColor = new THREE.Color();
    let rafId = 0;
    let lastTime = performance.now();
    let beatPhase = 0;
    let lastBeatIdx = -1;
    let waveProgress = 1.0;

    const animate = (now: number) => {
      rafId = requestAnimationFrame(animate);
      if (!isVisible || !isIntersecting) {
        lastTime = now;
        return;
      }
      const dt = Math.min(0.05, (now - lastTime) / 1000);
      lastTime = now;

      const v = vitalsRef.current;
      const pal = STATE_PALETTE[v.state];
      targetCoreColor.setHex(pal.coreHex);
      targetRingColor.setHex(pal.ringHex);
      coreMat.color.lerp(targetCoreColor, 0.04);
      shellMat.color.lerp(targetRingColor, 0.04);

      if (pendingSpikeRef.current) {
        waveProgress = 0;
        waveMat.color.setHex(pendingSpikeRef.current.color);
        pendingSpikeRef.current = null;
      }

      if (!reducedMotion) {
        const beatsPerSec = v.visualBpm / 60;
        beatPhase += dt * beatsPerSec;
        const beatIdx = Math.floor(beatPhase);
        if (beatIdx !== lastBeatIdx) {
          lastBeatIdx = beatIdx;
          waveProgress = 0;
          playThump();
        }
        const pulse = lubDub(beatPhase);
        const s = 1.0 + pulse * (v.state === 'critical' ? 0.22 : v.state === 'elevated' ? 0.16 : 0.11);
        coreMesh.scale.set(s, s * 1.04, s);
        innerMesh.scale.setScalar(0.88 + pulse * 0.32);
        coreMat.emissiveIntensity = 0.34 + pulse * (v.state === 'critical' ? 0.85 : 0.45);
        shellMesh.rotation.y += dt * 0.28;
        shellMesh.rotation.x += dt * 0.14;

        // Expanding shockwave ring
        waveProgress = Math.min(1, waveProgress + dt * 1.25);
        waveRing.scale.setScalar(1.0 + waveProgress * 1.35);
        waveMat.opacity = (1 - waveProgress) * (v.state === 'critical' ? 0.65 : 0.38);

        // Smooth cursor parallax + idle drift
        coreGroup.rotation.y += (targetRotY + Math.sin(now * 0.0005) * 0.2 - coreGroup.rotation.y) * 0.05;
        coreGroup.rotation.x += (targetRotX - coreGroup.rotation.x) * 0.05;

        // Update orbital particles in place
        const pArr = pGeo.attributes.position.array as Float32Array;
        for (let i = 0; i < particleCount; i++) {
          pAngles[i] += dt * v.particleSpeed * (i % 2 === 0 ? 0.35 : -0.25);
          pArr[i * 3] = Math.cos(pAngles[i]) * pRadii[i];
          pArr[i * 3 + 2] = Math.sin(pAngles[i]) * pRadii[i];
        }
        pGeo.attributes.position.needsUpdate = true;
      }

      // Update circular rainbow ECG trace in place
      const eArr = ecgGeo.attributes.position.array as Float32Array;
      const baseR = 2.02;
      for (let i = 0; i <= ecgSegments; i++) {
        const theta = (i / ecgSegments) * Math.PI * 2;
        const ecg = ecgSample(theta / (Math.PI * 2) - beatPhase * 0.45) * v.ecgAmplitude * 0.36;
        const r = baseR + ecg;
        eArr[i * 3] = Math.cos(theta) * r;
        eArr[i * 3 + 1] = Math.sin(theta) * 0.35 + ecg * 0.55;
        eArr[i * 3 + 2] = Math.sin(theta) * r;
      }
      ecgGeo.attributes.position.needsUpdate = true;

      renderer.render(scene, camera);
    };
    rafId = requestAnimationFrame(animate);

    return () => {
      cancelAnimationFrame(rafId);
      window.removeEventListener('mousemove', onPointerMove);
      window.removeEventListener('resize', onResize);
      document.removeEventListener('visibilitychange', onVis);
      io.disconnect();
      coreGeo.dispose();
      coreMat.dispose();
      shellGeo.dispose();
      shellMat.dispose();
      innerGeo.dispose();
      innerMat.dispose();
      waveGeo.dispose();
      waveMat.dispose();
      ecgGeo.dispose();
      ecgMat.dispose();
      pGeo.dispose();
      pMat.dispose();
      renderer.dispose();
      audioCtxRef.current?.close().catch(() => {});
    };
  }, []);

  const pal = STATE_PALETTE[vitals.state];
  const StatusIcon = pal.Icon;

  return (
    <section
      ref={containerRef}
      data-testid="admin-heartbeat-hero"
      className="relative w-full rounded-3xl overflow-hidden border border-cyan-400/25 bg-[radial-gradient(circle_at_20%_15%,rgba(139,92,246,0.28),transparent_42%),radial-gradient(circle_at_82%_20%,rgba(0,240,255,0.22),transparent_40%),radial-gradient(circle_at_55%_90%,rgba(244,63,94,0.18),transparent_48%),linear-gradient(135deg,#070b1f_0%,#110c2e_48%,#071b26_100%)] p-5 sm:p-6 shadow-[0_0_60px_rgba(139,92,246,0.18)]"
    >
      {/* Top Status Strip */}
      <div className="flex flex-wrap items-center justify-between gap-3 mb-3 relative z-10">
        <div className="flex items-center gap-2.5">
          <span className={`inline-flex items-center gap-1.5 px-3 py-1 rounded-full border text-[11px] font-mono font-semibold ${pal.chip}`}>
            <StatusIcon className="w-3.5 h-3.5" />
            <span>{pal.label}</span>
          </span>
          <span className="inline-flex items-center gap-1.5 px-2.5 py-1 rounded-full border border-fuchsia-400/30 bg-fuchsia-500/10 text-fuchsia-200 text-[11px] font-mono">
            <Activity className="w-3.5 h-3.5" />
            <span>Pulse {vitals.visualBpm} | {vitals.eventsPerMin} events/min</span>
          </span>
        </div>

        <div className="flex items-center gap-2">
          <button
            type="button"
            onClick={toggleSound}
            title={soundEnabled ? 'Mute heartbeat audio' : 'Enable optional heartbeat audio'}
            className="inline-flex items-center gap-1.5 px-2.5 py-1 rounded-full border border-slate-600/50 bg-slate-900/60 hover:border-cyan-400/50 text-[11px] font-mono text-slate-200 cursor-pointer"
          >
            {soundEnabled ? <Volume2 className="w-3.5 h-3.5 text-cyan-300" /> : <VolumeX className="w-3.5 h-3.5 text-slate-400" />}
            <span>{soundEnabled ? 'Sound On' : 'Sound Off'}</span>
          </button>
          {onOpenFeed && (
            <button
              type="button"
              onClick={onOpenFeed}
              className="inline-flex items-center gap-1.5 px-3 py-1 rounded-full border border-cyan-400/40 bg-cyan-500/15 hover:bg-cyan-500/25 text-[11px] font-mono text-cyan-100 cursor-pointer"
            >
              <Radio className={`w-3.5 h-3.5 ${isPolling ? 'animate-pulse text-cyan-300' : ''}`} />
              <span>Live Feed</span>
            </button>
          )}
        </div>
      </div>

      {/* Main 3D Heartbeat Canvas + Glass Readouts */}
      <div className="grid grid-cols-1 lg:grid-cols-12 gap-5 items-center relative z-10">
        <div className="lg:col-span-7 relative h-[300px] sm:h-[340px]">
          <div ref={mountRef} className="w-full h-full" />
          {webglError && (
            <div className="absolute inset-0 flex flex-col items-center justify-center gap-3 rounded-2xl bg-slate-950/60 border border-cyan-400/20">
              <svg viewBox="0 0 220 70" className="w-48 h-16">
                <defs>
                  <linearGradient id="ecgSpectrum" x1="0" y1="0" x2="1" y2="0">
                    <stop offset="0%" stopColor="#00f0ff" />
                    <stop offset="33%" stopColor="#8b5cf6" />
                    <stop offset="66%" stopColor="#f43f5e" />
                    <stop offset="100%" stopColor="#fbbf24" />
                  </linearGradient>
                </defs>
                <polyline
                  fill="none"
                  stroke="url(#ecgSpectrum)"
                  strokeWidth="3"
                  points="0,40 45,40 60,28 72,46 84,10 96,60 110,40 135,40 150,26 168,40 220,40"
                />
              </svg>
              <span className="text-xs font-mono text-cyan-200 px-4 text-center">{webglError}</span>
            </div>
          )}
          {spikeBanner && (
            <div className="absolute top-3 left-1/2 -translate-x-1/2 px-3 py-1 rounded-full border border-amber-300/60 bg-slate-950/85 text-[11px] font-mono text-amber-200 shadow-lg">
              {spikeBanner.severity}: {spikeBanner.label}
            </div>
          )}
          <div className="absolute bottom-2 inset-x-3 flex flex-wrap justify-between text-[10px] font-mono text-slate-300/80 pointer-events-none">
            <span>{vitals.recentCount === 0 ? 'No live events — shields calm' : `${vitals.recentCount} event(s) in trailing 5 min`}</span>
            <span>{lastUpdated ? `Synced ${lastUpdated}` : 'Waiting for live feed…'}</span>
          </div>
        </div>

        {/* Right Glass Counters Panel */}
        <div className="lg:col-span-5 grid grid-cols-2 gap-3">
          <div className="rounded-2xl p-4 border border-emerald-400/25 bg-slate-950/50 backdrop-blur-md">
            <div className="text-[11px] font-mono text-emerald-300/80">Blocked Today</div>
            <div className="text-2xl sm:text-3xl font-extrabold text-emerald-300 mt-1">
              {summary?.blocked_today ?? 0}
            </div>
            <div className="text-[10px] font-mono text-slate-400 mt-1">Real DB count</div>
          </div>
          <div className="rounded-2xl p-4 border border-amber-400/25 bg-slate-950/50 backdrop-blur-md">
            <div className="text-[11px] font-mono text-amber-300/80">Warnings Today</div>
            <div className="text-2xl sm:text-3xl font-extrabold text-amber-300 mt-1">
              {summary?.warnings_today ?? 0}
            </div>
            <div className="text-[10px] font-mono text-slate-400 mt-1">Warn-only & alerts</div>
          </div>
          <div className="rounded-2xl p-4 border border-cyan-400/25 bg-slate-950/50 backdrop-blur-md">
            <div className="text-[11px] font-mono text-cyan-300/80">Total Scans</div>
            <div className="text-2xl sm:text-3xl font-extrabold text-cyan-300 mt-1">
              {summary?.total_scans ?? 0}
            </div>
            <div className="text-[10px] font-mono text-slate-400 mt-1">URL / SMS / Call</div>
          </div>
          <div className="rounded-2xl p-4 border border-violet-400/25 bg-slate-950/50 backdrop-blur-md">
            <div className="text-[11px] font-mono text-violet-300/80">Active Indicators</div>
            <div className="text-2xl sm:text-3xl font-extrabold text-violet-300 mt-1">
              {summary?.active_threat_indicators ?? 0}
            </div>
            <div className="text-[10px] font-mono text-slate-400 mt-1">Threat-intel feed</div>
          </div>
          <div className="col-span-2 rounded-2xl px-4 py-3 border border-fuchsia-400/20 bg-slate-950/45 backdrop-blur-md text-[11px] font-mono text-slate-300 flex items-center justify-between gap-2">
            <span>Visual pulse is mapped from real live-feed event rate (not medical telemetry).</span>
            <span className={`font-bold shrink-0 ${pal.text}`}>{vitals.visualBpm}</span>
          </div>
        </div>
      </div>
    </section>
  );
};

export default AdminHeartbeat3D;

import React, { useEffect, useRef, useState } from 'react';
import * as THREE from 'three';

interface HeroShield3DProps {
  accentHex?: number;
  ringHex?: number;
  compact?: boolean;
  label?: string;
}

/**
 * Performance-safe procedural Three.js 3D Shield with orbital DNS rings,
 * blueprint grid reflection plane, cursor parallax, scroll rotation,
 * prefers-reduced-motion fallback, and WebGL fallback.
 */
export const HeroShield3D: React.FC<HeroShield3DProps> = ({
  accentHex = 0x00f0ff,
  ringHex = 0x8b5cf6,
  compact = false,
  label = 'LIVE 3D SHIELD',
}) => {
  const mountRef = useRef<HTMLDivElement | null>(null);
  const [fallback, setFallback] = useState<string | null>(null);

  useEffect(() => {
    const container = mountRef.current;
    if (!container) return;

    const reducedMotion =
      typeof window !== 'undefined' &&
      window.matchMedia?.('(prefers-reduced-motion: reduce)').matches;

    let renderer: THREE.WebGLRenderer | null = null;
    try {
      renderer = new THREE.WebGLRenderer({ antialias: true, alpha: true, powerPreference: 'low-power' });
    } catch {
      setFallback('WebGL unavailable — showing static shield fallback.');
      return;
    }

    const width = container.clientWidth || 360;
    const height = container.clientHeight || (compact ? 220 : 340);
    renderer.setPixelRatio(Math.min(window.devicePixelRatio || 1, 2));
    renderer.setSize(width, height);
    container.innerHTML = '';
    container.appendChild(renderer.domElement);

    const scene = new THREE.Scene();
    const camera = new THREE.PerspectiveCamera(42, width / height, 0.1, 100);
    camera.position.set(0, 0.4, 6.2);

    // Lighting
    const ambient = new THREE.AmbientLight(0xffffff, 0.55);
    const key = new THREE.PointLight(accentHex, 18, 25);
    key.position.set(3.5, 3, 4);
    const rim = new THREE.PointLight(ringHex, 14, 25);
    rim.position.set(-4, -2, 3);
    scene.add(ambient, key, rim);

    // Extruded Shield geometry
    const shieldShape = new THREE.Shape();
    shieldShape.moveTo(0, 1.55);
    shieldShape.lineTo(1.15, 0.95);
    shieldShape.quadraticCurveTo(1.1, -0.35, 0, -1.55);
    shieldShape.quadraticCurveTo(-1.1, -0.35, -1.15, 0.95);
    shieldShape.closePath();

    const shieldGeo = new THREE.ExtrudeGeometry(shieldShape, {
      depth: 0.24,
      bevelEnabled: true,
      bevelThickness: 0.08,
      bevelSize: 0.06,
      bevelSegments: 3,
    });
    shieldGeo.center();

    const shieldGroup = new THREE.Group();
    const shieldMat = new THREE.MeshPhysicalMaterial({
      color: accentHex,
      metalness: 0.55,
      roughness: 0.18,
      transmission: 0.35,
      thickness: 0.6,
      emissive: accentHex,
      emissiveIntensity: 0.18,
      transparent: true,
      opacity: 0.88,
    });
    const shieldMesh = new THREE.Mesh(shieldGeo, shieldMat);
    shieldGroup.add(shieldMesh);

    // Blueprint wireframe overlay
    const wireGeo = new THREE.EdgesGeometry(shieldGeo);
    const wireMat = new THREE.LineBasicMaterial({ color: 0xe0f2fe, transparent: true, opacity: 0.55 });
    shieldGroup.add(new THREE.LineSegments(wireGeo, wireMat));

    // Dual orbital DNS rings
    const ring1 = new THREE.Mesh(
      new THREE.TorusGeometry(2.05, 0.025, 12, 96),
      new THREE.MeshBasicMaterial({ color: accentHex, transparent: true, opacity: 0.6 })
    );
    ring1.rotation.x = Math.PI * 0.42;

    const ring2 = new THREE.Mesh(
      new THREE.TorusGeometry(2.42, 0.018, 12, 96),
      new THREE.MeshBasicMaterial({ color: ringHex, transparent: true, opacity: 0.45 })
    );
    ring2.rotation.x = Math.PI * 0.58;
    ring2.rotation.y = Math.PI * 0.2;

    // Blueprint grid floor
    const grid = new THREE.GridHelper(10, 16, accentHex, 0x1e2e5c);
    grid.position.y = -2.2;
    (grid.material as THREE.Material).transparent = true;
    (grid.material as THREE.Material).opacity = 0.25;
    scene.add(grid);

    scene.add(shieldGroup, ring1, ring2);

    let targetX = 0;
    let targetY = 0;
    let scrollFactor = 0;

    const onPointerMove = (e: MouseEvent) => {
      targetX = (e.clientX / window.innerWidth - 0.5) * 0.7;
      targetY = (e.clientY / window.innerHeight - 0.5) * 0.45;
    };
    const onScroll = () => {
      scrollFactor = Math.min(window.scrollY / 600, 1);
    };
    const onResize = () => {
      if (!container || !renderer) return;
      const w = container.clientWidth || 360;
      const h = container.clientHeight || (compact ? 220 : 340);
      camera.aspect = w / h;
      camera.updateProjectionMatrix();
      renderer.setSize(w, h);
    };

    if (!reducedMotion) {
      window.addEventListener('mousemove', onPointerMove, { passive: true });
      window.addEventListener('scroll', onScroll, { passive: true });
    }
    window.addEventListener('resize', onResize);

    let rafId = 0;
    const clock = new THREE.Clock();
    const animate = () => {
      const t = clock.getElapsedTime();
      if (!reducedMotion) {
        shieldGroup.rotation.y += (targetX + Math.sin(t * 0.6) * 0.25 + scrollFactor * 0.8 - shieldGroup.rotation.y) * 0.06;
        shieldGroup.rotation.x += (targetY + Math.cos(t * 0.5) * 0.08 - shieldGroup.rotation.x) * 0.06;
        shieldGroup.position.y = Math.sin(t * 1.1) * 0.12;
        ring1.rotation.z = t * 0.35;
        ring2.rotation.z = -t * 0.24;
      }
      renderer?.render(scene, camera);
      if (!reducedMotion) {
        rafId = requestAnimationFrame(animate);
      }
    };
    animate();

    return () => {
      cancelAnimationFrame(rafId);
      window.removeEventListener('mousemove', onPointerMove);
      window.removeEventListener('scroll', onScroll);
      window.removeEventListener('resize', onResize);
      shieldGeo.dispose();
      wireGeo.dispose();
      shieldMat.dispose();
      wireMat.dispose();
      renderer?.dispose();
    };
  }, [accentHex, ringHex, compact]);

  return (
    <div className={`relative w-full ${compact ? 'h-[220px]' : 'h-[340px]'} rounded-2xl overflow-hidden border border-[#00F0FF]/25 bg-gradient-to-b from-[#0A1026]/90 to-[#140E2E]/90 backdrop-blur-md`}>
      <div ref={mountRef} className="w-full h-full" />
      {fallback && (
        <div className="absolute inset-0 flex items-center justify-center text-xs font-mono text-cyan-300 px-4 text-center">
          {fallback}
        </div>
      )}
      <div className="absolute bottom-2.5 left-3.5 right-3.5 flex items-center justify-between text-[10px] font-mono text-cyan-300/80 pointer-events-none">
        <span>{label}</span>
        <span>Three.js WebGL</span>
      </div>
    </div>
  );
};

export default HeroShield3D;

import React from 'react';
import { Shield } from 'lucide-react';

export const HolographicEarth: React.FC = () => {
  return (
    <div className="relative w-56 h-56 sm:w-64 sm:h-64 flex items-center justify-center select-none shrink-0">
      {/* Ambient Cyan & Violet Radial Glow */}
      <div className="absolute inset-2 rounded-full bg-gradient-to-tr from-cyan-500/20 via-blue-600/15 to-violet-600/25 blur-2xl animate-pulse" />

      {/* Outer Orbital Ring */}
      <svg
        viewBox="0 0 260 260"
        className="w-full h-full drop-shadow-[0_0_24px_rgba(0,240,255,0.3)]"
        aria-hidden="true"
      >
        <defs>
          <radialGradient id="earthCore" cx="45%" cy="40%" r="55%">
            <stop offset="0%" stopColor="#00F0FF" stopOpacity="0.35" />
            <stop offset="55%" stopColor="#1D4ED8" stopOpacity="0.22" />
            <stop offset="100%" stopColor="#050811" stopOpacity="0.9" />
          </radialGradient>
          <linearGradient id="ringGrad" x1="0%" y1="0%" x2="100%" y2="100%">
            <stop offset="0%" stopColor="#00F0FF" />
            <stop offset="50%" stopColor="#3B82F6" />
            <stop offset="100%" stopColor="#8B5CF6" />
          </linearGradient>
        </defs>

        {/* Outer Dashed Telemetry Ring */}
        <circle
          cx="130"
          cy="130"
          r="118"
          fill="none"
          stroke="url(#ringGrad)"
          strokeWidth="1.2"
          strokeDasharray="6 6"
          opacity="0.55"
          className="origin-center animate-[spin_32s_linear_infinite]"
        />

        {/* Secondary Ring */}
        <circle
          cx="130"
          cy="130"
          r="102"
          fill="none"
          stroke="#00F0FF"
          strokeWidth="0.8"
          strokeDasharray="24 10 4 10"
          opacity="0.4"
          className="origin-center animate-[spin_22s_linear_infinite_reverse]"
        />

        {/* Globe Sphere */}
        <circle cx="130" cy="130" r="82" fill="url(#earthCore)" stroke="#00F0FF" strokeOpacity="0.5" strokeWidth="1.4" />

        {/* Latitude Grid Arcs */}
        <ellipse cx="130" cy="130" rx="82" ry="26" fill="none" stroke="#00F0FF" strokeOpacity="0.22" strokeWidth="0.9" />
        <ellipse cx="130" cy="130" rx="82" ry="54" fill="none" stroke="#3B82F6" strokeOpacity="0.2" strokeWidth="0.8" />
        <line x1="48" y1="130" x2="212" y2="130" stroke="#00F0FF" strokeOpacity="0.28" strokeWidth="0.9" />

        {/* Longitude Grid Arcs */}
        <ellipse cx="130" cy="130" rx="28" ry="82" fill="none" stroke="#00F0FF" strokeOpacity="0.25" strokeWidth="0.9" />
        <ellipse cx="130" cy="130" rx="58" ry="82" fill="none" stroke="#8B5CF6" strokeOpacity="0.22" strokeWidth="0.8" />
        <line x1="130" y1="48" x2="130" y2="212" stroke="#00F0FF" strokeOpacity="0.28" strokeWidth="0.9" />

        {/* Diagonal Holographic Orbit */}
        <ellipse
          cx="130"
          cy="130"
          rx="114"
          ry="34"
          transform="rotate(-24 130 130)"
          fill="none"
          stroke="url(#ringGrad)"
          strokeWidth="1.3"
          opacity="0.65"
        />

        {/* Active Cyber Defense Nodes */}
        <circle cx="152" cy="108" r="3.5" fill="#00F0FF" />
        <circle cx="152" cy="108" r="8" fill="#00F0FF" opacity="0.25" className="animate-ping" />
        <circle cx="104" cy="122" r="2.8" fill="#8B5CF6" />
        <circle cx="144" cy="154" r="2.8" fill="#3B82F6" />
        <circle cx="116" cy="96" r="2.2" fill="#10B981" />
        <circle cx="170" cy="138" r="2.5" fill="#00F0FF" />

        {/* Node Interconnects */}
        <path
          d="M104 122 Q130 92 152 108 T170 138"
          fill="none"
          stroke="#00F0FF"
          strokeOpacity="0.55"
          strokeWidth="1.1"
          strokeDasharray="3 3"
        />
      </svg>

      {/* Center Holographic Shield Emblem */}
      <div className="absolute inset-0 flex items-center justify-center pointer-events-none">
        <div className="w-16 h-16 rounded-2xl bg-[#050811]/85 border border-cyan-400/50 backdrop-blur-md flex items-center justify-center shadow-[0_0_25px_rgba(0,240,255,0.35)]">
          <Shield className="w-8 h-8 text-cyan-300 drop-shadow-[0_0_8px_rgba(0,240,255,0.8)]" />
        </div>
      </div>
    </div>
  );
};

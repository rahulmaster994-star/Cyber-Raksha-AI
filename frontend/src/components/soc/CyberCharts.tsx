import React, { useState } from 'react';

export interface GrowthPoint {
  date: string;
  label: string;
  registrations: number;
  total_users?: number;
  threats?: number;
}

interface LineChartProps {
  data: GrowthPoint[];
  valueKey: 'registrations' | 'total_users' | 'threats';
  accentColor?: string;
  emptyText?: string;
  height?: number;
}

export const CyberLineChart: React.FC<LineChartProps> = ({
  data,
  valueKey,
  accentColor = '#00F0FF',
  emptyText = 'No activity recorded in this window.',
  height = 180,
}) => {
  const [hoveredIdx, setHoveredIdx] = useState<number | null>(null);

  if (!data || data.length === 0) {
    return (
      <div className="flex items-center justify-center h-44 text-xs font-mono text-slate-500">
        {emptyText}
      </div>
    );
  }

  const width = 560;
  const padX = 28;
  const padY = 20;
  const plotW = width - padX * 2;
  const plotH = height - padY * 2;

  const values = data.map((d) => Number(d[valueKey] ?? 0));
  const maxVal = Math.max(...values, 1);

  const coords = data.map((d, i) => {
    const val = Number(d[valueKey] ?? 0);
    const x = padX + (data.length === 1 ? plotW / 2 : (i / (data.length - 1)) * plotW);
    const y = padY + plotH - (val / maxVal) * plotH;
    return { x, y, val, label: d.label, date: d.date };
  });

  const linePath = coords.map((p, i) => `${i === 0 ? 'M' : 'L'} ${p.x.toFixed(1)} ${p.y.toFixed(1)}`).join(' ');
  const areaPath = `${linePath} L ${coords[coords.length - 1].x.toFixed(1)} ${(padY + plotH).toFixed(1)} L ${coords[0].x.toFixed(1)} ${(padY + plotH).toFixed(1)} Z`;

  return (
    <div className="relative w-full">
      <svg viewBox={`0 0 ${width} ${height}`} className="w-full h-44 overflow-visible">
        <defs>
          <linearGradient id={`area-${valueKey}`} x1="0" y1="0" x2="0" y2="1">
            <stop offset="0%" stopColor={accentColor} stopOpacity="0.35" />
            <stop offset="100%" stopColor={accentColor} stopOpacity="0.01" />
          </linearGradient>
        </defs>

        {/* Horizontal Grid Lines */}
        {[0, 0.25, 0.5, 0.75, 1].map((t) => {
          const gy = padY + plotH * (1 - t);
          return (
            <g key={t}>
              <line
                x1={padX}
                y1={gy}
                x2={width - padX}
                y2={gy}
                stroke="#1E293B"
                strokeDasharray="3 3"
                strokeWidth="1"
              />
              <text
                x={padX - 6}
                y={gy + 3}
                textAnchor="end"
                className="fill-slate-500 text-[9px] font-mono"
              >
                {Math.round(maxVal * t)}
              </text>
            </g>
          );
        })}

        {/* Area & Glowing Line */}
        <path d={areaPath} fill={`url(#area-${valueKey})`} />
        <path
          d={linePath}
          fill="none"
          stroke={accentColor}
          strokeWidth="2.4"
          strokeLinecap="round"
          strokeLinejoin="round"
          style={{ filter: `drop-shadow(0 0 6px ${accentColor}88)` }}
        />

        {/* Points & Interactive Hit Targets */}
        {coords.map((p, idx) => (
          <g key={p.date} onMouseEnter={() => setHoveredIdx(idx)} onMouseLeave={() => setHoveredIdx(null)}>
            <circle
              cx={p.x}
              cy={p.y}
              r={hoveredIdx === idx ? 5 : 3}
              fill={accentColor}
              stroke="#050811"
              strokeWidth="1.5"
              className="transition-all cursor-pointer"
            />
            <circle cx={p.x} cy={p.y} r={14} fill="transparent" className="cursor-pointer" />
            {(idx === 0 || idx === coords.length - 1 || idx % Math.ceil(coords.length / 5) === 0) && (
              <text
                x={p.x}
                y={height - 2}
                textAnchor="middle"
                className="fill-slate-500 text-[9px] font-mono"
              >
                {p.label}
              </text>
            )}
          </g>
        ))}
      </svg>

      {hoveredIdx !== null && coords[hoveredIdx] && (
        <div className="mt-1 flex items-center justify-between px-3 py-1.5 rounded-lg bg-slate-950/90 border border-cyan-500/30 text-[11px] font-mono text-cyan-200">
          <span>{coords[hoveredIdx].date}</span>
          <span className="font-bold">{coords[hoveredIdx].val}</span>
        </div>
      )}
    </div>
  );
};

interface DonutSegment {
  label: string;
  value: number;
  color: string;
}

export const CyberDonutChart: React.FC<{ segments: DonutSegment[]; centerLabel?: string }> = ({
  segments,
  centerLabel = 'TOTAL',
}) => {
  const total = segments.reduce((acc, s) => acc + s.value, 0);
  const radius = 48;
  const circumference = 2 * Math.PI * radius;

  let offset = 0;

  return (
    <div className="flex flex-col sm:flex-row items-center gap-6">
      <div className="relative w-36 h-36 shrink-0 flex items-center justify-center">
        <svg viewBox="0 0 120 120" className="w-full h-full -rotate-90">
          <circle cx="60" cy="60" r={radius} fill="none" stroke="#0F172A" strokeWidth="14" />
          {total > 0 &&
            segments.map((seg) => {
              const frac = seg.value / total;
              const dash = frac * circumference;
              const currentOffset = offset;
              offset += dash;
              return (
                <circle
                  key={seg.label}
                  cx="60"
                  cy="60"
                  r={radius}
                  fill="none"
                  stroke={seg.color}
                  strokeWidth="14"
                  strokeDasharray={`${dash} ${circumference - dash}`}
                  strokeDashoffset={-currentOffset}
                  strokeLinecap="butt"
                />
              );
            })}
        </svg>
        <div className="absolute inset-0 flex flex-col items-center justify-center pointer-events-none">
          <span className="text-xl font-bold font-mono text-white">{total}</span>
          <span className="text-[9px] font-mono text-slate-400 tracking-wider">{centerLabel}</span>
        </div>
      </div>

      <div className="flex-1 w-full space-y-2 font-mono text-xs">
        {segments.map((seg) => (
          <div key={seg.label} className="flex items-center justify-between gap-2">
            <div className="flex items-center gap-2">
              <span className="w-2.5 h-2.5 rounded-full" style={{ backgroundColor: seg.color }} />
              <span className="text-slate-300">{seg.label}</span>
            </div>
            <span className="font-bold text-white">{seg.value}</span>
          </div>
        ))}
      </div>
    </div>
  );
};

export const CyberBarChart: React.FC<{ items: { label: string; value: number; color?: string }[] }> = ({ items }) => {
  if (!items || items.length === 0) {
    return (
      <div className="py-6 text-center text-xs font-mono text-slate-500">
        No category distribution recorded yet.
      </div>
    );
  }
  const max = Math.max(...items.map((i) => i.value), 1);

  return (
    <div className="space-y-3 font-mono text-xs">
      {items.map((item) => {
        const pct = Math.max(4, Math.round((item.value / max) * 100));
        return (
          <div key={item.label} className="space-y-1">
            <div className="flex justify-between text-[11px]">
              <span className="text-slate-300 truncate max-w-[70%]">{item.label}</span>
              <span className="text-cyan-300 font-bold">{item.value}</span>
            </div>
            <div className="w-full h-2 rounded-full bg-slate-900 overflow-hidden border border-slate-800">
              <div
                className="h-full rounded-full transition-all duration-500"
                style={{
                  width: `${pct}%`,
                  background: item.color || 'linear-gradient(90deg, #00F0FF 0%, #8B5CF6 100%)',
                }}
              />
            </div>
          </div>
        );
      })}
    </div>
  );
};

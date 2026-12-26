import React, { useEffect, useState } from 'react';
import { ShieldCheck, AlertTriangle, Globe, Activity } from 'lucide-react';

interface PublicLiveSummary {
  blocked_total: number;
  blocked_today: number;
  warnings_today: number;
  total_scans: number;
  active_threat_indicators: number;
  supported_languages_count: number;
  feature_modules: { id: string; name: string; phase: string; status: string }[];
  anonymised: boolean;
  updated_at: string;
}

const API_BASE =
  import.meta.env.VITE_API_BASE_URL || 'https://cyberraksha-backend.onrender.com';

/**
 * Public anonymised aggregate counters & synced Phase A-C + Addendum + 24 Languages showcase.
 * Displays aggregate counts ONLY — never exposes personal data, messages, or device IDs.
 */
export const FeatureSyncStrip: React.FC = () => {
  const [summary, setSummary] = useState<PublicLiveSummary | null>(null);
  const [loading, setLoading] = useState<boolean>(true);

  useEffect(() => {
    let active = true;
    const load = async () => {
      try {
        const res = await fetch(`${API_BASE}/api/v1/public/live-summary`);
        if (res.ok && active) {
          const data = (await res.json()) as PublicLiveSummary;
          setSummary(data);
        }
      } catch {
        // Leave last known real value (never fabricate mock numbers)
      } finally {
        if (active) setLoading(false);
      }
    };
    load();
    const timer = setInterval(load, 15000);
    return () => {
      active = false;
      clearInterval(timer);
    };
  }, []);

  const stats = [
    {
      label: 'Blocked Today',
      value: loading ? '…' : summary ? summary.blocked_today : '0',
      caption: summary && summary.blocked_today === 0
        ? 'No threats blocked yet today — shields active'
        : 'Anonymised aggregate',
      icon: ShieldCheck,
      color: 'text-emerald-400',
    },
    {
      label: 'Warnings Today',
      value: loading ? '…' : summary ? summary.warnings_today : '0',
      caption: summary && summary.warnings_today === 0
        ? 'No warnings raised yet today — monitoring'
        : 'Anonymised aggregate',
      icon: AlertTriangle,
      color: 'text-amber-400',
    },
    {
      label: 'Total Scans',
      value: loading ? '…' : summary ? summary.total_scans : '0',
      caption: summary && summary.total_scans === 0
        ? 'Ready for live threat scans'
        : 'Anonymised aggregate',
      icon: Activity,
      color: 'text-cyan-400',
    },
    {
      label: 'Indian Languages',
      value: summary ? summary.supported_languages_count : 24,
      caption: 'English + Hinglish + 22 scheduled',
      icon: Globe,
      color: 'text-violet-400',
    },
  ];

  return (
    <section className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 mt-14 space-y-6">
      <div className="grid grid-cols-2 lg:grid-cols-4 gap-4">
        {stats.map((item) => {
          const Icon = item.icon;
          return (
            <div
              key={item.label}
              className={`rounded-xl p-4 border border-slate-700/60 bg-slate-900/70 backdrop-blur-md shadow-lg ${loading ? 'animate-pulse' : ''}`}
            >
              <div className="flex items-center justify-between">
                <span className="text-xs font-mono text-slate-400">{item.label}</span>
                <Icon className={`w-4 h-4 ${item.color}`} />
              </div>
              <div className={`text-2xl font-extrabold mt-2 ${item.color}`}>{item.value}</div>
              <div className="text-[10px] font-mono text-slate-400 mt-1">{item.caption}</div>
            </div>
          );
        })}
      </div>

      {summary?.feature_modules && summary.feature_modules.length > 0 && (
        <div className="flex flex-wrap gap-2">
          {summary.feature_modules.map((m) => (
            <span
              key={m.id}
              className="px-3 py-1 rounded-full text-[11px] font-mono border border-cyan-500/30 bg-cyan-500/10 text-cyan-200"
            >
              {m.name} · {m.phase}
            </span>
          ))}
        </div>
      )}
    </section>
  );
};

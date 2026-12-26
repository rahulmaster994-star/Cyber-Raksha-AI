import React, { useEffect, useState } from 'react';
import { Radio, ShieldAlert } from 'lucide-react';

interface LiveFeedEvent {
  id: number;
  event_type: string;
  severity: string;
  action_taken: 'BLOCKED' | 'WARNED' | 'ALLOWED';
  source_component: string;
  timestamp: string | null;
}

interface LiveSocFeedCardProps {
  apiBase?: string;
  externalEvents?: LiveFeedEvent[];
  externalStatus?: 'LIVE' | 'AUTH_REQUIRED' | 'OFFLINE';
}

/**
 * Authenticated SOC real-time feed polling /api/v1/admin/live-feed every 10s.
 * Supports shared externalEvents/externalStatus to avoid double-polling when paired with AdminHeartbeat3D.
 */
export const LiveSocFeedCard: React.FC<LiveSocFeedCardProps> = ({
  apiBase = import.meta.env.VITE_API_BASE_URL || 'https://cyberraksha-backend.onrender.com',
  externalEvents,
  externalStatus,
}) => {
  const [events, setEvents] = useState<LiveFeedEvent[]>(externalEvents ?? []);
  const [status, setStatus] = useState<'LIVE' | 'AUTH_REQUIRED' | 'OFFLINE'>(externalStatus ?? 'LIVE');

  useEffect(() => {
    if (externalEvents !== undefined) {
      setEvents(externalEvents);
      if (externalStatus) setStatus(externalStatus);
      return;
    }
    let active = true;
    const load = async () => {
      const token =
        sessionStorage.getItem('cyber_raksha_admin_key') ||
        localStorage.getItem('cyber_raksha_admin_key') ||
        sessionStorage.getItem('cyber_raksha_admin_token') ||
        localStorage.getItem('cyber_raksha_admin_token') ||
        '';
      if (!token) {
        if (active) setStatus('AUTH_REQUIRED');
        return;
      }
      try {
        const res = await fetch(`${apiBase}/api/v1/admin/live-feed?limit=12`, {
          headers: {
            'X-Admin-Key': token,
            Authorization: `Bearer ${token}`,
          },
        });
        if (!active) return;
        if (res.status === 401 || res.status === 403) {
          setStatus('AUTH_REQUIRED');
          return;
        }
        if (res.ok) {
          const data = await res.json();
          setEvents(Array.isArray(data.events) ? data.events : []);
          setStatus('LIVE');
        } else {
          setStatus('OFFLINE');
        }
      } catch {
        if (active) setStatus('OFFLINE');
      }
    };
    load();
    const timer = setInterval(load, 10000);
    return () => {
      active = false;
      clearInterval(timer);
    };
  }, [apiBase, externalEvents, externalStatus]);

  return (
    <div className="rounded-2xl border border-cyan-500/30 bg-[#0A1328]/80 backdrop-blur-md p-4 space-y-3">
      <div className="flex items-center justify-between">
        <div className="flex items-center gap-2">
          <Radio className={`w-4 h-4 ${status === 'LIVE' ? 'text-emerald-400 animate-pulse' : 'text-amber-400'}`} />
          <h3 className="text-sm font-bold text-white tracking-wide">Live Detected / Blocked SOC Feed</h3>
        </div>
        <span className="text-[10px] font-mono px-2 py-0.5 rounded-full border border-slate-700 text-cyan-300">
          {status}
        </span>
      </div>

      {events.length === 0 ? (
        <div className="text-xs font-mono text-slate-400 py-3 flex items-center gap-2">
          <ShieldAlert className="w-4 h-4 text-slate-500" />
          <span>
            {status === 'AUTH_REQUIRED'
              ? 'Sign in as admin to view authenticated live threat events.'
              : 'No live events recorded yet.'}
          </span>
        </div>
      ) : (
        <div className="divide-y divide-slate-800/80 max-h-60 overflow-y-auto">
          {events.map((ev) => (
            <div key={ev.id} className="py-2 flex items-center justify-between text-xs font-mono gap-3">
              <div className="min-w-0">
                <div className="text-slate-200 truncate">{ev.event_type}</div>
                <div className="text-[10px] text-slate-500 truncate">
                  {ev.source_component} · {ev.timestamp ? new Date(ev.timestamp).toLocaleTimeString() : ''}
                </div>
              </div>
              <span
                className={`shrink-0 px-2 py-0.5 rounded text-[10px] font-bold ${
                  ev.action_taken === 'BLOCKED'
                    ? 'bg-rose-500/20 text-rose-300 border border-rose-500/40'
                    : ev.action_taken === 'WARNED'
                    ? 'bg-amber-500/20 text-amber-300 border border-amber-500/40'
                    : 'bg-emerald-500/20 text-emerald-300 border border-emerald-500/40'
                }`}
              >
                {ev.action_taken} · {ev.severity}
              </span>
            </div>
          ))}
        </div>
      )}
    </div>
  );
};

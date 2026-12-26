import React, { Suspense, lazy, useEffect, useState } from 'react';
import { LiveSocFeedCard } from './LiveSocFeedCard';
import type { LiveFeedEvent as HeartEvent, LiveSummarySnapshot } from '../three/AdminHeartbeat3D';

const AdminHeartbeat3D = lazy(() => import('../three/AdminHeartbeat3D'));

interface SharedFeedEvent {
  id: number;
  event_type: string;
  severity: string;
  action_taken: 'BLOCKED' | 'WARNED' | 'ALLOWED';
  source_component: string;
  timestamp: string | null;
}

interface AdminHeartbeatHeroProps {
  apiBase?: string;
  onOpenFeed?: () => void;
}

/**
 * First-viewport Admin SOC Heartbeat Hero.
 * Shares ONE 10s polling loop between the 3D Heartbeat simulation and LiveSocFeedCard
 * (zero double-polling, zero new endpoints, zero new PII exposure).
 */
export const AdminHeartbeatHero: React.FC<AdminHeartbeatHeroProps> = ({
  apiBase = import.meta.env.VITE_API_BASE_URL || 'https://cyberraksha-backend.onrender.com',
  onOpenFeed,
}) => {
  const [events, setEvents] = useState<SharedFeedEvent[]>([]);
  const [status, setStatus] = useState<'LIVE' | 'AUTH_REQUIRED' | 'OFFLINE'>('LIVE');
  const [summary, setSummary] = useState<LiveSummarySnapshot | null>(null);
  const [lastUpdated, setLastUpdated] = useState<string | null>(null);
  const [isPolling, setIsPolling] = useState<boolean>(false);

  useEffect(() => {
    let active = true;
    const poll = async () => {
      if (active) setIsPolling(true);
      const token =
        sessionStorage.getItem('cyber_raksha_admin_key') ||
        localStorage.getItem('cyber_raksha_admin_key') ||
        sessionStorage.getItem('cyber_raksha_admin_token') ||
        localStorage.getItem('cyber_raksha_admin_token') ||
        '';

      // 1. Public anonymised aggregate counters (safe even before key settles)
      try {
        const sRes = await fetch(`${apiBase}/api/v1/public/live-summary`);
        if (sRes.ok && active) {
          setSummary((await sRes.json()) as LiveSummarySnapshot);
        }
      } catch {
        // leave last real snapshot
      }

      // 2. Authenticated admin live-feed events
      if (!token) {
        if (active) {
          setStatus('AUTH_REQUIRED');
          setIsPolling(false);
        }
        return;
      }
      try {
        const res = await fetch(`${apiBase}/api/v1/admin/live-feed?limit=25`, {
          headers: {
            'X-Admin-Key': token,
            Authorization: `Bearer ${token}`,
          },
        });
        if (!active) return;
        if (res.status === 401 || res.status === 403) {
          setStatus('AUTH_REQUIRED');
        } else if (res.ok) {
          const data = await res.json();
          setEvents(Array.isArray(data.events) ? data.events : []);
          setStatus('LIVE');
          setLastUpdated(new Date().toLocaleTimeString());
        } else {
          setStatus('OFFLINE');
        }
      } catch {
        if (active) setStatus('OFFLINE');
      } finally {
        if (active) setIsPolling(false);
      }
    };

    poll();
    const timer = setInterval(poll, 10000);
    return () => {
      active = false;
      clearInterval(timer);
    };
  }, [apiBase]);

  const heartEvents: HeartEvent[] = events.map((ev) => ({
    event_id: ev.id,
    event_type: ev.event_type,
    severity: ev.severity,
    action: ev.action_taken,
    source: ev.source_component,
    timestamp: ev.timestamp ?? undefined,
  }));

  return (
    <div className="space-y-5">
      <Suspense
        fallback={
          <div className="w-full h-[380px] rounded-3xl border border-cyan-400/20 bg-gradient-to-br from-[#070b1f] via-[#110c2e] to-[#071b26] flex items-center justify-center text-xs font-mono text-cyan-200 animate-pulse">
            Initializing Live 3D SOC Heartbeat…
          </div>
        }
      >
        <AdminHeartbeat3D
          events={heartEvents}
          summary={summary}
          lastUpdated={lastUpdated}
          isPolling={isPolling}
          onOpenFeed={onOpenFeed}
        />
      </Suspense>
      <LiveSocFeedCard externalEvents={events} externalStatus={status} />
    </div>
  );
};

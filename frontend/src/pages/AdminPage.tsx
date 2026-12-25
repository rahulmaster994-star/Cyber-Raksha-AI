import React, { useState, useEffect, useCallback, useRef, Suspense, lazy } from 'react';
import { LiveSocFeedCard } from '../components/soc/LiveSocFeedCard';
const HeroShield3D = lazy(() => import('../components/three/HeroShield3D'));
import {
  Shield,
  ShieldAlert,
  Activity,
  Database,
  Lock,
  Unlock,
  CheckCircle,
  AlertTriangle,
  RefreshCw,
  X,
  Search,
  Smartphone,
  Radio,
  Play,
  Pause,
  Trash2,
  Plus,
  Download,
  Terminal,
  Bell,
  UserCheck,
  MessageSquareWarning,
  PhoneCall,
  Globe,
  MessageCircle,
  FileWarning,
  Package,
  BarChart3,
  HeartPulse,
  Settings,
  LogOut,
  Menu,
  Eye,
  Send,
  ChevronRight,
  Users,
  Zap,
} from 'lucide-react';
import { apiService } from '../services/api';
import { HolographicEarth } from '../components/soc/HolographicEarth';
import { CyberLineChart, CyberDonutChart, CyberBarChart } from '../components/soc/CyberCharts';

type AdminTab =
  | 'dashboard'
  | 'users'
  | 'devices'
  | 'threat_intel'
  | 'sms_protection'
  | 'call_protection'
  | 'browser_protection'
  | 'whatsapp_protection'
  | 'complaints'
  | 'notifications'
  | 'apk_releases'
  | 'analytics'
  | 'system_health'
  | 'incidents'
  | 'audit_logs'
  | 'settings';

interface AdminPageProps {
  onNavigateToPublic?: (tab?: string) => void;
}

const SIDEBAR_ITEMS: { id: AdminTab; label: string; icon: React.ComponentType<{ className?: string }> }[] = [
  { id: 'dashboard', label: 'Dashboard', icon: Activity },
  { id: 'users', label: 'Users', icon: Users },
  { id: 'devices', label: 'Devices', icon: Smartphone },
  { id: 'threat_intel', label: 'Threat Intelligence', icon: Terminal },
  { id: 'sms_protection', label: 'SMS Protection', icon: MessageSquareWarning },
  { id: 'call_protection', label: 'Call Protection', icon: PhoneCall },
  { id: 'browser_protection', label: 'Website & Phishing', icon: Globe },
  { id: 'whatsapp_protection', label: 'WhatsApp Protection', icon: MessageCircle },
  { id: 'complaints', label: 'Complaints', icon: FileWarning },
  { id: 'notifications', label: 'Notifications', icon: Bell },
  { id: 'apk_releases', label: 'APK Releases', icon: Package },
  { id: 'analytics', label: 'Analytics', icon: BarChart3 },
  { id: 'system_health', label: 'System Health', icon: HeartPulse },
  { id: 'incidents', label: 'Incident Management', icon: ShieldAlert },
  { id: 'audit_logs', label: 'Audit Logs', icon: Database },
  { id: 'settings', label: 'Settings', icon: Settings },
];

const SEVERITY_BADGE: Record<string, string> = {
  CRITICAL: 'bg-rose-500/20 text-rose-300 border-rose-500/40',
  HIGH: 'bg-orange-500/20 text-orange-300 border-orange-500/40',
  MEDIUM: 'bg-amber-500/20 text-amber-300 border-amber-500/40',
  LOW: 'bg-cyan-500/20 text-cyan-300 border-cyan-500/40',
  INFO: 'bg-slate-700/40 text-slate-300 border-slate-600/40',
  SAFE: 'bg-emerald-500/20 text-emerald-300 border-emerald-500/40',
};

export const AdminPage: React.FC<AdminPageProps> = () => {
  const [adminKey, setAdminKey] = useState<string>(() => sessionStorage.getItem('cyber_raksha_admin_key') || '');
  const [adminIdentity, setAdminIdentity] = useState<string>('Super Admin');
  const [inputKey, setInputKey] = useState<string>('');
  const [inputUsername, setInputUsername] = useState<string>('admin');
  const [inputPassword, setInputPassword] = useState<string>('');
  const [loginMode, setLoginMode] = useState<'key' | 'credentials'>('key');
  const [isAuthenticated, setIsAuthenticated] = useState<boolean>(false);
  const [authError, setAuthError] = useState<string | null>(null);
  const [loading, setLoading] = useState<boolean>(false);
  const [backendOnline, setBackendOnline] = useState<boolean>(true);
  const [sidebarOpen, setSidebarOpen] = useState<boolean>(false);

  const [activeTab, setActiveTab] = useState<AdminTab>('dashboard');
  const [toastMessage, setToastMessage] = useState<string | null>(null);

  // Global Search
  const [globalQuery, setGlobalQuery] = useState<string>('');
  const [globalResults, setGlobalResults] = useState<any | null>(null);
  const [searchingGlobal, setSearchingGlobal] = useState<boolean>(false);

  // Overview
  const [overview, setOverview] = useState<any>(null);
  const [growthMode, setGrowthMode] = useState<'registrations' | 'total_users'>('registrations');

  // Users
  const [users, setUsers] = useState<any[]>([]);
  const [usersTotal, setUsersTotal] = useState<number>(0);
  const [userSearch, setUserSearch] = useState<string>('');
  const [userStatusFilter, setUserStatusFilter] = useState<string>('');
  const [userSortBy, setUserSortBy] = useState<string>('created_at');
  const [userPage, setUserPage] = useState<number>(1);
  const [selectedUserDetail, setSelectedUserDetail] = useState<any | null>(null);

  // Devices
  const [devices, setDevices] = useState<any[]>([]);
  const [devicesTotal, setDevicesTotal] = useState<number>(0);
  const [deviceSearch, setDeviceSearch] = useState<string>('');
  const [deviceStatusFilter, setDeviceStatusFilter] = useState<string>('');
  const [selectedDeviceActivity, setSelectedDeviceActivity] = useState<{ deviceId: string; deviceName?: string; events: any[] } | null>(null);

  // Threat Intel
  const [threatIndicators, setThreatIndicators] = useState<any[]>([]);
  const [feedHealth, setFeedHealth] = useState<any>(null);
  const [showAddIndicator, setShowAddIndicator] = useState<boolean>(false);
  const [newIndicatorForm, setNewIndicatorForm] = useState({
    indicator_type: 'URL',
    indicator_value: '',
    threat_type: 'PHISHING',
    confidence: 0.95,
  });

  // Protection Modules
  const [smsData, setSmsData] = useState<any>(null);
  const [callsData, setCallsData] = useState<any>(null);
  const [browserData, setBrowserData] = useState<any>(null);
  const [browserSearch, setBrowserSearch] = useState<string>('');
  const [browserSeverity, setBrowserSeverity] = useState<string>('');
  const [whatsappData, setWhatsappData] = useState<any>(null);

  // Complaints
  const [complaints, setComplaints] = useState<any[]>([]);
  const [complaintsTotal, setComplaintsTotal] = useState<number>(0);
  const [complaintSearch, setComplaintSearch] = useState<string>('');
  const [complaintStatusFilter, setComplaintStatusFilter] = useState<string>('');
  const [selectedComplaint, setSelectedComplaint] = useState<any | null>(null);
  const [complaintUpdateForm, setComplaintUpdateForm] = useState({
    status: 'UNDER_REVIEW',
    assigned_admin: '',
    official_notes: '',
    resolution_details: '',
  });

  // Notifications & Alerts
  const [notificationsList, setNotificationsList] = useState<any[]>([]);
  const [alerts, setAlerts] = useState<any[]>([]);
  const [notifForm, setNotifForm] = useState({
    title: '',
    message: '',
    severity: 'INFO',
    category: 'ANNOUNCEMENT',
    target_device_id: '',
    recommended_action: '',
  });

  // APK Releases
  const [apkReleases, setApkReleases] = useState<any[]>([]);
  const [showCreateApk, setShowCreateApk] = useState<boolean>(false);
  const [apkForm, setApkForm] = useState({
    version_name: '',
    version_code: 1,
    release_notes: '',
    download_url: '',
    sha256_checksum: '',
    file_size_mb: 18.5,
    status: 'ACTIVE',
    is_mandatory_update: false,
  });

  // Analytics
  const [analyticsDays, setAnalyticsDays] = useState<number>(14);
  const [analyticsData, setAnalyticsData] = useState<any>(null);

  // System Health & AI Models
  const [healthSubTab, setHealthSubTab] = useState<'health' | 'models' | 'diagnostics'>('health');
  const [diagnostics, setDiagnostics] = useState<any>(null);
  const [modelsData, setModelsData] = useState<any>(null);

  // Incidents, Security Events & Live SOC Feed
  const [incidentSubTab, setIncidentSubTab] = useState<'incidents' | 'events' | 'live_feed'>('incidents');
  const [incidents, setIncidents] = useState<any[]>([]);
  const [incidentStatusFilter] = useState<string>('');
  const [showCreateIncident, setShowCreateIncident] = useState<boolean>(false);
  const [newIncidentForm, setNewIncidentForm] = useState({
    title: '',
    category: 'PHISHING',
    severity: 'HIGH',
    summary: '',
    target_or_indicator: '',
  });
  const [events, setEvents] = useState<any[]>([]);
  const [eventSeverityFilter] = useState<string>('');
  const [selectedEventDetail, setSelectedEventDetail] = useState<any | null>(null);
  const [liveStreamEvents, setLiveStreamEvents] = useState<any[]>([]);
  const [streamConnected, setStreamConnected] = useState<boolean>(false);
  const [isStreamPaused, setIsStreamPaused] = useState<boolean>(false);
  const streamUnsubRef = useRef<(() => void) | null>(null);

  // Audit Logs
  const [auditLogs, setAuditLogs] = useState<any[]>([]);

  // Settings
  const [settingsData, setSettingsData] = useState<Record<string, string>>({});
  const [featureFlags, setFeatureFlags] = useState<Record<string, boolean>>({});
  const [passwordForm, setPasswordForm] = useState({ current_password: '', new_password: '' });

  const showToast = (msg: string) => {
    setToastMessage(msg);
    setTimeout(() => setToastMessage(null), 4000);
  };

  const loadTabData = useCallback(async (tab: AdminTab, key: string) => {
    if (!key) return;
    try {
      if (tab === 'dashboard') {
        const [ovRes, alertRes] = await Promise.all([
          apiService.getAdminOverview(key),
          apiService.getAdminAlerts(key),
        ]);
        setBackendOnline(ovRes.isOnline);
        if (ovRes.data) setOverview(ovRes.data);
        if (alertRes.data?.alerts) setAlerts(alertRes.data.alerts);
      } else if (tab === 'users') {
        const res = await apiService.getAdminUsers(key, {
          search: userSearch || undefined,
          is_active: userStatusFilter === '' ? undefined : userStatusFilter === 'active',
          sort_by: userSortBy,
          page: userPage,
          limit: 20,
        });
        if (res.data) {
          setUsers(res.data.users || []);
          setUsersTotal(res.data.total || 0);
        }
      } else if (tab === 'devices') {
        const res = await apiService.getAdminDevices(key, {
          search: deviceSearch || undefined,
          status: deviceStatusFilter || undefined,
          limit: 50,
        });
        if (res.data) {
          setDevices(res.data.devices || []);
          setDevicesTotal(res.data.total || 0);
        }
      } else if (tab === 'threat_intel') {
        const res = await apiService.getAdminThreatIntelligence(key, { limit: 100 });
        if (res.data) {
          setThreatIndicators(res.data.indicators || []);
          setFeedHealth(res.data.feed_health || null);
        }
      } else if (tab === 'sms_protection') {
        const res = await apiService.getAdminProtectionSms(key, 50);
        if (res.data) setSmsData(res.data);
      } else if (tab === 'call_protection') {
        const res = await apiService.getAdminProtectionCalls(key, 50);
        if (res.data) setCallsData(res.data);
      } else if (tab === 'browser_protection') {
        const res = await apiService.getAdminProtectionBrowser(key, {
          search: browserSearch || undefined,
          severity: browserSeverity || undefined,
          limit: 50,
        });
        if (res.data) setBrowserData(res.data);
      } else if (tab === 'whatsapp_protection') {
        const res = await apiService.getAdminProtectionWhatsapp(key, 50);
        if (res.data) setWhatsappData(res.data);
      } else if (tab === 'complaints') {
        const res = await apiService.getAdminComplaints(key, {
          search: complaintSearch || undefined,
          status: complaintStatusFilter || undefined,
          limit: 50,
        });
        if (res.data) {
          setComplaints(res.data.complaints || []);
          setComplaintsTotal(res.data.total || 0);
        }
      } else if (tab === 'notifications') {
        const [notifRes, alertRes] = await Promise.all([
          apiService.getAdminNotifications(key, 50),
          apiService.getAdminAlerts(key),
        ]);
        if (notifRes.data?.notifications) setNotificationsList(notifRes.data.notifications);
        if (alertRes.data?.alerts) setAlerts(alertRes.data.alerts);
      } else if (tab === 'apk_releases') {
        const res = await apiService.getAdminApkReleases(key);
        if (res.data?.releases) setApkReleases(res.data.releases);
      } else if (tab === 'analytics') {
        const res = await apiService.getAdminAnalytics(key, analyticsDays);
        if (res.data) setAnalyticsData(res.data);
      } else if (tab === 'system_health') {
        const [diagRes, modRes] = await Promise.all([
          apiService.getAdminDiagnostics(key),
          apiService.getAdminModels(key),
        ]);
        if (diagRes.data) setDiagnostics(diagRes.data);
        if (modRes.data) setModelsData(modRes.data);
      } else if (tab === 'incidents') {
        const [incRes, evRes] = await Promise.all([
          apiService.getAdminIncidents(key, { status: incidentStatusFilter || undefined, limit: 50 }),
          apiService.getAdminSecurityEvents(key, { severity: eventSeverityFilter || undefined, limit: 50 }),
        ]);
        if (incRes.data?.incidents) setIncidents(incRes.data.incidents);
        if (evRes.data?.events) setEvents(evRes.data.events);
      } else if (tab === 'audit_logs') {
        const res = await apiService.getAdminAuditLogs(key, 100);
        if (res.data) setAuditLogs(res.data.logs || res.data.audit_logs || []);
      } else if (tab === 'settings') {
        const res = await apiService.getAdminSettings(key);
        if (res.data) {
          setSettingsData(res.data.settings || {});
          setFeatureFlags(res.data.feature_flags || {});
        }
      }
    } catch (e) {
      console.error('Failed loading tab data:', e);
    }
  }, [
    userSearch, userStatusFilter, userSortBy, userPage,
    deviceSearch, deviceStatusFilter,
    complaintSearch, complaintStatusFilter,
    browserSearch, browserSeverity,
    analyticsDays, incidentStatusFilter, eventSeverityFilter,
  ]);

  const verifyAndInitialize = useCallback(async (key: string) => {
    setLoading(true);
    setAuthError(null);
    try {
      const verifyRes = await apiService.adminVerify(key);
      setBackendOnline(verifyRes.isOnline);
      if (verifyRes.error || !verifyRes.data) {
        setIsAuthenticated(false);
        setAuthError(verifyRes.error || 'Authentication failed');
        sessionStorage.removeItem('cyber_raksha_admin_key');
        setLoading(false);
        return;
      }
      setIsAuthenticated(true);
      setAdminIdentity(verifyRes.data.admin_id || 'Super Admin');
      sessionStorage.setItem('cyber_raksha_admin_key', key);
      loadTabData(activeTab, key);
    } catch (err: any) {
      setIsAuthenticated(false);
      setAuthError(err.message || 'Authentication error');
    } finally {
      setLoading(false);
    }
  }, [activeTab, loadTabData]);

  useEffect(() => {
    if (adminKey && !isAuthenticated) {
      verifyAndInitialize(adminKey);
    }
  }, [adminKey, isAuthenticated, verifyAndInitialize]);

  useEffect(() => {
    if (isAuthenticated && adminKey) {
      loadTabData(activeTab, adminKey);
    }
  }, [activeTab, isAuthenticated, adminKey, loadTabData]);

  // Real-Time SSE Stream when authenticated (especially for Dashboard & Live Feed)
  useEffect(() => {
    if (!isAuthenticated || !adminKey) return;
    const unsub = apiService.subscribeAdminStream(
      adminKey,
      (eventData) => {
        if (!isStreamPaused) {
          setLiveStreamEvents((prev) => {
            const idKey = eventData.id || eventData.event_id || JSON.stringify(eventData);
            if (prev.some((p) => (p.id || p.event_id || JSON.stringify(p)) === idKey)) return prev;
            return [eventData, ...prev.slice(0, 99)];
          });
        }
      },
      (connected) => setStreamConnected(connected)
    );
    streamUnsubRef.current = unsub;
    return () => {
      unsub();
      setStreamConnected(false);
    };
  }, [isAuthenticated, adminKey, isStreamPaused]);

  // Global Search handler
  useEffect(() => {
    if (!isAuthenticated || !adminKey || globalQuery.trim().length < 2) {
      setGlobalResults(null);
      return;
    }
    const t = setTimeout(async () => {
      setSearchingGlobal(true);
      const res = await apiService.adminGlobalSearch(adminKey, globalQuery.trim());
      if (res.data) setGlobalResults(res.data);
      setSearchingGlobal(false);
    }, 300);
    return () => clearTimeout(t);
  }, [globalQuery, isAuthenticated, adminKey]);

  const handleKeyLogin = (e: React.FormEvent) => {
    e.preventDefault();
    if (!inputKey.trim()) return;
    setAdminKey(inputKey.trim());
    verifyAndInitialize(inputKey.trim());
  };

  const handleCredentialLogin = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!inputUsername || !inputPassword) return;
    setLoading(true);
    setAuthError(null);
    try {
      const res = await apiService.adminLogin({ username: inputUsername, password: inputPassword });
      if (res.data?.access_token) {
        setAdminKey(res.data.access_token);
        verifyAndInitialize(res.data.access_token);
      } else {
        setAuthError(res.error || 'Invalid credentials');
      }
    } catch (err: any) {
      setAuthError(err.message || 'Login failed');
    } finally {
      setLoading(false);
    }
  };

  const handleLogout = async () => {
    if (adminKey) {
      await apiService.adminLogout(adminKey);
    }
    sessionStorage.removeItem('cyber_raksha_admin_key');
    setAdminKey('');
    setInputKey('');
    setInputPassword('');
    setIsAuthenticated(false);
    setOverview(null);
    setLiveStreamEvents([]);
  };

  // Action Handlers
  const handleToggleUserStatus = async (userId: number, currentActive: boolean) => {
    const res = await apiService.updateAdminUserStatus(adminKey, userId, !currentActive);
    if (res.data) {
      showToast(res.data.message);
      loadTabData('users', adminKey);
    }
  };

  const handleInspectUser = async (userId: number) => {
    const res = await apiService.getAdminUserDetail(adminKey, userId);
    if (res.data) setSelectedUserDetail(res.data);
  };

  const handleDeviceAction = async (deviceId: string, action: 'activate' | 'suspend' | 'revoke') => {
    const res =
      action === 'activate'
        ? await apiService.activateAdminDevice(adminKey, deviceId)
        : action === 'suspend'
          ? await apiService.suspendAdminDevice(adminKey, deviceId)
          : await apiService.revokeAdminDevice(adminKey, deviceId);
    if (res.data) {
      showToast(res.data.message || `Device ${action}d`);
      loadTabData('devices', adminKey);
    } else if (res.error) {
      showToast(`Error: ${res.error}`);
    }
  };

  const handleInspectDeviceActivity = async (deviceId: string) => {
    const res = await apiService.getAdminDeviceActivity(adminKey, deviceId, 30);
    if (res.data) {
      setSelectedDeviceActivity({
        deviceId,
        deviceName: res.data.device_name,
        events: res.data.events || [],
      });
    }
  };

  const handleAddIndicator = async (e: React.FormEvent) => {
    e.preventDefault();
    const res = await apiService.addAdminThreatIndicator(adminKey, newIndicatorForm);
    if (res.data) {
      showToast(res.data.message || 'Indicator added');
      setShowAddIndicator(false);
      setNewIndicatorForm({ indicator_type: 'URL', indicator_value: '', threat_type: 'PHISHING', confidence: 0.95 });
      loadTabData('threat_intel', adminKey);
    }
  };

  const handleDeactivateIndicator = async (id: number) => {
    const res = await apiService.deleteAdminThreatIndicator(adminKey, id);
    if (res.data) {
      showToast(res.data.message || 'Indicator deactivated');
      loadTabData('threat_intel', adminKey);
    }
  };

  const handleOpenComplaint = (c: any) => {
    setSelectedComplaint(c);
    setComplaintUpdateForm({
      status: c.status || 'UNDER_REVIEW',
      assigned_admin: c.assigned_admin || adminIdentity,
      official_notes: c.official_notes || '',
      resolution_details: c.resolution_details || '',
    });
  };

  const handleUpdateComplaint = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!selectedComplaint) return;
    const res = await apiService.updateAdminComplaint(adminKey, selectedComplaint.complaint_id, complaintUpdateForm);
    if (res.data) {
      showToast(res.data.message || 'Complaint updated');
      setSelectedComplaint(null);
      loadTabData('complaints', adminKey);
    }
  };

  const handleSendNotification = async (e: React.FormEvent) => {
    e.preventDefault();
    const res = await apiService.sendAdminNotification(adminKey, {
      ...notifForm,
      target_device_id: notifForm.target_device_id.trim() || null,
    });
    if (res.data) {
      showToast('Notification dispatched & recorded.');
      setNotifForm({ title: '', message: '', severity: 'INFO', category: 'ANNOUNCEMENT', target_device_id: '', recommended_action: '' });
      loadTabData('notifications', adminKey);
    }
  };

  const handleCreateApkRelease = async (e: React.FormEvent) => {
    e.preventDefault();
    const res = await apiService.createAdminApkRelease(adminKey, apkForm);
    if (res.data) {
      showToast(res.data.message || 'APK Release published');
      setShowCreateApk(false);
      setApkForm({
        version_name: '',
        version_code: apkForm.version_code + 1,
        release_notes: '',
        download_url: '',
        sha256_checksum: '',
        file_size_mb: 18.5,
        status: 'ACTIVE',
        is_mandatory_update: false,
      });
      loadTabData('apk_releases', adminKey);
    } else if (res.error) {
      showToast(`Error: ${res.error}`);
    }
  };

  const handleCreateIncident = async (e: React.FormEvent) => {
    e.preventDefault();
    const res = await apiService.createAdminIncident(adminKey, newIncidentForm);
    if (res.data) {
      showToast('Incident created.');
      setShowCreateIncident(false);
      setNewIncidentForm({ title: '', category: 'PHISHING', severity: 'HIGH', summary: '', target_or_indicator: '' });
      loadTabData('incidents', adminKey);
    }
  };

  const handleUpdateIncidentStatus = async (incidentId: number, status: string) => {
    const res = await apiService.updateAdminIncident(adminKey, incidentId, { status });
    if (res.data) {
      showToast(`Incident marked ${status}`);
      loadTabData('incidents', adminKey);
    }
  };

  const handleSaveSettings = async (e: React.FormEvent) => {
    e.preventDefault();
    const res = await apiService.updateAdminSettings(adminKey, settingsData);
    if (res.data) showToast(res.data.message || 'Settings saved');
  };

  const handleToggleFeatureFlag = async (flag: string, currentVal: boolean) => {
    const res = await apiService.updateFeatureFlag(adminKey, flag, !currentVal);
    if (res.data) {
      showToast(res.data.message);
      loadTabData('settings', adminKey);
    }
  };

  const handleChangePassword = async (e: React.FormEvent) => {
    e.preventDefault();
    const res = await apiService.adminChangePassword(adminKey, passwordForm.current_password, passwordForm.new_password);
    if (res.data) {
      showToast(res.data.message);
      setPasswordForm({ current_password: '', new_password: '' });
    } else if (res.error) {
      showToast(`Error: ${res.error}`);
    }
  };

  const exportAnalyticsCsv = () => {
    if (!analyticsData?.trends) return;
    const rows = [['Date', 'Registrations', 'Threats'], ...analyticsData.trends.map((t: any) => [t.date, t.registrations, t.threats])];
    const csv = rows.map((r) => r.join(',')).join('\n');
    const blob = new Blob([csv], { type: 'text/csv;charset=utf-8;' });
    const url = URL.createObjectURL(blob);
    const a = document.createElement('a');
    a.href = url;
    a.download = `cyber-raksha-analytics-${analyticsDays}d.csv`;
    a.click();
    URL.revokeObjectURL(url);
  };

  // =========================================================================
  // UNAUTHENTICATED VIEW: PRIVATE SOC LOGIN WALL
  // =========================================================================
  if (!isAuthenticated) {
    return (
      <div className="min-h-screen w-full bg-[#03060E] bg-[radial-gradient(ellipse_at_top,_var(--tw-gradient-stops))] from-cyan-950/35 via-[#060B18] to-[#03060E] flex items-center justify-center p-4 relative overflow-hidden">
        {/* Subtle Ambient Glows */}
        <div className="absolute top-1/4 -left-24 w-96 h-96 bg-cyan-500/10 rounded-full blur-3xl pointer-events-none" />
        <div className="absolute bottom-1/4 -right-24 w-96 h-96 bg-violet-600/15 rounded-full blur-3xl pointer-events-none" />

        <div className="w-full max-w-md rounded-2xl border border-cyan-500/30 bg-[#0A1328]/80 backdrop-blur-xl p-8 shadow-[0_0_60px_rgba(0,240,255,0.14)] relative z-10">
          <div className="flex flex-col items-center mb-7">
            <div className="w-16 h-16 rounded-2xl bg-gradient-to-br from-cyan-500/20 to-violet-500/20 border border-cyan-400/50 flex items-center justify-center mb-4 shadow-[0_0_25px_rgba(0,240,255,0.3)]">
              <Shield className="w-8 h-8 text-cyan-300" />
            </div>
            <h1 className="text-xl font-bold tracking-[0.2em] text-white uppercase">
              CYBER RAKSHA AI
            </h1>
            <p className="text-[11px] font-mono text-cyan-400/90 mt-1 tracking-widest uppercase">
              Private SOC Control Room
            </p>
            <div className="mt-2 inline-flex items-center gap-1.5 px-2.5 py-0.5 rounded-full bg-slate-900/90 border border-slate-700/80 text-[10px] font-mono text-slate-400">
              <Lock className="w-3 h-3 text-cyan-400" />
              <span>RESTRICTED ADMINISTRATOR ACCESS</span>
            </div>
          </div>

          <div className="flex border-b border-slate-800 mb-5 text-xs font-mono">
            <button
              type="button"
              onClick={() => { setLoginMode('key'); setAuthError(null); }}
              className={`flex-1 py-2.5 text-center transition-colors border-b-2 cursor-pointer ${
                loginMode === 'key' ? 'border-cyan-400 text-cyan-300 font-semibold' : 'border-transparent text-slate-500 hover:text-slate-300'
              }`}
            >
              Master Secret Key
            </button>
            <button
              type="button"
              onClick={() => { setLoginMode('credentials'); setAuthError(null); }}
              className={`flex-1 py-2.5 text-center transition-colors border-b-2 cursor-pointer ${
                loginMode === 'credentials' ? 'border-cyan-400 text-cyan-300 font-semibold' : 'border-transparent text-slate-500 hover:text-slate-300'
              }`}
            >
              SOC Credentials
            </button>
          </div>

          {authError && (
            <div className="mb-4 p-3 rounded-lg bg-rose-500/15 border border-rose-500/40 text-rose-300 text-xs flex items-center gap-2 font-mono">
              <AlertTriangle className="w-4 h-4 shrink-0 text-rose-400" />
              <span>{authError}</span>
            </div>
          )}

          {loginMode === 'key' ? (
            <form onSubmit={handleKeyLogin} className="space-y-4">
              <div>
                <label className="block text-xs font-mono text-slate-300 mb-1.5">
                  Platform Admin Secret (X-Admin-Key)
                </label>
                <div className="relative">
                  <input
                    type="password"
                    value={inputKey}
                    onChange={(e) => setInputKey(e.target.value)}
                    placeholder="Enter admin secret key"
                    className="w-full px-4 py-2.5 bg-slate-950/90 border border-slate-700/80 rounded-lg text-sm text-white placeholder-slate-500 focus:outline-none focus:border-cyan-400 focus:ring-1 focus:ring-cyan-400 font-mono"
                  />
                  <Lock className="w-4 h-4 text-slate-500 absolute right-3 top-3" />
                </div>
              </div>
              <button
                type="submit"
                disabled={loading}
                className="w-full py-2.5 bg-gradient-to-r from-cyan-500 to-blue-500 hover:from-cyan-400 hover:to-blue-400 text-black font-bold rounded-lg text-sm transition-all shadow-[0_0_20px_rgba(0,240,255,0.35)] disabled:opacity-50 flex items-center justify-center gap-2 font-mono cursor-pointer"
              >
                {loading ? <RefreshCw className="w-4 h-4 animate-spin" /> : <Unlock className="w-4 h-4" />}
                <span>AUTHENTICATE OPERATOR</span>
              </button>
            </form>
          ) : (
            <form onSubmit={handleCredentialLogin} className="space-y-4">
              <div>
                <label className="block text-xs font-mono text-slate-300 mb-1.5">SOC Username</label>
                <input
                  type="text"
                  value={inputUsername}
                  onChange={(e) => setInputUsername(e.target.value)}
                  className="w-full px-4 py-2.5 bg-slate-950/90 border border-slate-700/80 rounded-lg text-sm text-white placeholder-slate-500 focus:outline-none focus:border-cyan-400 font-mono"
                />
              </div>
              <div>
                <label className="block text-xs font-mono text-slate-300 mb-1.5">Password</label>
                <input
                  type="password"
                  value={inputPassword}
                  onChange={(e) => setInputPassword(e.target.value)}
                  placeholder="Enter password"
                  className="w-full px-4 py-2.5 bg-slate-950/90 border border-slate-700/80 rounded-lg text-sm text-white placeholder-slate-500 focus:outline-none focus:border-cyan-400 font-mono"
                />
              </div>
              <button
                type="submit"
                disabled={loading}
                className="w-full py-2.5 bg-gradient-to-r from-cyan-500 to-blue-500 hover:from-cyan-400 hover:to-blue-400 text-black font-bold rounded-lg text-sm transition-all shadow-[0_0_20px_rgba(0,240,255,0.35)] disabled:opacity-50 flex items-center justify-center gap-2 font-mono cursor-pointer"
              >
                {loading ? <RefreshCw className="w-4 h-4 animate-spin" /> : <Unlock className="w-4 h-4" />}
                <span>AUTHENTICATE OPERATOR</span>
              </button>
            </form>
          )}

          <div className="mt-6 pt-4 border-t border-slate-800/80 text-center">
            <p className="text-[11px] font-mono text-slate-500">
              All administrative access attempts are audited with IP, timestamp, and caller identity.
            </p>
          </div>
        </div>
      </div>
    );
  }

  // =========================================================================
  // AUTHENTICATED VIEW: FUTURISTIC 16-SECTION CYBER SOC CONTROL ROOM
  // =========================================================================
  return (
    <div className="min-h-screen w-full bg-[#03060E] text-slate-200 flex relative overflow-x-hidden">
      {/* Toast Notification */}
      {toastMessage && (
        <div className="fixed bottom-6 right-6 z-50 px-4 py-3 rounded-xl bg-[#0B1733]/95 border border-cyan-400/60 text-cyan-200 text-xs font-mono shadow-[0_0_25px_rgba(0,240,255,0.3)] backdrop-blur-md flex items-center gap-2">
          <CheckCircle className="w-4 h-4 text-cyan-400 shrink-0" />
          <span>{toastMessage}</span>
        </div>
      )}

      {/* Mobile Sidebar Backdrop */}
      {sidebarOpen && (
        <div
          className="fixed inset-0 bg-black/70 backdrop-blur-sm z-40 lg:hidden"
          onClick={() => setSidebarOpen(false)}
        />
      )}

      {/* LEFT GLOWING SIDEBAR */}
      <aside
        className={`fixed lg:sticky top-0 left-0 z-50 h-screen w-64 shrink-0 bg-[#060C1C]/95 backdrop-blur-xl border-r border-cyan-500/20 flex flex-col transition-transform duration-200 ${
          sidebarOpen ? 'translate-x-0' : '-translate-x-full lg:translate-x-0'
        }`}
      >
        {/* Sidebar Brand */}
        <div className="p-5 border-b border-cyan-500/20 flex items-center justify-between">
          <div className="flex items-center gap-3">
            <div className="w-9 h-9 rounded-xl bg-gradient-to-br from-cyan-500/25 to-violet-500/25 border border-cyan-400/50 flex items-center justify-center shadow-[0_0_15px_rgba(0,240,255,0.25)]">
              <Shield className="w-5 h-5 text-cyan-300" />
            </div>
            <div>
              <div className="text-sm font-bold tracking-wider text-white">CYBER RAKSHA</div>
              <div className="text-[10px] font-mono text-cyan-400 tracking-widest">AI SOC v1.0</div>
            </div>
          </div>
          <button onClick={() => setSidebarOpen(false)} className="lg:hidden text-slate-400 hover:text-white">
            <X className="w-5 h-5" />
          </button>
        </div>

        {/* Navigation Links */}
        <nav className="flex-1 overflow-y-auto py-3 px-3 space-y-1 scrollbar-thin">
          {SIDEBAR_ITEMS.map((item) => {
            const Icon = item.icon;
            const active = activeTab === item.id;
            return (
              <button
                key={item.id}
                onClick={() => {
                  setActiveTab(item.id);
                  setSidebarOpen(false);
                }}
                className={`w-full flex items-center gap-3 px-3 py-2.5 rounded-xl text-xs font-mono transition-all cursor-pointer ${
                  active
                    ? 'bg-gradient-to-r from-cyan-500/20 via-blue-500/15 to-violet-500/10 text-cyan-300 border border-cyan-400/40 shadow-[0_0_15px_rgba(0,240,255,0.15)]'
                    : 'text-slate-400 hover:text-slate-100 hover:bg-slate-800/40 border border-transparent'
                }`}
              >
                <Icon className={`w-4 h-4 shrink-0 ${active ? 'text-cyan-300' : 'text-slate-500'}`} />
                <span className="truncate">{item.label}</span>
              </button>
            );
          })}
        </nav>

        {/* Sidebar Footer */}
        <div className="p-4 border-t border-cyan-500/20 text-[10px] font-mono text-slate-500 space-y-1">
          <div className="flex items-center justify-between">
            <span>SSE STREAM</span>
            <span className={streamConnected ? 'text-emerald-400' : 'text-amber-400'}>
              {streamConnected ? 'CONNECTED' : 'STANDBY'}
            </span>
          </div>
          <div className="truncate text-slate-400">Operator: {adminIdentity}</div>
        </div>
      </aside>

      {/* MAIN CONTENT SHELL */}
      <div className="flex-1 min-w-0 flex flex-col">
        {/* TOP NAVIGATION BAR */}
        <header className="sticky top-0 z-30 bg-[#060C1C]/85 backdrop-blur-xl border-b border-cyan-500/20 px-4 sm:px-6 py-3 flex flex-wrap items-center justify-between gap-3">
          <div className="flex items-center gap-3">
            <button
              onClick={() => setSidebarOpen(true)}
              className="lg:hidden p-2 rounded-lg bg-slate-900 border border-slate-700 text-slate-300"
              aria-label="Open Navigation"
            >
              <Menu className="w-5 h-5" />
            </button>
            <div className="flex items-center gap-2">
              <span className={`w-2.5 h-2.5 rounded-full ${backendOnline ? 'bg-emerald-400 shadow-[0_0_8px_#34D399]' : 'bg-rose-500'}`} />
              <span className="text-xs font-mono font-semibold text-white">
                {backendOnline ? 'LIVE SYSTEM ONLINE' : 'BACKEND OFFLINE'}
              </span>
            </div>
          </div>

          {/* Global Search */}
          <div className="relative flex-1 max-w-md mx-2">
            <Search className="w-4 h-4 text-slate-500 absolute left-3 top-2.5" />
            <input
              type="text"
              value={globalQuery}
              onChange={(e) => setGlobalQuery(e.target.value)}
              placeholder="Global search: users, devices, events, complaints..."
              className="w-full pl-9 pr-8 py-2 rounded-xl bg-slate-950/90 border border-slate-800 focus:border-cyan-400/70 text-xs font-mono text-white placeholder-slate-500 focus:outline-none"
            />
            {globalQuery && (
              <button
                onClick={() => { setGlobalQuery(''); setGlobalResults(null); }}
                className="absolute right-2.5 top-2.5 text-slate-500 hover:text-white"
              >
                <X className="w-4 h-4" />
              </button>
            )}

            {/* Global Search Dropdown */}
            {(searchingGlobal || globalResults) && (
              <div className="absolute left-0 right-0 mt-2 rounded-xl bg-[#0A1328] border border-cyan-500/40 shadow-2xl p-3 z-50 max-h-96 overflow-y-auto font-mono text-xs space-y-3">
                {searchingGlobal && <div className="text-cyan-400">Searching SOC database...</div>}
                {globalResults && (
                  <>
                    {globalResults.users?.length > 0 && (
                      <div>
                        <div className="text-[10px] text-slate-500 uppercase mb-1">Users</div>
                        {globalResults.users.map((u: any) => (
                          <button
                            key={u.id}
                            onClick={() => { setActiveTab('users'); handleInspectUser(u.id); setGlobalResults(null); setGlobalQuery(''); }}
                            className="w-full text-left px-2 py-1.5 rounded hover:bg-slate-800 flex justify-between text-slate-200"
                          >
                            <span>{u.username} {u.full_name ? `(${u.full_name})` : ''}</span>
                            <span className="text-cyan-400">{u.role}</span>
                          </button>
                        ))}
                      </div>
                    )}
                    {globalResults.devices?.length > 0 && (
                      <div>
                        <div className="text-[10px] text-slate-500 uppercase mb-1">Devices</div>
                        {globalResults.devices.map((d: any) => (
                          <button
                            key={d.device_id}
                            onClick={() => { setActiveTab('devices'); setDeviceSearch(d.device_id); setGlobalResults(null); setGlobalQuery(''); }}
                            className="w-full text-left px-2 py-1.5 rounded hover:bg-slate-800 flex justify-between text-slate-200"
                          >
                            <span className="truncate">{d.device_name}</span>
                            <span className="text-emerald-400">{d.status}</span>
                          </button>
                        ))}
                      </div>
                    )}
                    {globalResults.complaints?.length > 0 && (
                      <div>
                        <div className="text-[10px] text-slate-500 uppercase mb-1">Complaints</div>
                        {globalResults.complaints.map((c: any) => (
                          <button
                            key={c.complaint_id}
                            onClick={() => { setActiveTab('complaints'); setComplaintSearch(c.complaint_id); setGlobalResults(null); setGlobalQuery(''); }}
                            className="w-full text-left px-2 py-1.5 rounded hover:bg-slate-800 flex justify-between text-slate-200"
                          >
                            <span>{c.complaint_id} ({c.category})</span>
                            <span className="text-amber-300">{c.status}</span>
                          </button>
                        ))}
                      </div>
                    )}
                    {globalResults.events?.length > 0 && (
                      <div>
                        <div className="text-[10px] text-slate-500 uppercase mb-1">Security Events</div>
                        {globalResults.events.map((ev: any) => (
                          <button
                            key={ev.event_id}
                            onClick={() => { setActiveTab('incidents'); setIncidentSubTab('events'); setGlobalResults(null); setGlobalQuery(''); }}
                            className="w-full text-left px-2 py-1.5 rounded hover:bg-slate-800 flex justify-between text-slate-200"
                          >
                            <span className="truncate">{ev.event_type} - {ev.threat_indicator || ev.event_id}</span>
                            <span className="text-rose-300">{ev.severity}</span>
                          </button>
                        ))}
                      </div>
                    )}
                    {globalResults.users?.length === 0 &&
                      globalResults.devices?.length === 0 &&
                      globalResults.complaints?.length === 0 &&
                      globalResults.events?.length === 0 &&
                      globalResults.incidents?.length === 0 && (
                        <div className="text-slate-500">No matching records found.</div>
                      )}
                  </>
                )}
              </div>
            )}
          </div>

          {/* Top Bar Actions */}
          <div className="flex items-center gap-2.5">
            <button
              onClick={() => loadTabData(activeTab, adminKey)}
              className="p-2 rounded-xl bg-slate-900/90 border border-slate-800 hover:border-cyan-500/40 text-cyan-300 transition-colors cursor-pointer"
              title="Sync Live Data"
            >
              <RefreshCw className="w-4 h-4" />
            </button>
            <button
              onClick={() => setActiveTab('notifications')}
              className="relative p-2 rounded-xl bg-slate-900/90 border border-slate-800 hover:border-cyan-500/40 text-slate-300 transition-colors cursor-pointer"
              title="Notifications & Alerts"
            >
              <Bell className="w-4 h-4" />
              {alerts.length > 0 && (
                <span className="absolute -top-1 -right-1 w-4 h-4 rounded-full bg-rose-500 text-white text-[9px] font-bold flex items-center justify-center">
                  {alerts.length}
                </span>
              )}
            </button>
            <div className="hidden sm:flex items-center gap-2 px-3 py-1.5 rounded-xl bg-slate-900/90 border border-violet-500/30 text-xs font-mono">
              <UserCheck className="w-3.5 h-3.5 text-violet-400" />
              <div className="leading-tight">
                <div className="text-white font-semibold">{adminIdentity}</div>
                <div className="text-[9px] text-violet-300 uppercase">Super Admin</div>
              </div>
            </div>
            <button
              onClick={handleLogout}
              className="px-3 py-2 rounded-xl bg-rose-500/15 hover:bg-rose-500/25 border border-rose-500/40 text-rose-300 text-xs font-mono flex items-center gap-1.5 transition-colors cursor-pointer"
            >
              <LogOut className="w-3.5 h-3.5" />
              <span className="hidden sm:inline">Logout</span>
            </button>
          </div>
        </header>

        {/* PAGE CONTENT AREA */}
        <main className="flex-1 p-4 sm:p-6 lg:p-8 max-w-[1600px] w-full mx-auto space-y-6">
          {/* =============================================================== */}
          {/* 1. DASHBOARD — COMMAND CENTRE                                   */}
          {/* =============================================================== */}
          {activeTab === 'dashboard' && (
            <div className="space-y-6">
              {/* Cinematic 3D SOC Hero + Live Feed */}
              <div className="grid grid-cols-1 lg:grid-cols-12 gap-5 items-stretch">
                <div className="lg:col-span-5">
                  <Suspense
                    fallback={
                      <div className="w-full h-[220px] rounded-2xl border border-cyan-500/20 bg-[#0A1328]/70 flex items-center justify-center text-xs font-mono text-cyan-300">
                        Loading 3D SOC Shield...
                      </div>
                    }
                  >
                    <HeroShield3D accentHex={0x00f0ff} ringHex={0xff9933} compact label="SOC 3D SHIELD" />
                  </Suspense>
                </div>
                <div className="lg:col-span-7">
                  <LiveSocFeedCard />
                </div>
              </div>
              {/* Futuristic Hero Section */}
              <div className="rounded-2xl border border-cyan-500/25 bg-gradient-to-br from-[#0A142D]/90 via-[#081024]/90 to-[#110D28]/90 backdrop-blur-xl p-6 sm:p-8 shadow-[0_0_40px_rgba(0,240,255,0.08)] flex flex-col lg:flex-row items-center justify-between gap-6">
                <div className="space-y-3 max-w-2xl">
                  <div className="inline-flex items-center gap-2 px-3 py-1 rounded-full bg-cyan-500/10 border border-cyan-400/30 text-[11px] font-mono text-cyan-300">
                    <Zap className="w-3.5 h-3.5" />
                    <span>AUTONOMOUS CYBERSECURITY OPERATIONS CENTRE</span>
                  </div>
                  <h1 className="text-2xl sm:text-4xl font-bold text-white tracking-tight">
                    Welcome Back, Admin!
                  </h1>
                  <p className="text-sm sm:text-base font-semibold text-cyan-300">
                    Together for a Safer Digital India
                  </p>
                  <p className="text-xs sm:text-sm text-slate-300 leading-relaxed">
                    Cyber Raksha AI is continuously monitoring and protecting users from digital fraud.
                  </p>
                  <div className="pt-2 flex flex-wrap gap-3">
                    <button
                      onClick={() => setActiveTab('users')}
                      className="px-4 py-2.5 rounded-xl bg-gradient-to-r from-cyan-500 to-blue-500 hover:from-cyan-400 hover:to-blue-400 text-black font-bold text-xs font-mono shadow-[0_0_20px_rgba(0,240,255,0.35)] flex items-center gap-2 cursor-pointer"
                    >
                      <span>Explore Control Panel</span>
                      <ChevronRight className="w-4 h-4" />
                    </button>
                    <button
                      onClick={() => { setActiveTab('incidents'); setIncidentSubTab('live_feed'); }}
                      className="px-4 py-2.5 rounded-xl bg-slate-900/90 hover:bg-slate-800 border border-violet-500/40 text-violet-200 text-xs font-mono flex items-center gap-2 cursor-pointer"
                    >
                      <Radio className="w-4 h-4 text-violet-400" />
                      <span>Open Live SOC Feed</span>
                    </button>
                  </div>
                </div>
                <HolographicEarth />
              </div>

              {/* 6 Main Statistics Cards */}
              <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 xl:grid-cols-6 gap-4">
                {[
                  { label: 'Total Registered Users', value: overview?.users?.total ?? 0, sub: 'Central DB', color: 'cyan', icon: Users },
                  { label: 'Active Users', value: overview?.users?.active ?? 0, sub: 'Enabled Accounts', color: 'emerald', icon: UserCheck },
                  { label: 'Total Threats Detected', value: overview?.events?.threats_detected ?? 0, sub: 'Medium / High / Crit', color: 'rose', icon: ShieldAlert },
                  { label: 'Total Scams Prevented', value: overview?.events?.scams_prevented ?? 0, sub: 'Blocked / Resolved', color: 'violet', icon: Shield },
                  { label: 'Total Registered Devices', value: overview?.devices?.total_registered ?? 0, sub: `${overview?.devices?.active ?? 0} Active (24h)`, color: 'blue', icon: Smartphone },
                  { label: 'Total Complaints Received', value: overview?.complaints?.total ?? 0, sub: `${overview?.complaints?.open ?? 0} Open`, color: 'amber', icon: FileWarning },
                ].map((stat) => {
                  const Icon = stat.icon;
                  return (
                    <div
                      key={stat.label}
                      className="p-4 rounded-2xl bg-[#0A1328]/75 backdrop-blur-xl border border-cyan-500/20 hover:border-cyan-400/50 transition-all shadow-[0_0_20px_rgba(0,240,255,0.05)]"
                    >
                      <div className="flex items-center justify-between mb-2">
                        <span className="text-[10px] font-mono text-slate-400 uppercase">{stat.label}</span>
                        <Icon className="w-4 h-4 text-cyan-400" />
                      </div>
                      <div className="text-2xl font-bold font-mono text-white">{stat.value}</div>
                      <div className="text-[10px] font-mono text-slate-500 mt-1">{stat.sub}</div>
                    </div>
                  );
                })}
              </div>

              {/* Charts + Security Overview Row */}
              <div className="grid grid-cols-1 xl:grid-cols-3 gap-6">
                {/* User Growth Graph */}
                <div className="xl:col-span-2 p-5 rounded-2xl bg-[#0A1328]/75 backdrop-blur-xl border border-cyan-500/20 space-y-4">
                  <div className="flex flex-wrap items-center justify-between gap-2">
                    <div>
                      <h3 className="text-sm font-bold font-mono text-white">USER GROWTH TELEMETRY</h3>
                      <p className="text-[11px] font-mono text-slate-400">
                        Weekly: {overview?.users?.weekly_registrations ?? 0} • Monthly: {overview?.users?.monthly_registrations ?? 0}
                      </p>
                    </div>
                    <div className="flex gap-1.5 font-mono text-[11px]">
                      <button
                        onClick={() => setGrowthMode('registrations')}
                        className={`px-2.5 py-1 rounded-lg border cursor-pointer ${
                          growthMode === 'registrations' ? 'bg-cyan-500/20 border-cyan-400 text-cyan-300' : 'border-slate-800 text-slate-400'
                        }`}
                      >
                        Daily Registrations
                      </button>
                      <button
                        onClick={() => setGrowthMode('total_users')}
                        className={`px-2.5 py-1 rounded-lg border cursor-pointer ${
                          growthMode === 'total_users' ? 'bg-violet-500/20 border-violet-400 text-violet-300' : 'border-slate-800 text-slate-400'
                        }`}
                      >
                        Total Over Time
                      </button>
                    </div>
                  </div>
                  <CyberLineChart
                    data={overview?.users?.growth_series || []}
                    valueKey={growthMode}
                    accentColor={growthMode === 'registrations' ? '#00F0FF' : '#8B5CF6'}
                  />
                </div>

                {/* Security Overview */}
                <div className="p-5 rounded-2xl bg-[#0A1328]/75 backdrop-blur-xl border border-cyan-500/20 space-y-4">
                  <h3 className="text-sm font-bold font-mono text-white">SECURITY OVERVIEW</h3>
                  <div className="space-y-2.5 font-mono text-xs">
                    {[
                      { name: 'Backend API', status: backendOnline ? 'OPERATIONAL' : 'OFFLINE', ok: backendOnline },
                      { name: 'Database Engine', status: overview?.subsystems?.database?.status || 'OPERATIONAL', ok: true },
                      { name: 'AI Inference Models', status: `${overview?.ai_models?.total_deployed_models ?? 3} ACTIVE`, ok: true },
                      { name: 'Protection Services', status: overview?.overall_health || 'OPERATIONAL', ok: true },
                      { name: 'Live SSE Stream', status: streamConnected ? 'OPERATIONAL' : 'STANDBY', ok: streamConnected },
                    ].map((svc) => (
                      <div key={svc.name} className="flex items-center justify-between p-2.5 rounded-xl bg-slate-950/80 border border-slate-800/80">
                        <span className="text-slate-300">{svc.name}</span>
                        <span className={`px-2 py-0.5 rounded text-[10px] font-bold ${svc.ok ? 'bg-emerald-500/15 text-emerald-400' : 'bg-amber-500/15 text-amber-300'}`}>
                          {svc.status}
                        </span>
                      </div>
                    ))}
                  </div>
                </div>
              </div>

              {/* Quick Actions */}
              <div className="grid grid-cols-2 sm:grid-cols-3 lg:grid-cols-6 gap-3">
                {[
                  { label: 'Manage Users', tab: 'users' as AdminTab, icon: Users },
                  { label: 'View Devices', tab: 'devices' as AdminTab, icon: Smartphone },
                  { label: 'View Threat Reports', tab: 'threat_intel' as AdminTab, icon: Terminal },
                  { label: 'Send Notifications', tab: 'notifications' as AdminTab, icon: Send },
                  { label: 'Manage Complaints', tab: 'complaints' as AdminTab, icon: FileWarning },
                  { label: 'Release APK', tab: 'apk_releases' as AdminTab, icon: Package },
                ].map((qa) => {
                  const Icon = qa.icon;
                  return (
                    <button
                      key={qa.label}
                      onClick={() => setActiveTab(qa.tab)}
                      className="p-3.5 rounded-xl bg-[#0A1328]/75 border border-cyan-500/20 hover:border-cyan-400/60 hover:bg-cyan-500/10 transition-all flex items-center gap-2.5 text-xs font-mono text-slate-200 cursor-pointer"
                    >
                      <Icon className="w-4 h-4 text-cyan-400 shrink-0" />
                      <span className="truncate">{qa.label}</span>
                    </button>
                  );
                })}
              </div>

              {/* Live Threat Monitor & Recent Activity */}
              <div className="grid grid-cols-1 xl:grid-cols-2 gap-6">
                <div className="p-5 rounded-2xl bg-[#0A1328]/75 border border-cyan-500/20 space-y-3">
                  <div className="flex items-center justify-between">
                    <h3 className="text-sm font-bold font-mono text-white">LIVE THREAT MONITOR</h3>
                    <button onClick={() => { setActiveTab('incidents'); setIncidentSubTab('events'); }} className="text-[11px] font-mono text-cyan-400 hover:underline cursor-pointer">
                      View All Events &rarr;
                    </button>
                  </div>
                  {liveStreamEvents.length === 0 ? (
                    <div className="p-6 text-center text-xs font-mono text-slate-500">
                      Listening for incoming live telemetry events from Android devices & backend...
                    </div>
                  ) : (
                    <div className="space-y-2 max-h-72 overflow-y-auto">
                      {liveStreamEvents.slice(0, 8).map((ev, idx) => (
                        <div key={idx} className="p-3 rounded-xl bg-slate-950/80 border border-slate-800/80 flex items-start justify-between gap-3 text-xs font-mono">
                          <div>
                            <div className="text-white font-semibold">{ev.title || ev.event_type || 'SECURITY_EVENT'}</div>
                            <div className="text-slate-400 text-[11px]">{ev.message || ev.description}</div>
                          </div>
                          <span className={`px-2 py-0.5 rounded border text-[10px] ${SEVERITY_BADGE[ev.severity || 'INFO'] || SEVERITY_BADGE.INFO}`}>
                            {ev.severity || 'INFO'}
                          </span>
                        </div>
                      ))}
                    </div>
                  )}
                </div>

                <div className="p-5 rounded-2xl bg-[#0A1328]/75 border border-cyan-500/20 space-y-3">
                  <h3 className="text-sm font-bold font-mono text-white">RECENT PLATFORM ACTIVITY</h3>
                  {(!overview?.recent_activity || overview.recent_activity.length === 0) ? (
                    <div className="p-6 text-center text-xs font-mono text-slate-500">
                      No recent platform activity recorded in database yet.
                    </div>
                  ) : (
                    <div className="space-y-2 max-h-72 overflow-y-auto">
                      {overview.recent_activity.map((act: any, idx: number) => (
                        <div key={idx} className="p-3 rounded-xl bg-slate-950/80 border border-slate-800/80 flex items-center justify-between gap-3 text-xs font-mono">
                          <div className="min-w-0">
                            <div className="text-cyan-300 font-semibold truncate">{act.title}</div>
                            <div className="text-slate-400 text-[11px] truncate">{act.detail}</div>
                          </div>
                          <span className="text-[10px] text-slate-500 shrink-0">
                            {new Date(act.timestamp).toLocaleTimeString()}
                          </span>
                        </div>
                      ))}
                    </div>
                  )}
                </div>
              </div>
            </div>
          )}

          {/* =============================================================== */}
          {/* 2. USER MANAGEMENT                                              */}
          {/* =============================================================== */}
          {activeTab === 'users' && (
            <div className="space-y-4">
              <div className="flex flex-wrap items-center justify-between gap-3">
                <div>
                  <h2 className="text-lg font-bold font-mono text-white">USER DIRECTORY ({usersTotal})</h2>
                  <p className="text-xs font-mono text-slate-400">Every citizen registered via Android APK appears automatically below.</p>
                </div>
                <div className="flex flex-wrap items-center gap-2 font-mono text-xs">
                  <input
                    type="text"
                    value={userSearch}
                    onChange={(e) => { setUserSearch(e.target.value); setUserPage(1); }}
                    placeholder="Search name, username, email, mobile..."
                    className="px-3 py-2 rounded-xl bg-slate-950 border border-slate-800 text-white w-64 focus:border-cyan-400 focus:outline-none"
                  />
                  <select
                    value={userStatusFilter}
                    onChange={(e) => { setUserStatusFilter(e.target.value); setUserPage(1); }}
                    className="px-3 py-2 rounded-xl bg-slate-950 border border-slate-800 text-slate-200"
                  >
                    <option value="">All Status</option>
                    <option value="active">Active Only</option>
                    <option value="inactive">Suspended Only</option>
                  </select>
                  <select
                    value={userSortBy}
                    onChange={(e) => setUserSortBy(e.target.value)}
                    className="px-3 py-2 rounded-xl bg-slate-950 border border-slate-800 text-slate-200"
                  >
                    <option value="created_at">Sort: Registered Date</option>
                    <option value="last_login">Sort: Last Login</option>
                    <option value="username">Sort: Username</option>
                  </select>
                </div>
              </div>

              <div className="overflow-x-auto rounded-2xl border border-cyan-500/20 bg-[#0A1328]/75">
                <table className="w-full text-left text-xs font-mono">
                  <thead className="bg-slate-950/80 border-b border-slate-800 text-slate-400 uppercase text-[10px]">
                    <tr>
                      <th className="p-3">ID / User</th>
                      <th className="p-3">Contact (Masked)</th>
                      <th className="p-3">Verification</th>
                      <th className="p-3">Devices / Threats</th>
                      <th className="p-3">Last Login</th>
                      <th className="p-3">Status</th>
                      <th className="p-3 text-right">Actions</th>
                    </tr>
                  </thead>
                  <tbody className="divide-y divide-slate-800/60">
                    {users.length === 0 ? (
                      <tr><td colSpan={7} className="p-8 text-center text-slate-500">No users match current filters.</td></tr>
                    ) : (
                      users.map((u) => (
                        <tr key={u.id} className="hover:bg-slate-800/30">
                          <td className="p-3">
                            <div className="font-bold text-white">#{u.id} {u.username}</div>
                            <div className="text-[11px] text-slate-400">{u.full_name || '—'} • {u.role}</div>
                          </td>
                          <td className="p-3 text-slate-300">
                            <div>{u.email_masked}</div>
                            <div className="text-[11px] text-slate-500">{u.mobile_masked || 'No mobile'}</div>
                          </td>
                          <td className="p-3">
                            <div className="flex flex-wrap gap-1">
                              <span className={`px-1.5 py-0.5 rounded text-[10px] ${u.is_email_verified ? 'bg-emerald-500/15 text-emerald-400' : 'bg-slate-800 text-slate-500'}`}>
                                Email: {u.is_email_verified ? 'Verified' : 'Pending'}
                              </span>
                              <span className={`px-1.5 py-0.5 rounded text-[10px] ${u.is_mobile_verified ? 'bg-emerald-500/15 text-emerald-400' : 'bg-slate-800 text-slate-500'}`}>
                                Mobile: {u.is_mobile_verified ? 'Verified' : 'Pending'}
                              </span>
                              <span className={`px-1.5 py-0.5 rounded text-[10px] ${u.consent_given ? 'bg-cyan-500/15 text-cyan-300' : 'bg-rose-500/15 text-rose-300'}`}>
                                Consent: {u.consent_given ? 'Yes' : 'No'}
                              </span>
                            </div>
                          </td>
                          <td className="p-3 text-slate-300">
                            <div>{u.device_count ?? 0} Devices</div>
                            <div className="text-[11px] text-rose-400">{u.threat_count ?? 0} Threats</div>
                          </td>
                          <td className="p-3 text-slate-400 text-[11px]">
                            <div>{u.last_login ? new Date(u.last_login).toLocaleString() : 'Never'}</div>
                            <div className="text-slate-500">Reg: {new Date(u.created_at).toLocaleDateString()}</div>
                          </td>
                          <td className="p-3">
                            <span className={`px-2 py-0.5 rounded text-[10px] font-bold ${u.is_active ? 'bg-emerald-500/20 text-emerald-400' : 'bg-rose-500/20 text-rose-400'}`}>
                              {u.is_active ? 'ACTIVE' : 'SUSPENDED'}
                            </span>
                          </td>
                          <td className="p-3 text-right space-x-2 whitespace-nowrap">
                            <button
                              onClick={() => handleInspectUser(u.id)}
                              className="px-2.5 py-1 rounded-lg bg-cyan-500/15 hover:bg-cyan-500/25 text-cyan-300 border border-cyan-500/30 cursor-pointer"
                            >
                              <Eye className="w-3.5 h-3.5 inline mr-1" />Profile
                            </button>
                            <button
                              onClick={() => handleToggleUserStatus(u.id, u.is_active)}
                              className={`px-2.5 py-1 rounded-lg border cursor-pointer ${
                                u.is_active
                                  ? 'bg-rose-500/15 hover:bg-rose-500/25 text-rose-300 border-rose-500/30'
                                  : 'bg-emerald-500/15 hover:bg-emerald-500/25 text-emerald-300 border-emerald-500/30'
                              }`}
                            >
                              {u.is_active ? 'Suspend' : 'Activate'}
                            </button>
                          </td>
                        </tr>
                      ))
                    )}
                  </tbody>
                </table>
              </div>

              {/* User Detail Modal */}
              {selectedUserDetail && (
                <div className="fixed inset-0 z-50 bg-black/75 backdrop-blur-sm flex items-center justify-center p-4">
                  <div className="w-full max-w-3xl max-h-[85vh] overflow-y-auto rounded-2xl bg-[#0A1328] border border-cyan-500/40 p-6 space-y-4 font-mono text-xs">
                    <div className="flex justify-between items-center border-b border-slate-800 pb-3">
                      <h3 className="text-base font-bold text-white">
                        User Profile: {selectedUserDetail.user.username} (#{selectedUserDetail.user.id})
                      </h3>
                      <button onClick={() => setSelectedUserDetail(null)} className="text-slate-400 hover:text-white"><X className="w-5 h-5" /></button>
                    </div>
                    <div className="grid grid-cols-1 sm:grid-cols-2 gap-3 bg-slate-950/70 p-4 rounded-xl border border-slate-800">
                      <div><span className="text-slate-500">Full Name:</span> <span className="text-white">{selectedUserDetail.user.full_name || '—'}</span></div>
                      <div><span className="text-slate-500">Email:</span> <span className="text-cyan-300">{selectedUserDetail.user.email}</span></div>
                      <div><span className="text-slate-500">Mobile:</span> <span className="text-white">{selectedUserDetail.user.mobile_number || '—'}</span></div>
                      <div><span className="text-slate-500">Last Login:</span> <span className="text-white">{selectedUserDetail.user.last_login ? new Date(selectedUserDetail.user.last_login).toLocaleString() : 'Never'}</span></div>
                    </div>
                    <div>
                      <h4 className="font-bold text-cyan-300 mb-2">Registered Devices ({selectedUserDetail.devices.length})</h4>
                      {selectedUserDetail.devices.length === 0 ? (
                        <div className="text-slate-500">No devices bound to this user yet.</div>
                      ) : (
                        <div className="space-y-1.5">
                          {selectedUserDetail.devices.map((d: any) => (
                            <div key={d.device_id} className="p-2.5 rounded-lg bg-slate-950 border border-slate-800 flex justify-between">
                              <span>{d.device_name} ({d.device_id.slice(0, 12)}...)</span>
                              <span className="text-emerald-400">{d.status} • v{d.app_version}</span>
                            </div>
                          ))}
                        </div>
                      )}
                    </div>
                    <div>
                      <h4 className="font-bold text-rose-300 mb-2">Recent Security Events ({selectedUserDetail.security_events.length})</h4>
                      {selectedUserDetail.security_events.length === 0 ? (
                        <div className="text-slate-500">No security events for this user's devices.</div>
                      ) : (
                        <div className="space-y-1.5 max-h-40 overflow-y-auto">
                          {selectedUserDetail.security_events.map((ev: any) => (
                            <div key={ev.event_id} className="p-2 rounded bg-slate-950 border border-slate-800 flex justify-between">
                              <span>[{ev.severity}] {ev.event_type}: {ev.description}</span>
                              <span className="text-slate-500">{new Date(ev.created_at).toLocaleDateString()}</span>
                            </div>
                          ))}
                        </div>
                      )}
                    </div>
                  </div>
                </div>
              )}
            </div>
          )}

          {/* =============================================================== */}
          {/* 3. DEVICE MANAGEMENT                                            */}
          {/* =============================================================== */}
          {activeTab === 'devices' && (
            <div className="space-y-4">
              <div className="flex flex-wrap items-center justify-between gap-3">
                <h2 className="text-lg font-bold font-mono text-white">REGISTERED ANDROID DEVICES ({devicesTotal})</h2>
                <div className="flex flex-wrap gap-2 font-mono text-xs">
                  <input
                    type="text"
                    value={deviceSearch}
                    onChange={(e) => setDeviceSearch(e.target.value)}
                    placeholder="Search device ID, model, manufacturer..."
                    className="px-3 py-2 rounded-xl bg-slate-950 border border-slate-800 text-white w-64 focus:border-cyan-400 focus:outline-none"
                  />
                  <select
                    value={deviceStatusFilter}
                    onChange={(e) => setDeviceStatusFilter(e.target.value)}
                    className="px-3 py-2 rounded-xl bg-slate-950 border border-slate-800 text-slate-200"
                  >
                    <option value="">All Status</option>
                    <option value="ACTIVE">ACTIVE</option>
                    <option value="SUSPENDED">SUSPENDED</option>
                    <option value="REVOKED">REVOKED</option>
                  </select>
                </div>
              </div>

              <div className="overflow-x-auto rounded-2xl border border-cyan-500/20 bg-[#0A1328]/75">
                <table className="w-full text-left text-xs font-mono">
                  <thead className="bg-slate-950/80 border-b border-slate-800 text-slate-400 uppercase text-[10px]">
                    <tr>
                      <th className="p-3">Device Model & ID</th>
                      <th className="p-3">Associated User</th>
                      <th className="p-3">OS / App Version</th>
                      <th className="p-3">Status & Posture</th>
                      <th className="p-3">Last Active</th>
                      <th className="p-3 text-right">Controls</th>
                    </tr>
                  </thead>
                  <tbody className="divide-y divide-slate-800/60">
                    {devices.length === 0 ? (
                      <tr><td colSpan={6} className="p-8 text-center text-slate-500">No devices registered yet.</td></tr>
                    ) : (
                      devices.map((d) => (
                        <tr key={d.device_id} className="hover:bg-slate-800/30">
                          <td className="p-3">
                            <div className="font-bold text-white">{d.device_name}</div>
                            <div className="text-[11px] text-slate-400">{d.manufacturer || 'Android'} • {d.device_id}</div>
                          </td>
                          <td className="p-3 text-cyan-300">
                            {d.username ? `${d.username} (#${d.user_id})` : <span className="text-slate-500">Unbound</span>}
                          </td>
                          <td className="p-3 text-slate-300">
                            <div>{d.android_version || 'Android'}</div>
                            <div className="text-[11px] text-slate-500">App v{d.app_version}</div>
                          </td>
                          <td className="p-3">
                            <span className={`px-2 py-0.5 rounded text-[10px] font-bold ${
                              d.status === 'ACTIVE' ? 'bg-emerald-500/20 text-emerald-400' : 'bg-rose-500/20 text-rose-400'
                            }`}>
                              {d.status} • {d.security_posture}
                            </span>
                          </td>
                          <td className="p-3 text-slate-400 text-[11px]">
                            <div>{new Date(d.last_seen_at).toLocaleString()}</div>
                            <div className="text-slate-500">{d.event_count} events</div>
                          </td>
                          <td className="p-3 text-right space-x-1.5 whitespace-nowrap">
                            <button
                              onClick={() => handleInspectDeviceActivity(d.device_id)}
                              className="px-2 py-1 rounded bg-slate-800 hover:bg-slate-700 text-cyan-300 cursor-pointer"
                            >
                              Activity
                            </button>
                            {d.status !== 'ACTIVE' ? (
                              <button
                                onClick={() => handleDeviceAction(d.device_id, 'activate')}
                                className="px-2 py-1 rounded bg-emerald-500/20 hover:bg-emerald-500/30 text-emerald-300 cursor-pointer"
                              >
                                Activate
                              </button>
                            ) : (
                              <button
                                onClick={() => handleDeviceAction(d.device_id, 'suspend')}
                                className="px-2 py-1 rounded bg-amber-500/20 hover:bg-amber-500/30 text-amber-300 cursor-pointer"
                              >
                                Suspend
                              </button>
                            )}
                            {!d.is_revoked && (
                              <button
                                onClick={() => handleDeviceAction(d.device_id, 'revoke')}
                                className="px-2 py-1 rounded bg-rose-500/20 hover:bg-rose-500/30 text-rose-300 cursor-pointer"
                              >
                                Revoke
                              </button>
                            )}
                          </td>
                        </tr>
                      ))
                    )}
                  </tbody>
                </table>
              </div>

              {selectedDeviceActivity && (
                <div className="fixed inset-0 z-50 bg-black/75 backdrop-blur-sm flex items-center justify-center p-4">
                  <div className="w-full max-w-2xl max-h-[80vh] overflow-y-auto rounded-2xl bg-[#0A1328] border border-cyan-500/40 p-6 space-y-4 font-mono text-xs">
                    <div className="flex justify-between items-center border-b border-slate-800 pb-3">
                      <h3 className="text-sm font-bold text-white">Device Activity: {selectedDeviceActivity.deviceName}</h3>
                      <button onClick={() => setSelectedDeviceActivity(null)} className="text-slate-400 hover:text-white"><X className="w-5 h-5" /></button>
                    </div>
                    {selectedDeviceActivity.events.length === 0 ? (
                      <div className="text-slate-500 py-6 text-center">No telemetry events recorded for this device.</div>
                    ) : (
                      selectedDeviceActivity.events.map((ev: any) => (
                        <div key={ev.event_id} className="p-3 rounded-xl bg-slate-950 border border-slate-800 space-y-1">
                          <div className="flex justify-between">
                            <span className="font-bold text-cyan-300">{ev.event_type}</span>
                            <span className={`px-2 py-0.5 rounded border text-[10px] ${SEVERITY_BADGE[ev.severity] || SEVERITY_BADGE.INFO}`}>{ev.severity}</span>
                          </div>
                          <div className="text-slate-300">{ev.description}</div>
                          <div className="text-slate-500 text-[10px]">{new Date(ev.created_at).toLocaleString()}</div>
                        </div>
                      ))
                    )}
                  </div>
                </div>
              )}
            </div>
          )}

          {/* =============================================================== */}
          {/* 4. THREAT INTELLIGENCE                                          */}
          {/* =============================================================== */}
          {activeTab === 'threat_intel' && (
            <div className="space-y-4">
              <div className="flex flex-wrap items-center justify-between gap-3">
                <div>
                  <h2 className="text-lg font-bold font-mono text-white">THREAT INTELLIGENCE IOC REPOSITORY</h2>
                  <p className="text-xs font-mono text-slate-400">
                    Active Indicators: {threatIndicators.filter((i) => i.is_active).length} / {threatIndicators.length}
                    {feedHealth?.last_sync ? ` • Last Feed Sync: ${new Date(feedHealth.last_sync).toLocaleString()}` : ''}
                  </p>
                </div>
                <button
                  onClick={() => setShowAddIndicator(true)}
                  className="px-3.5 py-2 rounded-xl bg-cyan-500 hover:bg-cyan-400 text-black font-bold text-xs font-mono flex items-center gap-1.5 cursor-pointer"
                >
                  <Plus className="w-4 h-4" />
                  <span>Add Indicator</span>
                </button>
              </div>

              <div className="overflow-x-auto rounded-2xl border border-cyan-500/20 bg-[#0A1328]/75">
                <table className="w-full text-left text-xs font-mono">
                  <thead className="bg-slate-950/80 border-b border-slate-800 text-slate-400 uppercase text-[10px]">
                    <tr>
                      <th className="p-3">Type</th>
                      <th className="p-3">Indicator</th>
                      <th className="p-3">Threat Category</th>
                      <th className="p-3">Source</th>
                      <th className="p-3">Confidence</th>
                      <th className="p-3">Status</th>
                      <th className="p-3 text-right">Action</th>
                    </tr>
                  </thead>
                  <tbody className="divide-y divide-slate-800/60">
                    {threatIndicators.length === 0 ? (
                      <tr><td colSpan={7} className="p-8 text-center text-slate-500">No threat indicators stored.</td></tr>
                    ) : (
                      threatIndicators.map((ind) => (
                        <tr key={ind.id} className="hover:bg-slate-800/30">
                          <td className="p-3 font-bold text-cyan-300">{ind.type}</td>
                          <td className="p-3 text-white max-w-xs truncate">{ind.value}</td>
                          <td className="p-3 text-amber-300">{ind.threat_type}</td>
                          <td className="p-3 text-slate-400">{ind.source}</td>
                          <td className="p-3 text-slate-200">{Math.round((ind.confidence || 0) * 100)}%</td>
                          <td className="p-3">
                            <span className={`px-2 py-0.5 rounded text-[10px] ${ind.is_active ? 'bg-emerald-500/20 text-emerald-400' : 'bg-slate-800 text-slate-500'}`}>
                              {ind.is_active ? 'ACTIVE' : 'INACTIVE'}
                            </span>
                          </td>
                          <td className="p-3 text-right">
                            {ind.is_active && (
                              <button
                                onClick={() => handleDeactivateIndicator(ind.id)}
                                className="px-2 py-1 rounded bg-rose-500/15 hover:bg-rose-500/25 text-rose-300 cursor-pointer"
                              >
                                <Trash2 className="w-3.5 h-3.5 inline" />
                              </button>
                            )}
                          </td>
                        </tr>
                      ))
                    )}
                  </tbody>
                </table>
              </div>

              {showAddIndicator && (
                <div className="fixed inset-0 z-50 bg-black/75 backdrop-blur-sm flex items-center justify-center p-4">
                  <div className="w-full max-w-md rounded-2xl bg-[#0A1328] border border-cyan-500/40 p-6 font-mono text-xs space-y-4">
                    <div className="flex justify-between items-center">
                      <h3 className="text-sm font-bold text-white">Add Verified Threat Indicator</h3>
                      <button onClick={() => setShowAddIndicator(false)} className="text-slate-400 hover:text-white"><X className="w-5 h-5" /></button>
                    </div>
                    <form onSubmit={handleAddIndicator} className="space-y-3">
                      <select
                        value={newIndicatorForm.indicator_type}
                        onChange={(e) => setNewIndicatorForm({ ...newIndicatorForm, indicator_type: e.target.value })}
                        className="w-full px-3 py-2 rounded-lg bg-slate-950 border border-slate-800 text-white"
                      >
                        <option value="URL">URL</option>
                        <option value="DOMAIN">DOMAIN</option>
                        <option value="IP">IP</option>
                        <option value="HASH">HASH</option>
                      </select>
                      <input
                        type="text"
                        required
                        placeholder="Indicator value (e.g. https://phish.example)"
                        value={newIndicatorForm.indicator_value}
                        onChange={(e) => setNewIndicatorForm({ ...newIndicatorForm, indicator_value: e.target.value })}
                        className="w-full px-3 py-2 rounded-lg bg-slate-950 border border-slate-800 text-white"
                      />
                      <input
                        type="text"
                        required
                        placeholder="Threat type (e.g. PHISHING, MALWARE)"
                        value={newIndicatorForm.threat_type}
                        onChange={(e) => setNewIndicatorForm({ ...newIndicatorForm, threat_type: e.target.value })}
                        className="w-full px-3 py-2 rounded-lg bg-slate-950 border border-slate-800 text-white"
                      />
                      <button type="submit" className="w-full py-2.5 rounded-lg bg-cyan-500 hover:bg-cyan-400 text-black font-bold cursor-pointer">
                        SAVE INDICATOR
                      </button>
                    </form>
                  </div>
                </div>
              )}
            </div>
          )}

          {/* =============================================================== */}
          {/* 5. SMS PROTECTION                                               */}
          {/* =============================================================== */}
          {activeTab === 'sms_protection' && (
            <div className="space-y-6">
              <div>
                <h2 className="text-lg font-bold font-mono text-white">SMS PROTECTION DASHBOARD</h2>
                <p className="text-xs font-mono text-cyan-300/80 mt-1">{smsData?.stats?.note || 'Privacy-preserving SMS fraud analysis telemetry.'}</p>
              </div>
              <div className="grid grid-cols-2 sm:grid-cols-3 lg:grid-cols-6 gap-4 font-mono">
                {[
                  { label: 'Total Analyzed', val: smsData?.stats?.total_analyzed ?? 0 },
                  { label: 'Suspicious Detected', val: smsData?.stats?.suspicious_detected ?? 0 },
                  { label: 'High Risk', val: smsData?.stats?.high_risk ?? 0 },
                  { label: 'Medium Risk', val: smsData?.stats?.medium_risk ?? 0 },
                  { label: 'Low Risk', val: smsData?.stats?.low_risk ?? 0 },
                  { label: 'Warnings Issued', val: smsData?.stats?.warnings_generated ?? 0 },
                ].map((c) => (
                  <div key={c.label} className="p-4 rounded-2xl bg-[#0A1328]/75 border border-cyan-500/20">
                    <div className="text-[10px] text-slate-400 uppercase">{c.label}</div>
                    <div className="text-2xl font-bold text-white mt-1">{c.val}</div>
                  </div>
                ))}
              </div>
              <div className="overflow-x-auto rounded-2xl border border-cyan-500/20 bg-[#0A1328]/75">
                <table className="w-full text-left text-xs font-mono">
                  <thead className="bg-slate-950/80 border-b border-slate-800 text-slate-400 uppercase text-[10px]">
                    <tr>
                      <th className="p-3">Time</th>
                      <th className="p-3">User / Device</th>
                      <th className="p-3">Category</th>
                      <th className="p-3">Risk Score</th>
                      <th className="p-3">Reason</th>
                      <th className="p-3">Action</th>
                    </tr>
                  </thead>
                  <tbody className="divide-y divide-slate-800/60">
                    {(smsData?.recent_analyses || []).length === 0 ? (
                      <tr><td colSpan={6} className="p-8 text-center text-slate-500">No SMS analyses recorded yet.</td></tr>
                    ) : (
                      smsData.recent_analyses.map((s: any) => (
                        <tr key={s.id} className="hover:bg-slate-800/30">
                          <td className="p-3 text-slate-400 whitespace-nowrap">{new Date(s.analyzed_at).toLocaleString()}</td>
                          <td className="p-3 text-cyan-300">{s.username || s.device_name || s.device_id}</td>
                          <td className="p-3 text-white">{s.fraud_category}</td>
                          <td className="p-3"><span className={`px-2 py-0.5 rounded border text-[10px] ${SEVERITY_BADGE[s.risk_level] || SEVERITY_BADGE.INFO}`}>{s.risk_level} ({Math.round(s.risk_score)})</span></td>
                          <td className="p-3 text-slate-300 max-w-xs truncate">{(s.detection_reasons || []).join(', ') || '—'}</td>
                          <td className="p-3 text-amber-300">{s.status}</td>
                        </tr>
                      ))
                    )}
                  </tbody>
                </table>
              </div>
            </div>
          )}

          {/* =============================================================== */}
          {/* 6. CALL PROTECTION                                              */}
          {/* =============================================================== */}
          {activeTab === 'call_protection' && (
            <div className="space-y-6">
              <div>
                <h2 className="text-lg font-bold font-mono text-white">CALL PROTECTION DASHBOARD</h2>
                <p className="text-xs font-mono text-cyan-300/80 mt-1">{callsData?.stats?.note}</p>
              </div>
              <div className="grid grid-cols-2 sm:grid-cols-4 gap-4 font-mono">
                {[
                  { label: 'Numbers Tracked', val: callsData?.stats?.total_numbers_tracked ?? 0 },
                  { label: 'High-Risk Numbers', val: callsData?.stats?.high_risk_numbers ?? 0 },
                  { label: 'Call Events', val: callsData?.stats?.call_events_count ?? 0 },
                  { label: 'Call Complaints', val: callsData?.stats?.call_complaints_count ?? 0 },
                ].map((c) => (
                  <div key={c.label} className="p-4 rounded-2xl bg-[#0A1328]/75 border border-cyan-500/20">
                    <div className="text-[10px] text-slate-400 uppercase">{c.label}</div>
                    <div className="text-2xl font-bold text-white mt-1">{c.val}</div>
                  </div>
                ))}
              </div>
              <div className="overflow-x-auto rounded-2xl border border-cyan-500/20 bg-[#0A1328]/75">
                <table className="w-full text-left text-xs font-mono">
                  <thead className="bg-slate-950/80 border-b border-slate-800 text-slate-400 uppercase text-[10px]">
                    <tr>
                      <th className="p-3">Phone Number</th>
                      <th className="p-3">Risk Level</th>
                      <th className="p-3">Category</th>
                      <th className="p-3">Reports</th>
                      <th className="p-3">Source</th>
                      <th className="p-3">Last Reported</th>
                    </tr>
                  </thead>
                  <tbody className="divide-y divide-slate-800/60">
                    {(callsData?.phone_reputations || []).length === 0 ? (
                      <tr><td colSpan={6} className="p-8 text-center text-slate-500">No suspicious call records tracked yet.</td></tr>
                    ) : (
                      callsData.phone_reputations.map((p: any) => (
                        <tr key={p.id} className="hover:bg-slate-800/30">
                          <td className="p-3 font-bold text-white">{p.phone_number}</td>
                          <td className="p-3"><span className={`px-2 py-0.5 rounded border text-[10px] ${SEVERITY_BADGE[p.risk_level] || SEVERITY_BADGE.INFO}`}>{p.risk_level}</span></td>
                          <td className="p-3 text-amber-300">{p.fraud_category || 'UNKNOWN'}</td>
                          <td className="p-3 text-slate-300">{p.report_count}</td>
                          <td className="p-3 text-slate-400">{p.source}</td>
                          <td className="p-3 text-slate-500">{new Date(p.last_reported_at).toLocaleString()}</td>
                        </tr>
                      ))
                    )}
                  </tbody>
                </table>
              </div>
            </div>
          )}

          {/* =============================================================== */}
          {/* 7. WEBSITE & PHISHING PROTECTION                                */}
          {/* =============================================================== */}
          {activeTab === 'browser_protection' && (
            <div className="space-y-6">
              <div className="flex flex-wrap items-center justify-between gap-3">
                <div>
                  <h2 className="text-lg font-bold font-mono text-white">WEBSITE & PHISHING PROTECTION</h2>
                  <p className="text-xs font-mono text-slate-400">
                    AI Model: {browserData?.stats?.model_version || '1.0.0'} • Threat Intel: {browserData?.stats?.threat_intel_status || 'ONLINE'}
                  </p>
                </div>
                <div className="flex flex-wrap gap-2 font-mono text-xs">
                  <input
                    type="text"
                    value={browserSearch}
                    onChange={(e) => setBrowserSearch(e.target.value)}
                    placeholder="Search domain, URL, or reason..."
                    className="px-3 py-2 rounded-xl bg-slate-950 border border-slate-800 text-white w-56 focus:border-cyan-400 focus:outline-none"
                  />
                  <select
                    value={browserSeverity}
                    onChange={(e) => setBrowserSeverity(e.target.value)}
                    className="px-3 py-2 rounded-xl bg-slate-950 border border-slate-800 text-slate-200"
                  >
                    <option value="">All Severities</option>
                    <option value="CRITICAL">CRITICAL</option>
                    <option value="HIGH">HIGH</option>
                    <option value="MEDIUM">MEDIUM</option>
                    <option value="LOW">LOW</option>
                    <option value="SAFE">SAFE</option>
                  </select>
                </div>
              </div>

              <div className="grid grid-cols-2 sm:grid-cols-3 lg:grid-cols-6 gap-4 font-mono">
                {[
                  { label: 'Total URL Scans', val: browserData?.stats?.total_url_analyses ?? 0 },
                  { label: 'Malicious Detected', val: browserData?.stats?.malicious_urls_detected ?? 0 },
                  { label: 'Domains Blocked', val: browserData?.stats?.domains_blocked ?? 0 },
                  { label: 'Active URL IoCs', val: browserData?.stats?.active_malicious_domains ?? 0 },
                  { label: 'Model Version', val: `v${browserData?.stats?.model_version ?? '1.0.0'}` },
                  { label: 'Intel Feed', val: browserData?.stats?.threat_intel_status ?? 'ONLINE' },
                ].map((c) => (
                  <div key={c.label} className="p-4 rounded-2xl bg-[#0A1328]/75 border border-cyan-500/20">
                    <div className="text-[10px] text-slate-400 uppercase">{c.label}</div>
                    <div className="text-xl font-bold text-white mt-1 truncate">{c.val}</div>
                  </div>
                ))}
              </div>

              <div className="grid grid-cols-1 lg:grid-cols-2 gap-6">
                <div className="p-5 rounded-2xl bg-[#0A1328]/75 border border-cyan-500/20 space-y-3">
                  <h3 className="text-sm font-bold font-mono text-white">RISK-LEVEL DISTRIBUTION</h3>
                  <CyberDonutChart
                    centerLabel="URL EVENTS"
                    segments={[
                      { label: 'CRITICAL', value: browserData?.risk_level_distribution?.CRITICAL ?? 0, color: '#F43F5E' },
                      { label: 'HIGH', value: browserData?.risk_level_distribution?.HIGH ?? 0, color: '#FB923C' },
                      { label: 'MEDIUM', value: browserData?.risk_level_distribution?.MEDIUM ?? 0, color: '#FBBF24' },
                      { label: 'LOW/SAFE/INFO', value: (browserData?.risk_level_distribution?.LOW ?? 0) + (browserData?.risk_level_distribution?.SAFE ?? 0) + (browserData?.risk_level_distribution?.INFO ?? 0), color: '#10B981' },
                    ]}
                  />
                </div>

                <div className="p-5 rounded-2xl bg-[#0A1328]/75 border border-cyan-500/20 space-y-3">
                  <h3 className="text-sm font-bold font-mono text-white">DEVICE WEB PROTECTION STATUS</h3>
                  {(browserData?.device_web_status || []).length === 0 ? (
                    <div className="py-6 text-center text-xs font-mono text-slate-500">No devices registered yet.</div>
                  ) : (
                    <div className="space-y-2 max-h-48 overflow-y-auto font-mono text-xs">
                      {browserData.device_web_status.map((d: any) => (
                        <div key={d.device_id} className="p-2.5 rounded-xl bg-slate-950 border border-slate-800 flex justify-between items-center">
                          <span className="text-white truncate max-w-[55%]">{d.device_name}</span>
                          <span className="text-cyan-300 text-[11px]">{d.browser_protection} • {d.status}</span>
                        </div>
                      ))}
                    </div>
                  )}
                </div>
              </div>

              <div className="overflow-x-auto rounded-2xl border border-cyan-500/20 bg-[#0A1328]/75">
                <table className="w-full text-left text-xs font-mono">
                  <thead className="bg-slate-950/80 border-b border-slate-800 text-slate-400 uppercase text-[10px]">
                    <tr>
                      <th className="p-3">Timestamp</th>
                      <th className="p-3">User / Device</th>
                      <th className="p-3">Domain / Indicator</th>
                      <th className="p-3">Score & Severity</th>
                      <th className="p-3">Verification</th>
                      <th className="p-3 text-right">Review</th>
                    </tr>
                  </thead>
                  <tbody className="divide-y divide-slate-800/60">
                    {(browserData?.recent_events || []).length === 0 ? (
                      <tr><td colSpan={6} className="p-8 text-center text-slate-500">No website or browser protection events recorded yet.</td></tr>
                    ) : (
                      browserData.recent_events.map((ev: any) => (
                        <tr key={ev.event_id} className="hover:bg-slate-800/30">
                          <td className="p-3 text-slate-400 whitespace-nowrap">{new Date(ev.created_at).toLocaleString()}</td>
                          <td className="p-3 text-cyan-300">{ev.username || ev.device_id || 'System'}</td>
                          <td className="p-3">
                            <div className="text-white max-w-xs truncate">{ev.threat_indicator || '—'}</div>
                            <div className="text-[10px] text-slate-400 max-w-xs truncate">{ev.detection_reason}</div>
                          </td>
                          <td className="p-3">
                            <span className={`px-2 py-0.5 rounded border text-[10px] ${SEVERITY_BADGE[ev.severity] || SEVERITY_BADGE.INFO}`}>
                              {ev.severity} ({ev.risk_score})
                            </span>
                          </td>
                          <td className="p-3 text-amber-300 text-[11px]">{ev.verification_status || 'UNVERIFIED'}</td>
                          <td className="p-3 text-right space-x-1.5 whitespace-nowrap">
                            <button
                              onClick={async () => {
                                await apiService.reviewAdminBrowserEvent(adminKey, ev.event_id, 'CONFIRMED_MALICIOUS');
                                showToast('Marked as Confirmed Malicious');
                                loadTabData('browser_protection', adminKey);
                              }}
                              className="px-2 py-1 rounded bg-rose-500/20 text-rose-300 cursor-pointer"
                            >
                              Confirm
                            </button>
                            <button
                              onClick={async () => {
                                await apiService.reviewAdminBrowserEvent(adminKey, ev.event_id, 'FALSE_POSITIVE');
                                showToast('Marked as False Positive');
                                loadTabData('browser_protection', adminKey);
                              }}
                              className="px-2 py-1 rounded bg-emerald-500/20 text-emerald-300 cursor-pointer"
                            >
                              False Pos
                            </button>
                          </td>
                        </tr>
                      ))
                    )}
                  </tbody>
                </table>
              </div>

              <div className="p-5 rounded-2xl bg-[#0A1328]/75 border border-cyan-500/20 space-y-3">
                <h3 className="text-sm font-bold font-mono text-white">
                  USER-REPORTED MALICIOUS WEBSITES ({(browserData?.user_reported_websites || []).length})
                </h3>
                {(browserData?.user_reported_websites || []).length === 0 ? (
                  <div className="py-4 text-center text-xs font-mono text-slate-500">No user-reported malicious URLs submitted yet.</div>
                ) : (
                  <div className="space-y-2 font-mono text-xs">
                    {browserData.user_reported_websites.map((u: any) => (
                      <div key={u.id} className="p-3 rounded-xl bg-slate-950 border border-slate-800 flex justify-between items-center">
                        <span className="text-white truncate max-w-[65%]">{u.indicator_value}</span>
                        <span className="text-amber-300">{u.threat_type} • {u.source}</span>
                      </div>
                    ))}
                  </div>
                )}
              </div>
            </div>
          )}

          {/* =============================================================== */}
          {/* 8. WHATSAPP PROTECTION                                          */}
          {/* =============================================================== */}
          {activeTab === 'whatsapp_protection' && (
            <div className="space-y-6">
              <div className="p-4 rounded-2xl bg-emerald-950/20 border border-emerald-500/30 font-mono text-xs text-emerald-200">
                <span className="font-bold block mb-1">PRIVACY BOUNDARY NOTICE</span>
                {whatsappData?.stats?.privacy_notice || 'User-submitted WhatsApp scam reports and shared-link scans only. Private chats are never accessed automatically.'}
              </div>
              <div className="grid grid-cols-1 sm:grid-cols-3 gap-4 font-mono">
                <div className="p-4 rounded-2xl bg-[#0A1328]/75 border border-cyan-500/20">
                  <div className="text-[10px] text-slate-400 uppercase">User-Submitted Reports</div>
                  <div className="text-2xl font-bold text-white mt-1">{whatsappData?.stats?.user_submitted_reports ?? 0}</div>
                </div>
                <div className="p-4 rounded-2xl bg-[#0A1328]/75 border border-cyan-500/20">
                  <div className="text-[10px] text-slate-400 uppercase">Shared-Link Detections</div>
                  <div className="text-2xl font-bold text-white mt-1">{whatsappData?.stats?.detected_events ?? 0}</div>
                </div>
                <div className="p-4 rounded-2xl bg-[#0A1328]/75 border border-cyan-500/20">
                  <div className="text-[10px] text-slate-400 uppercase">Related Complaints</div>
                  <div className="text-2xl font-bold text-white mt-1">{whatsappData?.stats?.related_complaints ?? 0}</div>
                </div>
              </div>
              <div className="overflow-x-auto rounded-2xl border border-cyan-500/20 bg-[#0A1328]/75">
                <table className="w-full text-left text-xs font-mono">
                  <thead className="bg-slate-950/80 border-b border-slate-800 text-slate-400 uppercase text-[10px]">
                    <tr>
                      <th className="p-3">Source</th>
                      <th className="p-3">Indicator</th>
                      <th className="p-3">Category</th>
                      <th className="p-3">Severity</th>
                      <th className="p-3">Status</th>
                      <th className="p-3">Timestamp</th>
                    </tr>
                  </thead>
                  <tbody className="divide-y divide-slate-800/60">
                    {(whatsappData?.user_reports || []).length === 0 && (whatsappData?.detected_events || []).length === 0 ? (
                      <tr><td colSpan={6} className="p-8 text-center text-slate-500">No WhatsApp scam reports or link scans recorded yet.</td></tr>
                    ) : (
                      [...(whatsappData?.user_reports || []), ...(whatsappData?.detected_events || [])].map((item: any, idx: number) => (
                        <tr key={idx} className="hover:bg-slate-800/30">
                          <td className="p-3 text-cyan-300">{item.source}</td>
                          <td className="p-3 text-white">{item.indicator || item.threat_indicator || '—'}</td>
                          <td className="p-3 text-slate-300">{item.category || item.event_type}</td>
                          <td className="p-3"><span className={`px-2 py-0.5 rounded border text-[10px] ${SEVERITY_BADGE[item.severity] || SEVERITY_BADGE.INFO}`}>{item.severity}</span></td>
                          <td className="p-3 text-amber-300">{item.verified_status || 'LOGGED'}</td>
                          <td className="p-3 text-slate-400">{new Date(item.created_at).toLocaleString()}</td>
                        </tr>
                      ))
                    )}
                  </tbody>
                </table>
              </div>
            </div>
          )}

          {/* =============================================================== */}
          {/* 9. COMPLAINT MANAGEMENT                                         */}
          {/* =============================================================== */}
          {activeTab === 'complaints' && (
            <div className="space-y-4">
              <div className="flex flex-wrap items-center justify-between gap-3">
                <h2 className="text-lg font-bold font-mono text-white">CYBERCRIME COMPLAINT MANAGEMENT ({complaintsTotal})</h2>
                <div className="flex flex-wrap gap-2 font-mono text-xs">
                  <input
                    type="text"
                    value={complaintSearch}
                    onChange={(e) => setComplaintSearch(e.target.value)}
                    placeholder="Search ID, suspect, description..."
                    className="px-3 py-2 rounded-xl bg-slate-950 border border-slate-800 text-white w-60 focus:border-cyan-400 focus:outline-none"
                  />
                  <select
                    value={complaintStatusFilter}
                    onChange={(e) => setComplaintStatusFilter(e.target.value)}
                    className="px-3 py-2 rounded-xl bg-slate-950 border border-slate-800 text-slate-200"
                  >
                    <option value="">All Status</option>
                    <option value="NEW">New</option>
                    <option value="DRAFT">Draft</option>
                    <option value="OFFICIALLY_SUBMITTED">Submitted</option>
                    <option value="UNDER_REVIEW">Under Review</option>
                    <option value="INVESTIGATING">Investigating</option>
                    <option value="ESCALATED">Escalated</option>
                    <option value="RESOLVED">Resolved</option>
                    <option value="REJECTED">Rejected</option>
                  </select>
                </div>
              </div>

              <div className="overflow-x-auto rounded-2xl border border-cyan-500/20 bg-[#0A1328]/75">
                <table className="w-full text-left text-xs font-mono">
                  <thead className="bg-slate-950/80 border-b border-slate-800 text-slate-400 uppercase text-[10px]">
                    <tr>
                      <th className="p-3">Complaint ID</th>
                      <th className="p-3">User / Device</th>
                      <th className="p-3">Category & Suspect</th>
                      <th className="p-3">Loss (INR)</th>
                      <th className="p-3">Status</th>
                      <th className="p-3 text-right">Manage</th>
                    </tr>
                  </thead>
                  <tbody className="divide-y divide-slate-800/60">
                    {complaints.length === 0 ? (
                      <tr><td colSpan={6} className="p-8 text-center text-slate-500">No complaints submitted yet.</td></tr>
                    ) : (
                      complaints.map((c) => (
                        <tr key={c.complaint_id} className="hover:bg-slate-800/30">
                          <td className="p-3">
                            <div className="font-bold text-cyan-300">{c.complaint_id}</div>
                            <div className="text-[10px] text-slate-500">{new Date(c.created_at).toLocaleString()}</div>
                          </td>
                          <td className="p-3 text-slate-300">
                            <div>{c.username || 'Anonymous'}</div>
                            <div className="text-[10px] text-slate-500">{c.device_id || 'Web/No Device'}</div>
                          </td>
                          <td className="p-3">
                            <div className="text-white font-semibold">{c.complaint_category}</div>
                            <div className="text-[11px] text-amber-300 truncate max-w-xs">{c.suspect_identifier || c.description}</div>
                          </td>
                          <td className="p-3 text-rose-300 font-bold">₹{Number(c.financial_loss_inr || 0).toLocaleString()}</td>
                          <td className="p-3">
                            <span className="px-2 py-0.5 rounded bg-violet-500/20 text-violet-300 border border-violet-500/30 text-[10px]">
                              {c.status}
                            </span>
                          </td>
                          <td className="p-3 text-right">
                            <button
                              onClick={() => handleOpenComplaint(c)}
                              className="px-3 py-1 rounded-lg bg-cyan-500/15 hover:bg-cyan-500/25 text-cyan-300 border border-cyan-500/30 cursor-pointer"
                            >
                              Investigate
                            </button>
                          </td>
                        </tr>
                      ))
                    )}
                  </tbody>
                </table>
              </div>

              {selectedComplaint && (
                <div className="fixed inset-0 z-50 bg-black/75 backdrop-blur-sm flex items-center justify-center p-4">
                  <div className="w-full max-w-2xl max-h-[85vh] overflow-y-auto rounded-2xl bg-[#0A1328] border border-cyan-500/40 p-6 font-mono text-xs space-y-4">
                    <div className="flex justify-between items-center border-b border-slate-800 pb-3">
                      <h3 className="text-sm font-bold text-white">Complaint {selectedComplaint.complaint_id}</h3>
                      <button onClick={() => setSelectedComplaint(null)} className="text-slate-400 hover:text-white"><X className="w-5 h-5" /></button>
                    </div>
                    <div className="p-3 rounded-xl bg-slate-950 border border-slate-800 space-y-1.5 text-slate-300">
                      <div><span className="text-slate-500">Description:</span> {selectedComplaint.description}</div>
                      <div><span className="text-slate-500">Evidence:</span> {selectedComplaint.evidence_summary || 'None'}</div>
                      <div><span className="text-slate-500">Gov Verified:</span> {selectedComplaint.is_government_verified ? 'Yes' : 'No (Citizen/App Report)'}</div>
                    </div>
                    <form onSubmit={handleUpdateComplaint} className="space-y-3">
                      <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
                        <div>
                          <label className="block text-slate-400 mb-1">Status</label>
                          <select
                            value={complaintUpdateForm.status}
                            onChange={(e) => setComplaintUpdateForm({ ...complaintUpdateForm, status: e.target.value })}
                            className="w-full px-3 py-2 rounded-lg bg-slate-950 border border-slate-800 text-white"
                          >
                            <option value="NEW">New</option>
                            <option value="UNDER_REVIEW">Under Review</option>
                            <option value="INVESTIGATING">Investigating</option>
                            <option value="ESCALATED">Escalated</option>
                            <option value="RESOLVED">Resolved</option>
                            <option value="REJECTED">Rejected</option>
                          </select>
                        </div>
                        <div>
                          <label className="block text-slate-400 mb-1">Assigned Admin</label>
                          <input
                            type="text"
                            value={complaintUpdateForm.assigned_admin}
                            onChange={(e) => setComplaintUpdateForm({ ...complaintUpdateForm, assigned_admin: e.target.value })}
                            className="w-full px-3 py-2 rounded-lg bg-slate-950 border border-slate-800 text-white"
                          />
                        </div>
                      </div>
                      <div>
                        <label className="block text-slate-400 mb-1">Investigation Notes</label>
                        <textarea
                          rows={2}
                          value={complaintUpdateForm.official_notes}
                          onChange={(e) => setComplaintUpdateForm({ ...complaintUpdateForm, official_notes: e.target.value })}
                          className="w-full px-3 py-2 rounded-lg bg-slate-950 border border-slate-800 text-white"
                        />
                      </div>
                      <div>
                        <label className="block text-slate-400 mb-1">Resolution Details</label>
                        <textarea
                          rows={2}
                          value={complaintUpdateForm.resolution_details}
                          onChange={(e) => setComplaintUpdateForm({ ...complaintUpdateForm, resolution_details: e.target.value })}
                          className="w-full px-3 py-2 rounded-lg bg-slate-950 border border-slate-800 text-white"
                        />
                      </div>
                      <button type="submit" className="w-full py-2.5 rounded-lg bg-cyan-500 hover:bg-cyan-400 text-black font-bold cursor-pointer">
                        UPDATE COMPLAINT RECORD
                      </button>
                    </form>
                  </div>
                </div>
              )}
            </div>
          )}

          {/* =============================================================== */}
          {/* 10. NOTIFICATIONS                                               */}
          {/* =============================================================== */}
          {activeTab === 'notifications' && (
            <div className="grid grid-cols-1 lg:grid-cols-3 gap-6">
              <div className="p-5 rounded-2xl bg-[#0A1328]/75 border border-cyan-500/20 font-mono text-xs space-y-4">
                <h3 className="text-sm font-bold text-white">DISPATCH NOTIFICATION</h3>
                <form onSubmit={handleSendNotification} className="space-y-3">
                  <input
                    type="text"
                    required
                    placeholder="Notification Title"
                    value={notifForm.title}
                    onChange={(e) => setNotifForm({ ...notifForm, title: e.target.value })}
                    className="w-full px-3 py-2 rounded-lg bg-slate-950 border border-slate-800 text-white"
                  />
                  <textarea
                    rows={3}
                    required
                    placeholder="Alert or announcement message..."
                    value={notifForm.message}
                    onChange={(e) => setNotifForm({ ...notifForm, message: e.target.value })}
                    className="w-full px-3 py-2 rounded-lg bg-slate-950 border border-slate-800 text-white"
                  />
                  <div className="grid grid-cols-2 gap-2">
                    <select
                      value={notifForm.severity}
                      onChange={(e) => setNotifForm({ ...notifForm, severity: e.target.value })}
                      className="px-3 py-2 rounded-lg bg-slate-950 border border-slate-800 text-white"
                    >
                      <option value="INFO">INFO</option>
                      <option value="LOW">LOW</option>
                      <option value="MEDIUM">MEDIUM</option>
                      <option value="HIGH">HIGH</option>
                      <option value="CRITICAL">CRITICAL</option>
                    </select>
                    <select
                      value={notifForm.category}
                      onChange={(e) => setNotifForm({ ...notifForm, category: e.target.value })}
                      className="px-3 py-2 rounded-lg bg-slate-950 border border-slate-800 text-white"
                    >
                      <option value="ANNOUNCEMENT">Announcement</option>
                      <option value="SECURITY_ALERT">Security Alert</option>
                      <option value="APP_UPDATE">App Update</option>
                    </select>
                  </div>
                  <input
                    type="text"
                    placeholder="Target Device ID (leave empty for All Users)"
                    value={notifForm.target_device_id}
                    onChange={(e) => setNotifForm({ ...notifForm, target_device_id: e.target.value })}
                    className="w-full px-3 py-2 rounded-lg bg-slate-950 border border-slate-800 text-white"
                  />
                  <button type="submit" className="w-full py-2.5 rounded-lg bg-cyan-500 hover:bg-cyan-400 text-black font-bold flex items-center justify-center gap-2 cursor-pointer">
                    <Send className="w-4 h-4" />
                    <span>SEND NOTIFICATION</span>
                  </button>
                </form>
              </div>

              <div className="lg:col-span-2 p-5 rounded-2xl bg-[#0A1328]/75 border border-cyan-500/20 font-mono text-xs space-y-3">
                <h3 className="text-sm font-bold text-white">NOTIFICATION HISTORY ({notificationsList.length})</h3>
                {notificationsList.length === 0 ? (
                  <div className="p-8 text-center text-slate-500">No notifications dispatched yet.</div>
                ) : (
                  <div className="space-y-2 max-h-[500px] overflow-y-auto">
                    {notificationsList.map((n) => (
                      <div key={n.id} className="p-3 rounded-xl bg-slate-950 border border-slate-800 space-y-1">
                        <div className="flex justify-between items-center">
                          <span className="font-bold text-white">{n.title}</span>
                          <span className={`px-2 py-0.5 rounded border text-[10px] ${SEVERITY_BADGE[n.severity] || SEVERITY_BADGE.INFO}`}>
                            {n.severity} • {n.category}
                          </span>
                        </div>
                        <p className="text-slate-300">{n.message}</p>
                        <div className="text-[10px] text-slate-500 flex justify-between">
                          <span>Target: {n.device_id || 'All Users (Broadcast)'}</span>
                          <span>{new Date(n.created_at).toLocaleString()}</span>
                        </div>
                      </div>
                    ))}
                  </div>
                )}
              </div>
            </div>
          )}

          {/* =============================================================== */}
          {/* 11. APK RELEASES                                                */}
          {/* =============================================================== */}
          {activeTab === 'apk_releases' && (
            <div className="space-y-4">
              <div className="flex flex-wrap items-center justify-between gap-3">
                <h2 className="text-lg font-bold font-mono text-white">ANDROID APK RELEASE MANAGEMENT</h2>
                <button
                  onClick={() => setShowCreateApk(true)}
                  className="px-3.5 py-2 rounded-xl bg-cyan-500 hover:bg-cyan-400 text-black font-bold text-xs font-mono flex items-center gap-1.5 cursor-pointer"
                >
                  <Plus className="w-4 h-4" />
                  <span>Publish New APK Release</span>
                </button>
              </div>

              <div className="overflow-x-auto rounded-2xl border border-cyan-500/20 bg-[#0A1328]/75">
                <table className="w-full text-left text-xs font-mono">
                  <thead className="bg-slate-950/80 border-b border-slate-800 text-slate-400 uppercase text-[10px]">
                    <tr>
                      <th className="p-3">Version</th>
                      <th className="p-3">Release Notes</th>
                      <th className="p-3">Download URL</th>
                      <th className="p-3">Status</th>
                      <th className="p-3">Released</th>
                    </tr>
                  </thead>
                  <tbody className="divide-y divide-slate-800/60">
                    {apkReleases.length === 0 ? (
                      <tr><td colSpan={5} className="p-8 text-center text-slate-500">No APK releases published yet.</td></tr>
                    ) : (
                      apkReleases.map((r) => (
                        <tr key={r.id} className="hover:bg-slate-800/30">
                          <td className="p-3">
                            <div className="font-bold text-cyan-300">v{r.version_name} (Code {r.version_code})</div>
                            {r.is_mandatory_update && <span className="text-[10px] text-rose-400">Mandatory Update</span>}
                          </td>
                          <td className="p-3 text-slate-300 max-w-md">{r.release_notes}</td>
                          <td className="p-3 text-blue-400 max-w-xs truncate">{r.download_url}</td>
                          <td className="p-3">
                            <span className={`px-2 py-0.5 rounded text-[10px] font-bold ${r.status === 'ACTIVE' ? 'bg-emerald-500/20 text-emerald-400' : 'bg-slate-800 text-slate-400'}`}>
                              {r.status}
                            </span>
                          </td>
                          <td className="p-3 text-slate-400">{new Date(r.created_at).toLocaleDateString()}</td>
                        </tr>
                      ))
                    )}
                  </tbody>
                </table>
              </div>

              {showCreateApk && (
                <div className="fixed inset-0 z-50 bg-black/75 backdrop-blur-sm flex items-center justify-center p-4">
                  <div className="w-full max-w-md rounded-2xl bg-[#0A1328] border border-cyan-500/40 p-6 font-mono text-xs space-y-4">
                    <div className="flex justify-between items-center">
                      <h3 className="text-sm font-bold text-white">Publish APK Release</h3>
                      <button onClick={() => setShowCreateApk(false)} className="text-slate-400 hover:text-white"><X className="w-5 h-5" /></button>
                    </div>
                    <form onSubmit={handleCreateApkRelease} className="space-y-3">
                      <div className="grid grid-cols-2 gap-2">
                        <input
                          type="text"
                          required
                          placeholder="Version Name (e.g. 1.1.0)"
                          value={apkForm.version_name}
                          onChange={(e) => setApkForm({ ...apkForm, version_name: e.target.value })}
                          className="px-3 py-2 rounded-lg bg-slate-950 border border-slate-800 text-white"
                        />
                        <input
                          type="number"
                          required
                          min={1}
                          placeholder="Version Code"
                          value={apkForm.version_code}
                          onChange={(e) => setApkForm({ ...apkForm, version_code: parseInt(e.target.value, 10) || 1 })}
                          className="px-3 py-2 rounded-lg bg-slate-950 border border-slate-800 text-white"
                        />
                      </div>
                      <input
                        type="url"
                        required
                        placeholder="Signed APK Download URL (https://...)"
                        value={apkForm.download_url}
                        onChange={(e) => setApkForm({ ...apkForm, download_url: e.target.value })}
                        className="w-full px-3 py-2 rounded-lg bg-slate-950 border border-slate-800 text-white"
                      />
                      <input
                        type="text"
                        placeholder="SHA-256 Checksum (optional)"
                        value={apkForm.sha256_checksum}
                        onChange={(e) => setApkForm({ ...apkForm, sha256_checksum: e.target.value })}
                        className="w-full px-3 py-2 rounded-lg bg-slate-950 border border-slate-800 text-white"
                      />
                      <textarea
                        rows={3}
                        required
                        placeholder="Release notes..."
                        value={apkForm.release_notes}
                        onChange={(e) => setApkForm({ ...apkForm, release_notes: e.target.value })}
                        className="w-full px-3 py-2 rounded-lg bg-slate-950 border border-slate-800 text-white"
                      />
                      <label className="flex items-center gap-2 text-slate-300">
                        <input
                          type="checkbox"
                          checked={apkForm.is_mandatory_update}
                          onChange={(e) => setApkForm({ ...apkForm, is_mandatory_update: e.target.checked })}
                        />
                        <span>Mandatory Security Update</span>
                      </label>
                      <button type="submit" className="w-full py-2.5 rounded-lg bg-cyan-500 hover:bg-cyan-400 text-black font-bold cursor-pointer">
                        PUBLISH RELEASE
                      </button>
                    </form>
                  </div>
                </div>
              )}
            </div>
          )}

          {/* =============================================================== */}
          {/* 12. ANALYTICS                                                   */}
          {/* =============================================================== */}
          {activeTab === 'analytics' && (
            <div className="space-y-6">
              <div className="flex flex-wrap items-center justify-between gap-3">
                <h2 className="text-lg font-bold font-mono text-white">PLATFORM & THREAT ANALYTICS</h2>
                <div className="flex items-center gap-2 font-mono text-xs">
                  {[7, 14, 30, 90].map((d) => (
                    <button
                      key={d}
                      onClick={() => setAnalyticsDays(d)}
                      className={`px-3 py-1.5 rounded-lg border cursor-pointer ${analyticsDays === d ? 'bg-cyan-500/20 border-cyan-400 text-cyan-300' : 'border-slate-800 text-slate-400'}`}
                    >
                      {d}D
                    </button>
                  ))}
                  <button
                    onClick={exportAnalyticsCsv}
                    className="px-3 py-1.5 rounded-lg bg-slate-900 border border-slate-700 hover:border-cyan-400 text-cyan-300 flex items-center gap-1.5 cursor-pointer"
                  >
                    <Download className="w-3.5 h-3.5" />
                    <span>Export CSV</span>
                  </button>
                </div>
              </div>

              <div className="grid grid-cols-2 sm:grid-cols-4 gap-4 font-mono">
                <div className="p-4 rounded-2xl bg-[#0A1328]/75 border border-cyan-500/20">
                  <div className="text-[10px] text-slate-400 uppercase">DAU / WAU / MAU</div>
                  <div className="text-xl font-bold text-white mt-1">
                    {analyticsData?.user_analytics?.daily_active_users ?? 0} / {analyticsData?.user_analytics?.weekly_active_users ?? 0} / {analyticsData?.user_analytics?.monthly_active_users ?? 0}
                  </div>
                </div>
                <div className="p-4 rounded-2xl bg-[#0A1328]/75 border border-cyan-500/20">
                  <div className="text-[10px] text-slate-400 uppercase">Threats ({analyticsDays}d)</div>
                  <div className="text-xl font-bold text-rose-400 mt-1">{analyticsData?.threat_analytics?.total_threats_window ?? 0}</div>
                </div>
                <div className="p-4 rounded-2xl bg-[#0A1328]/75 border border-cyan-500/20">
                  <div className="text-[10px] text-slate-400 uppercase">Warnings Generated</div>
                  <div className="text-xl font-bold text-amber-300 mt-1">{analyticsData?.protection_analytics?.warnings_generated ?? 0}</div>
                </div>
                <div className="p-4 rounded-2xl bg-[#0A1328]/75 border border-cyan-500/20">
                  <div className="text-[10px] text-slate-400 uppercase">Confirmed Prevention</div>
                  <div className="text-xl font-bold text-emerald-400 mt-1">{analyticsData?.protection_analytics?.prevention_actions_recorded ?? 0}</div>
                </div>
              </div>

              <div className="grid grid-cols-1 lg:grid-cols-3 gap-6">
                <div className="lg:col-span-2 p-5 rounded-2xl bg-[#0A1328]/75 border border-cyan-500/20 space-y-3">
                  <h3 className="text-sm font-bold font-mono text-white">THREAT TREND ({analyticsDays} DAYS)</h3>
                  <CyberLineChart data={analyticsData?.trends || []} valueKey="threats" accentColor="#F43F5E" />
                </div>
                <div className="p-5 rounded-2xl bg-[#0A1328]/75 border border-cyan-500/20 space-y-3">
                  <h3 className="text-sm font-bold font-mono text-white">SEVERITY BREAKDOWN</h3>
                  <CyberDonutChart
                    centerLabel="EVENTS"
                    segments={[
                      { label: 'CRITICAL', value: analyticsData?.threat_analytics?.by_severity?.CRITICAL ?? 0, color: '#F43F5E' },
                      { label: 'HIGH', value: analyticsData?.threat_analytics?.by_severity?.HIGH ?? 0, color: '#FB923C' },
                      { label: 'MEDIUM', value: analyticsData?.threat_analytics?.by_severity?.MEDIUM ?? 0, color: '#FBBF24' },
                      { label: 'LOW/INFO', value: (analyticsData?.threat_analytics?.by_severity?.LOW ?? 0) + (analyticsData?.threat_analytics?.by_severity?.INFO ?? 0), color: '#00F0FF' },
                    ]}
                  />
                </div>
              </div>

              <div className="p-5 rounded-2xl bg-[#0A1328]/75 border border-cyan-500/20 space-y-3">
                <h3 className="text-sm font-bold font-mono text-white">THREATS BY CATEGORY</h3>
                <CyberBarChart
                  items={Object.entries(analyticsData?.threat_analytics?.by_category || {}).map(([k, v]) => ({
                    label: k,
                    value: Number(v),
                  }))}
                />
              </div>
            </div>
          )}

          {/* =============================================================== */}
          {/* 13. SYSTEM HEALTH (+ AI MODEL MONITOR + DIAGNOSTICS)            */}
          {/* =============================================================== */}
          {activeTab === 'system_health' && (
            <div className="space-y-6">
              <div className="flex flex-wrap gap-2 font-mono text-xs border-b border-slate-800 pb-3">
                {[
                  { id: 'health', label: 'System Health' },
                  { id: 'models', label: 'AI Model Monitor' },
                  { id: 'diagnostics', label: 'Deep Diagnostics' },
                ].map((st) => (
                  <button
                    key={st.id}
                    onClick={() => setHealthSubTab(st.id as any)}
                    className={`px-3.5 py-2 rounded-xl border cursor-pointer ${
                      healthSubTab === st.id ? 'bg-cyan-500/15 border-cyan-400 text-cyan-300' : 'border-slate-800 text-slate-400'
                    }`}
                  >
                    {st.label}
                  </button>
                ))}
              </div>

              {healthSubTab === 'health' && (
                <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-4 font-mono text-xs">
                  {[
                    { name: 'Backend Availability', status: backendOnline ? 'Operational' : 'Offline' },
                    { name: 'Database Connectivity', status: diagnostics?.database?.status === 'HEALTHY' ? 'Operational' : (diagnostics?.database?.status || 'Unknown') },
                    { name: 'DB Ping Latency', status: diagnostics?.database?.latency_ms != null ? `${diagnostics.database.latency_ms} ms` : 'Not Available' },
                    { name: 'SSE Live Stream', status: streamConnected ? 'Operational' : 'Standby' },
                    { name: 'AI Detection Service', status: modelsData?.total_deployed_models ? 'Operational' : 'Unknown' },
                    { name: 'API Error Rate', status: diagnostics?.runtime?.error_rate_percent != null ? `${diagnostics.runtime.error_rate_percent}%` : '0%' },
                    { name: 'P95 API Latency', status: diagnostics?.runtime?.p95_latency_ms != null ? `${diagnostics.runtime.p95_latency_ms} ms` : 'Not Available' },
                    { name: 'Last Checked', status: diagnostics?.timestamp ? new Date(diagnostics.timestamp).toLocaleTimeString() : 'Just now' },
                  ].map((item) => (
                    <div key={item.name} className="p-4 rounded-2xl bg-[#0A1328]/75 border border-cyan-500/20">
                      <div className="text-[10px] text-slate-400 uppercase">{item.name}</div>
                      <div className="text-lg font-bold text-cyan-300 mt-1">{item.status}</div>
                    </div>
                  ))}
                </div>
              )}

              {healthSubTab === 'models' && (
                <div className="grid grid-cols-1 md:grid-cols-3 gap-4 font-mono text-xs">
                  {(modelsData?.models || []).map((m: any) => (
                    <div key={m.model_id} className="p-5 rounded-2xl bg-[#0A1328]/75 border border-cyan-500/20 space-y-2.5">
                      <div className="flex justify-between items-center border-b border-slate-800 pb-2">
                        <span className="font-bold text-white">{m.model_id}</span>
                        <span className="px-2 py-0.5 rounded bg-emerald-500/20 text-emerald-400 text-[10px]">{m.deployment_status}</span>
                      </div>
                      <div><span className="text-slate-500">Version:</span> <span className="text-cyan-300">{m.model_version}</span></div>
                      <div><span className="text-slate-500">Algorithm:</span> <span className="text-slate-200">{m.model_type}</span></div>
                      <div><span className="text-slate-500">Evaluated:</span> <span className="text-slate-200">{m.evaluation_date || 'Not Available'}</span></div>
                      <div><span className="text-slate-500">F1 Score:</span> <span className="text-emerald-400">{m.metrics?.f1_score ?? 'Not Available'}</span></div>
                      <div><span className="text-slate-500">Accuracy:</span> <span className="text-white">{m.metrics?.accuracy ?? 'Not Available'}</span></div>
                    </div>
                  ))}
                </div>
              )}

              {healthSubTab === 'diagnostics' && (
                <div className="p-5 rounded-2xl bg-[#0A1328]/75 border border-cyan-500/20 font-mono text-xs">
                  <pre className="text-cyan-200 overflow-x-auto">{JSON.stringify(diagnostics, null, 2)}</pre>
                </div>
              )}
            </div>
          )}

          {/* =============================================================== */}
          {/* 14. INCIDENT MANAGEMENT (+ EVENTS + LIVE SOC FEED)              */}
          {/* =============================================================== */}
          {activeTab === 'incidents' && (
            <div className="space-y-4">
              <div className="flex flex-wrap items-center justify-between gap-3">
                <div className="flex flex-wrap gap-2 font-mono text-xs">
                  {[
                    { id: 'incidents', label: 'Incidents' },
                    { id: 'events', label: 'Security Events' },
                    { id: 'live_feed', label: 'Live SOC Feed (SSE)' },
                  ].map((st) => (
                    <button
                      key={st.id}
                      onClick={() => setIncidentSubTab(st.id as any)}
                      className={`px-3.5 py-2 rounded-xl border cursor-pointer ${
                        incidentSubTab === st.id ? 'bg-cyan-500/15 border-cyan-400 text-cyan-300' : 'border-slate-800 text-slate-400'
                      }`}
                    >
                      {st.label}
                    </button>
                  ))}
                </div>

                {incidentSubTab === 'incidents' && (
                  <button
                    onClick={() => setShowCreateIncident(true)}
                    className="px-3.5 py-2 rounded-xl bg-cyan-500 hover:bg-cyan-400 text-black font-bold text-xs font-mono flex items-center gap-1.5 cursor-pointer"
                  >
                    <Plus className="w-4 h-4" />
                    <span>Create Incident</span>
                  </button>
                )}
              </div>

              {incidentSubTab === 'incidents' && (
                <div className="overflow-x-auto rounded-2xl border border-cyan-500/20 bg-[#0A1328]/75">
                  <table className="w-full text-left text-xs font-mono">
                    <thead className="bg-slate-950/80 border-b border-slate-800 text-slate-400 uppercase text-[10px]">
                      <tr>
                        <th className="p-3">Incident #</th>
                        <th className="p-3">Title & Summary</th>
                        <th className="p-3">Severity</th>
                        <th className="p-3">Status</th>
                        <th className="p-3 text-right">Actions</th>
                      </tr>
                    </thead>
                    <tbody className="divide-y divide-slate-800/60">
                      {incidents.length === 0 ? (
                        <tr><td colSpan={5} className="p-8 text-center text-slate-500">No security incidents recorded.</td></tr>
                      ) : (
                        incidents.map((inc) => (
                          <tr key={inc.id} className="hover:bg-slate-800/30">
                            <td className="p-3 font-bold text-cyan-300">{inc.incident_number}</td>
                            <td className="p-3">
                              <div className="text-white font-semibold">{inc.title}</div>
                              <div className="text-[11px] text-slate-400 max-w-md truncate">{inc.summary}</div>
                            </td>
                            <td className="p-3"><span className={`px-2 py-0.5 rounded border text-[10px] ${SEVERITY_BADGE[inc.severity] || SEVERITY_BADGE.INFO}`}>{inc.severity}</span></td>
                            <td className="p-3 text-violet-300">{inc.status}</td>
                            <td className="p-3 text-right space-x-1.5 whitespace-nowrap">
                              <button onClick={() => handleUpdateIncidentStatus(inc.id, 'INVESTIGATING')} className="px-2 py-1 rounded bg-slate-800 text-cyan-300 cursor-pointer">Investigate</button>
                              <button onClick={() => handleUpdateIncidentStatus(inc.id, 'RESOLVED')} className="px-2 py-1 rounded bg-emerald-500/20 text-emerald-300 cursor-pointer">Resolve</button>
                            </td>
                          </tr>
                        ))
                      )}
                    </tbody>
                  </table>
                </div>
              )}

              {incidentSubTab === 'events' && (
                <div className="overflow-x-auto rounded-2xl border border-cyan-500/20 bg-[#0A1328]/75">
                  <table className="w-full text-left text-xs font-mono">
                    <thead className="bg-slate-950/80 border-b border-slate-800 text-slate-400 uppercase text-[10px]">
                      <tr>
                        <th className="p-3">Time</th>
                        <th className="p-3">Type</th>
                        <th className="p-3">Severity</th>
                        <th className="p-3">Indicator</th>
                        <th className="p-3">Description</th>
                      </tr>
                    </thead>
                    <tbody className="divide-y divide-slate-800/60">
                      {events.length === 0 ? (
                        <tr><td colSpan={5} className="p-8 text-center text-slate-500">No security events recorded.</td></tr>
                      ) : (
                        events.map((ev) => (
                          <tr key={ev.event_id} onClick={() => setSelectedEventDetail(ev)} className="hover:bg-slate-800/30 cursor-pointer">
                            <td className="p-3 text-slate-400 whitespace-nowrap">{new Date(ev.created_at).toLocaleString()}</td>
                            <td className="p-3 font-bold text-cyan-300">{ev.event_type}</td>
                            <td className="p-3"><span className={`px-2 py-0.5 rounded border text-[10px] ${SEVERITY_BADGE[ev.severity] || SEVERITY_BADGE.INFO}`}>{ev.severity}</span></td>
                            <td className="p-3 text-white">{ev.threat_indicator || '—'}</td>
                            <td className="p-3 text-slate-300 max-w-md truncate">{ev.description}</td>
                          </tr>
                        ))
                      )}
                    </tbody>
                  </table>
                </div>
              )}

              {incidentSubTab === 'live_feed' && (
                <div className="p-5 rounded-2xl bg-[#0A1328]/75 border border-cyan-500/20 font-mono text-xs space-y-4">
                  <div className="flex justify-between items-center">
                    <div className="flex items-center gap-2">
                      <span className={`w-2.5 h-2.5 rounded-full ${streamConnected ? 'bg-emerald-400 animate-pulse' : 'bg-amber-400'}`} />
                      <span className="text-white font-bold">REAL-TIME SOC EVENT STREAM</span>
                    </div>
                    <button
                      onClick={() => setIsStreamPaused(!isStreamPaused)}
                      className="px-3 py-1.5 rounded-lg bg-slate-900 border border-slate-700 text-cyan-300 flex items-center gap-1.5 cursor-pointer"
                    >
                      {isStreamPaused ? <Play className="w-3.5 h-3.5" /> : <Pause className="w-3.5 h-3.5" />}
                      <span>{isStreamPaused ? 'Resume' : 'Pause'}</span>
                    </button>
                  </div>
                  {liveStreamEvents.length === 0 ? (
                    <div className="py-10 text-center text-slate-500">Connected to SSE stream. Waiting for live events...</div>
                  ) : (
                    <div className="space-y-2 max-h-96 overflow-y-auto">
                      {liveStreamEvents.map((ev, i) => (
                        <div key={i} className="p-3 rounded-xl bg-slate-950 border border-slate-800 flex justify-between gap-3">
                          <div>
                            <div className="text-cyan-300 font-bold">{ev.title || ev.event_type}</div>
                            <div className="text-slate-300">{ev.message || ev.description}</div>
                          </div>
                          <span className="text-slate-500 text-[10px]">{ev.created_at ? new Date(ev.created_at).toLocaleTimeString() : 'Live'}</span>
                        </div>
                      ))}
                    </div>
                  )}
                </div>
              )}

              {showCreateIncident && (
                <div className="fixed inset-0 z-50 bg-black/75 backdrop-blur-sm flex items-center justify-center p-4">
                  <div className="w-full max-w-md rounded-2xl bg-[#0A1328] border border-cyan-500/40 p-6 font-mono text-xs space-y-4">
                    <div className="flex justify-between items-center">
                      <h3 className="text-sm font-bold text-white">Create Security Incident</h3>
                      <button onClick={() => setShowCreateIncident(false)} className="text-slate-400 hover:text-white"><X className="w-5 h-5" /></button>
                    </div>
                    <form onSubmit={handleCreateIncident} className="space-y-3">
                      <input type="text" required placeholder="Incident Title" value={newIncidentForm.title} onChange={(e) => setNewIncidentForm({ ...newIncidentForm, title: e.target.value })} className="w-full px-3 py-2 rounded-lg bg-slate-950 border border-slate-800 text-white" />
                      <div className="grid grid-cols-2 gap-2">
                        <input type="text" required placeholder="Category" value={newIncidentForm.category} onChange={(e) => setNewIncidentForm({ ...newIncidentForm, category: e.target.value })} className="px-3 py-2 rounded-lg bg-slate-950 border border-slate-800 text-white" />
                        <select value={newIncidentForm.severity} onChange={(e) => setNewIncidentForm({ ...newIncidentForm, severity: e.target.value })} className="px-3 py-2 rounded-lg bg-slate-950 border border-slate-800 text-white">
                          <option value="CRITICAL">CRITICAL</option>
                          <option value="HIGH">HIGH</option>
                          <option value="MEDIUM">MEDIUM</option>
                          <option value="LOW">LOW</option>
                        </select>
                      </div>
                      <textarea rows={3} required placeholder="Incident summary..." value={newIncidentForm.summary} onChange={(e) => setNewIncidentForm({ ...newIncidentForm, summary: e.target.value })} className="w-full px-3 py-2 rounded-lg bg-slate-950 border border-slate-800 text-white" />
                      <button type="submit" className="w-full py-2.5 rounded-lg bg-cyan-500 hover:bg-cyan-400 text-black font-bold cursor-pointer">CREATE INCIDENT</button>
                    </form>
                  </div>
                </div>
              )}

              {selectedEventDetail && (
                <div className="fixed inset-0 z-50 bg-black/75 backdrop-blur-sm flex items-center justify-center p-4">
                  <div className="w-full max-w-lg rounded-2xl bg-[#0A1328] border border-cyan-500/40 p-6 font-mono text-xs space-y-3">
                    <div className="flex justify-between items-center">
                      <h3 className="text-sm font-bold text-white">Event {selectedEventDetail.event_id}</h3>
                      <button onClick={() => setSelectedEventDetail(null)} className="text-slate-400 hover:text-white"><X className="w-5 h-5" /></button>
                    </div>
                    <pre className="p-3 rounded-xl bg-slate-950 text-cyan-200 overflow-x-auto max-h-96">{JSON.stringify(selectedEventDetail, null, 2)}</pre>
                  </div>
                </div>
              )}
            </div>
          )}

          {/* =============================================================== */}
          {/* 15. AUDIT LOGS                                                  */}
          {/* =============================================================== */}
          {activeTab === 'audit_logs' && (
            <div className="space-y-4">
              <h2 className="text-lg font-bold font-mono text-white">ADMINISTRATIVE AUDIT LOGS ({auditLogs.length})</h2>
              <div className="overflow-x-auto rounded-2xl border border-cyan-500/20 bg-[#0A1328]/75">
                <table className="w-full text-left text-xs font-mono">
                  <thead className="bg-slate-950/80 border-b border-slate-800 text-slate-400 uppercase text-[10px]">
                    <tr>
                      <th className="p-3">Timestamp</th>
                      <th className="p-3">Administrator</th>
                      <th className="p-3">Action</th>
                      <th className="p-3">Target</th>
                      <th className="p-3">Details</th>
                      <th className="p-3">IP Address</th>
                    </tr>
                  </thead>
                  <tbody className="divide-y divide-slate-800/60">
                    {auditLogs.length === 0 ? (
                      <tr><td colSpan={6} className="p-8 text-center text-slate-500">No audit logs recorded yet.</td></tr>
                    ) : (
                      auditLogs.map((lg) => (
                        <tr key={lg.id} className="hover:bg-slate-800/30">
                          <td className="p-3 text-slate-400 whitespace-nowrap">{new Date(lg.created_at).toLocaleString()}</td>
                          <td className="p-3 font-bold text-cyan-300">{lg.admin || lg.admin_identifier || 'admin'}</td>
                          <td className="p-3 font-semibold text-white">{lg.action}</td>
                          <td className="p-3 text-slate-300">{lg.target_type} {lg.target_id ? `(${lg.target_id})` : ''}</td>
                          <td className="p-3 text-slate-400 max-w-xs truncate">{lg.details || '—'}</td>
                          <td className="p-3 text-slate-500">{lg.ip_address || '—'}</td>
                        </tr>
                      ))
                    )}
                  </tbody>
                </table>
              </div>
            </div>
          )}

          {/* =============================================================== */}
          {/* 16. SETTINGS                                                    */}
          {/* =============================================================== */}
          {activeTab === 'settings' && (
            <div className="grid grid-cols-1 lg:grid-cols-2 gap-6 font-mono text-xs">
              <div className="p-5 rounded-2xl bg-[#0A1328]/75 border border-cyan-500/20 space-y-4">
                <h3 className="text-sm font-bold text-white">SOC OPERATIONAL CONFIGURATION</h3>
                <form onSubmit={handleSaveSettings} className="space-y-3">
                  <div>
                    <label className="block text-slate-400 mb-1">Alert Severity Threshold</label>
                    <select
                      value={settingsData.alert_severity_threshold || 'HIGH'}
                      onChange={(e) => setSettingsData({ ...settingsData, alert_severity_threshold: e.target.value })}
                      className="w-full px-3 py-2 rounded-lg bg-slate-950 border border-slate-800 text-white"
                    >
                      <option value="LOW">LOW</option>
                      <option value="MEDIUM">MEDIUM</option>
                      <option value="HIGH">HIGH</option>
                      <option value="CRITICAL">CRITICAL</option>
                    </select>
                  </div>
                  <div>
                    <label className="block text-slate-400 mb-1">Event Retention Days</label>
                    <input
                      type="number"
                      value={settingsData.event_retention_days || '90'}
                      onChange={(e) => setSettingsData({ ...settingsData, event_retention_days: e.target.value })}
                      className="w-full px-3 py-2 rounded-lg bg-slate-950 border border-slate-800 text-white"
                    />
                  </div>
                  <div>
                    <label className="block text-slate-400 mb-1">Maintenance Notice</label>
                    <input
                      type="text"
                      value={settingsData.maintenance_notice || ''}
                      onChange={(e) => setSettingsData({ ...settingsData, maintenance_notice: e.target.value })}
                      placeholder="Optional platform notice..."
                      className="w-full px-3 py-2 rounded-lg bg-slate-950 border border-slate-800 text-white"
                    />
                  </div>
                  <button type="submit" className="w-full py-2.5 rounded-lg bg-cyan-500 hover:bg-cyan-400 text-black font-bold cursor-pointer">
                    SAVE CONFIGURATION
                  </button>
                </form>

                <div className="pt-4 border-t border-slate-800 space-y-2">
                  <h4 className="font-bold text-white">FEATURE FLAGS</h4>
                  {Object.entries(featureFlags).map(([flag, val]) => (
                    <div key={flag} className="flex items-center justify-between p-2.5 rounded-lg bg-slate-950 border border-slate-800">
                      <span className="text-slate-300">{flag}</span>
                      <button
                        onClick={() => handleToggleFeatureFlag(flag, val)}
                        className={`px-2.5 py-1 rounded text-[10px] font-bold cursor-pointer ${val ? 'bg-emerald-500/20 text-emerald-400' : 'bg-slate-800 text-slate-400'}`}
                      >
                        {val ? 'ENABLED' : 'DISABLED'}
                      </button>
                    </div>
                  ))}
                </div>
              </div>

              <div className="p-5 rounded-2xl bg-[#0A1328]/75 border border-cyan-500/20 space-y-4">
                <h3 className="text-sm font-bold text-white">ADMINISTRATOR ACCOUNT SECURITY</h3>
                <div className="p-3 rounded-xl bg-slate-950 border border-slate-800 space-y-1 text-slate-300">
                  <div><span className="text-slate-500">Active Operator:</span> <span className="text-cyan-300">{adminIdentity}</span></div>
                  <div><span className="text-slate-500">Designation:</span> <span className="text-violet-300">Super Admin</span></div>
                </div>
                <form onSubmit={handleChangePassword} className="space-y-3">
                  <h4 className="font-bold text-slate-200">Change Operator Password</h4>
                  <input
                    type="password"
                    required
                    placeholder="Current Password"
                    value={passwordForm.current_password}
                    onChange={(e) => setPasswordForm({ ...passwordForm, current_password: e.target.value })}
                    className="w-full px-3 py-2 rounded-lg bg-slate-950 border border-slate-800 text-white"
                  />
                  <input
                    type="password"
                    required
                    minLength={8}
                    placeholder="New Password (min 8 chars)"
                    value={passwordForm.new_password}
                    onChange={(e) => setPasswordForm({ ...passwordForm, new_password: e.target.value })}
                    className="w-full px-3 py-2 rounded-lg bg-slate-950 border border-slate-800 text-white"
                  />
                  <button type="submit" className="w-full py-2.5 rounded-lg bg-violet-500 hover:bg-violet-400 text-white font-bold cursor-pointer">
                    UPDATE PASSWORD
                  </button>
                </form>
              </div>
            </div>
          )}
        </main>
      </div>
    </div>
  );
};

export default AdminPage;

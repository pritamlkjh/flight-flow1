import { useEffect, useState } from 'react';
import { toast } from 'sonner';
import { ResponsiveContainer, BarChart, Bar, XAxis, YAxis, Tooltip } from 'recharts';
import { ShieldCheck, Edit3, Trash2, RotateCcw, Plus, Flag } from 'lucide-react';
import API, { extractErrorMessage, formatMoney } from '../api/api';
import type { Airport, Analytics, AuditLog, Booking, Deal, DealStatus, FeatureFlag, PromoCode, SupportTicket } from '../types/types';

const defaultForm = () => {
  const dep = new Date(Date.now() + 4 * 86400000);
  const arr = new Date(dep.getTime() + 150 * 60000);
  const exp = new Date(Date.now() + 3 * 86400000);
  const toLocal = (d: Date) => new Date(d.getTime() - d.getTimezoneOffset() * 60000).toISOString().slice(0, 16);
  return {
    flightNumber: '6E-999',
    airlineCode: '6E',
    departureCode: 'CCU',
    arrivalCode: 'DEL',
    departureTime: toLocal(dep),
    arrivalTime: toLocal(arr),
    stops: 0,
    cabinClass: 'ECONOMY',
    cabinBagKg: 7,
    checkinBagKg: 15,
    originalPrice: 6800,
    price: 4299,
    totalSeats: 30,
    expiryTime: toLocal(exp),
    cancellationPolicyCode: 'FLEX_STD',
    dynamicPricingEnabled: false,
    confirmAnomaly: false,
  };
};

const AdminDashboard = () => {
  const [tab, setTab] = useState<'analytics' | 'deals' | 'bookings' | 'promos' | 'flags' | 'audit' | 'tickets'>('analytics');
  const [analytics, setAnalytics] = useState<Analytics | null>(null);
  const [deals, setDeals] = useState<Deal[]>([]);
  const [bookings, setBookings] = useState<Booking[]>([]);
  const [promos, setPromos] = useState<PromoCode[]>([]);
  const [flags, setFlags] = useState<FeatureFlag[]>([]);
  const [logs, setLogs] = useState<AuditLog[]>([]);
  const [tickets, setTickets] = useState<SupportTicket[]>([]);
  const [airports, setAirports] = useState<Airport[]>([]);
  const [editingId, setEditingId] = useState<number | null>(null);
  const [form, setForm] = useState(defaultForm);
  const [promoForm, setPromoForm] = useState({ code: '', description: '', discountType: 'PERCENT', discountValue: 10, maxDiscount: 750, minOrderAmount: 2000, maxUses: 100 });

  const loadAll = async () => {
    try {
      const [a, d, b, p, f, l, t, air] = await Promise.all([
        API.get<Analytics>('/admin/analytics'),
        API.get<Deal[]>('/admin/deals'),
        API.get<Booking[]>('/admin/bookings'),
        API.get<PromoCode[]>('/admin/promos'),
        API.get<FeatureFlag[]>('/admin/feature-flags'),
        API.get<AuditLog[]>('/admin/audit-logs'),
        API.get<SupportTicket[]>('/admin/tickets'),
        API.get<Airport[]>('/airports'),
      ]);
      setAnalytics(a.data); setDeals(d.data); setBookings(b.data); setPromos(p.data);
      setFlags(f.data); setLogs(l.data); setTickets(t.data); setAirports(air.data);
    } catch (err) {
      toast.error(extractErrorMessage(err));
    }
  };

  useEffect(() => {
    loadAll();
  }, []);

  const saveDeal = async (e: React.FormEvent) => {
    e.preventDefault();
    const payload = {
      ...form,
      departureTime: new Date(form.departureTime).toISOString(),
      arrivalTime: new Date(form.arrivalTime).toISOString(),
      expiryTime: new Date(form.expiryTime).toISOString(),
    };
    try {
      if (editingId) {
        await API.put(`/admin/deals/${editingId}`, payload);
        toast.success(`Updated deal #${editingId}!`);
      } else {
        await API.post('/admin/deals', payload);
        toast.success('Created new flight deal!');
      }
      setEditingId(null);
      setForm(defaultForm());
      loadAll();
    } catch (err) {
      const msg = extractErrorMessage(err);
      toast.error(msg);
      if (msg.includes('PRICE_ANOMALY') || msg.includes('guardrail')) {
        setForm((f) => ({ ...f, confirmAnomaly: true }));
      }
    }
  };

  const startEdit = (d: Deal) => {
    const toLocal = (iso: string) => {
      const dt = new Date(iso);
      return new Date(dt.getTime() - dt.getTimezoneOffset() * 60000).toISOString().slice(0, 16);
    };
    setEditingId(d.id);
    setForm({
      flightNumber: d.flightNumber,
      airlineCode: d.airlineCode,
      departureCode: d.departureCode,
      arrivalCode: d.arrivalCode,
      departureTime: toLocal(d.departureTime),
      arrivalTime: toLocal(d.arrivalTime),
      stops: d.stops,
      cabinClass: d.cabinClass,
      cabinBagKg: d.cabinBagKg,
      checkinBagKg: d.checkinBagKg,
      originalPrice: d.originalPrice,
      price: d.price,
      totalSeats: d.totalSeats,
      expiryTime: toLocal(d.expiryTime),
      cancellationPolicyCode: d.cancellationPolicyCode,
      dynamicPricingEnabled: d.dynamicPricingEnabled,
      confirmAnomaly: false,
    });
    setTab('deals');
    window.scrollTo({ top: 0, behavior: 'smooth' });
  };

  const setStatus = async (id: number, status: DealStatus) => {
    await API.patch(`/admin/deals/${id}/status`, { status });
    toast.success(`Deal #${id} → ${status}`);
    loadAll();
  };

  const softDelete = async (id: number) => {
    await API.delete(`/admin/deals/${id}`);
    toast.success(`Deal #${id} archived.`);
    loadAll();
  };

  const restore = async (id: number) => {
    await API.post(`/admin/deals/${id}/restore`);
    toast.success(`Deal #${id} restored.`);
    loadAll();
  };

  const setFlightStatus = async (pnr: string, flightStatus: string) => {
    await API.patch(`/admin/bookings/${pnr}/flight-status`, { flightStatus });
    toast.success(`PNR ${pnr} flight status → ${flightStatus}`);
    loadAll();
  };

  const createPromo = async (e: React.FormEvent) => {
    e.preventDefault();
    try {
      await API.post('/admin/promos', { ...promoForm, expiresAt: new Date(Date.now() + 90 * 86400000).toISOString() });
      toast.success('Promo code created!');
      setPromoForm({ code: '', description: '', discountType: 'PERCENT', discountValue: 10, maxDiscount: 750, minOrderAmount: 2000, maxUses: 100 });
      loadAll();
    } catch (err) {
      toast.error(extractErrorMessage(err));
    }
  };

  const toggleFlag = async (f: FeatureFlag) => {
    await API.put(`/admin/feature-flags/${f.flagKey}`, { enabled: !f.enabled });
    toast.success(`${f.flagKey} → ${!f.enabled ? 'ON' : 'OFF'}`);
    loadAll();
  };

  return (
    <section className="space-y-6">
      <div className="flex flex-wrap items-end justify-between gap-4 rounded-3xl border border-amber-300/30 bg-slate-900/80 p-6">
        <div>
          <p className="flex items-center gap-1.5 text-xs font-semibold uppercase tracking-[0.18em] text-amber-300">
            <ShieldCheck className="h-4 w-4" /> Protected Admin Control Center (RBAC)
          </p>
          <h1 className="mt-1 font-display text-3xl font-bold text-white">Operations &amp; Analytics</h1>
        </div>
        <div className="flex flex-wrap gap-1.5">
          {(['analytics', 'deals', 'bookings', 'promos', 'flags', 'audit', 'tickets'] as const).map((t) => (
            <button key={t} onClick={() => setTab(t)} className={`rounded-full px-3.5 py-1.5 text-xs font-semibold capitalize ${tab === t ? 'bg-amber-400 text-slate-950' : 'bg-white/5 text-slate-300'}`}>
              {t}
            </button>
          ))}
        </div>
      </div>

      {tab === 'analytics' && analytics && (
        <div className="space-y-6">
          <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-4">
            <div className="rounded-2xl border border-white/10 bg-slate-900/80 p-5"><p className="text-xs text-slate-400">Confirmed Revenue</p><p className="mt-1 font-display text-2xl font-bold text-emerald-300">{formatMoney(analytics.totalRevenue)}</p></div>
            <div className="rounded-2xl border border-white/10 bg-slate-900/80 p-5"><p className="text-xs text-slate-400">Bookings (Conf / Canc)</p><p className="mt-1 font-display text-2xl font-bold text-white">{analytics.confirmedBookings} / {analytics.cancelledBookings}</p></div>
            <div className="rounded-2xl border border-white/10 bg-slate-900/80 p-5"><p className="text-xs text-slate-400">Avg. Order Value</p><p className="mt-1 font-display text-2xl font-bold text-cyan-300">{formatMoney(analytics.avgOrderValue)}</p></div>
            <div className="rounded-2xl border border-white/10 bg-slate-900/80 p-5"><p className="text-xs text-slate-400">Avg. Seat Occupancy</p><p className="mt-1 font-display text-2xl font-bold text-amber-300">{analytics.avgOccupancyPct}%</p></div>
          </div>

          <div className="rounded-2xl border border-white/10 bg-slate-900/75 p-5">
            <h2 className="mb-4 font-display text-lg font-bold text-white">Top Routes by Revenue</h2>
            {analytics.topRoutes.length > 0 ? (
              <div className="h-64">
                <ResponsiveContainer width="100%" height="100%">
                  <BarChart data={analytics.topRoutes}>
                    <XAxis dataKey="route" stroke="#94a3b8" fontSize={12} />
                    <YAxis stroke="#94a3b8" fontSize={12} />
                    <Tooltip cursor={{ fill: 'rgba(56, 189, 248, 0.08)' }} contentStyle={{ background: '#0f172a', border: '1px solid #334155', borderRadius: 12 }} />
                    <Bar dataKey="revenue" fill="#38bdf8" radius={[8, 8, 0, 0]} />
                  </BarChart>
                </ResponsiveContainer>
              </div>
            ) : <p className="text-xs text-slate-400">Revenue chart populates as confirmed bookings come in.</p>}
          </div>
        </div>
      )}

      {tab === 'deals' && (
        <div className="space-y-6">
          <form onSubmit={saveDeal} className="space-y-4 rounded-3xl border border-white/15 bg-slate-900/80 p-6">
            <div className="flex items-center justify-between">
              <h2 className="font-display text-xl font-bold text-white">{editingId ? `Edit Deal #${editingId}` : 'Create New Deal'}</h2>
              {editingId && <button type="button" onClick={() => { setEditingId(null); setForm(defaultForm()); }} className="text-xs text-slate-400 hover:text-white">Cancel Edit</button>}
            </div>
            <div className="grid gap-3 sm:grid-cols-3 lg:grid-cols-4">
              <input required placeholder="Flight #" value={form.flightNumber} onChange={(e) => setForm({ ...form, flightNumber: e.target.value })} className="rounded-xl border border-white/15 bg-slate-950 px-3 py-2 text-xs text-white" />
              <select value={form.airlineCode} onChange={(e) => setForm({ ...form, airlineCode: e.target.value })} className="rounded-xl border border-white/15 bg-slate-950 px-3 py-2 text-xs text-white">
                {['6E', 'AI', 'QP', 'IX', 'UK'].map((c) => <option key={c} value={c}>{c}</option>)}
              </select>
              <select value={form.departureCode} onChange={(e) => setForm({ ...form, departureCode: e.target.value })} className="rounded-xl border border-white/15 bg-slate-950 px-3 py-2 text-xs text-white">
                {airports.map((a) => <option key={a.code} value={a.code}>From: {a.code}</option>)}
              </select>
              <select value={form.arrivalCode} onChange={(e) => setForm({ ...form, arrivalCode: e.target.value })} className="rounded-xl border border-white/15 bg-slate-950 px-3 py-2 text-xs text-white">
                {airports.map((a) => <option key={a.code} value={a.code}>To: {a.code}</option>)}
              </select>
              <input type="datetime-local" value={form.departureTime} onChange={(e) => setForm({ ...form, departureTime: e.target.value })} style={{ colorScheme: 'dark' }} className="rounded-xl border border-white/15 bg-slate-950 px-3 py-2 text-xs text-white" />
              <input type="datetime-local" value={form.arrivalTime} onChange={(e) => setForm({ ...form, arrivalTime: e.target.value })} style={{ colorScheme: 'dark' }} className="rounded-xl border border-white/15 bg-slate-950 px-3 py-2 text-xs text-white" />
              <input type="number" placeholder="Original ₹" value={form.originalPrice} onChange={(e) => setForm({ ...form, originalPrice: Number(e.target.value) })} className="rounded-xl border border-white/15 bg-slate-950 px-3 py-2 text-xs text-white" />
              <input type="number" placeholder="Deal ₹" value={form.price} onChange={(e) => setForm({ ...form, price: Number(e.target.value) })} className="rounded-xl border border-white/15 bg-slate-950 px-3 py-2 text-xs text-white" />
              <input type="number" placeholder="Total Seats" value={form.totalSeats} onChange={(e) => setForm({ ...form, totalSeats: Number(e.target.value) })} className="rounded-xl border border-white/15 bg-slate-950 px-3 py-2 text-xs text-white" />
              <input type="datetime-local" value={form.expiryTime} onChange={(e) => setForm({ ...form, expiryTime: e.target.value })} style={{ colorScheme: 'dark' }} className="rounded-xl border border-white/15 bg-slate-950 px-3 py-2 text-xs text-white" />
              <select value={form.cancellationPolicyCode} onChange={(e) => setForm({ ...form, cancellationPolicyCode: e.target.value })} className="rounded-xl border border-white/15 bg-slate-950 px-3 py-2 text-xs text-white">
                <option value="SAVER">SAVER</option>
                <option value="FLEX_STD">FLEX_STD</option>
                <option value="FLEX_PLUS">FLEX_PLUS</option>
              </select>
              <button className="inline-flex items-center justify-center gap-1 rounded-xl bg-brand-500 px-4 py-2 text-xs font-bold text-white hover:bg-brand-400">
                <Plus className="h-4 w-4" /> {editingId ? 'Save Changes' : 'Create Deal'}
              </button>
            </div>
            {form.confirmAnomaly && (
              <p className="text-xs text-amber-300">Anomaly guardrail triggered earlier — submit again to confirm intentional price override.</p>
            )}
          </form>

          <div className="grid gap-3 md:grid-cols-2">
            {deals.map((d) => (
              <div key={d.id} className="rounded-2xl border border-white/10 bg-slate-900/75 p-4 text-xs">
                <div className="flex items-start justify-between">
                  <div>
                    <p className="font-display text-base font-bold text-white">#{d.id} {d.flightNumber} • {d.departureCode} → {d.arrivalCode}</p>
                    <p className="text-slate-400">{formatMoney(d.price)} (was {formatMoney(d.originalPrice)}) • {d.availableSeats}/{d.totalSeats} seats</p>
                  </div>
                  <span className="rounded-full bg-white/10 px-2 py-0.5 text-[10px] font-bold text-slate-200">{d.status}</span>
                </div>
                <div className="mt-3 flex flex-wrap gap-2">
                  <button onClick={() => startEdit(d)} className="inline-flex items-center gap-1 rounded-lg bg-brand-500/20 px-2.5 py-1 text-brand-200 hover:bg-brand-500/30"><Edit3 className="h-3 w-3" /> Edit</button>
                  {d.status === 'LIVE' && <button onClick={() => setStatus(d.id, 'PAUSED')} className="rounded-lg bg-amber-500/20 px-2.5 py-1 text-amber-200">Pause</button>}
                  {d.status === 'PAUSED' && <button onClick={() => setStatus(d.id, 'LIVE')} className="rounded-lg bg-emerald-500/20 px-2.5 py-1 text-emerald-200">Resume</button>}
                  {d.status !== 'ARCHIVED' ? (
                    <button onClick={() => softDelete(d.id)} className="inline-flex items-center gap-1 rounded-lg bg-rose-500/20 px-2.5 py-1 text-rose-200"><Trash2 className="h-3 w-3" /> Archive</button>
                  ) : (
                    <button onClick={() => restore(d.id)} className="inline-flex items-center gap-1 rounded-lg bg-emerald-500/20 px-2.5 py-1 text-emerald-200"><RotateCcw className="h-3 w-3" /> Restore</button>
                  )}
                </div>
              </div>
            ))}
          </div>
        </div>
      )}

      {tab === 'bookings' && (
        <div className="space-y-3">
          {bookings.map((b) => (
            <div key={b.id} className="flex flex-wrap items-center justify-between gap-3 rounded-2xl border border-white/10 bg-slate-900/75 p-4 text-xs">
              <div>
                <p className="font-mono font-bold text-brand-200">{b.pnr} <span className="ml-2 font-sans text-white">{b.contactEmail}</span></p>
                <p className="text-slate-400">Status: {b.status} • Flight: {b.flightStatus} • Total: {formatMoney(b.totalAmount)}</p>
              </div>
              <div className="flex gap-2">
                {['ON_TIME', 'DELAYED', 'BOARDING'].map((fs) => (
                  <button key={fs} onClick={() => setFlightStatus(b.pnr, fs)} className={`rounded-lg px-2.5 py-1 font-semibold ${b.flightStatus === fs ? 'bg-amber-400 text-slate-950' : 'bg-white/10 text-slate-300'}`}>
                    {fs}
                  </button>
                ))}
              </div>
            </div>
          ))}
        </div>
      )}

      {tab === 'promos' && (
        <div className="space-y-4">
          <form onSubmit={createPromo} className="grid gap-3 rounded-2xl border border-white/10 bg-slate-900/75 p-5 sm:grid-cols-3">
            <input required placeholder="CODE (e.g. FLY20)" value={promoForm.code} onChange={(e) => setPromoForm({ ...promoForm, code: e.target.value })} className="rounded-xl border border-white/15 bg-slate-950 px-3 py-2 text-xs text-white" />
            <input required placeholder="Description" value={promoForm.description} onChange={(e) => setPromoForm({ ...promoForm, description: e.target.value })} className="rounded-xl border border-white/15 bg-slate-950 px-3 py-2 text-xs text-white sm:col-span-2" />
            <select value={promoForm.discountType} onChange={(e) => setPromoForm({ ...promoForm, discountType: e.target.value })} className="rounded-xl border border-white/15 bg-slate-950 px-3 py-2 text-xs text-white"><option value="PERCENT">PERCENT</option><option value="FLAT">FLAT</option></select>
            <input type="number" placeholder="Value" value={promoForm.discountValue} onChange={(e) => setPromoForm({ ...promoForm, discountValue: Number(e.target.value) })} className="rounded-xl border border-white/15 bg-slate-950 px-3 py-2 text-xs text-white" />
            <button className="rounded-xl bg-brand-500 px-4 py-2 text-xs font-bold text-white">Create Promo</button>
          </form>
          <div className="grid gap-3 sm:grid-cols-3">
            {promos.map((p) => (
              <div key={p.id} className="rounded-2xl border border-white/10 bg-slate-900/75 p-4 text-xs">
                <p className="font-mono text-sm font-bold text-purple-300">{p.code}</p>
                <p className="mt-1 text-slate-300">{p.description}</p>
                <p className="mt-2 text-slate-400">Used: {p.usedCount}/{p.maxUses}</p>
              </div>
            ))}
          </div>
        </div>
      )}

      {tab === 'flags' && (
        <div className="space-y-2">
          {flags.map((f) => (
            <div key={f.flagKey} className="flex items-center justify-between rounded-2xl border border-white/10 bg-slate-900/75 p-4 text-xs">
              <div className="flex items-center gap-2"><Flag className="h-4 w-4 text-cyan-300" /><div><p className="font-bold text-white">{f.flagKey}</p><p className="text-slate-400">{f.description}</p></div></div>
              <button onClick={() => toggleFlag(f)} className={`rounded-full px-4 py-1.5 font-bold ${f.enabled ? 'bg-emerald-500 text-slate-950' : 'bg-slate-700 text-slate-200'}`}>
                {f.enabled ? 'ENABLED' : 'DISABLED'}
              </button>
            </div>
          ))}
        </div>
      )}

      {tab === 'audit' && (
        <div className="space-y-2">
          {logs.map((l) => (
            <div key={l.id} className="rounded-xl border border-white/10 bg-slate-900/75 p-3 text-xs">
              <div className="flex justify-between">
                <strong className="text-amber-200">{l.action}</strong>
                <span className="text-[10px] text-slate-400">{new Date(l.createdAt).toLocaleString('en-IN')}</span>
              </div>
              <p className="text-slate-300">{l.actorEmail} • {l.entityType} #{l.entityId}</p>
              {(l.beforeJson || l.afterJson) && <p className="mt-1 font-mono text-[10px] text-slate-400">{l.beforeJson || '∅'} → {l.afterJson || '∅'}</p>}
            </div>
          ))}
        </div>
      )}

      {tab === 'tickets' && (
        <div className="space-y-2">
          {tickets.map((t) => (
            <div key={t.id} className="flex flex-wrap items-center justify-between gap-2 rounded-xl border border-white/10 bg-slate-900/75 p-4 text-xs">
              <div><strong className="text-white">{t.subject} {t.pnr && `(${t.pnr})`}</strong><p className="text-slate-400">{t.message}</p></div>
              <button onClick={async () => { await API.patch(`/admin/tickets/${t.id}`, { status: 'RESOLVED', adminNote: 'Reviewed & resolved.' }); toast.success('Ticket resolved.'); loadAll(); }} className="rounded-lg bg-emerald-500/20 px-3 py-1.5 font-semibold text-emerald-200">
                Mark Resolved
              </button>
            </div>
          ))}
          {tickets.length === 0 && <p className="text-xs text-slate-400">No open support tickets.</p>}
        </div>
      )}
    </section>
  );
};

export default AdminDashboard;

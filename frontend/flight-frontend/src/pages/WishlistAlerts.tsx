import { useEffect, useState } from 'react';
import { toast } from 'sonner';
import { Bell, Heart, Trash2, Check } from 'lucide-react';
import API, { extractErrorMessage, formatMoney } from '../api/api';
import DealCard from '../components/deals/DealCard';
import type { Airport, Deal, NotificationItem, PriceAlert } from '../types/types';

const WishlistAlerts = () => {
  const [deals, setDeals] = useState<Deal[]>([]);
  const [alerts, setAlerts] = useState<PriceAlert[]>([]);
  const [notifs, setNotifs] = useState<NotificationItem[]>([]);
  const [airports, setAirports] = useState<Airport[]>([]);
  const [form, setForm] = useState({ departureCode: 'CCU', arrivalCode: 'GOI', targetPrice: 4500 });

  const load = () => {
    API.get<Deal[]>('/watchlist').then((r) => setDeals(r.data)).catch(() => {});
    API.get<PriceAlert[]>('/alerts').then((r) => setAlerts(r.data)).catch(() => {});
    API.get<NotificationItem[]>('/notifications').then((r) => setNotifs(r.data)).catch(() => {});
    API.get<Airport[]>('/airports').then((r) => setAirports(r.data)).catch(() => {});
  };

  useEffect(load, []);

  const removeSaved = async (dealId: number) => {
    await API.post(`/watchlist/${dealId}`);
    setDeals((prev) => prev.filter((d) => d.id !== dealId));
    toast.success('Removed from saved deals.');
  };

  const addAlert = async (e: React.FormEvent) => {
    e.preventDefault();
    try {
      const res = await API.post<PriceAlert>('/alerts', form);
      setAlerts((prev) => [res.data, ...prev]);
      toast.success('Price-drop alert created!');
    } catch (err) {
      toast.error(extractErrorMessage(err));
    }
  };

  const deleteAlert = async (id: number) => {
    await API.delete(`/alerts/${id}`);
    setAlerts((prev) => prev.filter((a) => a.id !== id));
    toast.success('Alert deleted.');
  };

  const markRead = async (id: number) => {
    await API.patch(`/notifications/${id}/read`);
    setNotifs((prev) => prev.map((n) => (n.id === id ? { ...n, read: true } : n)));
  };

  return (
    <section className="space-y-8">
      <div className="grid gap-6 lg:grid-cols-2">
        <div className="rounded-3xl border border-white/15 bg-slate-900/75 p-6">
          <h2 className="flex items-center gap-2 font-display text-xl font-bold text-white">
            <Bell className="h-5 w-5 text-amber-300" /> Price-Drop Alerts
          </h2>
          <form onSubmit={addAlert} className="mt-4 grid gap-2 sm:grid-cols-4">
            <select value={form.departureCode} onChange={(e) => setForm({ ...form, departureCode: e.target.value })} className="rounded-xl border border-white/15 bg-slate-950 px-2.5 py-2 text-xs text-white">
              {airports.map((a) => <option key={a.code} value={a.code}>{a.code}</option>)}
            </select>
            <select value={form.arrivalCode} onChange={(e) => setForm({ ...form, arrivalCode: e.target.value })} className="rounded-xl border border-white/15 bg-slate-950 px-2.5 py-2 text-xs text-white">
              {airports.map((a) => <option key={a.code} value={a.code}>{a.code}</option>)}
            </select>
            <input type="number" min={500} value={form.targetPrice} onChange={(e) => setForm({ ...form, targetPrice: Number(e.target.value) })} className="rounded-xl border border-white/15 bg-slate-950 px-2.5 py-2 text-xs text-white" />
            <button className="rounded-xl bg-brand-500 px-3 py-2 text-xs font-semibold text-white">Add Alert</button>
          </form>
          <div className="mt-4 space-y-2">
            {alerts.map((a) => (
              <div key={a.id} className="flex items-center justify-between rounded-xl border border-white/10 bg-slate-950/60 px-3.5 py-2.5 text-xs">
                <span>
                  <strong className="text-white">{a.departureCode} → {a.arrivalCode}</strong> below <strong className="text-emerald-300">{formatMoney(a.targetPrice)}</strong>
                  {!a.active && <span className="ml-2 rounded bg-emerald-500/20 px-1.5 py-0.5 text-[10px] text-emerald-200">Triggered</span>}
                </span>
                <button onClick={() => deleteAlert(a.id)} className="text-rose-400 hover:text-rose-200"><Trash2 className="h-3.5 w-3.5" /></button>
              </div>
            ))}
            {alerts.length === 0 && <p className="text-xs text-slate-400">No active alerts yet.</p>}
          </div>
        </div>

        <div className="rounded-3xl border border-white/15 bg-slate-900/75 p-6">
          <h2 className="font-display text-xl font-bold text-white">Notifications ({notifs.filter((n) => !n.read).length} unread)</h2>
          <div className="mt-4 space-y-2">
            {notifs.map((n) => (
              <div key={n.id} className={`flex items-start justify-between gap-2 rounded-xl border p-3 text-xs ${n.read ? 'border-white/5 bg-slate-950/40 text-slate-400' : 'border-brand-400/30 bg-brand-500/10 text-slate-100'}`}>
                <div>
                  <p className="font-semibold">{n.title}</p>
                  <p className="mt-0.5 text-[11px]">{n.message}</p>
                </div>
                {!n.read && (
                  <button onClick={() => markRead(n.id)} className="rounded bg-white/10 p-1 hover:bg-white/20" title="Mark read">
                    <Check className="h-3.5 w-3.5" />
                  </button>
                )}
              </div>
            ))}
            {notifs.length === 0 && <p className="text-xs text-slate-400">You're all caught up.</p>}
          </div>
        </div>
      </div>

      <div className="space-y-4">
        <h2 className="flex items-center gap-2 font-display text-2xl font-bold text-white">
          <Heart className="h-5 w-5 text-rose-400" /> Saved Flight Deals ({deals.length})
        </h2>
        {deals.length === 0 ? (
          <div className="rounded-2xl border border-dashed border-white/20 p-8 text-center text-sm text-slate-400">
            Click the heart icon on any deal to save it here.
          </div>
        ) : (
          <div className="grid gap-4 md:grid-cols-2 xl:grid-cols-3">
            {deals.map((d) => <DealCard key={d.id} deal={d} wishlisted onToggleWishlist={removeSaved} />)}
          </div>
        )}
      </div>
    </section>
  );
};

export default WishlistAlerts;

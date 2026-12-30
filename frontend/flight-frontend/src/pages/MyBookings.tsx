import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { toast } from 'sonner';
import { Download, CalendarPlus, CalendarRange, XCircle, ShieldAlert, PlaneTakeoff } from 'lucide-react';
import API, { API_BASE_URL, extractErrorMessage, formatMoney, tokenStore } from '../api/api';
import { useAuth } from '../context/AuthContext';
import type { Booking } from '../types/types';

const MyBookings = () => {
  const { currency, refreshProfile } = useAuth();
  const [bookings, setBookings] = useState<Booking[]>([]);
  const [tab, setTab] = useState<'ALL' | 'CONFIRMED' | 'CANCELLED'>('ALL');
  const [busyPnr, setBusyPnr] = useState<string | null>(null);

  const load = async () => {
    try {
      const res = await API.get<Booking[]>('/bookings/me');
      setBookings(res.data);
      localStorage.setItem('ff_cached_bookings', JSON.stringify(res.data));
    } catch {
      const cached = localStorage.getItem('ff_cached_bookings');
      if (cached) setBookings(JSON.parse(cached));
    }
  };

  useEffect(() => {
    load();
  }, []);

  const downloadFile = async (pnr: string, type: 'ticket.pdf' | 'calendar.ics') => {
    try {
      const res = await fetch(`${API_BASE_URL}/api/v1/bookings/${pnr}/${type}`, {
        headers: { Authorization: `Bearer ${tokenStore.getAccess()}` },
      });
      if (!res.ok) throw new Error('Download failed');
      const blob = await res.blob();
      const url = URL.createObjectURL(blob);
      const a = document.createElement('a');
      a.href = url;
      a.download = `FlightFlow-${pnr}.${type === 'ticket.pdf' ? 'pdf' : 'ics'}`;
      a.click();
      URL.revokeObjectURL(url);
      toast.success(`Downloaded ${a.download}`);
    } catch {
      toast.error('Could not download file.');
    }
  };

  const cancel = async (pnr: string, refundMode: 'ORIGINAL_SOURCE' | 'WALLET') => {
    setBusyPnr(pnr);
    try {
      const res = await API.post<Booking>(`/bookings/${pnr}/cancel`, { refundMode });
      toast.success(`Cancelled ${pnr}. Refund: ${formatMoney(res.data.refundAmount, currency)} (${refundMode}).`);
      await load();
      refreshProfile();
    } catch (err) {
      toast.error(extractErrorMessage(err));
    } finally {
      setBusyPnr(null);
    }
  };

  const claimDelay = async (pnr: string) => {
    try {
      await API.post(`/bookings/${pnr}/claim-delay`);
      toast.success('Instant ₹1,500 delay payout credited to your FlightFlow Wallet!');
      await load();
      refreshProfile();
    } catch (err) {
      toast.error(extractErrorMessage(err));
    }
  };

  const shown = tab === 'ALL' ? bookings : bookings.filter((b) => b.status === tab);

  return (
    <section className="space-y-6">
      <div className="flex flex-wrap items-end justify-between gap-4 rounded-3xl border border-white/15 bg-slate-900/75 p-6">
        <div>
          <p className="text-xs font-semibold uppercase tracking-[0.18em] text-brand-300">Private Trip Vault</p>
          <h1 className="mt-1 font-display text-3xl font-bold text-white">My Bookings</h1>
          <p className="mt-1 text-xs text-slate-400">Secured by JWT ownership • Offline cached for boarding access.</p>
        </div>
        <div className="flex gap-1.5">
          {(['ALL', 'CONFIRMED', 'CANCELLED'] as const).map((t) => (
            <button key={t} onClick={() => setTab(t)} className={`rounded-full px-3.5 py-1.5 text-xs font-semibold ${tab === t ? 'bg-brand-500 text-white' : 'bg-white/5 text-slate-400'}`}>
              {t}
            </button>
          ))}
        </div>
      </div>

      {shown.length === 0 ? (
        <div className="rounded-2xl border border-dashed border-white/20 bg-slate-900/70 p-10 text-center text-sm text-slate-300">
          No bookings in this view. <Link to="/" className="text-brand-300 underline">Explore live flight deals →</Link>
        </div>
      ) : (
        <div className="space-y-4">
          {shown.map((b) => (
            <article key={b.id} className="rounded-3xl border border-white/10 bg-slate-900/80 p-6">
              <div className="flex flex-wrap items-start justify-between gap-3">
                <div>
                  <div className="flex flex-wrap items-center gap-2">
                    <span className="rounded-lg bg-brand-500/20 px-2.5 py-0.5 font-mono text-xs font-bold text-brand-200">{b.pnr}</span>
                    <span className={`rounded-full px-2.5 py-0.5 text-[10px] font-bold ${b.status === 'CONFIRMED' ? 'bg-emerald-500/20 text-emerald-200' : b.status === 'CANCELLED' ? 'bg-rose-500/20 text-rose-200' : 'bg-amber-500/20 text-amber-200'}`}>
                      {b.status}
                    </span>
                    <span className={`rounded-full px-2.5 py-0.5 text-[10px] font-bold ${b.flightStatus === 'DELAYED' ? 'bg-rose-500/25 text-rose-200' : 'bg-white/10 text-slate-300'}`}>
                      Flight: {b.flightStatus}
                    </span>
                  </div>
                  <h2 className="mt-2 font-display text-2xl font-bold text-white">
                    {b.deal ? `${b.deal.departureCity} (${b.deal.departureCode}) → ${b.deal.arrivalCity} (${b.deal.arrivalCode})` : `Deal #${b.dealId}`}
                  </h2>
                  {b.deal && (
                    <p className="text-xs text-slate-400">
                      <PlaneTakeoff className="mr-1 inline h-3.5 w-3.5" />
                      {b.deal.flightNumber} • Departs {new Date(b.deal.departureTime).toLocaleString('en-IN')}
                    </p>
                  )}
                </div>
                <div className="text-right">
                  <p className="font-display text-2xl font-bold text-white">{formatMoney(b.totalAmount, currency)}</p>
                  {b.refundAmount > 0 && <p className="text-xs text-emerald-300">Refunded: {formatMoney(b.refundAmount, currency)} ({b.refundMode})</p>}
                </div>
              </div>

              <div className="mt-4 flex flex-wrap gap-2 text-xs text-slate-300">
                {b.passengers.map((p, i) => (
                  <span key={i} className="rounded-lg border border-white/10 bg-slate-950/70 px-2.5 py-1">
                    {p.fullName} ({p.passengerType}) • Seat {p.seatCode || 'Auto'}
                  </span>
                ))}
              </div>

              {b.status === 'CONFIRMED' && b.refundTimeline.length > 0 && (
                <div className="mt-4 grid gap-2 rounded-2xl border border-white/10 bg-slate-950/50 p-3 text-[11px] sm:grid-cols-3">
                  {b.refundTimeline.map((s) => (
                    <div key={s.label}>
                      <p className="text-slate-400">{s.label}</p>
                      <p className="font-semibold text-white">{s.refundPct}% ({formatMoney(s.estimatedAmount, currency)})</p>
                    </div>
                  ))}
                </div>
              )}

              <div className="mt-5 flex flex-wrap gap-2">
                <button onClick={() => downloadFile(b.pnr, 'ticket.pdf')} className="inline-flex items-center gap-1.5 rounded-xl bg-white px-3.5 py-2 text-xs font-bold text-slate-950 hover:bg-slate-200">
                  <Download className="h-3.5 w-3.5" /> PDF E-Ticket + QR
                </button>
                <button onClick={() => downloadFile(b.pnr, 'calendar.ics')} className="inline-flex items-center gap-1.5 rounded-xl border border-white/15 px-3.5 py-2 text-xs font-semibold text-slate-200 hover:bg-white/10">
                  <CalendarPlus className="h-3.5 w-3.5" /> Add to Calendar (.ics)
                </button>
                <Link to={`/itineraries?bookingId=${b.id}&dealId=${b.dealId}`} className="inline-flex items-center gap-1.5 rounded-xl border border-cyan-400/35 bg-cyan-500/15 px-3.5 py-2 text-xs font-semibold text-cyan-100 hover:bg-cyan-500/25">
                  <CalendarRange className="h-3.5 w-3.5" /> Plan Trip Itinerary
                </Link>
                {b.status === 'CONFIRMED' && b.delayInsurance && b.flightStatus === 'DELAYED' && !b.delayClaimPaid && (
                  <button onClick={() => claimDelay(b.pnr)} className="inline-flex items-center gap-1.5 rounded-xl bg-amber-400 px-3.5 py-2 text-xs font-bold text-slate-950">
                    <ShieldAlert className="h-3.5 w-3.5" /> Claim ₹1,500 Delay Payout
                  </button>
                )}
                {b.status === 'CONFIRMED' && (
                  <>
                    <button disabled={busyPnr === b.pnr} onClick={() => cancel(b.pnr, 'WALLET')} className="inline-flex items-center gap-1.5 rounded-xl border border-emerald-400/35 bg-emerald-500/15 px-3.5 py-2 text-xs font-semibold text-emerald-200 hover:bg-emerald-500/25">
                      Cancel → Wallet (+5%)
                    </button>
                    <button disabled={busyPnr === b.pnr} onClick={() => cancel(b.pnr, 'ORIGINAL_SOURCE')} className="inline-flex items-center gap-1.5 rounded-xl border border-rose-400/35 bg-rose-500/15 px-3.5 py-2 text-xs font-semibold text-rose-200 hover:bg-rose-500/25">
                      <XCircle className="h-3.5 w-3.5" /> Cancel → Bank
                    </button>
                  </>
                )}
              </div>
            </article>
          ))}
        </div>
      )}
    </section>
  );
};

export default MyBookings;
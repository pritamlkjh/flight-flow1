import { useEffect, useState } from 'react';
import { toast } from 'sonner';
import { Wallet, Award, Sliders, LifeBuoy } from 'lucide-react';
import API, { extractErrorMessage, formatMoney } from '../api/api';
import { useAuth } from '../context/AuthContext';
import type { Airport, SupportTicket, WalletSummary } from '../types/types';

const VIBES = ['beaches', 'hills', 'heritage', 'food', 'nightlife', 'nature', 'culture', 'city', 'photography', 'relaxed'];

const Profile = () => {
  const { user, preferences, setPreferencesState, currency } = useAuth();
  const [airports, setAirports] = useState<Airport[]>([]);
  const [wallet, setWallet] = useState<WalletSummary | null>(null);
  const [tickets, setTickets] = useState<SupportTicket[]>([]);
  const [ticketForm, setTicketForm] = useState({ pnr: '', subject: '', message: '' });

  const [pref, setPref] = useState({
    homeAirportCode: preferences?.homeAirportCode || 'CCU',
    minBudget: preferences?.minBudget || 2000,
    maxBudget: preferences?.maxBudget || 9000,
    preferredVibes: preferences?.preferredVibes || ['beaches', 'food'],
    preferredCabin: preferences?.preferredCabin || 'ECONOMY',
    directOnly: preferences?.directOnly || false,
  });

  useEffect(() => {
    API.get<Airport[]>('/airports').then((r) => setAirports(r.data)).catch(() => {});
    API.get<WalletSummary>('/wallet').then((r) => setWallet(r.data)).catch(() => {});
    API.get<SupportTicket[]>('/support/tickets').then((r) => setTickets(r.data)).catch(() => {});
  }, []);

  useEffect(() => {
    if (preferences) {
      setPref({
        homeAirportCode: preferences.homeAirportCode,
        minBudget: preferences.minBudget,
        maxBudget: preferences.maxBudget,
        preferredVibes: preferences.preferredVibes,
        preferredCabin: preferences.preferredCabin,
        directOnly: preferences.directOnly,
      });
    }
  }, [preferences]);

  const savePrefs = async (e: React.FormEvent) => {
    e.preventDefault();
    try {
      const res = await API.put('/preferences', pref);
      setPreferencesState(res.data);
      toast.success('Preferences saved! Home recommendations updated.');
    } catch (err) {
      toast.error(extractErrorMessage(err));
    }
  };

  const createTicket = async (e: React.FormEvent) => {
    e.preventDefault();
    try {
      const res = await API.post<SupportTicket>('/support/tickets', ticketForm);
      setTickets((prev) => [res.data, ...prev]);
      setTicketForm({ pnr: '', subject: '', message: '' });
      toast.success('Support ticket submitted.');
    } catch (err) {
      toast.error(extractErrorMessage(err));
    }
  };

  return (
    <section className="space-y-6">
      <div className="grid gap-4 md:grid-cols-3">
        <div className="rounded-2xl border border-white/10 bg-slate-900/80 p-5">
          <p className="text-xs text-slate-400">Traveler</p>
          <p className="mt-1 font-display text-xl font-bold text-white">{user?.fullName}</p>
          <p className="text-xs text-slate-400">{user?.email} • {user?.role}</p>
        </div>
        <div className="rounded-2xl border border-emerald-400/25 bg-emerald-500/10 p-5">
          <p className="flex items-center gap-1.5 text-xs text-emerald-200"><Wallet className="h-4 w-4" /> Wallet Balance</p>
          <p className="mt-1 font-display text-2xl font-bold text-white">{formatMoney(wallet?.balance ?? user?.walletBalance ?? 0, currency)}</p>
        </div>
        <div className="rounded-2xl border border-amber-400/25 bg-amber-500/10 p-5">
          <p className="flex items-center gap-1.5 text-xs text-amber-200"><Award className="h-4 w-4" /> Loyalty Tier</p>
          <p className="mt-1 font-display text-2xl font-bold text-white">{wallet?.loyaltyTier ?? user?.loyaltyTier} ({wallet?.loyaltyPoints ?? user?.loyaltyPoints} pts)</p>
        </div>
      </div>

      <div className="grid gap-6 lg:grid-cols-2">
        <form onSubmit={savePrefs} className="space-y-4 rounded-3xl border border-white/15 bg-slate-900/75 p-6">
          <h2 className="flex items-center gap-2 font-display text-xl font-bold text-white">
            <Sliders className="h-5 w-5 text-brand-300" /> Recommendation Preferences
          </h2>
          <div className="grid gap-3 sm:grid-cols-2">
            <label className="text-xs text-slate-400">Home Airport
              <select value={pref.homeAirportCode} onChange={(e) => setPref({ ...pref, homeAirportCode: e.target.value })} className="mt-1 w-full rounded-xl border border-white/15 bg-slate-950 px-3 py-2 text-sm text-white">
                {airports.map((a) => <option key={a.code} value={a.code}>{a.city} ({a.code})</option>)}
              </select>
            </label>
            <label className="text-xs text-slate-400">Max Flight Budget (₹)
              <input type="number" min={1000} value={pref.maxBudget} onChange={(e) => setPref({ ...pref, maxBudget: Number(e.target.value) })} className="mt-1 w-full rounded-xl border border-white/15 bg-slate-950 px-3 py-2 text-sm text-white" />
            </label>
          </div>
          <div>
            <p className="mb-2 text-xs text-slate-400">Favorite Travel Vibes (used by pgvector + hybrid ranker)</p>
            <div className="flex flex-wrap gap-1.5">
              {VIBES.map((v) => {
                const on = pref.preferredVibes.includes(v);
                return (
                  <button
                    type="button" key={v}
                    onClick={() => setPref((p) => ({ ...p, preferredVibes: on ? p.preferredVibes.filter((x) => x !== v) : [...p.preferredVibes, v] }))}
                    className={`rounded-full px-3 py-1 text-xs font-semibold ${on ? 'bg-brand-500 text-white' : 'bg-white/10 text-slate-300'}`}
                  >
                    {v}
                  </button>
                );
              })}
            </div>
          </div>
          <button className="rounded-xl bg-brand-500 px-5 py-2.5 text-sm font-semibold text-white hover:bg-brand-400">Save Preferences</button>
        </form>

        <div className="space-y-4 rounded-3xl border border-white/15 bg-slate-900/75 p-6">
          <h2 className="font-display text-xl font-bold text-white">Wallet Ledger</h2>
          <div className="max-h-56 space-y-2 overflow-y-auto">
            {wallet?.transactions.map((tx) => (
              <div key={tx.id} className="flex items-center justify-between rounded-xl border border-white/10 bg-slate-950/60 px-3.5 py-2.5 text-xs">
                <div>
                  <p className="font-semibold text-white">{tx.description}</p>
                  <p className="text-[10px] text-slate-400">{new Date(tx.createdAt).toLocaleString('en-IN')}</p>
                </div>
                <span className={`font-bold ${tx.amount >= 0 ? 'text-emerald-300' : 'text-rose-300'}`}>
                  {tx.amount >= 0 ? '+' : ''}{formatMoney(tx.amount, currency)}
                </span>
              </div>
            ))}
            {(!wallet || wallet.transactions.length === 0) && <p className="text-xs text-slate-400">No wallet transactions yet.</p>}
          </div>
        </div>
      </div>

      <div className="rounded-3xl border border-white/15 bg-slate-900/75 p-6">
        <h2 className="flex items-center gap-2 font-display text-xl font-bold text-white">
          <LifeBuoy className="h-5 w-5 text-cyan-300" /> Support Desk
        </h2>
        <form onSubmit={createTicket} className="mt-4 grid gap-3 sm:grid-cols-3">
          <input placeholder="PNR (Optional)" value={ticketForm.pnr} onChange={(e) => setTicketForm({ ...ticketForm, pnr: e.target.value })} className="rounded-xl border border-white/15 bg-slate-950 px-3 py-2 text-xs text-white" />
          <input required placeholder="Subject" value={ticketForm.subject} onChange={(e) => setTicketForm({ ...ticketForm, subject: e.target.value })} className="rounded-xl border border-white/15 bg-slate-950 px-3 py-2 text-xs text-white sm:col-span-2" />
          <textarea required placeholder="Describe your reschedule or refund question..." value={ticketForm.message} onChange={(e) => setTicketForm({ ...ticketForm, message: e.target.value })} className="rounded-xl border border-white/15 bg-slate-950 p-3 text-xs text-white sm:col-span-3" />
          <button className="rounded-xl bg-cyan-500 px-4 py-2 text-xs font-bold text-slate-950 sm:w-fit">Submit Ticket</button>
        </form>
        <div className="mt-4 space-y-2">
          {tickets.map((t) => (
            <div key={t.id} className="rounded-xl border border-white/10 bg-slate-950/60 p-3 text-xs">
              <div className="flex justify-between">
                <strong className="text-white">{t.subject} {t.pnr && `(${t.pnr})`}</strong>
                <span className="rounded bg-white/10 px-2 py-0.5 text-[10px]">{t.status}</span>
              </div>
              {t.adminNote && <p className="mt-1 text-emerald-300">Admin: {t.adminNote}</p>}
            </div>
          ))}
        </div>
      </div>
    </section>
  );
};

export default Profile;

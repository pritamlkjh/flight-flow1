import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { Compass, Sparkles, CalendarRange } from 'lucide-react';
import API, { formatMoney } from '../api/api';
import { useAuth } from '../context/AuthContext';
import LeafletMap from '../components/deals/LeafletMap';
import type { Airport, ExploreDestination } from '../types/types';

const Explore = () => {
  const { currency, preferences } = useAuth();
  const [from, setFrom] = useState(preferences?.homeAirportCode || 'CCU');
  const [budget, setBudget] = useState(8000);
  const [vibe, setVibe] = useState('');
  const [airports, setAirports] = useState<Airport[]>([]);
  const [dests, setDests] = useState<ExploreDestination[]>([]);

  useEffect(() => {
    API.get('/airports').then((r) => setAirports(r.data)).catch(() => {});
  }, []);

  useEffect(() => {
    API.get<ExploreDestination[]>('/deals/explore', { params: { from, maxPrice: budget } })
      .then((r) => setDests(r.data))
      .catch(() => {});
  }, [from, budget]);

  const filtered = vibe ? dests.filter((d) => d.vibeTags.includes(vibe)) : dests;

  return (
    <section className="space-y-6">
      <div className="rounded-3xl border border-white/15 bg-slate-900/75 p-6">
        <p className="flex items-center gap-1.5 text-xs font-semibold uppercase tracking-[0.18em] text-cyan-300">
          <Compass className="h-4 w-4" /> Explore by Budget
        </p>
        <h1 className="mt-2 font-display text-3xl font-bold text-white">Where Can You Fly?</h1>
        <div className="mt-5 grid gap-4 md:grid-cols-3">
          <div>
            <label className="text-xs text-slate-400">From Airport</label>
            <select
              value={from}
              onChange={(e) => setFrom(e.target.value)}
              className="mt-1 w-full rounded-xl border border-white/15 bg-slate-950 px-3 py-2.5 text-sm text-white"
            >
              {airports.map((a) => (
                <option key={a.code} value={a.code}>{a.city} ({a.code})</option>
              ))}
            </select>
          </div>
          <div>
            <label className="text-xs text-slate-400">Max Budget: <strong className="text-white">{formatMoney(budget, currency)}</strong></label>
            <input
              type="range"
              min={2000}
              max={15000}
              step={500}
              value={budget}
              onChange={(e) => setBudget(Number(e.target.value))}
              className="mt-3 w-full accent-cyan-400"
            />
          </div>
          <div>
            <label className="text-xs text-slate-400">Travel Vibe</label>
            <select
              value={vibe}
              onChange={(e) => setVibe(e.target.value)}
              className="mt-1 w-full rounded-xl border border-white/15 bg-slate-950 px-3 py-2.5 text-sm text-white"
            >
              <option value="">All Vibes</option>
              {['beaches', 'hills', 'heritage', 'food', 'nightlife', 'nature', 'city'].map((v) => (
                <option key={v} value={v}>{v.charAt(0).toUpperCase() + v.slice(1)}</option>
              ))}
            </select>
          </div>
        </div>
      </div>

      <LeafletMap
        height="420px"
        markers={[
          ...(filtered[0] ? [{ lat: filtered[0].departureLat, lng: filtered[0].departureLng, label: `Origin: ${from}`, color: '#f59e0b' }] : []),
          ...filtered.map((d) => ({
            lat: d.latitude,
            lng: d.longitude,
            label: `${d.city} (${d.airportCode}) — ${formatMoney(d.minPrice, currency)}`,
            sublabel: `${d.vibeTags.join(', ')} • ${d.dealCount} live deal(s)`,
            color: '#22d3ee',
          })),
        ]}
        routes={filtered.map((d) => ({
          from: [d.departureLat, d.departureLng],
          to: [d.latitude, d.longitude],
          color: '#38bdf8',
        }))}
      />

      <div className="grid gap-4 md:grid-cols-2 lg:grid-cols-3">
        {filtered.map((d) => (
          <div key={d.airportCode} className="rounded-2xl border border-white/10 bg-slate-900/75 p-5">
            <div className="flex items-start justify-between">
              <div>
                <h3 className="font-display text-xl font-bold text-white">{d.name}</h3>
                <p className="text-xs text-slate-400">{d.region} • Est. {formatMoney(d.avgDailyBudget, currency)}/day</p>
              </div>
              <span className="font-display text-lg font-bold text-cyan-300">{formatMoney(d.minPrice, currency)}</span>
            </div>
            <p className="mt-2.5 text-xs text-slate-300">{d.description}</p>
            <div className="mt-3 flex flex-wrap gap-1">
              {d.vibeTags.map((t) => (
                <span key={t} className="inline-flex items-center gap-1 rounded-full bg-white/10 px-2 py-0.5 text-[10px] text-slate-200">
                  <Sparkles className="h-2.5 w-2.5" /> {t}
                </span>
              ))}
            </div>
            <div className="mt-4 flex gap-2">
              <Link to={`/book/${d.cheapestDealId}`} className="flex-1 rounded-xl bg-brand-500 py-2 text-center text-xs font-semibold text-white hover:bg-brand-400">
                Book Deal
              </Link>
              <Link to={`/itineraries?dealId=${d.cheapestDealId}`} className="flex items-center gap-1 rounded-xl border border-cyan-400/30 bg-cyan-500/10 px-3 py-2 text-xs font-semibold text-cyan-200 hover:bg-cyan-500/20">
                <CalendarRange className="h-3.5 w-3.5" /> Plan Trip
              </Link>
            </div>
          </div>
        ))}
        {filtered.length === 0 && (
          <div className="col-span-full rounded-2xl border border-dashed border-white/20 p-8 text-center text-sm text-slate-400">
            No destinations under {formatMoney(budget, currency)} from {from}. Try increasing your budget slider!
          </div>
        )}
      </div>
    </section>
  );
};

export default Explore;

import { useEffect, useState } from 'react';
import { Link, useSearchParams } from 'react-router-dom';
import { toast } from 'sonner';
import { ArrowLeftRight, Sparkles, Search, X, Scale, GitBranch, Compass, Flame, CalendarDays } from 'lucide-react';
import API, { extractErrorMessage, formatDuration, formatMoney } from '../api/api';
import { useAuth } from '../context/AuthContext';
import DealCard from '../components/deals/DealCard';
import type { Airport, ConnectingRoute, Deal, HeatmapCell, HomeRecommendations } from '../types/types';

const Home = () => {
  const { user, currency } = useAuth();
  const [searchParams, setSearchParams] = useSearchParams();

  const [from, setFrom] = useState(searchParams.get('from') || '');
  const [to, setTo] = useState(searchParams.get('to') || '');
  const [maxPrice, setMaxPrice] = useState(searchParams.get('maxPrice') || '');
  const [maxStops, setMaxStops] = useState(searchParams.get('stops') || '');
  const [timeBand, setTimeBand] = useState(searchParams.get('time') || 'ALL');
  const [sortBy, setSortBy] = useState(searchParams.get('sort') || 'price');

  const [nlQuery, setNlQuery] = useState('');
  const [nlSummary, setNlSummary] = useState<string | null>(null);
  const [airports, setAirports] = useState<Airport[]>([]);
  const [deals, setDeals] = useState<Deal[]>([]);
  const [connecting, setConnecting] = useState<ConnectingRoute[]>([]);
  const [heatmap, setHeatmap] = useState<HeatmapCell[]>([]);
  const [recs, setRecs] = useState<HomeRecommendations | null>(null);
  const [wishlistIds, setWishlistIds] = useState<Set<number>>(new Set());
  const [compareList, setCompareList] = useState<Deal[]>([]);
  const [loading, setLoading] = useState(true);
  const [slowBoot, setSlowBoot] = useState(false);
  const [activeRecTab, setActiveRecTab] = useState<'picked' | 'weekend' | 'budget' | 'trending'>('picked');

  useEffect(() => {
    const timer = setTimeout(() => setSlowBoot(true), 3000);
    API.get('/airports').then((r) => setAirports(r.data)).catch(() => {});
    API.get<HomeRecommendations>('/recommendations/home')
      .then((r) => setRecs(r.data))
      .catch(() => {})
      .finally(() => clearTimeout(timer));
    return () => clearTimeout(timer);
  }, [user?.id]);

  useEffect(() => {
    if (!user) {
      setWishlistIds(new Set());
      return;
    }
    API.get<Deal[]>('/watchlist').then((r) => setWishlistIds(new Set(r.data.map((d) => d.id)))).catch(() => {});
  }, [user]);

  const fetchFiltered = async (override?: { from?: string; to?: string; maxPrice?: string; maxStops?: string; timeBand?: string; sortBy?: string }) => {
    const f = override?.from ?? from;
    const t = override?.to ?? to;
    const mp = override?.maxPrice ?? maxPrice;
    const ms = override?.maxStops ?? maxStops;
    const tb = override?.timeBand ?? timeBand;
    const sb = override?.sortBy ?? sortBy;

    setLoading(true);
    setNlSummary(null);
    const params: Record<string, string> = {};
    if (f) params.from = f;
    if (t) params.to = t;
    if (mp) params.maxPrice = mp;
    if (ms !== '') params.maxStops = ms;
    if (tb && tb !== 'ALL') params.timeBand = tb;
    if (sb) params.sortBy = sb;
    setSearchParams(params, { replace: true });

    try {
      const res = await API.get('/deals', { params: { ...params, size: 30 } });
      setDeals(res.data.content);
      if (f && t) {
        const [connRes, hmRes] = await Promise.all([
          API.get('/deals/connecting', { params: { from: f, to: t } }),
          API.get('/deals/heatmap', { params: { from: f, to: t } }),
        ]);
        setConnecting(connRes.data);
        setHeatmap(hmRes.data);
      } else {
        setConnecting([]);
        setHeatmap([]);
      }
    } catch (err) {
      toast.error(extractErrorMessage(err));
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    fetchFiltered();
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, []);

  const handleNlSearch = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!nlQuery.trim()) return;
    setLoading(true);
    try {
      const res = await API.post('/deals/search/nl', { query: nlQuery });
      setDeals(res.data.deals);
      setNlSummary(`${res.data.parsedSummary} [${res.data.source}]`);
      if (res.data.from) setFrom(res.data.from);
      if (res.data.to) setTo(res.data.to);
      if (res.data.maxPrice != null) setMaxPrice(String(res.data.maxPrice));
      if (res.data.maxStops != null) setMaxStops(String(res.data.maxStops));
    } catch (err) {
      toast.error(extractErrorMessage(err));
    } finally {
      setLoading(false);
    }
  };

  const toggleWishlist = async (dealId: number) => {
    if (!user) {
      toast.info('Sign in to save deals to your watchlist.');
      return;
    }
    try {
      const res = await API.post(`/watchlist/${dealId}`);
      setWishlistIds((prev) => {
        const next = new Set(prev);
        if (res.data.saved) next.add(dealId);
        else next.delete(dealId);
        return next;
      });
      toast.success(res.data.saved ? 'Saved to watchlist!' : 'Removed from watchlist.');
    } catch (err) {
      toast.error(extractErrorMessage(err));
    }
  };

  const toggleCompare = (deal: Deal) => {
    setCompareList((prev) => {
      if (prev.some((d) => d.id === deal.id)) return prev.filter((d) => d.id !== deal.id);
      if (prev.length >= 3) {
        toast.info('Compare up to 3 deals at a time.');
        return prev;
      }
      return [...prev, deal];
    });
  };

  const recItems = recs
    ? activeRecTab === 'picked' ? recs.pickedForYou
      : activeRecTab === 'weekend' ? recs.weekendEscapes
      : activeRecTab === 'budget' ? recs.under5000
      : recs.trendingNow
    : [];

  return (
    <section className="space-y-10">
      {/* Hero + Natural Language Search + Structured Filters */}
      <div className="rounded-3xl border border-white/15 bg-gradient-to-br from-slate-900/90 via-brand-900/35 to-slate-900/90 p-6 shadow-glow backdrop-blur-xl sm:p-8">
        <div className="flex flex-col gap-5 lg:flex-row lg:items-end lg:justify-between">
          <div>
            <span className="inline-flex items-center gap-1.5 rounded-full border border-brand-300/35 bg-brand-500/15 px-3 py-1 text-[11px] font-semibold uppercase tracking-[0.18em] text-brand-200">
              <Sparkles className="h-3.5 w-3.5" /> AI-Powered Flight Deals &amp; Trip Planning
            </span>
            <h1 className="mt-3 font-display text-3xl font-bold tracking-tight text-white sm:text-5xl">
              Fly Smarter. Plan Every Day.
            </h1>
            <p className="mt-2 max-w-2xl text-sm text-slate-300 sm:text-base">
              Real-time seat locking, hybrid pgvector recommendations, connecting route discovery, and flight-aware day-by-day itineraries.
            </p>
          </div>
          <Link
            to="/explore"
            className="inline-flex items-center justify-center gap-2 rounded-xl border border-cyan-400/35 bg-cyan-500/15 px-4 py-2.5 text-sm font-semibold text-cyan-100 transition hover:bg-cyan-500/25"
          >
            <Compass className="h-4 w-4" /> Explore by Budget Map
          </Link>
        </div>

        {/* Natural language search bar */}
        <form onSubmit={handleNlSearch} className="mt-6 flex flex-col gap-2 sm:flex-row">
          <div className="relative flex-1">
            <Sparkles className="absolute left-3.5 top-3 h-4 w-4 text-purple-300" />
            <input
              value={nlQuery}
              onChange={(e) => setNlQuery(e.target.value)}
              placeholder='Try AI search: "cheapest non-stop from Kolkata to Delhi under 5000" or "quiet beach weekend"...'
              className="w-full rounded-xl border border-purple-400/30 bg-slate-950/80 py-2.5 pl-10 pr-4 text-sm text-white placeholder:text-slate-500 focus:border-purple-400 focus:outline-none"
            />
          </div>
          <button className="inline-flex items-center justify-center gap-2 rounded-xl bg-gradient-to-r from-brand-500 to-purple-500 px-5 py-2.5 text-sm font-semibold text-white transition hover:opacity-95">
            <Search className="h-4 w-4" /> Smart Search
          </button>
        </form>
        {nlSummary && (
          <p className="mt-2 text-xs text-purple-200">{nlSummary}</p>
        )}

        {/* Structured URL-synced Filters */}
        <div className="mt-5 grid gap-3 sm:grid-cols-2 lg:grid-cols-[1fr_auto_1fr_130px_130px_140px_130px_auto]">
          <select
            value={from}
            onChange={(e) => setFrom(e.target.value)}
            className="rounded-xl border border-white/15 bg-slate-950/80 px-3 py-2.5 text-xs text-white focus:border-brand-400 focus:outline-none"
          >
            <option value="">Any Origin</option>
            {airports.map((a) => (
              <option key={a.code} value={a.code}>{a.city} ({a.code})</option>
            ))}
          </select>

          <button
            type="button"
            onClick={() => { setFrom(to); setTo(from); }}
            className="hidden items-center justify-center rounded-xl border border-white/15 bg-slate-900 px-2.5 text-slate-300 hover:text-white lg:flex"
            title="Swap airports"
          >
            <ArrowLeftRight className="h-4 w-4" />
          </button>

          <select
            value={to}
            onChange={(e) => setTo(e.target.value)}
            className="rounded-xl border border-white/15 bg-slate-950/80 px-3 py-2.5 text-xs text-white focus:border-brand-400 focus:outline-none"
          >
            <option value="">Anywhere (Explore)</option>
            {airports.map((a) => (
              <option key={a.code} value={a.code}>{a.city} ({a.code})</option>
            ))}
          </select>

          <input
            type="number"
            placeholder="Max ₹"
            value={maxPrice}
            onChange={(e) => setMaxPrice(e.target.value)}
            className="rounded-xl border border-white/15 bg-slate-950/80 px-3 py-2.5 text-xs text-white placeholder:text-slate-500 focus:border-brand-400 focus:outline-none"
          />

          <select
            value={maxStops}
            onChange={(e) => setMaxStops(e.target.value)}
            className="rounded-xl border border-white/15 bg-slate-950/80 px-3 py-2.5 text-xs text-white focus:border-brand-400 focus:outline-none"
          >
            <option value="">Any Stops</option>
            <option value="0">Non-stop</option>
            <option value="1">Max 1 stop</option>
          </select>

          <select
            value={timeBand}
            onChange={(e) => setTimeBand(e.target.value)}
            className="rounded-xl border border-white/15 bg-slate-950/80 px-3 py-2.5 text-xs text-white focus:border-brand-400 focus:outline-none"
          >
            <option value="ALL">Any Time</option>
            <option value="MORNING">Morning (5-12)</option>
            <option value="AFTERNOON">Afternoon (12-17)</option>
            <option value="EVENING">Evening (17-22)</option>
            <option value="REDEYE">Red-eye (22-5)</option>
          </select>

          <select
            value={sortBy}
            onChange={(e) => setSortBy(e.target.value)}
            className="rounded-xl border border-white/15 bg-slate-950/80 px-3 py-2.5 text-xs text-white focus:border-brand-400 focus:outline-none"
          >
            <option value="price">Cheapest</option>
            <option value="duration">Fastest</option>
            <option value="expiry">Expiring Soon</option>
            <option value="departure">Departure</option>
          </select>

          <button
            onClick={() => fetchFiltered()}
            className="rounded-xl bg-white px-4 py-2.5 text-xs font-bold text-slate-950 transition hover:bg-slate-200"
          >
            Apply
          </button>
        </div>

        {slowBoot && loading && (
          <p className="mt-3 text-xs text-amber-200">Waking up cloud server (free tier cold start)... almost ready!</p>
        )}
      </div>

      {/* Flexible Dates Price Heatmap */}
      {heatmap.length > 0 && (
        <div className="rounded-2xl border border-white/10 bg-slate-900/70 p-5">
          <p className="mb-3 flex items-center gap-2 text-xs font-semibold uppercase tracking-wider text-brand-200">
            <CalendarDays className="h-4 w-4" /> Flexible Dates Fare Strip ({from} → {to})
          </p>
          <div className="flex gap-2 overflow-x-auto pb-1">
            {heatmap.map((cell) => {
              const lowest = Math.min(...heatmap.map((c) => c.minPrice));
              const isCheap = cell.minPrice <= lowest * 1.05;
              return (
                <div
                  key={cell.date}
                  className={`min-w-[92px] rounded-xl border p-2.5 text-center ${
                    isCheap ? 'border-emerald-400/40 bg-emerald-500/15' : 'border-white/10 bg-slate-950/60'
                  }`}
                >
                  <p className="text-[10px] text-slate-400">{new Date(cell.date).toLocaleDateString('en-IN', { weekday: 'short', day: 'numeric', month: 'short' })}</p>
                  <p className={`mt-1 text-xs font-bold ${isCheap ? 'text-emerald-200' : 'text-white'}`}>
                    {formatMoney(cell.minPrice, currency)}
                  </p>
                  <p className="text-[9px] text-slate-500">{cell.dealCount > 0 ? `${cell.dealCount} live` : 'est.'}</p>
                </div>
              );
            })}
          </div>
        </div>
      )}

      {/* Connecting Self-Transfer Routes (BFS/Graph stitched!) */}
      {connecting.length > 0 && (
        <div className="space-y-3">
          <h2 className="flex items-center gap-2 font-display text-xl font-semibold text-white">
            <GitBranch className="h-5 w-5 text-cyan-300" /> Stitched Connecting Options ({from} → {to})
          </h2>
          <div className="grid gap-3 md:grid-cols-2">
            {connecting.map((c, idx) => (
              <div key={idx} className="rounded-2xl border border-amber-400/30 bg-amber-500/10 p-4">
                <div className="flex items-center justify-between">
                  <p className="font-display text-base font-bold text-white">
                    {c.leg1.departureCode} → {c.leg1.arrivalCode} → {c.leg2.arrivalCode}
                  </p>
                  <p className="font-display text-lg font-bold text-amber-200">{formatMoney(c.totalPrice, currency)}</p>
                </div>
                <p className="mt-1 text-xs text-slate-300">
                  {c.leg1.flightNumber} + {c.leg2.flightNumber} • Layover {formatDuration(c.layoverMinutes)} • Total {formatDuration(c.totalDurationMinutes)}
                </p>
                <p className="mt-1.5 text-[11px] text-amber-200">{c.warning}</p>
                <div className="mt-3 flex gap-2">
                  <Link to={`/book/${c.leg1.id}`} className="rounded-lg bg-white/15 px-3 py-1.5 text-[11px] font-semibold text-white hover:bg-white/25">Book Leg 1</Link>
                  <Link to={`/book/${c.leg2.id}`} className="rounded-lg bg-white/15 px-3 py-1.5 text-[11px] font-semibold text-white hover:bg-white/25">Book Leg 2</Link>
                </div>
              </div>
            ))}
          </div>
        </div>
      )}

      {/* Personalized Hybrid Recommendation Carousels */}
      {recs && recItems.length > 0 && (
        <div className="space-y-4">
          <div className="flex flex-wrap items-center justify-between gap-3">
            <div>
              <h2 className="flex items-center gap-2 font-display text-2xl font-bold text-white">
                <Flame className="h-5 w-5 text-amber-400" />
                {recs.personalized ? `Recommended For You (${recs.homeAirport})` : 'Smart Picks For Travelers'}
              </h2>
              <p className="text-xs text-slate-400">Ranked by vibe match, peak season, true discount vs. route median, implicit activity, and pgvector similarity.</p>
            </div>
            <div className="flex gap-1.5 overflow-x-auto">
              {[
                { key: 'picked', label: 'Picked For You' },
                { key: 'weekend', label: 'Weekend Escapes' },
                { key: 'budget', label: 'Under ₹5,000' },
                { key: 'trending', label: 'Trending' },
              ].map((t) => (
                <button
                  key={t.key}
                  onClick={() => setActiveRecTab(t.key as typeof activeRecTab)}
                  className={`whitespace-nowrap rounded-full px-3.5 py-1.5 text-xs font-semibold transition ${
                    activeRecTab === t.key ? 'bg-brand-500 text-white' : 'border border-white/10 bg-slate-900 text-slate-300 hover:bg-white/10'
                  }`}
                >
                  {t.label}
                </button>
              ))}
            </div>
          </div>
          <div className="grid gap-4 md:grid-cols-2 xl:grid-cols-3">
            {recItems.slice(0, 3).map((r) => (
              <DealCard
                key={`rec-${r.deal.id}`}
                deal={r.deal}
                matchScore={r.matchScore}
                why={r.whyRecommended}
                wishlisted={wishlistIds.has(r.deal.id)}
                onToggleWishlist={toggleWishlist}
                compared={compareList.some((c) => c.id === r.deal.id)}
                onToggleCompare={toggleCompare}
              />
            ))}
          </div>
        </div>
      )}

      {/* All Filtered Deals Grid */}
      <div className="space-y-4">
        <div className="flex items-center justify-between">
          <h2 className="font-display text-2xl font-bold text-white">All Live Flight Deals ({deals.length})</h2>
          {(from || to || maxPrice || maxStops !== '') && (
            <button
              onClick={() => {
                setFrom(''); setTo(''); setMaxPrice(''); setMaxStops(''); setTimeBand('ALL');
                fetchFiltered({ from: '', to: '', maxPrice: '', maxStops: '', timeBand: 'ALL' });
              }}
              className="text-xs font-semibold text-brand-300 hover:underline"
            >
              Reset filters
            </button>
          )}
        </div>

        {loading ? (
          <div className="grid gap-4 md:grid-cols-2 xl:grid-cols-3">
            {[1, 2, 3, 4, 5, 6].map((i) => (
              <div key={i} className="h-64 animate-pulse rounded-2xl border border-white/10 bg-slate-900/60" />
            ))}
          </div>
        ) : deals.length === 0 ? (
          <div className="rounded-2xl border border-dashed border-white/20 bg-slate-900/70 p-10 text-center">
            <p className="font-display text-lg font-semibold text-white">No exact matches for those filters.</p>
            <p className="mt-1 text-sm text-slate-400">Try relaxing your max price or switching stops to Any.</p>
            <button
              onClick={() => {
                setMaxPrice(''); setMaxStops('');
                fetchFiltered({ maxPrice: '', maxStops: '' });
              }}
              className="mt-4 rounded-xl bg-brand-500 px-4 py-2 text-xs font-semibold text-white hover:bg-brand-400"
            >
              Show Relaxed Results
            </button>
          </div>
        ) : (
          <div className="grid gap-4 md:grid-cols-2 xl:grid-cols-3">
            {deals.map((d) => (
              <DealCard
                key={d.id}
                deal={d}
                wishlisted={wishlistIds.has(d.id)}
                onToggleWishlist={toggleWishlist}
                compared={compareList.some((c) => c.id === d.id)}
                onToggleCompare={toggleCompare}
              />
            ))}
          </div>
        )}
      </div>

      {/* Side-by-Side Comparison Drawer */}
      {compareList.length > 0 && (
        <div className="fixed bottom-4 left-4 right-24 z-30 mx-auto max-w-4xl rounded-2xl border border-brand-400/40 bg-slate-900/95 p-4 shadow-2xl backdrop-blur-xl">
          <div className="mb-3 flex items-center justify-between">
            <p className="flex items-center gap-2 text-xs font-semibold uppercase tracking-wider text-brand-200">
              <Scale className="h-4 w-4" /> Comparing {compareList.length}/3 Deals
            </p>
            <button onClick={() => setCompareList([])} className="rounded-lg p-1 text-slate-400 hover:text-white">
              <X className="h-4 w-4" />
            </button>
          </div>
          <div className="grid gap-3 sm:grid-cols-3">
            {compareList.map((d) => (
              <div key={d.id} className="rounded-xl border border-white/10 bg-slate-950/70 p-3 text-xs">
                <div className="flex justify-between font-bold text-white">
                  <span>{d.departureCode} → {d.arrivalCode}</span>
                  <span>{formatMoney(d.price, currency)}</span>
                </div>
                <p className="mt-1 text-slate-400">{d.airlineName} • {formatDuration(d.durationMinutes)} • {d.stops === 0 ? 'Direct' : `${d.stops} stop`}</p>
                <p className="text-slate-400">Bag: {d.cabinBagKg}+{d.checkinBagKg}kg • {d.cancellationPolicyCode}</p>
                <Link to={`/book/${d.id}`} className="mt-2 inline-block text-brand-300 hover:underline">Book →</Link>
              </div>
            ))}
          </div>
        </div>
      )}
    </section>
  );
};

export default Home;

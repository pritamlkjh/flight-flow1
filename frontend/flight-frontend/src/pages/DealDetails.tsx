import { useEffect, useState } from 'react';
import { Link, useParams } from 'react-router-dom';
import { toast } from 'sonner';
import { ResponsiveContainer, AreaChart, Area, XAxis, YAxis, Tooltip } from 'recharts';
import { CalendarRange, Luggage, ShieldCheck, Star, TrendingDown, ArrowLeft } from 'lucide-react';
import API, { extractErrorMessage, formatDuration, formatMoney } from '../api/api';
import { useAuth } from '../context/AuthContext';
import LeafletMap from '../components/deals/LeafletMap';
import DealCard from '../components/deals/DealCard';
import type { Deal, PriceAnalysis, RecommendedDeal, Review } from '../types/types';

const DealDetails = () => {
  const { dealId } = useParams();
  const { user, currency } = useAuth();
  const [deal, setDeal] = useState<Deal | null>(null);
  const [analysis, setAnalysis] = useState<PriceAnalysis | null>(null);
  const [reviews, setReviews] = useState<Review[]>([]);
  const [alts, setAlts] = useState<RecommendedDeal[]>([]);
  const [reviewForm, setReviewForm] = useState({ punctuality: 5, comfort: 4, crew: 5, valueScore: 5, comment: '' });

  useEffect(() => {
    if (!dealId) return;
    API.get<Deal>(`/deals/${dealId}`).then((r) => {
      setDeal(r.data);
      API.post('/interactions', { dealId: r.data.id, arrivalCode: r.data.arrivalCode, interactionType: 'VIEW' }).catch(() => {});
    });
    API.get<PriceAnalysis>(`/deals/${dealId}/price-analysis`).then((r) => setAnalysis(r.data)).catch(() => {});
    API.get<Review[]>(`/deals/${dealId}/reviews`).then((r) => setReviews(r.data)).catch(() => {});
    API.get<RecommendedDeal[]>(`/recommendations/alternatives/${dealId}`).then((r) => setAlts(r.data)).catch(() => {});
  }, [dealId]);

  const submitReview = async (e: React.FormEvent) => {
    e.preventDefault();
    try {
      await API.post(`/deals/${dealId}/reviews`, reviewForm);
      toast.success('Review posted!');
      setReviewForm({ punctuality: 5, comfort: 4, crew: 5, valueScore: 5, comment: '' });
      const r = await API.get<Review[]>(`/deals/${dealId}/reviews`);
      setReviews(r.data);
    } catch (err) {
      toast.error(extractErrorMessage(err));
    }
  };

  if (!deal) return <div className="h-72 animate-pulse rounded-3xl bg-slate-900/60" />;

  const chartData = analysis?.history.map((p) => ({
    date: new Date(p.recordedAt).toLocaleDateString('en-IN', { day: 'numeric', month: 'short' }),
    price: p.price,
  })) || [];

  return (
    <section className="space-y-8">
      <Link to="/" className="inline-flex items-center gap-1.5 text-xs font-semibold text-slate-300 hover:text-white">
        <ArrowLeft className="h-3.5 w-3.5" /> Back to Deals
      </Link>

      <div className="grid gap-6 lg:grid-cols-[1.5fr_1fr]">
        <div className="space-y-6">
          <div className="rounded-3xl border border-white/15 bg-slate-900/80 p-6">
            <div className="flex flex-wrap items-center justify-between gap-3">
              <div>
                <p className="text-xs font-semibold uppercase tracking-wider text-brand-300">{deal.airlineName} • {deal.flightNumber} • {deal.aircraftType}</p>
                <h1 className="mt-1 font-display text-3xl font-bold text-white">
                  {deal.departureCity} ({deal.departureCode}) → {deal.arrivalCity} ({deal.arrivalCode})
                </h1>
              </div>
              <div className="text-right">
                {deal.originalPrice > deal.price && (
                  <p className="text-sm text-slate-500 line-through">{formatMoney(deal.originalPrice, currency)}</p>
                )}
                <p className="font-display text-3xl font-bold text-white">{formatMoney(deal.price, currency)}</p>
              </div>
            </div>

            <div className="mt-5 grid gap-3 rounded-2xl border border-white/10 bg-slate-950/60 p-4 text-xs sm:grid-cols-3">
              <div><p className="text-slate-400">Schedule</p><p className="mt-0.5 font-semibold text-white">{formatDuration(deal.durationMinutes)} • {deal.stops === 0 ? 'Non-stop' : `${deal.stops} stop`}</p></div>
              <div><p className="text-slate-400 flex items-center gap-1"><Luggage className="h-3.5 w-3.5" /> Baggage</p><p className="mt-0.5 font-semibold text-white">{deal.cabinBagKg}kg cabin + {deal.checkinBagKg}kg check-in</p></div>
              <div><p className="text-slate-400 flex items-center gap-1"><ShieldCheck className="h-3.5 w-3.5" /> Policy</p><p className="mt-0.5 font-semibold text-white">{deal.cancellationPolicyCode} • {deal.availableSeats} seats left</p></div>
            </div>

            {analysis && (
              <div className="mt-5 rounded-2xl border border-emerald-400/25 bg-emerald-500/10 p-4">
                <div className="flex flex-wrap items-center justify-between gap-2">
                  <p className="flex items-center gap-1.5 text-sm font-bold text-emerald-200">
                    <TrendingDown className="h-4 w-4" />
                    {analysis.qualityLabel.replace('_', ' ')} ({analysis.qualityScore}/100) • {analysis.buyAdvice.replace('_', ' ')}
                  </p>
                  <p className="text-xs text-slate-300">Route Median: {formatMoney(analysis.routeMedian, currency)}</p>
                </div>
                <p className="mt-1 text-xs text-slate-200">{analysis.buyAdviceReason}</p>
              </div>
            )}

            <div className="mt-5 flex flex-wrap gap-3">
              <Link to={`/book/${deal.id}`} className="rounded-xl bg-brand-500 px-6 py-3 text-sm font-semibold text-white hover:bg-brand-400">
                Select Seats &amp; Book Now
              </Link>
              <Link to={`/itineraries?dealId=${deal.id}`} className="inline-flex items-center gap-2 rounded-xl border border-cyan-400/40 bg-cyan-500/15 px-5 py-3 text-sm font-semibold text-cyan-100 hover:bg-cyan-500/25">
                <CalendarRange className="h-4 w-4" /> Plan Trip Itinerary
              </Link>
            </div>
          </div>

          {chartData.length > 0 && (
            <div className="rounded-2xl border border-white/10 bg-slate-900/75 p-5">
              <h2 className="mb-3 font-display text-lg font-semibold text-white">Route Price History ({deal.departureCode}–{deal.arrivalCode})</h2>
              <div className="h-48">
                <ResponsiveContainer width="100%" height="100%">
                  <AreaChart data={chartData}>
                    <XAxis dataKey="date" stroke="#94a3b8" fontSize={11} />
                    <YAxis stroke="#94a3b8" fontSize={11} />
                    <Tooltip contentStyle={{ background: '#0f172a', border: '1px solid #334155', borderRadius: 12 }} />
                    <Area type="monotone" dataKey="price" stroke="#38bdf8" fill="#38bdf8" fillOpacity={0.2} strokeWidth={2} />
                  </AreaChart>
                </ResponsiveContainer>
              </div>
            </div>
          )}

          {/* Verified Reviews */}
          <div className="rounded-2xl border border-white/10 bg-slate-900/75 p-5">
            <h2 className="font-display text-lg font-semibold text-white">Route Reviews ({reviews.length})</h2>
            <div className="mt-3 space-y-3">
              {reviews.map((r) => (
                <div key={r.id} className="rounded-xl border border-white/10 bg-slate-950/60 p-3.5 text-xs">
                  <div className="flex flex-wrap gap-3 text-amber-300">
                    <span className="inline-flex items-center gap-1"><Star className="h-3 w-3 fill-current" /> Punctuality {r.punctuality}/5</span>
                    <span>Comfort {r.comfort}/5</span>
                    <span>Crew {r.crew}/5</span>
                    <span>Value {r.valueScore}/5</span>
                  </div>
                  {r.comment && <p className="mt-1.5 text-slate-200">{r.comment}</p>}
                </div>
              ))}
              {reviews.length === 0 && <p className="text-xs text-slate-400">No verified reviews yet for this route.</p>}
            </div>

            {user && (
              <form onSubmit={submitReview} className="mt-4 space-y-2 border-t border-white/10 pt-4">
                <p className="text-xs font-semibold text-slate-200">Post Verified Review (requires confirmed booking)</p>
                <div className="grid grid-cols-4 gap-2 text-[11px]">
                  {(['punctuality', 'comfort', 'crew', 'valueScore'] as const).map((k) => (
                    <label key={k} className="flex flex-col text-slate-400">
                      {k === 'valueScore' ? 'Value' : k.charAt(0).toUpperCase() + k.slice(1)}
                      <select
                        value={reviewForm[k]}
                        onChange={(e) => setReviewForm({ ...reviewForm, [k]: Number(e.target.value) })}
                        className="mt-1 rounded-lg border border-white/15 bg-slate-950 px-2 py-1 text-white"
                      >
                        {[5, 4, 3, 2, 1].map((n) => <option key={n} value={n}>{n} ★</option>)}
                      </select>
                    </label>
                  ))}
                </div>
                <textarea
                  value={reviewForm.comment}
                  onChange={(e) => setReviewForm({ ...reviewForm, comment: e.target.value })}
                  placeholder="Share punctuality, seat comfort, or tips..."
                  className="w-full rounded-xl border border-white/15 bg-slate-950 p-2.5 text-xs text-white"
                />
                <button className="rounded-xl bg-white/15 px-4 py-2 text-xs font-semibold text-white hover:bg-white/25">Submit Review</button>
              </form>
            )}
          </div>
        </div>

        <div className="space-y-4">
          <LeafletMap
            height="320px"
            markers={[
              { lat: deal.departureLat, lng: deal.departureLng, label: deal.departureCity, sublabel: deal.departureCode, color: '#f59e0b' },
              { lat: deal.arrivalLat, lng: deal.arrivalLng, label: deal.arrivalCity, sublabel: deal.arrivalCode, color: '#22d3ee' },
            ]}
            routes={[{ from: [deal.departureLat, deal.departureLng], to: [deal.arrivalLat, deal.arrivalLng], color: '#38bdf8' }]}
          />
          <div className="rounded-2xl border border-white/10 bg-slate-900/75 p-5 text-xs text-slate-300">
            <h3 className="font-display text-sm font-semibold text-white">Special Fare Discounts</h3>
            <ul className="mt-2 space-y-1">
              <li>• Student: <strong className="text-emerald-300">{deal.studentDiscountPct}% off</strong> (carry valid ID)</li>
              <li>• Senior Citizen (60+): <strong className="text-emerald-300">{deal.seniorDiscountPct}% off</strong></li>
              <li>• Armed Forces: <strong className="text-emerald-300">{deal.armedForcesDiscountPct}% off</strong></li>
            </ul>
          </div>
        </div>
      </div>

      {alts.length > 0 && (
        <div className="space-y-3">
          <h2 className="font-display text-xl font-bold text-white">Smart Alternatives</h2>
          <div className="grid gap-4 md:grid-cols-2 lg:grid-cols-4">
            {alts.map((a) => <DealCard key={a.deal.id} deal={a.deal} matchScore={a.matchScore} why={a.whyRecommended} />)}
          </div>
        </div>
      )}
    </section>
  );
};

export default DealDetails;

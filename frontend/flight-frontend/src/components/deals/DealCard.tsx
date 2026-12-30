import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { Clock, Heart, Scale, Sparkles, Luggage, CalendarRange } from 'lucide-react';
import type { Deal } from '../../types/types';
import { formatDuration, formatMoney } from '../../api/api';
import { useAuth } from '../../context/AuthContext';

interface DealCardProps {
  deal: Deal;
  why?: string[];
  matchScore?: number;
  compared?: boolean;
  onToggleCompare?: (deal: Deal) => void;
  onToggleWishlist?: (dealId: number) => void;
  wishlisted?: boolean;
}

const formatTime = (iso: string) =>
  new Date(iso).toLocaleTimeString('en-IN', { hour: '2-digit', minute: '2-digit', hour12: false });

const DealCard = ({ deal, why, matchScore, compared, onToggleCompare, onToggleWishlist, wishlisted }: DealCardProps) => {
  const { currency } = useAuth();
  const [countdown, setCountdown] = useState('');

  useEffect(() => {
    const tick = () => {
      const diff = new Date(deal.expiryTime).getTime() - Date.now();
      if (diff <= 0) {
        setCountdown('Expired');
        return;
      }
      const hrs = Math.floor(diff / 3600000);
      const mins = Math.floor((diff % 3600000) / 60000);
      const secs = Math.floor((diff % 60000) / 1000);
      setCountdown(hrs < 24 ? `${hrs}h ${mins}m ${secs}s` : `${Math.floor(hrs / 24)}d ${hrs % 24}h`);
    };
    tick();
    const t = setInterval(tick, 1000);
    return () => clearInterval(t);
  }, [deal.expiryTime]);

  const qualityBadge =
    deal.dealQualityLabel === 'GREAT_DEAL'
      ? 'bg-emerald-500/15 text-emerald-200 border-emerald-400/30'
      : deal.dealQualityLabel === 'GOOD_DEAL'
      ? 'bg-cyan-500/15 text-cyan-200 border-cyan-400/30'
      : 'bg-slate-500/15 text-slate-300 border-white/10';

  return (
    <article className="group flex h-full flex-col justify-between rounded-2xl border border-white/10 bg-slate-900/75 p-5 transition hover:-translate-y-0.5 hover:border-brand-400/50 hover:bg-slate-900">
      <div>
        <div className="mb-3 flex items-center justify-between gap-2">
          <div className="flex items-center gap-2">
            <span
              className="inline-flex h-7 w-7 items-center justify-center rounded-lg text-[11px] font-bold text-white"
              style={{ backgroundColor: deal.airlineColor }}
            >
              {deal.airlineCode}
            </span>
            <div className="leading-tight">
              <p className="text-xs font-semibold text-white">{deal.airlineName}</p>
              <p className="text-[10px] text-slate-400">{deal.flightNumber} • {deal.cabinClass.replace('_', ' ')}</p>
            </div>
          </div>

          <div className="flex items-center gap-1.5">
            {matchScore !== undefined && (
              <span className="rounded-full bg-brand-500/20 px-2 py-0.5 text-[10px] font-semibold text-brand-200">
                {matchScore}% match
              </span>
            )}
            <span className={`rounded-full border px-2 py-0.5 text-[10px] font-semibold ${qualityBadge}`}>
              {deal.discountPct > 0 ? `${deal.discountPct}% OFF` : deal.dealQualityLabel.replace('_', ' ')}
            </span>
          </div>
        </div>

        <div className="my-4 flex items-center justify-between gap-2">
          <div>
            <p className="font-display text-2xl font-bold text-white">{deal.departureCode}</p>
            <p className="text-xs text-slate-400">{formatTime(deal.departureTime)}</p>
          </div>
          <div className="flex flex-1 flex-col items-center px-2">
            <span className="text-[10px] font-medium text-slate-400">{formatDuration(deal.durationMinutes)}</span>
            <div className="my-1 flex w-full items-center gap-1">
              <span className="h-1.5 w-1.5 rounded-full bg-brand-400" />
              <div className="h-[1px] flex-1 border-t border-dashed border-slate-500" />
              <span className="h-1.5 w-1.5 rounded-full bg-cyan-400" />
            </div>
            <span className="text-[10px] text-emerald-300">
              {deal.stops === 0 ? 'Non-stop' : `${deal.stops} stop${deal.layoverAirport ? ` (${deal.layoverAirport})` : ''}`}
            </span>
          </div>
          <div className="text-right">
            <p className="font-display text-2xl font-bold text-white">{deal.arrivalCode}</p>
            <p className="text-xs text-slate-400">{formatTime(deal.arrivalTime)}</p>
          </div>
        </div>

        <p className="text-xs text-slate-300">
          {deal.departureCity} → <span className="font-semibold text-white">{deal.arrivalCity}</span>
        </p>

        {why && why.length > 0 && (
          <div className="mt-2.5 flex flex-wrap gap-1">
            {why.map((r) => (
              <span key={r} className="inline-flex items-center gap-1 rounded-full bg-purple-500/15 px-2 py-0.5 text-[10px] text-purple-200">
                <Sparkles className="h-2.5 w-2.5" />
                {r}
              </span>
            ))}
          </div>
        )}

        <div className="mt-3 flex flex-wrap items-center gap-3 text-[11px] text-slate-400">
          <span className="inline-flex items-center gap-1">
            <Luggage className="h-3.5 w-3.5" /> {deal.cabinBagKg}+{deal.checkinBagKg}kg
          </span>
          <span className="inline-flex items-center gap-1 text-amber-200/90">
            <Clock className="h-3.5 w-3.5" /> {countdown}
          </span>
          <span className={deal.availableSeats <= 8 ? 'font-semibold text-rose-300' : ''}>
            {deal.availableSeats} seats left
          </span>
        </div>
      </div>

      <div className="mt-4 border-t border-white/10 pt-3.5">
        <div className="mb-3 flex items-end justify-between">
          <div>
            {deal.originalPrice > deal.price && (
              <p className="text-xs text-slate-500 line-through">{formatMoney(deal.originalPrice, currency)}</p>
            )}
            <p className="font-display text-2xl font-bold text-white">{formatMoney(deal.price, currency)}</p>
          </div>
          <div className="flex items-center gap-1">
            {onToggleWishlist && (
              <button
                onClick={() => onToggleWishlist(deal.id)}
                className={`rounded-lg border p-1.5 transition ${
                  wishlisted ? 'border-rose-400/50 bg-rose-500/20 text-rose-300' : 'border-white/10 text-slate-400 hover:text-white'
                }`}
                title="Save to watchlist"
              >
                <Heart className={`h-3.5 w-3.5 ${wishlisted ? 'fill-current' : ''}`} />
              </button>
            )}
            {onToggleCompare && (
              <button
                onClick={() => onToggleCompare(deal)}
                className={`rounded-lg border p-1.5 transition ${
                  compared ? 'border-brand-400 bg-brand-500/20 text-brand-200' : 'border-white/10 text-slate-400 hover:text-white'
                }`}
                title="Compare side-by-side"
              >
                <Scale className="h-3.5 w-3.5" />
              </button>
            )}
          </div>
        </div>

        <div className="grid grid-cols-[1fr_auto_auto] gap-2">
          <Link
            to={`/book/${deal.id}`}
            className="rounded-xl bg-brand-500 px-3 py-2 text-center text-xs font-semibold text-white transition hover:bg-brand-400"
          >
            Book Now
          </Link>
          <Link
            to={`/deals/${deal.id}`}
            className="rounded-xl border border-white/15 px-3 py-2 text-xs font-semibold text-slate-200 transition hover:bg-white/10"
          >
            Details
          </Link>
          <Link
            to={`/itineraries?dealId=${deal.id}`}
            className="rounded-xl border border-cyan-400/30 bg-cyan-500/10 p-2 text-cyan-200 transition hover:bg-cyan-500/20"
            title="Plan trip itinerary from this flight"
          >
            <CalendarRange className="h-4 w-4" />
          </Link>
        </div>
      </div>
    </article>
  );
};

export default DealCard;

import { useEffect, useState } from 'react';
import { useParams } from 'react-router-dom';
import { toast } from 'sonner';
import { ThumbsUp } from 'lucide-react';
import API, { extractErrorMessage, formatMoney } from '../api/api';
import type { Itinerary } from '../types/types';

const SharedItinerary = () => {
  const { shareToken } = useParams();
  const [it, setIt] = useState<Itinerary | null>(null);

  useEffect(() => {
    API.get<Itinerary>(`/itineraries/shared/${shareToken}`)
      .then((r) => setIt(r.data))
      .catch((err) => toast.error(extractErrorMessage(err)));
  }, [shareToken]);

  const upvote = async (itemId: number) => {
    try {
      const res = await API.post<Itinerary>(`/itineraries/shared/${shareToken}/vote`, { itemId });
      setIt(res.data);
      toast.success('Vote recorded!');
    } catch (err) {
      toast.error(extractErrorMessage(err));
    }
  };

  if (!it) return <div className="p-10 text-center text-sm text-slate-400">Loading shared trip plan...</div>;

  return (
    <section className="mx-auto max-w-3xl space-y-5">
      <div className="rounded-3xl border border-purple-400/30 bg-slate-900/80 p-6">
        <p className="text-xs font-semibold uppercase tracking-[0.18em] text-purple-300">Shared Trip Plan — Upvote Your Favorites</p>
        <h1 className="mt-1 font-display text-3xl font-bold text-white">{it.title}</h1>
        <p className="mt-1 text-xs text-slate-400">{it.destinationCity} • {it.startDate} to {it.endDate} • {it.travelersCount} travelers</p>
      </div>
      {it.days.map((d) => (
        <div key={d.dayNumber} className="space-y-2 rounded-2xl border border-white/10 bg-slate-900/75 p-5">
          <h2 className="font-display text-lg font-bold text-white">Day {d.dayNumber} — {d.theme}</h2>
          {d.items.map((item) => (
            <div key={item.id} className="flex items-center justify-between gap-3 rounded-xl border border-white/10 bg-slate-950/60 p-3 text-xs">
              <div>
                <p className="font-semibold text-white">{item.startTime}–{item.endTime} • {item.title}</p>
                <p className="text-slate-400">{item.notes} • Est. {formatMoney(item.estimatedCost)}</p>
              </div>
              {item.id && (
                <button
                  onClick={() => upvote(item.id!)}
                  className="inline-flex items-center gap-1 rounded-lg border border-purple-400/30 bg-purple-500/15 px-2.5 py-1.5 font-bold text-purple-200 hover:bg-purple-500/25"
                >
                  <ThumbsUp className="h-3.5 w-3.5" /> {item.upvotes || 0}
                </button>
              )}
            </div>
          ))}
        </div>
      ))}
    </section>
  );
};

export default SharedItinerary;

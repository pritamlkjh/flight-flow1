import { useEffect, useState } from 'react';
import { useSearchParams } from 'react-router-dom';
import { toast } from 'sonner';
import { Sparkles, Download, CalendarPlus, Share2, Trash2, Plus, GripVertical, ArrowUp, ArrowDown } from 'lucide-react';
import API, { API_BASE_URL, extractErrorMessage, formatMoney, tokenStore } from '../api/api';
import { useAuth } from '../context/AuthContext';
import LeafletMap from '../components/deals/LeafletMap';
import type { Airport, Itinerary, ItineraryItem } from '../types/types';

const DAY_COLORS = ['#38bdf8', '#a78bfa', '#34d399', '#fbbf24', '#fb7185', '#f97316', '#2dd4bf'];

const ItineraryPlanner = () => {
  const { currency } = useAuth();
  const [params] = useSearchParams();
  const [itineraries, setItineraries] = useState<Itinerary[]>([]);
  const [selected, setSelected] = useState<Itinerary | null>(null);
  const [activeDayIdx, setActiveDayIdx] = useState(0);
  const [airports, setAirports] = useState<Airport[]>([]);
  const [busy, setBusy] = useState(false);

  const [genForm, setGenForm] = useState({
    bookingId: params.get('bookingId') || '',
    dealId: params.get('dealId') || '',
    destinationCode: 'GOI',
    durationDays: 3,
    travelersCount: 2,
    targetBudget: 20000,
    pace: 'BALANCED',
    travelGroup: 'FRIENDS',
    interests: ['BEACH', 'FOOD', 'HERITAGE'],
  });
  const [newItem, setNewItem] = useState({ title: '', category: 'SIGHTSEEING', startTime: '17:00', endTime: '18:30', estimatedCost: 300, notes: '' });

  const loadAll = async () => {
    try {
      const [itRes, airRes] = await Promise.all([API.get<Itinerary[]>('/itineraries/me'), API.get<Airport[]>('/airports')]);
      setItineraries(itRes.data);
      setAirports(airRes.data);
      localStorage.setItem('ff_cached_itineraries', JSON.stringify(itRes.data));
      if (!selected && itRes.data.length > 0) setSelected(itRes.data[0]);
    } catch {
      const cached = localStorage.getItem('ff_cached_itineraries');
      if (cached) {
        const list = JSON.parse(cached) as Itinerary[];
        setItineraries(list);
        if (!selected && list.length > 0) setSelected(list[0]);
      }
    }
  };

  useEffect(() => {
    loadAll();
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, []);

  const handleGenerate = async (e: React.FormEvent) => {
    e.preventDefault();
    setBusy(true);
    try {
      const res = await API.post<Itinerary>('/itineraries/generate', {
        bookingId: genForm.bookingId ? Number(genForm.bookingId) : undefined,
        dealId: genForm.dealId ? Number(genForm.dealId) : undefined,
        destinationCode: genForm.destinationCode,
        durationDays: genForm.durationDays,
        travelersCount: genForm.travelersCount,
        targetBudget: genForm.targetBudget,
        pace: genForm.pace,
        travelGroup: genForm.travelGroup,
        interests: genForm.interests,
      });
      setItineraries((prev) => [res.data, ...prev]);
      setSelected(res.data);
      setActiveDayIdx(0);
      toast.success(`Generated flight-aware ${res.data.title}!`);
    } catch (err) {
      toast.error(extractErrorMessage(err));
    } finally {
      setBusy(false);
    }
  };

  const persistUpdate = async (updated: Itinerary) => {
    try {
      const res = await API.put<Itinerary>(`/itineraries/${updated.id}`, {
        title: updated.title,
        targetBudget: updated.targetBudget,
        isPublic: updated.public,
        packingChecklist: updated.packingChecklist,
        days: updated.days,
      });
      setSelected(res.data);
      setItineraries((prev) => prev.map((x) => (x.id === res.data.id ? res.data : x)));
      toast.success('Itinerary saved!');
    } catch (err) {
      toast.error(extractErrorMessage(err));
    }
  };

  const moveItem = (dayIdx: number, itemIdx: number, dir: -1 | 1) => {
    if (!selected) return;
    const days = structuredClone(selected.days);
    const list = days[dayIdx].items;
    const targetIdx = itemIdx + dir;
    if (targetIdx < 0 || targetIdx >= list.length) return;
    [list[itemIdx], list[targetIdx]] = [list[targetIdx], list[itemIdx]];
    list.forEach((it, i) => (it.sortOrder = i));
    persistUpdate({ ...selected, days });
  };

  const onDropToDay = (e: React.DragEvent, targetDayIdx: number) => {
    e.preventDefault();
    if (!selected) return;
    const payload = JSON.parse(e.dataTransfer.getData('text/plain')) as { fromDayIdx: number; itemIdx: number };
    if (payload.fromDayIdx === targetDayIdx) return;
    const days = structuredClone(selected.days);
    const [moved] = days[payload.fromDayIdx].items.splice(payload.itemIdx, 1);
    days[targetDayIdx].items.push(moved);
    days.forEach((d) => d.items.forEach((it, i) => (it.sortOrder = i)));
    setActiveDayIdx(targetDayIdx);
    persistUpdate({ ...selected, days });
  };

  const addActivity = () => {
    if (!selected || !newItem.title.trim()) return;
    const days = structuredClone(selected.days);
    days[activeDayIdx].items.push({
      title: newItem.title,
      category: newItem.category,
      startTime: newItem.startTime,
      endTime: newItem.endTime,
      estimatedCost: Number(newItem.estimatedCost),
      notes: newItem.notes,
      locationName: selected.destinationCity,
      sortOrder: days[activeDayIdx].items.length,
    } as ItineraryItem);
    setNewItem({ title: '', category: 'SIGHTSEEING', startTime: '17:00', endTime: '18:30', estimatedCost: 300, notes: '' });
    persistUpdate({ ...selected, days });
  };

  const removeActivity = (dayIdx: number, itemIdx: number) => {
    if (!selected) return;
    const days = structuredClone(selected.days);
    days[dayIdx].items.splice(itemIdx, 1);
    persistUpdate({ ...selected, days });
  };

  const downloadExport = async (type: 'pdf' | 'calendar.ics') => {
    if (!selected) return;
    const res = await fetch(`${API_BASE_URL}/api/v1/itineraries/${selected.id}/${type}`, {
      headers: { Authorization: `Bearer ${tokenStore.getAccess()}` },
    });
    const blob = await res.blob();
    const url = URL.createObjectURL(blob);
    const a = document.createElement('a');
    a.href = url;
    a.download = `FlightFlow-Itinerary-${selected.destinationCode}.${type === 'pdf' ? 'pdf' : 'ics'}`;
    a.click();
    URL.revokeObjectURL(url);
  };

  const shareLink = async () => {
    if (!selected) return;
    if (!selected.public) {
      await persistUpdate({ ...selected, public: true });
    }
    const url = `${window.location.origin}/itineraries/shared/${selected.shareToken}`;
    await navigator.clipboard.writeText(url).catch(() => {});
    toast.success(`Share link copied! Friends can upvote stops at ${url}`);
  };

  const activitiesTotal = selected
    ? selected.days.reduce((sum, d) => sum + d.items.reduce((s, it) => s + Number(it.estimatedCost || 0), 0), 0)
    : 0;
  const grandTotal = selected
    ? Number(selected.flightCost) + Number(selected.estimatedStayCost) + Number(selected.estimatedFoodCost) + Number(selected.estimatedTransitCost) + activitiesTotal
    : 0;

  const mapMarkers = selected
    ? selected.days.flatMap((d, di) =>
        d.items
          .filter((it) => it.latitude && it.longitude)
          .map((it) => ({
            lat: it.latitude!,
            lng: it.longitude!,
            label: `Day ${d.dayNumber}: ${it.title}`,
            sublabel: `${it.startTime}–${it.endTime} • ${formatMoney(it.estimatedCost, currency)}`,
            color: DAY_COLORS[di % DAY_COLORS.length],
          }))
      )
    : [];

  return (
    <section className="space-y-6">
      {/* Generator Form */}
      <form onSubmit={handleGenerate} className="rounded-3xl border border-cyan-400/25 bg-gradient-to-br from-slate-900/90 to-cyan-950/35 p-6">
        <p className="flex items-center gap-1.5 text-xs font-semibold uppercase tracking-[0.18em] text-cyan-300">
          <Sparkles className="h-4 w-4" /> Flight-Aware Travel Itinerary Maker
        </p>
        <h1 className="mt-1 font-display text-3xl font-bold text-white">Plan Your Next Trip</h1>
        <div className="mt-4 grid gap-3 sm:grid-cols-2 lg:grid-cols-6">
          <select value={genForm.destinationCode} onChange={(e) => setGenForm({ ...genForm, destinationCode: e.target.value })} className="rounded-xl border border-white/15 bg-slate-950 px-3 py-2 text-xs text-white">
            {airports.map((a) => <option key={a.code} value={a.code}>{a.city} ({a.code})</option>)}
          </select>
          <input type="number" min={1} max={7} value={genForm.durationDays} onChange={(e) => setGenForm({ ...genForm, durationDays: Number(e.target.value) })} placeholder="Days" className="rounded-xl border border-white/15 bg-slate-950 px-3 py-2 text-xs text-white" />
          <input type="number" min={1} max={10} value={genForm.travelersCount} onChange={(e) => setGenForm({ ...genForm, travelersCount: Number(e.target.value) })} placeholder="Travelers" className="rounded-xl border border-white/15 bg-slate-950 px-3 py-2 text-xs text-white" />
          <input type="number" min={2000} step={1000} value={genForm.targetBudget} onChange={(e) => setGenForm({ ...genForm, targetBudget: Number(e.target.value) })} placeholder="Target ₹" className="rounded-xl border border-white/15 bg-slate-950 px-3 py-2 text-xs text-white" />
          <select value={genForm.pace} onChange={(e) => setGenForm({ ...genForm, pace: e.target.value })} className="rounded-xl border border-white/15 bg-slate-950 px-3 py-2 text-xs text-white">
            <option value="RELAXED">Relaxed Pace</option>
            <option value="BALANCED">Balanced Pace</option>
            <option value="PACKED">Packed Pace</option>
          </select>
          <button disabled={busy} className="rounded-xl bg-cyan-500 px-4 py-2 text-xs font-bold text-slate-950 hover:bg-cyan-400">
            {busy ? 'Generating...' : 'Generate Plan'}
          </button>
        </div>
        <div className="mt-3 flex flex-wrap gap-1.5">
          {['BEACH', 'HERITAGE', 'FOOD', 'NATURE', 'NIGHTLIFE', 'CULTURE', 'PHOTOGRAPHY'].map((tag) => {
            const on = genForm.interests.includes(tag);
            return (
              <button
                type="button" key={tag}
                onClick={() => setGenForm((g) => ({ ...g, interests: on ? g.interests.filter((x) => x !== tag) : [...g.interests, tag] }))}
                className={`rounded-full px-2.5 py-1 text-[10px] font-semibold ${on ? 'bg-cyan-400 text-slate-950' : 'bg-white/10 text-slate-300'}`}
              >
                {tag}
              </button>
            );
          })}
        </div>
      </form>

      {/* Saved Itineraries Switcher */}
      {itineraries.length > 0 && (
        <div className="flex gap-2 overflow-x-auto pb-1">
          {itineraries.map((it) => (
            <button
              key={it.id}
              onClick={() => { setSelected(it); setActiveDayIdx(0); }}
              className={`whitespace-nowrap rounded-xl border px-3.5 py-2 text-xs font-semibold ${
                selected?.id === it.id ? 'border-brand-400 bg-brand-500/20 text-brand-100' : 'border-white/10 bg-slate-900 text-slate-300'
              }`}
            >
              {it.title} ({it.destinationCode})
            </button>
          ))}
        </div>
      )}

      {selected && (
        <div className="grid gap-6 lg:grid-cols-[1.35fr_1fr]">
          <div className="space-y-5">
            {/* Live Budget Meter & Actions */}
            <div className="rounded-2xl border border-white/10 bg-slate-900/80 p-5">
              <div className="flex flex-wrap items-center justify-between gap-2">
                <div>
                  <h2 className="font-display text-2xl font-bold text-white">{selected.title}</h2>
                  <p className="text-xs text-slate-400">{selected.startDate} to {selected.endDate} • {selected.travelersCount} traveler(s) • {selected.generationSource}</p>
                </div>
                <div className="flex flex-wrap gap-2">
                  <button onClick={shareLink} className="inline-flex items-center gap-1 rounded-xl border border-purple-400/35 bg-purple-500/15 px-3 py-1.5 text-xs font-semibold text-purple-200">
                    <Share2 className="h-3.5 w-3.5" /> Share / Vote
                  </button>
                  <button onClick={() => downloadExport('pdf')} className="inline-flex items-center gap-1 rounded-xl bg-white px-3 py-1.5 text-xs font-bold text-slate-950">
                    <Download className="h-3.5 w-3.5" /> PDF
                  </button>
                  <button onClick={() => downloadExport('calendar.ics')} className="inline-flex items-center gap-1 rounded-xl border border-white/15 px-3 py-1.5 text-xs text-slate-200">
                    <CalendarPlus className="h-3.5 w-3.5" /> .ics
                  </button>
                </div>
              </div>

              <div className="mt-4 grid gap-2 rounded-xl bg-slate-950/70 p-3 text-xs sm:grid-cols-5">
                <div><p className="text-slate-500">Flight</p><p className="font-bold text-white">{formatMoney(selected.flightCost, currency)}</p></div>
                <div><p className="text-slate-500">Est. Stay</p><p className="font-bold text-white">{formatMoney(selected.estimatedStayCost, currency)}</p></div>
                <div><p className="text-slate-500">Food</p><p className="font-bold text-white">{formatMoney(selected.estimatedFoodCost, currency)}</p></div>
                <div><p className="text-slate-500">Activities</p><p className="font-bold text-white">{formatMoney(activitiesTotal, currency)}</p></div>
                <div>
                  <p className="text-slate-500">Total / Person</p>
                  <p className={`font-bold ${grandTotal > selected.targetBudget ? 'text-rose-300' : 'text-emerald-300'}`}>
                    {formatMoney(grandTotal / Math.max(1, selected.travelersCount), currency)}
                  </p>
                </div>
              </div>
              <p className="mt-2 text-[11px] text-slate-400">
                Est. Total {formatMoney(grandTotal, currency)} vs. Target {formatMoney(selected.targetBudget, currency)}
              </p>
            </div>

            {/* Day Tabs (also Drag-Drop drop targets!) */}
            <div className="flex gap-2 overflow-x-auto">
              {selected.days.map((d, di) => (
                <button
                  key={di}
                  onDragOver={(e) => e.preventDefault()}
                  onDrop={(e) => onDropToDay(e, di)}
                  onClick={() => setActiveDayIdx(di)}
                  className={`whitespace-nowrap rounded-xl border px-3.5 py-2 text-xs font-semibold transition ${
                    activeDayIdx === di ? 'border-cyan-400 bg-cyan-500/20 text-white' : 'border-white/10 bg-slate-900 text-slate-400'
                  }`}
                >
                  <span className="mr-1.5 inline-block h-2 w-2 rounded-full" style={{ background: DAY_COLORS[di % DAY_COLORS.length] }} />
                  Day {d.dayNumber} ({d.items.length})
                </button>
              ))}
            </div>

            {/* Active Day Timeline (Draggable cards + accessible Move buttons) */}
            {selected.days[activeDayIdx] && (
              <div className="space-y-3 rounded-2xl border border-white/10 bg-slate-900/75 p-5">
                <p className="font-display text-lg font-bold text-white">
                  Day {selected.days[activeDayIdx].dayNumber} — {selected.days[activeDayIdx].theme}
                </p>
                {selected.days[activeDayIdx].items.map((item, ii) => (
                  <div
                    key={`${item.id ?? ii}-${item.title}`}
                    draggable
                    onDragStart={(e) => e.dataTransfer.setData('text/plain', JSON.stringify({ fromDayIdx: activeDayIdx, itemIdx: ii }))}
                    className="flex items-start justify-between gap-3 rounded-xl border border-white/10 bg-slate-950/70 p-3.5"
                  >
                    <div className="flex items-start gap-2">
                      <GripVertical className="mt-0.5 h-4 w-4 cursor-grab text-slate-500" />
                      <div>
                        <p className="text-xs font-semibold text-cyan-300">{item.startTime} – {item.endTime} • {item.category}</p>
                        <p className="font-semibold text-white">{item.title}</p>
                        {item.notes && <p className="mt-0.5 text-xs text-slate-400">{item.notes}</p>}
                        <p className="mt-1 text-[11px] text-emerald-300">Est. {formatMoney(item.estimatedCost, currency)}</p>
                      </div>
                    </div>
                    <div className="flex items-center gap-1">
                      <button onClick={() => moveItem(activeDayIdx, ii, -1)} className="rounded p-1 text-slate-400 hover:bg-white/10 hover:text-white"><ArrowUp className="h-3.5 w-3.5" /></button>
                      <button onClick={() => moveItem(activeDayIdx, ii, 1)} className="rounded p-1 text-slate-400 hover:bg-white/10 hover:text-white"><ArrowDown className="h-3.5 w-3.5" /></button>
                      <button onClick={() => removeActivity(activeDayIdx, ii)} className="rounded p-1 text-rose-400 hover:bg-rose-500/20"><Trash2 className="h-3.5 w-3.5" /></button>
                    </div>
                  </div>
                ))}

                <div className="mt-3 grid gap-2 border-t border-white/10 pt-4 sm:grid-cols-4">
                  <input placeholder="Add activity..." value={newItem.title} onChange={(e) => setNewItem({ ...newItem, title: e.target.value })} className="rounded-lg border border-white/15 bg-slate-950 px-3 py-2 text-xs text-white sm:col-span-2" />
                  <input placeholder="Start (17:00)" value={newItem.startTime} onChange={(e) => setNewItem({ ...newItem, startTime: e.target.value })} className="rounded-lg border border-white/15 bg-slate-950 px-2 py-2 text-xs text-white" />
                  <button onClick={addActivity} className="inline-flex items-center justify-center gap-1 rounded-lg bg-brand-500 px-3 py-2 text-xs font-semibold text-white">
                    <Plus className="h-3.5 w-3.5" /> Add
                  </button>
                </div>
              </div>
            )}
          </div>

          <div className="space-y-4">
            <LeafletMap height="360px" markers={mapMarkers} />
            <div className="rounded-2xl border border-white/10 bg-slate-900/75 p-4 text-xs">
              <h3 className="font-display text-sm font-bold text-white">Airport &amp; Transit Tips</h3>
              <p className="mt-1.5 text-slate-300">{selected.transitTips}</p>
            </div>
            <div className="rounded-2xl border border-white/10 bg-slate-900/75 p-4 text-xs">
              <h3 className="font-display text-sm font-bold text-white">Packing Checklist</h3>
              <p className="mt-1.5 text-slate-300">{selected.packingChecklist}</p>
            </div>
          </div>
        </div>
      )}
    </section>
  );
};

export default ItineraryPlanner;

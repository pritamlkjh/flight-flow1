import { useEffect, useState } from 'react';
import { Link, useNavigate, useParams } from 'react-router-dom';
import { toast } from 'sonner';
import { Client } from '@stomp/stompjs';
import SockJS from 'sockjs-client';
import { ShieldCheck, CheckCircle2, Luggage, Wallet, Zap, Armchair, CalendarRange, ArrowLeft } from 'lucide-react';
import API, { WS_URL, extractErrorMessage, formatDuration, formatMoney } from '../api/api';
import { useAuth } from '../context/AuthContext';
import type { Booking as BookingType, Deal, Passenger, PromoCode, Seat } from '../types/types';

const Booking = () => {
  const { dealId } = useParams();
  const navigate = useNavigate();
  const { user, currency, refreshProfile } = useAuth();

  const [deal, setDeal] = useState<Deal | null>(null);
  const [seats, setSeats] = useState<Seat[]>([]);
  const [promos, setPromos] = useState<PromoCode[]>([]);
  const [step, setStep] = useState<1 | 2 | 3>(1);
  const [busy, setBusy] = useState(false);
  const [confirmed, setConfirmed] = useState<BookingType | null>(null);

  const [contactEmail, setContactEmail] = useState(user?.email || '');
  const [contactPhone, setContactPhone] = useState(user?.phone || '+919876543210');
  const [specialFareType, setSpecialFareType] = useState('REGULAR');
  const [passengers, setPassengers] = useState<Passenger[]>([
    { fullName: user?.fullName || '', passengerType: 'ADULT', age: 24, seatCode: undefined, mealPreference: 'NONE' },
  ]);
  const [activePaxIdx, setActivePaxIdx] = useState(0);
  const [extraBaggageKg, setExtraBaggageKg] = useState(0);
  const [priorityBoarding, setPriorityBoarding] = useState(false);
  const [delayInsurance, setDelayInsurance] = useState(true);
  const [promoCode, setPromoCode] = useState('');
  const [cardBin, setCardBin] = useState('');
  const [useWallet, setUseWallet] = useState(false);
  const [gstCompanyName, setGstCompanyName] = useState('');
  const [gstNumber, setGstNumber] = useState('');
  const [paymentOutcome, setPaymentOutcome] = useState<'SUCCESS' | 'PENDING' | 'DECLINED'>('SUCCESS');
  const [idempotencyKey] = useState(() => `BK-${dealId}-${Date.now()}-${Math.random().toString(36).slice(2, 8)}`);

  useEffect(() => {
    if (!dealId) return;
    Promise.all([
      API.get<Deal>(`/deals/${dealId}`),
      API.get<Seat[]>(`/deals/${dealId}/seats`),
      API.get<PromoCode[]>('/promos'),
    ])
      .then(([d, s, p]) => {
        setDeal(d.data);
        setSeats(s.data);
        setPromos(p.data);
      })
      .catch((err) => toast.error(extractErrorMessage(err)));

    // Real-time STOMP WebSocket subscription for live seat locks
    const client = new Client({
      webSocketFactory: () => new SockJS(WS_URL),
      reconnectDelay: 5000,
      onConnect: () => {
        client.subscribe(`/topic/deals/${dealId}/seats`, (msg) => {
          const ev = JSON.parse(msg.body);
          setSeats((prev) =>
            prev.map((s) =>
              s.seatCode === ev.seatCode ? { ...s, status: ev.status, heldByUserId: ev.heldByUserId, heldUntil: ev.heldUntil } : s
            )
          );
        });
      },
    });
    client.activate();
    return () => {
      client.deactivate();
    };
  }, [dealId]);

  const handleSeatClick = async (seat: Seat) => {
    if (seat.status === 'BOOKED') return;
    if (seat.status === 'HELD' && seat.heldByUserId !== user?.id) {
      toast.warning(`Seat ${seat.seatCode} is temporarily held by another traveler.`);
      return;
    }
    const targetPax = passengers[activePaxIdx];
    if (!targetPax || targetPax.passengerType === 'INFANT') {
      toast.info('Lap infants do not require a separate seat.');
      return;
    }
    try {
      const updated = await API.post<Seat>(`/deals/${dealId}/seats/${seat.seatCode}/hold`);
      setSeats((prev) => prev.map((s) => (s.seatCode === seat.seatCode ? updated.data : s)));
      setPassengers((prev) => prev.map((p, i) => (i === activePaxIdx ? { ...p, seatCode: seat.seatCode } : p)));
      toast.success(`Held seat ${seat.seatCode} for 10 min (live synced).`);
    } catch (err) {
      toast.error(extractErrorMessage(err));
    }
  };

  const seatPayingCount = passengers.filter((p) => p.passengerType !== 'INFANT').length;
  const infantCount = passengers.filter((p) => p.passengerType === 'INFANT').length;
  const seatFees = passengers.reduce((sum, p) => {
    const s = seats.find((x) => x.seatCode === p.seatCode);
    return sum + (s ? s.extraFee : 0);
  }, 0);
  const specialPct = deal
    ? specialFareType === 'STUDENT' ? deal.studentDiscountPct
      : specialFareType === 'SENIOR' ? deal.seniorDiscountPct
      : specialFareType === 'ARMED_FORCES' ? deal.armedForcesDiscountPct : 0
    : 0;
  const unitFare = deal ? Math.round((deal.price * (100 - specialPct)) / 100) : 0;
  const baseFare = unitFare * seatPayingCount + infantCount * 1500;
  const taxes = Math.round(baseFare * 0.12) + 299;
  const bagCost = extraBaggageKg === 5 ? 750 : extraBaggageKg === 10 ? 1400 : extraBaggageKg === 15 ? 1950 : 0;
  const mealCost = passengers.filter((p) => p.mealPreference !== 'NONE').length * 350;
  const addons = bagCost + mealCost + (priorityBoarding ? 499 * seatPayingCount : 0) + (delayInsurance ? 299 * seatPayingCount : 0);
  const estTotal = baseFare + taxes + seatFees + addons;

  const handleCheckout = async () => {
    if (!deal) return;
    setBusy(true);
    try {
      // Fare-change & seat-availability guard right before charging
      const guard = await API.post('/bookings/verify-fare', {
        dealId: deal.id,
        expectedUnitPrice: deal.price,
        seatCount: seatPayingCount,
      });
      if (guard.data.changed) {
        toast.warning(guard.data.message);
        setDeal({ ...deal, price: guard.data.currentUnitPrice, availableSeats: guard.data.availableSeats });
        setBusy(false);
        return;
      }

      const res = await API.post<BookingType>(
        '/bookings',
        {
          dealId: deal.id,
          contactEmail,
          contactPhone,
          specialFareType,
          passengers,
          extraBaggageKg,
          priorityBoarding,
          delayInsurance,
          promoCode: promoCode || undefined,
          cardBin: cardBin || undefined,
          useWallet,
          gstCompanyName: gstCompanyName || undefined,
          gstNumber: gstNumber || undefined,
          expectedUnitPrice: deal.price,
          paymentOutcome,
        },
        { headers: { 'Idempotency-Key': idempotencyKey } }
      );
      setConfirmed(res.data);
      refreshProfile();
      toast.success(res.data.status === 'CONFIRMED' ? `Booking confirmed! PNR ${res.data.pnr}` : `Booking pending payment (${res.data.pnr})`);
    } catch (err) {
      toast.error(extractErrorMessage(err));
    } finally {
      setBusy(false);
    }
  };

  if (!deal) return <div className="h-72 animate-pulse rounded-3xl bg-slate-900/60" />;

  if (confirmed) {
    return (
      <section className="mx-auto max-w-2xl rounded-3xl border border-emerald-400/30 bg-slate-900/85 p-8 text-center shadow-glow">
        <CheckCircle2 className="mx-auto h-12 w-12 text-emerald-400" />
        <p className="mt-3 text-xs font-semibold uppercase tracking-[0.2em] text-emerald-300">{confirmed.status}</p>
        <h1 className="mt-1 font-display text-3xl font-bold text-white">PNR: {confirmed.pnr}</h1>
        <p className="mt-2 text-sm text-slate-300">
          {deal.departureCity} ({deal.departureCode}) → {deal.arrivalCity} ({deal.arrivalCode}) • Total {formatMoney(confirmed.totalAmount, currency)}
        </p>
        <div className="mt-6 flex flex-wrap justify-center gap-3">
          <button
            onClick={() => navigate('/my-bookings')}
            className="rounded-xl bg-brand-500 px-5 py-2.5 text-sm font-semibold text-white hover:bg-brand-400"
          >
            View Boarding Pass &amp; PDF
          </button>
          <Link
            to={`/itineraries?bookingId=${confirmed.id}&dealId=${deal.id}`}
            className="inline-flex items-center gap-2 rounded-xl border border-cyan-400/40 bg-cyan-500/15 px-5 py-2.5 text-sm font-semibold text-cyan-100 hover:bg-cyan-500/25"
          >
            <CalendarRange className="h-4 w-4" /> Generate Trip Itinerary
          </Link>
        </div>
      </section>
    );
  }

  const cols = seats.length <= 16 ? ['A', 'B', 'E', 'F'] : ['A', 'B', 'C', 'D', 'E', 'F'];
  const rows = Array.from(new Set(seats.map((s) => s.rowNum))).sort((a, b) => a - b);

  return (
    <section className="space-y-6">
      <Link to={`/deals/${deal.id}`} className="inline-flex items-center gap-1.5 text-xs font-semibold text-slate-300 hover:text-white">
        <ArrowLeft className="h-3.5 w-3.5" /> Back to Deal Details
      </Link>

      {/* Deal Summary Header */}
      <div className="flex flex-wrap items-center justify-between gap-4 rounded-2xl border border-white/15 bg-slate-900/80 p-5">
        <div>
          <p className="text-xs font-semibold uppercase tracking-wider text-brand-300">{deal.airlineName} • {deal.flightNumber} • {deal.aircraftType}</p>
          <h1 className="font-display text-2xl font-bold text-white">
            {deal.departureCity} ({deal.departureCode}) → {deal.arrivalCity} ({deal.arrivalCode})
          </h1>
          <p className="text-xs text-slate-400">{formatDuration(deal.durationMinutes)} • {deal.availableSeats} seats left • Live WebSocket Seat Map</p>
        </div>
        <div className="flex gap-2">
          {[1, 2, 3].map((s) => (
            <button
              key={s}
              onClick={() => setStep(s as 1 | 2 | 3)}
              className={`rounded-xl px-3 py-1.5 text-xs font-semibold ${step === s ? 'bg-brand-500 text-white' : 'bg-white/5 text-slate-400'}`}
            >
              {s}. {s === 1 ? 'Passengers' : s === 2 ? 'Live Seats' : 'Pay'}
            </button>
          ))}
        </div>
      </div>

      <div className="grid gap-6 lg:grid-cols-[1.5fr_0.9fr]">
        <div className="rounded-3xl border border-white/10 bg-slate-900/75 p-6">
          {step === 1 && (
            <div className="space-y-5">
              <div className="grid gap-3 sm:grid-cols-2">
                <input
                  type="email" placeholder="Contact Email" value={contactEmail} onChange={(e) => setContactEmail(e.target.value)}
                  className="rounded-xl border border-white/15 bg-slate-950 px-3.5 py-2.5 text-sm text-white"
                />
                <input
                  placeholder="Phone (+91...)" value={contactPhone} onChange={(e) => setContactPhone(e.target.value)}
                  className="rounded-xl border border-white/15 bg-slate-950 px-3.5 py-2.5 text-sm text-white"
                />
              </div>

              <div>
                <p className="mb-2 text-xs font-semibold text-slate-300">Special Fare Category</p>
                <div className="flex flex-wrap gap-2">
                  {[
                    { k: 'REGULAR', l: 'Regular' },
                    { k: 'STUDENT', l: `Student (-${deal.studentDiscountPct}%)` },
                    { k: 'SENIOR', l: `Senior (-${deal.seniorDiscountPct}%)` },
                    { k: 'ARMED_FORCES', l: `Armed Forces (-${deal.armedForcesDiscountPct}%)` },
                  ].map((f) => (
                    <button
                      key={f.k}
                      onClick={() => setSpecialFareType(f.k)}
                      className={`rounded-xl border px-3 py-1.5 text-xs font-semibold ${
                        specialFareType === f.k ? 'border-brand-400 bg-brand-500/20 text-brand-200' : 'border-white/10 text-slate-400'
                      }`}
                    >
                      {f.l}
                    </button>
                  ))}
                </div>
              </div>

              <div className="space-y-3">
                <div className="flex items-center justify-between">
                  <p className="text-xs font-semibold text-slate-300">Passengers ({passengers.length})</p>
                  <button
                    onClick={() => setPassengers([...passengers, { fullName: '', passengerType: 'ADULT', age: 25, mealPreference: 'NONE' }])}
                    className="rounded-lg bg-white/10 px-2.5 py-1 text-xs font-semibold text-white hover:bg-white/20"
                  >
                    + Add Passenger
                  </button>
                </div>
                {passengers.map((p, idx) => (
                  <div key={idx} className="grid gap-2 rounded-2xl border border-white/10 bg-slate-950/60 p-3.5 sm:grid-cols-4">
                    <input
                      placeholder="Full Name"
                      value={p.fullName}
                      onChange={(e) => setPassengers((prev) => prev.map((x, i) => (i === idx ? { ...x, fullName: e.target.value } : x)))}
                      className="rounded-lg border border-white/15 bg-slate-900 px-3 py-2 text-xs text-white sm:col-span-2"
                    />
                    <select
                      value={p.passengerType}
                      onChange={(e) => setPassengers((prev) => prev.map((x, i) => (i === idx ? { ...x, passengerType: e.target.value as Passenger['passengerType'] } : x)))}
                      className="rounded-lg border border-white/15 bg-slate-900 px-2 py-2 text-xs text-white"
                    >
                      <option value="ADULT">Adult</option>
                      <option value="CHILD">Child</option>
                      <option value="INFANT">Infant (Lap)</option>
                    </select>
                    <input
                      type="number" min={0} max={110} value={p.age}
                      onChange={(e) => setPassengers((prev) => prev.map((x, i) => (i === idx ? { ...x, age: Number(e.target.value) } : x)))}
                      className="rounded-lg border border-white/15 bg-slate-900 px-2 py-2 text-xs text-white"
                    />
                    <select
                      value={p.mealPreference}
                      onChange={(e) => setPassengers((prev) => prev.map((x, i) => (i === idx ? { ...x, mealPreference: e.target.value } : x)))}
                      className="rounded-lg border border-white/15 bg-slate-900 px-2 py-2 text-xs text-white sm:col-span-2"
                    >
                      <option value="NONE">No Meal</option>
                      <option value="VEG">Veg Meal (+₹350)</option>
                      <option value="NON_VEG">Non-Veg Meal (+₹350)</option>
                      <option value="JAIN">Jain Meal (+₹350)</option>
                    </select>
                    <input
                      placeholder="SSR (Wheelchair/Bassinet)"
                      value={p.specialAssistance || ''}
                      onChange={(e) => setPassengers((prev) => prev.map((x, i) => (i === idx ? { ...x, specialAssistance: e.target.value } : x)))}
                      className="rounded-lg border border-white/15 bg-slate-900 px-2 py-2 text-xs text-white"
                    />
                    {passengers.length > 1 && (
                      <button
                        onClick={() => setPassengers((prev) => prev.filter((_, i) => i !== idx))}
                        className="rounded-lg bg-red-500/15 text-xs text-red-200 hover:bg-red-500/25"
                      >
                        Remove
                      </button>
                    )}
                  </div>
                ))}
              </div>

              <button onClick={() => setStep(2)} className="w-full rounded-xl bg-brand-500 py-3 text-sm font-semibold text-white hover:bg-brand-400">
                Continue to Live Seat Map →
              </button>
            </div>
          )}

          {step === 2 && (
            <div className="space-y-4">
              <div className="flex flex-wrap items-center justify-between gap-2">
                <p className="flex items-center gap-2 text-sm font-semibold text-white">
                  <Armchair className="h-4 w-4 text-brand-300" /> Aircraft Cabin ({deal.aircraftType})
                </p>
                <div className="flex gap-2">
                  {passengers.map((p, idx) => (
                    <button
                      key={idx}
                      onClick={() => setActivePaxIdx(idx)}
                      className={`rounded-lg px-2.5 py-1 text-[11px] font-semibold ${activePaxIdx === idx ? 'bg-brand-500 text-white' : 'bg-white/10 text-slate-300'}`}
                    >
                      {p.fullName || `Pax ${idx + 1}`}: {p.seatCode || 'Pick'}
                    </button>
                  ))}
                </div>
              </div>
              <div className="flex flex-wrap gap-3 text-[11px] text-slate-400">
                <span><span className="mr-1 inline-block h-2.5 w-2.5 rounded bg-emerald-500/40" />Available</span>
                <span><span className="mr-1 inline-block h-2.5 w-2.5 rounded bg-brand-500" />Your Hold</span>
                <span><span className="mr-1 inline-block h-2.5 w-2.5 rounded bg-amber-500/60" />Held Live</span>
                <span><span className="mr-1 inline-block h-2.5 w-2.5 rounded bg-slate-700" />Booked</span>
              </div>

              <div className="space-y-2 rounded-2xl border border-white/10 bg-slate-950/70 p-4">
                {rows.map((r) => {
                  const rowSeats = seats.filter((s) => s.rowNum === r);
                  return (
                    <div key={r} className="flex items-center justify-center gap-2">
                      <span className="w-6 text-right text-[11px] text-slate-500">{r}</span>
                      {cols.map((col, ci) => {
                        const seat = rowSeats.find((s) => s.colLetter === col);
                        if (!seat) return <span key={col} className="w-10" />;
                        const isMine = passengers.some((p) => p.seatCode === seat.seatCode) || seat.heldByUserId === user?.id;
                        const style =
                          seat.status === 'BOOKED' ? 'cursor-not-allowed bg-slate-800 text-slate-600'
                          : isMine ? 'bg-brand-500 text-white ring-2 ring-brand-300'
                          : seat.status === 'HELD' ? 'bg-amber-500/40 text-amber-100'
                          : 'bg-emerald-500/20 text-emerald-100 hover:bg-emerald-500/40';
                        return (
                          <div key={col} className="flex items-center">
                            {ci === Math.floor(cols.length / 2) && <span className="w-6" />}
                            <button
                              onClick={() => handleSeatClick(seat)}
                              title={`${seat.seatCode} • ${seat.seatType}${seat.exitRow ? ' • Exit Row' : ''}${seat.overWing ? ' • Over Wing' : ''}${seat.powerOutlet ? ' • Power' : ''} • +₹${seat.extraFee}`}
                              className={`h-10 w-10 rounded-lg text-[11px] font-bold transition ${style}`}
                            >
                              {seat.seatCode}
                            </button>
                          </div>
                        );
                      })}
                      <span className="w-12 text-[9px] text-amber-300/80">
                        {rowSeats[0]?.exitRow ? 'EXIT' : rowSeats[0]?.overWing ? 'WING' : ''}
                      </span>
                    </div>
                  );
                })}
              </div>

              <div className="flex gap-3">
                <button onClick={() => setStep(1)} className="rounded-xl border border-white/15 px-4 py-2.5 text-sm text-slate-200">← Back</button>
                <button onClick={() => setStep(3)} className="flex-1 rounded-xl bg-brand-500 py-2.5 text-sm font-semibold text-white hover:bg-brand-400">
                  Continue to Add-ons &amp; Payment →
                </button>
              </div>
            </div>
          )}

          {step === 3 && (
            <div className="space-y-4">
              <div className="grid gap-3 sm:grid-cols-2">
                <label className="flex items-center justify-between rounded-xl border border-white/10 bg-slate-950/60 p-3 text-xs">
                  <span className="flex items-center gap-2 text-slate-200"><Luggage className="h-4 w-4 text-brand-300" /> Extra Baggage</span>
                  <select value={extraBaggageKg} onChange={(e) => setExtraBaggageKg(Number(e.target.value))} className="rounded bg-slate-900 px-2 py-1 text-white">
                    <option value={0}>None</option>
                    <option value={5}>+5 kg (₹750)</option>
                    <option value={10}>+10 kg (₹1,400)</option>
                    <option value={15}>+15 kg (₹1,950)</option>
                  </select>
                </label>
                <label className="flex items-center justify-between rounded-xl border border-white/10 bg-slate-950/60 p-3 text-xs text-slate-200">
                  <span className="flex items-center gap-2"><Zap className="h-4 w-4 text-amber-300" /> Priority Boarding (+₹499/pax)</span>
                  <input type="checkbox" checked={priorityBoarding} onChange={(e) => setPriorityBoarding(e.target.checked)} />
                </label>
                <label className="flex items-center justify-between rounded-xl border border-emerald-400/20 bg-emerald-500/10 p-3 text-xs text-emerald-100 sm:col-span-2">
                  <span className="flex items-center gap-2"><ShieldCheck className="h-4 w-4" /> Delay Protection (+₹299/pax — Instant ₹1,500 payout if flight delayed)</span>
                  <input type="checkbox" checked={delayInsurance} onChange={(e) => setDelayInsurance(e.target.checked)} />
                </label>
              </div>

              <div className="grid gap-3 sm:grid-cols-2">
                <input placeholder="Promo Code (FLOW10 / FIRST500 / HDFC12)" value={promoCode} onChange={(e) => setPromoCode(e.target.value)}
                  className="rounded-xl border border-white/15 bg-slate-950 px-3 py-2 text-xs text-white" />
                <input placeholder="Card BIN (411111 for HDFC12)" value={cardBin} onChange={(e) => setCardBin(e.target.value)}
                  className="rounded-xl border border-white/15 bg-slate-950 px-3 py-2 text-xs text-white" />
                <input placeholder="GST Company Name (Optional)" value={gstCompanyName} onChange={(e) => setGstCompanyName(e.target.value)}
                  className="rounded-xl border border-white/15 bg-slate-950 px-3 py-2 text-xs text-white" />
                <input placeholder="GSTIN (Optional)" value={gstNumber} onChange={(e) => setGstNumber(e.target.value)}
                  className="rounded-xl border border-white/15 bg-slate-950 px-3 py-2 text-xs text-white" />
              </div>

              {promos.length > 0 && (
                <div className="flex flex-wrap gap-1.5">
                  {promos.map((pr) => (
                    <button key={pr.id} onClick={() => setPromoCode(pr.code)} className="rounded-full border border-purple-400/30 bg-purple-500/10 px-2.5 py-1 text-[10px] text-purple-200 hover:bg-purple-500/20">
                      {pr.code}: {pr.description}
                    </button>
                  ))}
                </div>
              )}

              <label className="flex items-center justify-between rounded-xl border border-white/15 bg-slate-950/60 p-3 text-xs text-slate-200">
                <span className="flex items-center gap-2"><Wallet className="h-4 w-4 text-emerald-300" /> Split with FlightFlow Wallet ({formatMoney(user?.walletBalance || 0, currency)})</span>
                <input type="checkbox" checked={useWallet} onChange={(e) => setUseWallet(e.target.checked)} />
              </label>

              <div className="rounded-xl border border-amber-400/25 bg-amber-500/10 p-3 text-xs">
                <p className="font-semibold text-amber-200">Sandbox Payment Simulator (No Real Charge)</p>
                <div className="mt-2 flex gap-2">
                  {(['SUCCESS', 'PENDING', 'DECLINED'] as const).map((o) => (
                    <button key={o} onClick={() => setPaymentOutcome(o)} className={`rounded-lg px-3 py-1 font-semibold ${paymentOutcome === o ? 'bg-amber-400 text-slate-950' : 'bg-slate-900 text-slate-300'}`}>
                      {o}
                    </button>
                  ))}
                </div>
              </div>

              <div className="flex gap-3">
                <button onClick={() => setStep(2)} className="rounded-xl border border-white/15 px-4 py-2.5 text-sm text-slate-200">← Back</button>
                <button disabled={busy} onClick={handleCheckout} className="flex-1 rounded-xl bg-emerald-500 py-3 text-sm font-bold text-slate-950 hover:bg-emerald-400 disabled:opacity-50">
                  {busy ? 'Verifying & Processing...' : `Confirm & Pay ${formatMoney(estTotal, currency)}`}
                </button>
              </div>
            </div>
          )}
        </div>

        {/* Live Fare Breakdown Card */}
        <aside className="h-fit rounded-3xl border border-white/15 bg-slate-900/80 p-5 text-xs">
          <h2 className="font-display text-lg font-bold text-white">Fare Breakdown</h2>
          <div className="mt-4 space-y-2 text-slate-300">
            <div className="flex justify-between"><span>Base Fare ({seatPayingCount} pax{infantCount ? ` + ${infantCount} inf` : ''})</span><span>{formatMoney(baseFare, currency)}</span></div>
            <div className="flex justify-between"><span>Taxes &amp; Airport Fee</span><span>{formatMoney(taxes, currency)}</span></div>
            <div className="flex justify-between"><span>Seat Selection</span><span>{formatMoney(seatFees, currency)}</span></div>
            <div className="flex justify-between"><span>Add-ons &amp; Protection</span><span>{formatMoney(addons, currency)}</span></div>
            {specialPct > 0 && <div className="flex justify-between text-emerald-300"><span>{specialFareType} Fare Discount</span><span>-{specialPct}% applied</span></div>}
            <div className="border-t border-white/10 pt-2.5 flex justify-between font-display text-base font-bold text-white">
              <span>Est. Total</span><span>{formatMoney(estTotal, currency)}</span>
            </div>
            <p className="pt-1 text-[10px] text-slate-500">Protected by Idempotency-Key &amp; real-time fare-change verification.</p>
          </div>
        </aside>
      </div>
    </section>
  );
};

export default Booking;
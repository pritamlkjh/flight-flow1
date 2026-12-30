import { useEffect, useState } from 'react';
import { Activity, CheckCircle2 } from 'lucide-react';
import API from '../api/api';
import type { FeatureFlag } from '../types/types';

interface StatusResp {
  service: string;
  status: string;
  timestamp: string;
  liveDeals: number;
  aiMode: string;
  paymentMode: string;
  demoEnabled: boolean;
  flags: FeatureFlag[];
}

const Status = () => {
  const [data, setData] = useState<StatusResp | null>(null);

  useEffect(() => {
    API.get<StatusResp>('/status').then((r) => setData(r.data)).catch(() => {});
  }, []);

  if (!data) return <div className="p-10 text-center text-sm text-slate-400">Checking system health...</div>;

  return (
    <section className="mx-auto max-w-3xl space-y-6">
      <div className="rounded-3xl border border-emerald-400/30 bg-emerald-500/10 p-6">
        <div className="flex items-center gap-3">
          <CheckCircle2 className="h-8 w-8 text-emerald-400" />
          <div>
            <h1 className="font-display text-2xl font-bold text-white">{data.service} — {data.status}</h1>
            <p className="text-xs text-slate-300">Last checked: {new Date(data.timestamp).toLocaleString('en-IN')}</p>
          </div>
        </div>
      </div>

      <div className="grid gap-3 sm:grid-cols-4">
        <div className="rounded-2xl border border-white/10 bg-slate-900/75 p-4"><p className="text-[11px] text-slate-400">Live Deals</p><p className="mt-1 font-display text-2xl font-bold text-white">{data.liveDeals}</p></div>
        <div className="rounded-2xl border border-white/10 bg-slate-900/75 p-4"><p className="text-[11px] text-slate-400">AI Mode</p><p className="mt-1 text-xs font-bold text-purple-300">{data.aiMode}</p></div>
        <div className="rounded-2xl border border-white/10 bg-slate-900/75 p-4"><p className="text-[11px] text-slate-400">Payments</p><p className="mt-1 text-xs font-bold text-cyan-300">{data.paymentMode}</p></div>
        <div className="rounded-2xl border border-white/10 bg-slate-900/75 p-4"><p className="text-[11px] text-slate-400">Demo Sandbox</p><p className="mt-1 text-xs font-bold text-amber-300">{data.demoEnabled ? 'ENABLED' : 'OFF'}</p></div>
      </div>

      <div className="rounded-2xl border border-white/10 bg-slate-900/75 p-5">
        <h2 className="flex items-center gap-2 font-display text-lg font-bold text-white">
          <Activity className="h-4 w-4 text-brand-300" /> Active Feature Flags
        </h2>
        <div className="mt-3 space-y-2">
          {data.flags.map((f) => (
            <div key={f.flagKey} className="flex items-center justify-between rounded-xl border border-white/10 bg-slate-950/60 px-3.5 py-2.5 text-xs">
              <div><p className="font-semibold text-white">{f.flagKey}</p><p className="text-[11px] text-slate-400">{f.description}</p></div>
              <span className={`rounded-full px-2.5 py-0.5 text-[10px] font-bold ${f.enabled ? 'bg-emerald-500/20 text-emerald-200' : 'bg-slate-700 text-slate-300'}`}>
                {f.enabled ? 'ON' : 'OFF'}
              </span>
            </div>
          ))}
        </div>
      </div>
    </section>
  );
};

export default Status;

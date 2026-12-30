import { useState } from 'react';
import { Bot, X, Send, Sparkles, BookOpen } from 'lucide-react';
import API, { extractErrorMessage } from '../../api/api';
import type { CopilotResponse } from '../../types/types';

interface Msg {
  role: 'user' | 'bot';
  text: string;
  citations?: CopilotResponse['citations'];
  source?: string;
}

const FlightCopilotWidget = () => {
  const [open, setOpen] = useState(false);
  const [input, setInput] = useState('');
  const [busy, setBusy] = useState(false);
  const [messages, setMessages] = useState<Msg[]>([
    {
      role: 'bot',
      text: 'Hi! I am FlightFlow Copilot. Ask about cancellation refunds, baggage limits, student/senior fares, or your own bookings (read-only).',
    },
  ]);

  const send = async (textOverride?: string) => {
    const q = (textOverride ?? input).trim();
    if (!q || busy) return;
    setMessages((m) => [...m, { role: 'user', text: q }]);
    setInput('');
    setBusy(true);
    try {
      const res = await API.post<CopilotResponse>('/ai/copilot', { message: q });
      setMessages((m) => [...m, { role: 'bot', text: res.data.answer, citations: res.data.citations, source: res.data.source }]);
    } catch (err) {
      setMessages((m) => [...m, { role: 'bot', text: extractErrorMessage(err, 'Copilot is temporarily unavailable.') }]);
    } finally {
      setBusy(false);
    }
  };

  return (
    <div className="fixed bottom-5 right-5 z-40">
      {open ? (
        <div className="flex h-[460px] w-[340px] flex-col overflow-hidden rounded-2xl border border-brand-400/30 bg-slate-900/95 shadow-2xl backdrop-blur-xl sm:w-[370px]">
          <div className="flex items-center justify-between border-b border-white/10 bg-brand-600/20 px-4 py-3">
            <div className="flex items-center gap-2">
              <Sparkles className="h-4 w-4 text-brand-300" />
              <div>
                <p className="font-display text-sm font-semibold text-white">FlightFlow Copilot</p>
                <p className="text-[10px] text-brand-200/80">Cited RAG • Read-only booking lookup</p>
              </div>
            </div>
            <button onClick={() => setOpen(false)} className="rounded-lg p-1 text-slate-300 hover:bg-white/10">
              <X className="h-4 w-4" />
            </button>
          </div>

          <div className="flex-1 space-y-3 overflow-y-auto p-3.5 text-xs">
            {messages.map((m, i) => (
              <div key={i} className={`flex flex-col ${m.role === 'user' ? 'items-end' : 'items-start'}`}>
                <div
                  className={`max-w-[88%] whitespace-pre-line rounded-2xl px-3.5 py-2.5 leading-relaxed ${
                    m.role === 'user' ? 'bg-brand-500 text-white' : 'border border-white/10 bg-slate-800/90 text-slate-100'
                  }`}
                >
                  {m.text}
                </div>
                {m.citations && m.citations.length > 0 && (
                  <div className="mt-1 flex flex-wrap gap-1">
                    {m.citations.map((c, idx) => (
                      <span
                        key={idx}
                        className="inline-flex items-center gap-1 rounded-full border border-cyan-400/30 bg-cyan-500/10 px-2 py-0.5 text-[10px] text-cyan-200"
                      >
                        <BookOpen className="h-2.5 w-2.5" />
                        {c.sourceDoc} {c.sectionRef}
                      </span>
                    ))}
                  </div>
                )}
              </div>
            ))}
            {busy && <p className="text-[11px] text-slate-400">Searching fare policies...</p>}
          </div>

          <div className="flex gap-1.5 overflow-x-auto border-t border-white/5 px-3 py-2">
            {['Saver refund policy?', 'Baggage limit?', 'Student discount?'].map((prompt) => (
              <button
                key={prompt}
                onClick={() => send(prompt)}
                className="whitespace-nowrap rounded-full border border-white/15 bg-white/5 px-2.5 py-1 text-[10px] text-slate-300 hover:bg-brand-500/20"
              >
                {prompt}
              </button>
            ))}
          </div>

          <form
            onSubmit={(e) => {
              e.preventDefault();
              send();
            }}
            className="flex items-center gap-2 border-t border-white/10 p-2.5"
          >
            <input
              value={input}
              onChange={(e) => setInput(e.target.value)}
              placeholder="Ask about fares, bags, or PNR..."
              className="flex-1 rounded-xl border border-white/15 bg-slate-950/70 px-3 py-2 text-xs text-white placeholder:text-slate-500 focus:border-brand-400 focus:outline-none"
            />
            <button
              type="submit"
              disabled={busy}
              className="rounded-xl bg-brand-500 p-2 text-white transition hover:bg-brand-400 disabled:opacity-50"
            >
              <Send className="h-4 w-4" />
            </button>
          </form>
        </div>
      ) : (
        <button
          onClick={() => setOpen(true)}
          className="flex items-center gap-2 rounded-full bg-gradient-to-r from-brand-500 to-cyan-500 px-4 py-3 text-sm font-semibold text-white shadow-glow transition hover:scale-105"
        >
          <Bot className="h-5 w-5" />
          <span>Copilot</span>
        </button>
      )}
    </div>
  );
};

export default FlightCopilotWidget;

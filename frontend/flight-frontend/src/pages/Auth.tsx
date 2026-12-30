import { useState } from 'react';
import { useNavigate, useSearchParams } from 'react-router-dom';
import { toast } from 'sonner';
import { ShieldCheck, Sparkles, UserCheck } from 'lucide-react';
import { useAuth } from '../context/AuthContext';
import { extractErrorMessage } from '../api/api';
import GoogleSignInButton from '../components/auth/GoogleSignInButton';

const DEMO_MODE_ENABLED = import.meta.env.VITE_DEMO_MODE === 'true';

const Auth = () => {
  const [mode, setMode] = useState<'login' | 'register'>('login');
  const [fullName, setFullName] = useState('');
  const [email, setEmail] = useState('');
  const [phone, setPhone] = useState('');
  const [password, setPassword] = useState('');
  const [busy, setBusy] = useState(false);

  const { login, register, googleLogin, demoLogin } = useAuth();
  const navigate = useNavigate();
  const [params] = useSearchParams();
  const next = params.get('next');

  const afterAuth = (role: string) => {
    if (next && next.startsWith('/')) navigate(next);
    else navigate(role === 'ADMIN' ? '/admin/dashboard' : '/');
  };

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    setBusy(true);
    try {
      const user = mode === 'login'
        ? await login(email, password)
        : await register(fullName, email, phone, password);
      toast.success(mode === 'login' ? `Welcome back, ${user.fullName}!` : 'Account created with ₹1,000 welcome wallet credit!');
      afterAuth(user.role);
    } catch (err) {
      toast.error(extractErrorMessage(err));
    } finally {
      setBusy(false);
    }
  };

  const handleGoogle = async (idToken: string) => {
    setBusy(true);
    try {
      const user = await googleLogin(idToken);
      toast.success(`Signed in with Google as ${user.fullName}!`);
      afterAuth(user.role);
    } catch (err) {
      toast.error(extractErrorMessage(err));
    } finally {
      setBusy(false);
    }
  };

  const handleDemo = async (role: 'USER' | 'ADMIN') => {
    setBusy(true);
    try {
      const user = await demoLogin(role);
      toast.success(`Signed in as ${user.fullName}`);
      afterAuth(user.role);
    } catch (err) {
      toast.error(extractErrorMessage(err));
    } finally {
      setBusy(false);
    }
  };

  return (
    <section className="mx-auto max-w-md space-y-5 py-4">
      <div className="rounded-3xl border border-white/15 bg-slate-900/80 p-6 shadow-glow backdrop-blur-xl sm:p-8">
        <p className="text-xs font-semibold uppercase tracking-[0.18em] text-brand-300">Secure JWT Auth</p>
        <h1 className="mt-1.5 font-display text-3xl font-bold text-white">
          {mode === 'login' ? 'Sign In' : 'Create Account'}
        </h1>
        <p className="mt-1.5 text-sm text-slate-400">
          {mode === 'login'
            ? 'Access private bookings, itineraries, wallet credits, and personalized deals.'
            : 'New accounts receive ₹1,000 demo wallet credit to try split checkout.'}
        </p>

        <div className="mt-5 grid grid-cols-2 rounded-xl bg-slate-950/70 p-1">
          {(['login', 'register'] as const).map((m) => (
            <button
              key={m}
              type="button"
              onClick={() => setMode(m)}
              className={`rounded-lg py-2 text-xs font-semibold transition ${
                mode === m ? 'bg-brand-500 text-white' : 'text-slate-400 hover:text-white'
              }`}
            >
              {m === 'login' ? 'Sign In' : 'Register'}
            </button>
          ))}
        </div>

        <form onSubmit={handleSubmit} className="mt-5 space-y-3.5">
          {mode === 'register' && (
            <>
              <input
                required
                placeholder="Full Name"
                value={fullName}
                onChange={(e) => setFullName(e.target.value)}
                className="w-full rounded-xl border border-white/15 bg-slate-950/70 px-4 py-2.5 text-sm text-white placeholder:text-slate-500 focus:border-brand-400 focus:outline-none"
              />
              <input
                placeholder="Phone (+91...)"
                value={phone}
                onChange={(e) => setPhone(e.target.value)}
                className="w-full rounded-xl border border-white/15 bg-slate-950/70 px-4 py-2.5 text-sm text-white placeholder:text-slate-500 focus:border-brand-400 focus:outline-none"
              />
            </>
          )}
          <input
            required
            type="email"
            placeholder="Email / User ID"
            value={email}
            onChange={(e) => setEmail(e.target.value)}
            className="w-full rounded-xl border border-white/15 bg-slate-950/70 px-4 py-2.5 text-sm text-white placeholder:text-slate-500 focus:border-brand-400 focus:outline-none"
          />
          <input
            required
            type="password"
            placeholder="Password (min 6 chars)"
            value={password}
            onChange={(e) => setPassword(e.target.value)}
            className="w-full rounded-xl border border-white/15 bg-slate-950/70 px-4 py-2.5 text-sm text-white placeholder:text-slate-500 focus:border-brand-400 focus:outline-none"
          />
          <button
            disabled={busy}
            className="w-full rounded-xl bg-brand-500 py-2.5 text-sm font-semibold text-white transition hover:bg-brand-400 disabled:opacity-50"
          >
            {busy ? 'Please wait...' : mode === 'login' ? 'Sign In' : 'Create Account'}
          </button>
        </form>

        <GoogleSignInButton
          onCredential={handleGoogle}
          disabled={busy}
          text={mode === 'register' ? 'signup_with' : 'continue_with'}
        />
      </div>

      {DEMO_MODE_ENABLED && (
        <div className="rounded-2xl border border-amber-300/25 bg-amber-500/10 p-5">
          <p className="flex items-center gap-1.5 text-xs font-semibold uppercase tracking-wider text-amber-200">
            <Sparkles className="h-3.5 w-3.5" />
            One-Click Demo Sandbox
          </p>
          <p className="mt-1 text-xs text-slate-300">
            Explore pre-seeded bookings, Goa itinerary, live seat holds, and Admin analytics instantly.
          </p>
          <div className="mt-3 grid grid-cols-2 gap-2.5">
            <button
              disabled={busy}
              onClick={() => handleDemo('USER')}
              className="flex items-center justify-center gap-1.5 rounded-xl border border-white/15 bg-slate-900/90 px-3 py-2.5 text-xs font-semibold text-white hover:border-brand-400"
            >
              <UserCheck className="h-4 w-4 text-brand-300" />
              Demo Traveler
            </button>
            <button
              disabled={busy}
              onClick={() => handleDemo('ADMIN')}
              className="flex items-center justify-center gap-1.5 rounded-xl border border-amber-300/30 bg-amber-400/20 px-3 py-2.5 text-xs font-semibold text-amber-100 hover:bg-amber-400/30"
            >
              <ShieldCheck className="h-4 w-4" />
              Demo Admin
            </button>
          </div>
        </div>
      )}
    </section>
  );
};

export default Auth;

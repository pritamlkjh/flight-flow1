import { useEffect, useState } from 'react';
import { Link, useLocation, useNavigate } from 'react-router-dom';
import { Plane, Compass, CalendarRange, Ticket, Heart, ShieldCheck, LogOut, Search, Wallet, User as UserIcon } from 'lucide-react';
import { useAuth } from '../../context/AuthContext';
import { formatMoney } from '../../api/api';
import { toast } from 'sonner';

interface NavbarProps {
  onOpenPalette: () => void;
}

const Navbar = ({ onOpenPalette }: NavbarProps) => {
  const { user, logout, currency, setCurrency } = useAuth();
  const loc = useLocation();
  const navigate = useNavigate();
  const [avatarFailed, setAvatarFailed] = useState(false);

  useEffect(() => {
    setAvatarFailed(false);
  }, [user?.avatarUrl]);

  const links = [
    { to: '/', label: 'Deals', icon: Plane },
    { to: '/explore', label: 'Explore Map', icon: Compass },
    { to: '/itineraries', label: 'Trip Planner', icon: CalendarRange },
    { to: '/my-bookings', label: 'My Bookings', icon: Ticket },
    { to: '/wishlist', label: 'Saved', icon: Heart },
  ];

  const handleLogout = async () => {
    await logout();
    toast.success('Signed out cleanly.');
    navigate('/');
  };

  return (
    <header className="sticky top-0 z-40 border-b border-white/10 bg-slate-950/80 backdrop-blur-xl">
      <div className="mx-auto flex max-w-7xl items-center justify-between gap-3 px-4 py-3 sm:px-6">
        <Link to="/" className="flex shrink-0 items-center gap-2.5">
          <span className="flex h-9 w-9 items-center justify-center rounded-xl bg-gradient-to-br from-brand-400 to-cyan-400 text-slate-950 shadow-glow">
            <Plane className="h-5 w-5" />
          </span>
          <div className="leading-tight">
            <p className="font-display text-lg font-bold tracking-tight text-white">FlightFlow</p>
            <p className="whitespace-nowrap text-[10px] uppercase tracking-[0.18em] text-brand-200/80">Smart Travel v2</p>
          </div>
        </Link>

        <nav className="hidden items-center gap-0.5 lg:flex">
          {links.map(({ to, label, icon: Icon }) => {
            const active = loc.pathname === to || (to !== '/' && loc.pathname.startsWith(to));
            return (
              <Link
                key={to}
                to={to}
                className={`flex shrink-0 items-center gap-1.5 whitespace-nowrap rounded-xl px-2.5 py-2 text-xs font-medium transition xl:px-3 xl:text-sm ${
                  active ? 'bg-brand-500/20 text-brand-200 ring-1 ring-brand-400/30' : 'text-slate-300 hover:bg-white/5 hover:text-white'
                }`}
              >
                <Icon className="h-4 w-4" />
                {label}
              </Link>
            );
          })}
          {user?.role === 'ADMIN' && (
            <Link
              to="/admin/dashboard"
              className={`flex shrink-0 items-center gap-1.5 whitespace-nowrap rounded-xl px-2.5 py-2 text-xs font-medium transition xl:px-3 xl:text-sm ${
                loc.pathname.startsWith('/admin') ? 'bg-amber-400/20 text-amber-200 ring-1 ring-amber-300/30' : 'text-amber-200/90 hover:bg-amber-400/10'
              }`}
            >
              <ShieldCheck className="h-4 w-4" />
              Admin
            </Link>
          )}
        </nav>

        <div className="flex items-center gap-2">
          <button
            onClick={onOpenPalette}
            className="hidden items-center gap-2 rounded-xl border border-white/15 bg-white/5 px-3 py-1.5 text-xs text-slate-300 transition hover:bg-white/10 sm:flex"
            title="Quick jump (Ctrl+K)"
          >
            <Search className="h-3.5 w-3.5" />
            <span>Jump</span>
            <kbd className="rounded bg-slate-900 px-1.5 py-0.5 text-[10px] text-slate-400">⌘K</kbd>
          </button>

          <select
            value={currency}
            onChange={(e) => setCurrency(e.target.value as 'INR' | 'USD' | 'EUR')}
            className="rounded-xl border border-white/15 bg-slate-900/90 px-2.5 py-1.5 text-xs font-semibold text-slate-200 focus:border-brand-400 focus:outline-none"
            aria-label="Currency"
          >
            <option value="INR">INR ₹</option>
            <option value="USD">USD $</option>
            <option value="EUR">EUR €</option>
          </select>

          {user ? (
            <div className="flex items-center gap-2">
              <Link
                to="/profile"
                className="hidden items-center gap-1.5 rounded-xl border border-emerald-400/25 bg-emerald-500/10 px-2.5 py-1.5 text-xs font-semibold text-emerald-200 md:flex"
              >
                <Wallet className="h-3.5 w-3.5" />
                {formatMoney(user.walletBalance, currency)}
              </Link>
              <Link
                to="/profile"
                className="flex shrink-0 items-center gap-1.5 rounded-xl border border-white/15 bg-white/5 px-2.5 py-1.5 text-xs font-semibold text-slate-100 hover:bg-white/10"
              >
                {user.avatarUrl && !avatarFailed ? (
                  <img
                    src={user.avatarUrl}
                    alt={user.fullName}
                    referrerPolicy="no-referrer"
                    onError={() => setAvatarFailed(true)}
                    className="h-4 w-4 rounded-full object-cover"
                  />
                ) : (
                  <UserIcon className="h-3.5 w-3.5" />
                )}
                <span className="hidden sm:inline">{user.fullName.split(' ')[0]}</span>
              </Link>
              <button
                onClick={handleLogout}
                className="rounded-xl border border-white/15 p-1.5 text-slate-300 transition hover:border-red-400/40 hover:bg-red-500/10 hover:text-red-200"
                title="Sign out"
              >
                <LogOut className="h-4 w-4" />
              </button>
            </div>
          ) : (
            <Link
              to="/auth"
              className="rounded-xl bg-brand-500 px-3.5 py-2 text-xs font-semibold text-white transition hover:bg-brand-400"
            >
              Sign In
            </Link>
          )}
        </div>
      </div>

      {/* Mobile horizontal nav */}
      <div className="flex gap-1 overflow-x-auto border-t border-white/5 px-3 py-2 lg:hidden">
        {links.map(({ to, label }) => (
          <Link
            key={to}
            to={to}
            className={`whitespace-nowrap rounded-lg px-2.5 py-1 text-xs font-medium ${
              loc.pathname === to ? 'bg-brand-500/25 text-brand-200' : 'text-slate-400'
            }`}
          >
            {label}
          </Link>
        ))}
        {user?.role === 'ADMIN' && (
          <Link to="/admin/dashboard" className="whitespace-nowrap rounded-lg px-2.5 py-1 text-xs font-medium text-amber-300">
            Admin
          </Link>
        )}
      </div>
    </header>
  );
};

export default Navbar;

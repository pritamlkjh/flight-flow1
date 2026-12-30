import { useEffect, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { Search, Plane, Compass, CalendarRange, Ticket, ShieldCheck, Activity, Heart, User } from 'lucide-react';
import { useAuth } from '../../context/AuthContext';

interface Props {
  open: boolean;
  onClose: () => void;
}

const CommandPalette = ({ open, onClose }: Props) => {
  const [q, setQ] = useState('');
  const navigate = useNavigate();
  const { user, setCurrency } = useAuth();

  useEffect(() => {
    if (!open) setQ('');
  }, [open]);

  if (!open) return null;

  const items = [
    { label: 'Browse All Flight Deals', action: () => navigate('/'), icon: Plane },
    { label: 'Explore by Budget Map', action: () => navigate('/explore'), icon: Compass },
    { label: 'Flight-Aware Trip Itinerary Planner', action: () => navigate('/itineraries'), icon: CalendarRange },
    { label: 'My Bookings & Boarding Passes', action: () => navigate('/my-bookings'), icon: Ticket },
    { label: 'Wishlist & Price Alerts', action: () => navigate('/wishlist'), icon: Heart },
    { label: 'Profile, Wallet & Preferences', action: () => navigate('/profile'), icon: User },
    { label: 'System Status & Feature Flags', action: () => navigate('/status'), icon: Activity },
    { label: 'Search Kolkata → New Delhi (CCU→DEL)', action: () => navigate('/?from=CCU&to=DEL'), icon: Search },
    { label: 'Search Kolkata → Goa (CCU→GOI)', action: () => navigate('/?from=CCU&to=GOI'), icon: Search },
    { label: 'Switch Currency to INR (₹)', action: () => setCurrency('INR'), icon: Compass },
    { label: 'Switch Currency to USD ($)', action: () => setCurrency('USD'), icon: Compass },
    ...(user?.role === 'ADMIN' ? [{ label: 'Admin Control Center', action: () => navigate('/admin/dashboard'), icon: ShieldCheck }] : []),
  ].filter((i) => i.label.toLowerCase().includes(q.toLowerCase()));

  return (
    <div className="fixed inset-0 z-50 flex items-start justify-center bg-slate-950/75 px-4 pt-24 backdrop-blur-sm" onClick={onClose}>
      <div className="w-full max-w-lg overflow-hidden rounded-2xl border border-white/15 bg-slate-900 shadow-2xl" onClick={(e) => e.stopPropagation()}>
        <div className="flex items-center gap-3 border-b border-white/10 px-4 py-3">
          <Search className="h-4 w-4 text-brand-300" />
          <input
            autoFocus
            value={q}
            onChange={(e) => setQ(e.target.value)}
            placeholder="Jump to route, page, or action..."
            className="w-full bg-transparent text-sm text-white placeholder:text-slate-500 focus:outline-none"
          />
          <button onClick={onClose} className="rounded bg-white/10 px-2 py-0.5 text-[10px] text-slate-300">ESC</button>
        </div>
        <div className="max-h-72 overflow-y-auto p-2">
          {items.map((item) => (
            <button
              key={item.label}
              onClick={() => {
                item.action();
                onClose();
              }}
              className="flex w-full items-center gap-3 rounded-xl px-3 py-2.5 text-left text-sm text-slate-200 transition hover:bg-brand-500/20 hover:text-white"
            >
              <item.icon className="h-4 w-4 text-brand-300" />
              {item.label}
            </button>
          ))}
          {items.length === 0 && <p className="p-4 text-center text-xs text-slate-400">No matches found.</p>}
        </div>
      </div>
    </div>
  );
};

export default CommandPalette;

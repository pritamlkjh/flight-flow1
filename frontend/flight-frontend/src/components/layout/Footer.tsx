import { Link } from 'react-router-dom';
import { Plane } from 'lucide-react';

const Footer = () => (
  <footer className="mt-16 border-t border-white/10 bg-slate-950/60 py-8 pb-20 text-xs text-slate-400 sm:pb-8">
    <div className="mx-auto flex max-w-7xl flex-col gap-4 px-4 sm:flex-row sm:items-center sm:justify-between sm:px-6 sm:pr-32">
      <div className="flex items-center gap-2 text-slate-200">
        <Plane className="h-4 w-4 text-brand-400" />
        <span className="font-display font-semibold">FlightFlow v2</span>
        <span className="text-slate-500">• Spring Boot 4 + pgvector + React 19</span>
      </div>
      <div className="flex flex-wrap gap-4">
        <Link to="/explore" className="hover:text-white">Explore Map</Link>
        <Link to="/itineraries" className="hover:text-white">Trip Planner</Link>
        <Link to="/my-bookings" className="hover:text-white">Manage Booking</Link>
        <Link to="/status" className="hover:text-white">System Status</Link>
        <Link to="/auth" className="hover:text-white">Demo Access</Link>
      </div>
    </div>
  </footer>
);

export default Footer;

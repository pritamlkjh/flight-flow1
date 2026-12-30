import { useEffect, useState } from 'react';
import { BrowserRouter, Routes, Route } from 'react-router-dom';
import { WifiOff } from 'lucide-react';
import Navbar from './components/layout/Navbar';
import Footer from './components/layout/Footer';
import CommandPalette from './components/layout/CommandPalette';
import FlightCopilotWidget from './components/ai/FlightCopilotWidget';
import ProtectedRoute from './components/ProtectedRoute';

import Home from './pages/Home';
import Explore from './pages/Explore';
import DealDetails from './pages/DealDetails';
import Booking from './pages/Booking';
import MyBookings from './pages/MyBookings';
import ItineraryPlanner from './pages/ItineraryPlanner';
import SharedItinerary from './pages/SharedItinerary';
import WishlistAlerts from './pages/WishlistAlerts';
import Profile from './pages/Profile';
import Auth from './pages/Auth';
import Status from './pages/Status';
import AdminDashboard from './pages/AdminDashboard';

function App() {
  const [paletteOpen, setPaletteOpen] = useState(false);
  const [online, setOnline] = useState(navigator.onLine);

  useEffect(() => {
    const onKey = (e: KeyboardEvent) => {
      if ((e.metaKey || e.ctrlKey) && e.key.toLowerCase() === 'k') {
        e.preventDefault();
        setPaletteOpen((v) => !v);
      } else if (e.key === 'Escape') {
        setPaletteOpen(false);
      }
    };
    const onOnline = () => setOnline(true);
    const onOffline = () => setOnline(false);
    window.addEventListener('keydown', onKey);
    window.addEventListener('online', onOnline);
    window.addEventListener('offline', onOffline);
    return () => {
      window.removeEventListener('keydown', onKey);
      window.removeEventListener('online', onOnline);
      window.removeEventListener('offline', onOffline);
    };
  }, []);

  return (
    <BrowserRouter>
      <div className="flex min-h-screen flex-col">
        <Navbar onOpenPalette={() => setPaletteOpen(true)} />
        {!online && (
          <div className="flex items-center justify-center gap-2 bg-amber-500/20 px-4 py-2 text-xs font-medium text-amber-100">
            <WifiOff className="h-3.5 w-3.5" />
            You are offline — cached boarding passes and itineraries remain viewable.
          </div>
        )}

        <main className="mx-auto w-full max-w-7xl flex-1 px-4 py-8 sm:px-6">
          <Routes>
            <Route path="/" element={<Home />} />
            <Route path="/explore" element={<Explore />} />
            <Route path="/deals/:dealId" element={<DealDetails />} />
            <Route path="/book/:dealId" element={<ProtectedRoute><Booking /></ProtectedRoute>} />
            <Route path="/my-bookings" element={<ProtectedRoute><MyBookings /></ProtectedRoute>} />
            <Route path="/itineraries" element={<ProtectedRoute><ItineraryPlanner /></ProtectedRoute>} />
            <Route path="/itineraries/shared/:shareToken" element={<SharedItinerary />} />
            <Route path="/wishlist" element={<ProtectedRoute><WishlistAlerts /></ProtectedRoute>} />
            <Route path="/profile" element={<ProtectedRoute><Profile /></ProtectedRoute>} />
            <Route path="/auth" element={<Auth />} />
            <Route path="/admin" element={<Auth />} />
            <Route path="/status" element={<Status />} />
            <Route
              path="/admin/dashboard"
              element={
                <ProtectedRoute requireAdmin>
                  <AdminDashboard />
                </ProtectedRoute>
              }
            />
          </Routes>
        </main>

        <Footer />
        <CommandPalette open={paletteOpen} onClose={() => setPaletteOpen(false)} />
        <FlightCopilotWidget />
      </div>
    </BrowserRouter>
  );
}

export default App;

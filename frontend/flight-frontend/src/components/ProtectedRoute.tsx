import { Navigate, useLocation } from 'react-router-dom';
import type { ReactElement } from 'react';
import { useAuth } from '../context/AuthContext';

const ProtectedRoute = ({ children, requireAdmin = false }: { children: ReactElement; requireAdmin?: boolean }) => {
  const { user } = useAuth();
  const loc = useLocation();

  if (!user) {
    return <Navigate to={`/auth?next=${encodeURIComponent(loc.pathname + loc.search)}`} replace />;
  }
  if (requireAdmin && user.role !== 'ADMIN') {
    return <Navigate to="/" replace />;
  }
  return children;
};

export default ProtectedRoute;
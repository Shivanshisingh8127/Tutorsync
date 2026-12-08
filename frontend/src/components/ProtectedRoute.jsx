import { Navigate } from 'react-router-dom';
import { useAuth } from '../context/AuthContext';

export default function ProtectedRoute({ allowedRoles, children }) {
  const { user, primaryRole } = useAuth();

  if (!user) {
    return <Navigate to="/login" replace />;
  }

  if (allowedRoles && !allowedRoles.includes(primaryRole)) {
    const fallback =
      primaryRole === 'ADMIN' ? '/admin' : primaryRole === 'TUTOR' ? '/tutor' : '/student';
    return <Navigate to={fallback} replace />;
  }

  return children;
}

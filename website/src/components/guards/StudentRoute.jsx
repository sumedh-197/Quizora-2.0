import React from 'react';
import { Navigate, useLocation } from 'react-router-dom';
import { useAuth } from '../../context/AuthContext';
import { Loader2 } from 'lucide-react';

export default function StudentRoute({ children }) {
  const { user, isAuthenticated, isStudent, loading } = useAuth();
  const location = useLocation();

  if (loading) {
    return (
      <div className="min-h-screen flex items-center justify-center bg-slate-50 text-slate-800">
        <div className="flex flex-col items-center gap-3">
          <Loader2 className="w-8 h-8 text-brand-600 animate-spin" />
          <p className="text-sm font-medium text-slate-500">Loading student session...</p>
        </div>
      </div>
    );
  }

  if (!isAuthenticated || !isStudent) {
    return <Navigate to="/login/student" state={{ from: location }} replace />;
  }

  return children;
}

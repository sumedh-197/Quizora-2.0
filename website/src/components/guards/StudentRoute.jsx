import React from 'react';
import { Navigate, useLocation } from 'react-router-dom';
import { useAuth } from '../../context/AuthContext';

export default function StudentRoute({ children }) {
  const { isAuthenticated, isStudent, loading } = useAuth();
  const location = useLocation();

  if (loading) {
    return (
      <div className="min-h-screen flex items-center justify-center bg-slate-50">
        <div className="flex flex-col items-center gap-3">
          <div className="w-8 h-8 border-4 border-brand-600 border-t-transparent rounded-full animate-spin" />
          <p className="text-sm font-medium text-slate-500">Verifying Candidate Session...</p>
        </div>
      </div>
    );
  }

  if (!isAuthenticated || !isStudent) {
    return <Navigate to="/login/student" state={{ from: location }} replace />;
  }

  return children;
}

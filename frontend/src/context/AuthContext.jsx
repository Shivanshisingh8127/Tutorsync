import { createContext, useContext, useEffect, useState } from 'react';
import { authApi } from '../services/api';
import { isSupabaseConfigured, supabase } from '../lib/supabase';

const AuthContext = createContext(null);

export function AuthProvider({ children }) {
  const [user, setUser] = useState(() => {
    const saved = localStorage.getItem('tutorsync_user');
    return saved ? JSON.parse(saved) : null;
  });
  const [loading, setLoading] = useState(false);

  useEffect(() => {
    if (!isSupabaseConfigured || !supabase) return;
    const { data: listener } = supabase.auth.onAuthStateChange((_event, session) => {
      if (session?.access_token) {
        localStorage.setItem('tutorsync_token', session.access_token);
      }
    });
    return () => listener?.subscription?.unsubscribe();
  }, []);

  const persistSession = (accessToken, userObj) => {
    localStorage.setItem('tutorsync_token', accessToken);
    localStorage.setItem('tutorsync_user', JSON.stringify(userObj));
    setUser(userObj);
  };

  const login = async (email, password) => {
    setLoading(true);
    try {
      const res = await authApi.login({ email, password });
      const { accessToken, user: userData } = res.data.data;
      persistSession(accessToken, userData);
      return userData;
    } finally {
      setLoading(false);
    }
  };

  const register = async ({ fullName, email, password, role }) => {
    setLoading(true);
    try {
      const res = await authApi.register({ fullName, email, password, role });
      const { accessToken, user: userData } = res.data.data;
      persistSession(accessToken, userData);
      return userData;
    } finally {
      setLoading(false);
    }
  };

  const logout = async () => {
    try {
      await authApi.logout();
    } catch {
      // ignore if token already expired
    }
    if (isSupabaseConfigured && supabase) {
      await supabase.auth.signOut();
    }
    localStorage.removeItem('tutorsync_token');
    localStorage.removeItem('tutorsync_user');
    setUser(null);
  };

  const primaryRole = user?.roles?.[0] || null;

  return (
    <AuthContext.Provider value={{ user, primaryRole, loading, login, register, logout }}>
      {children}
    </AuthContext.Provider>
  );
}

export const useAuth = () => useContext(AuthContext);

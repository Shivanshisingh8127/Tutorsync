import { useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import Navbar from '../components/Navbar';
import { useAuth } from '../context/AuthContext';
import { useToast } from '../context/ToastContext';

export default function LoginPage() {
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const { login, loading } = useAuth();
  const { addToast } = useToast();
  const navigate = useNavigate();

  const handleSubmit = async (e) => {
    e.preventDefault();
    try {
      const user = await login(email, password);
      const role = user?.roles?.[0];
      addToast('Welcome back, ' + user.fullName);
      navigate(role === 'ADMIN' ? '/admin' : role === 'TUTOR' ? '/tutor' : '/student');
    } catch (err) {
      addToast(err.message, 'error');
    }
  };

  return (
    <div className="min-h-screen bg-slate-50 flex flex-col">
      <Navbar />
      <div className="flex-1 flex items-center justify-center p-4">
        <form onSubmit={handleSubmit} className="w-full max-w-md bg-white p-8 rounded-2xl border border-slate-200 shadow-sm space-y-5">
          <div>
            <h1 className="text-2xl font-bold text-slate-900">Sign in to TutorSync</h1>
            <p className="text-sm text-slate-500 mt-1">Access your personalized learning or teaching dashboard.</p>
          </div>
          <div>
            <label className="block text-xs font-semibold text-slate-600 mb-1">Email</label>
            <input
              type="email"
              required
              value={email}
              onChange={(e) => setEmail(e.target.value)}
              className="w-full px-3.5 py-2.5 rounded-xl border border-slate-200 text-sm focus:ring-2 focus:ring-brand-500 outline-none"
            />
          </div>
          <div>
            <label className="block text-xs font-semibold text-slate-600 mb-1">Password</label>
            <input
              type="password"
              required
              value={password}
              onChange={(e) => setPassword(e.target.value)}
              className="w-full px-3.5 py-2.5 rounded-xl border border-slate-200 text-sm focus:ring-2 focus:ring-brand-500 outline-none"
            />
          </div>
          <button
            type="submit"
            disabled={loading}
            className="w-full py-3 rounded-xl bg-brand-600 text-white font-semibold text-sm hover:bg-brand-700 disabled:opacity-50"
          >
            {loading ? 'Signing in...' : 'Sign In'}
          </button>
          <p className="text-center text-sm text-slate-500">
            New to TutorSync?{' '}
            <Link to="/register/student" className="text-brand-600 font-semibold hover:underline">
              Create student account
            </Link>{' '}
            or{' '}
            <Link to="/register/tutor" className="text-brand-600 font-semibold hover:underline">
              apply as tutor
            </Link>
          </p>
        </form>
      </div>
    </div>
  );
}

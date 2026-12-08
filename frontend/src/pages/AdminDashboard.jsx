import { useEffect, useState } from 'react';
import { BarChart3, Users, UserCheck, CreditCard } from 'lucide-react';
import DashboardLayout from '../components/DashboardLayout';
import { adminApi } from '../services/api';
import { useToast } from '../context/ToastContext';

const NAV = [
  { key: 'analytics', label: 'Platform Analytics', icon: BarChart3 },
  { key: 'users', label: 'Manage Users', icon: Users },
  { key: 'tutors', label: 'Approve Tutors', icon: UserCheck },
  { key: 'transactions', label: 'Transactions', icon: CreditCard },
];

export default function AdminDashboard() {
  const [tab, setTab] = useState('analytics');
  const [stats, setStats] = useState({});
  const [users, setUsers] = useState([]);
  const [tutors, setTutors] = useState([]);
  const [transactions, setTransactions] = useState([]);
  const { addToast } = useToast();

  const loadAll = async () => {
    try {
      const [d, u, t, tx] = await Promise.all([
        adminApi.dashboard(),
        adminApi.users(),
        adminApi.tutors(),
        adminApi.transactions(),
      ]);
      setStats(d.data.data || {});
      setUsers(u.data.data?.content || []);
      setTutors(t.data.data?.content || []);
      setTransactions(tx.data.data?.content || []);
    } catch {
      // handled per endpoint
    }
  };

  useEffect(() => {
    loadAll();
  }, []);

  const toggleUserStatus = async (user) => {
    const next = user.status === 'ACTIVE' ? 'SUSPENDED' : 'ACTIVE';
    try {
      await adminApi.updateUserStatus(user.id, next);
      addToast(`User status updated to ${next}`);
      loadAll();
    } catch (err) {
      addToast(err.message, 'error');
    }
  };

  const toggleTutorApproval = async (tutor) => {
    try {
      await adminApi.approveTutor(tutor.id, !tutor.approved);
      addToast(tutor.approved ? 'Tutor approval revoked' : 'Tutor approved');
      loadAll();
    } catch (err) {
      addToast(err.message, 'error');
    }
  };

  const handleRefund = async (id) => {
    try {
      await adminApi.refund(id);
      addToast('Payment refunded');
      loadAll();
    } catch (err) {
      addToast(err.message, 'error');
    }
  };

  return (
    <DashboardLayout title="Admin Console" navItems={NAV} activeTab={tab} onSelectTab={setTab}>
      {tab === 'analytics' && (
        <div className="grid sm:grid-cols-4 gap-4">
          <div className="bg-white p-5 rounded-2xl border border-slate-200">
            <p className="text-xs font-semibold text-slate-500 uppercase">Total Revenue</p>
            <p className="text-3xl font-bold text-slate-900 mt-1">${stats.totalRevenue || 0}</p>
          </div>
          <div className="bg-white p-5 rounded-2xl border border-slate-200">
            <p className="text-xs font-semibold text-slate-500 uppercase">Completed Payments</p>
            <p className="text-3xl font-bold text-slate-900 mt-1">{stats.completedTransactions || 0}</p>
          </div>
          <div className="bg-white p-5 rounded-2xl border border-slate-200">
            <p className="text-xs font-semibold text-slate-500 uppercase">Registered Users</p>
            <p className="text-3xl font-bold text-slate-900 mt-1">{users.length}</p>
          </div>
          <div className="bg-white p-5 rounded-2xl border border-slate-200">
            <p className="text-xs font-semibold text-slate-500 uppercase">Refunds</p>
            <p className="text-3xl font-bold text-slate-900 mt-1">{stats.refundedTransactions || 0}</p>
          </div>
        </div>
      )}

      {tab === 'users' && (
        <div className="bg-white rounded-2xl border border-slate-200 divide-y divide-slate-100">
          <div className="p-4 font-semibold">Platform Users</div>
          {users.map((u) => (
            <div key={u.id} className="p-4 flex items-center justify-between text-sm">
              <div>
                <p className="font-semibold text-slate-900">{u.fullName} ({u.roles?.join(', ')})</p>
                <p className="text-xs text-slate-500">{u.email}</p>
              </div>
              <button
                onClick={() => toggleUserStatus(u)}
                className={`px-3 py-1.5 rounded-lg text-xs font-semibold ${
                  u.status === 'ACTIVE' ? 'bg-red-50 text-red-600' : 'bg-emerald-50 text-emerald-700'
                }`}
              >
                {u.status === 'ACTIVE' ? 'Suspend' : 'Activate'}
              </button>
            </div>
          ))}
        </div>
      )}

      {tab === 'tutors' && (
        <div className="bg-white rounded-2xl border border-slate-200 divide-y divide-slate-100">
          <div className="p-4 font-semibold">Tutor Onboarding</div>
          {tutors.map((t) => (
            <div key={t.id} className="p-4 flex items-center justify-between text-sm">
              <div>
                <p className="font-semibold text-slate-900">{t.fullName}</p>
                <p className="text-xs text-slate-500">${t.hourlyRate}/hr • {t.qualifications}</p>
              </div>
              <button
                onClick={() => toggleTutorApproval(t)}
                className={`px-3 py-1.5 rounded-lg text-xs font-semibold ${
                  t.approved ? 'bg-slate-100 text-slate-700' : 'bg-brand-600 text-white'
                }`}
              >
                {t.approved ? 'Revoke Approval' : 'Approve Tutor'}
              </button>
            </div>
          ))}
        </div>
      )}

      {tab === 'transactions' && (
        <div className="bg-white rounded-2xl border border-slate-200 divide-y divide-slate-100">
          <div className="p-4 font-semibold">Transactions</div>
          {transactions.map((tx) => (
            <div key={tx.id} className="p-4 flex items-center justify-between text-sm">
              <div>
                <p className="font-semibold">${tx.amount} {tx.currency}</p>
                <p className="text-xs text-slate-500">{tx.providerReference} • {tx.status}</p>
              </div>
              {tx.status === 'COMPLETED' && (
                <button
                  onClick={() => handleRefund(tx.id)}
                  className="px-3 py-1.5 rounded-lg border border-red-200 text-red-600 text-xs font-semibold"
                >
                  Refund
                </button>
              )}
            </div>
          ))}
        </div>
      )}
    </DashboardLayout>
  );
}

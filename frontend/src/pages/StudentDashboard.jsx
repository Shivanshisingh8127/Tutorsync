import { useEffect, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import {
  LayoutDashboard, Calendar, Video, BookOpen, CreditCard, User, Search
} from 'lucide-react';
import DashboardLayout from '../components/DashboardLayout';
import { assignmentApi, bookingApi, paymentApi, sessionApi, userApi } from '../services/api';
import { useToast } from '../context/ToastContext';

const NAV = [
  { key: 'overview', label: 'Overview', icon: LayoutDashboard },
  { key: 'bookings', label: 'My Bookings', icon: Calendar },
  { key: 'sessions', label: 'Live Sessions', icon: Video },
  { key: 'assignments', label: 'Assignments', icon: BookOpen },
  { key: 'payments', label: 'Payments', icon: CreditCard },
  { key: 'profile', label: 'Profile Settings', icon: User },
];

export default function StudentDashboard() {
  const [tab, setTab] = useState('overview');
  const [bookings, setBookings] = useState([]);
  const [sessions, setSessions] = useState([]);
  const [assignments, setAssignments] = useState([]);
  const [payments, setPayments] = useState([]);
  const [profile, setProfile] = useState({});
  const [submissionText, setSubmissionText] = useState({});
  const { addToast } = useToast();
  const navigate = useNavigate();

  const loadAll = async () => {
    try {
      const [b, s, a, p, me] = await Promise.all([
        bookingApi.myBookings(),
        sessionApi.mySessions(),
        assignmentApi.list(),
        paymentApi.history(),
        userApi.getMe(),
      ]);
      setBookings(b.data.data?.content || []);
      setSessions(s.data.data?.content || []);
      setAssignments(a.data.data?.content || []);
      setPayments(p.data.data?.content || []);
      setProfile(me.data.data || {});
    } catch {
      // handled individually
    }
  };

  useEffect(() => {
    loadAll();
  }, []);

  const handlePay = async (bookingId) => {
    try {
      await paymentApi.pay({
        bookingId,
        idempotencyKey: `pay-${bookingId}`,
        currency: 'USD',
      });
      addToast('Payment successful! Booking confirmed.');
      loadAll();
    } catch (err) {
      addToast(err.message, 'error');
    }
  };

  const handleJoinSession = async (bookingId) => {
    try {
      const res = await sessionApi.createOrGet(bookingId);
      navigate(`/sessions/${res.data.data.id}`);
    } catch (err) {
      addToast(err.message, 'error');
    }
  };

  const handleCancel = async (bookingId) => {
    try {
      await bookingApi.cancel(bookingId, 'Cancelled by student');
      addToast('Booking cancelled');
      loadAll();
    } catch (err) {
      addToast(err.message, 'error');
    }
  };

  const handleSubmitAssignment = async (assignmentId) => {
    try {
      await assignmentApi.submit(assignmentId, {
        submissionText: submissionText[assignmentId] || 'Completed assignment',
      });
      addToast('Assignment submitted!');
      loadAll();
    } catch (err) {
      addToast(err.message, 'error');
    }
  };

  const handleSaveProfile = async (e) => {
    e.preventDefault();
    try {
      await userApi.updateMe({
        fullName: profile.fullName,
        gradeLevel: profile.gradeLevel,
        learningGoals: profile.learningGoals,
      });
      addToast('Profile updated');
    } catch (err) {
      addToast(err.message, 'error');
    }
  };

  return (
    <DashboardLayout title="Student Dashboard" navItems={NAV} activeTab={tab} onSelectTab={setTab}>
      {tab === 'overview' && (
        <div className="space-y-6">
          <div className="grid sm:grid-cols-3 gap-4">
            <div className="bg-white p-5 rounded-2xl border border-slate-200">
              <p className="text-xs font-semibold text-slate-500 uppercase">Total Bookings</p>
              <p className="text-3xl font-bold text-slate-900 mt-1">{bookings.length}</p>
            </div>
            <div className="bg-white p-5 rounded-2xl border border-slate-200">
              <p className="text-xs font-semibold text-slate-500 uppercase">Active Assignments</p>
              <p className="text-3xl font-bold text-slate-900 mt-1">{assignments.length}</p>
            </div>
            <div className="bg-white p-5 rounded-2xl border border-slate-200">
              <p className="text-xs font-semibold text-slate-500 uppercase">Payments Made</p>
              <p className="text-3xl font-bold text-slate-900 mt-1">{payments.length}</p>
            </div>
          </div>
          <div className="bg-white p-6 rounded-2xl border border-slate-200 flex items-center justify-between">
            <div>
              <h2 className="font-bold text-slate-900">Ready for your next lesson?</h2>
              <p className="text-sm text-slate-600 mt-1">Browse approved tutors and schedule a 1-on-1 session.</p>
            </div>
            <button
              onClick={() => navigate('/tutors')}
              className="inline-flex items-center gap-2 px-4 py-2.5 rounded-xl bg-brand-600 text-white text-sm font-semibold hover:bg-brand-700"
            >
              <Search className="w-4 h-4" /> Find Tutors
            </button>
          </div>
        </div>
      )}

      {tab === 'bookings' && (
        <div className="bg-white rounded-2xl border border-slate-200 overflow-hidden">
          <div className="p-4 border-b border-slate-200 font-semibold">My Bookings</div>
          <div className="divide-y divide-slate-100">
            {bookings.length === 0 ? (
              <p className="p-6 text-sm text-slate-500">No bookings yet.</p>
            ) : (
              bookings.map((b) => (
                <div key={b.id} className="p-4 flex flex-wrap items-center justify-between gap-4">
                  <div>
                    <p className="font-semibold text-slate-900">{b.subjectName}</p>
                    <p className="text-xs text-slate-500">
                      {new Date(b.startAt).toLocaleString()} — ${b.totalAmount}
                    </p>
                  </div>
                  <div className="flex items-center gap-2">
                    <span className="px-2.5 py-1 rounded-lg bg-slate-100 text-xs font-semibold">{b.status}</span>
                    {b.status === 'PENDING_PAYMENT' && (
                      <button
                        onClick={() => handlePay(b.id)}
                        className="px-3 py-1.5 rounded-lg bg-emerald-600 text-white text-xs font-semibold hover:bg-emerald-700"
                      >
                        Pay Now
                      </button>
                    )}
                    {b.status === 'CONFIRMED' && (
                      <button
                        onClick={() => handleJoinSession(b.id)}
                        className="px-3 py-1.5 rounded-lg bg-brand-600 text-white text-xs font-semibold hover:bg-brand-700"
                      >
                        Join Session
                      </button>
                    )}
                    {(b.status === 'PENDING_PAYMENT' || b.status === 'CONFIRMED') && (
                      <button
                        onClick={() => handleCancel(b.id)}
                        className="px-3 py-1.5 rounded-lg border border-red-200 text-red-600 text-xs font-semibold hover:bg-red-50"
                      >
                        Cancel
                      </button>
                    )}
                  </div>
                </div>
              ))
            )}
          </div>
        </div>
      )}

      {tab === 'sessions' && (
        <div className="bg-white rounded-2xl border border-slate-200 divide-y divide-slate-100">
          <div className="p-4 font-semibold">My Sessions</div>
          {sessions.length === 0 ? (
            <p className="p-6 text-sm text-slate-500">No sessions yet.</p>
          ) : (
            sessions.map((s) => (
              <div key={s.id} className="p-4 flex items-center justify-between">
                <div>
                  <p className="font-semibold text-slate-900">Room: {s.roomCode}</p>
                  <p className="text-xs text-slate-500">Status: {s.status}</p>
                </div>
                <button
                  onClick={() => navigate(`/sessions/${s.id}`)}
                  className="px-3 py-1.5 rounded-lg bg-brand-600 text-white text-xs font-semibold"
                >
                  Open Room
                </button>
              </div>
            ))
          )}
        </div>
      )}

      {tab === 'assignments' && (
        <div className="space-y-4">
          {assignments.length === 0 ? (
            <div className="bg-white p-6 rounded-2xl border border-slate-200 text-sm text-slate-500">
              No assignments assigned yet.
            </div>
          ) : (
            assignments.map((a) => (
              <div key={a.id} className="bg-white p-5 rounded-2xl border border-slate-200 space-y-3">
                <div className="flex items-start justify-between">
                  <div>
                    <h3 className="font-bold text-slate-900">{a.title}</h3>
                    <p className="text-xs text-slate-500">{a.subjectName} • Due {new Date(a.dueAt).toLocaleString()}</p>
                  </div>
                  <span className="px-2.5 py-1 rounded-lg bg-slate-100 text-xs font-semibold">{a.status}</span>
                </div>
                <p className="text-sm text-slate-600">{a.description}</p>
                {a.status === 'OPEN' && (
                  <div className="flex gap-2">
                    <input
                      type="text"
                      placeholder="Enter your answer or link..."
                      value={submissionText[a.id] || ''}
                      onChange={(e) => setSubmissionText({ ...submissionText, [a.id]: e.target.value })}
                      className="flex-1 px-3 py-2 rounded-xl border border-slate-200 text-sm"
                    />
                    <button
                      onClick={() => handleSubmitAssignment(a.id)}
                      className="px-4 py-2 rounded-xl bg-brand-600 text-white text-sm font-semibold"
                    >
                      Submit
                    </button>
                  </div>
                )}
              </div>
            ))
          )}
        </div>
      )}

      {tab === 'payments' && (
        <div className="bg-white rounded-2xl border border-slate-200 divide-y divide-slate-100">
          <div className="p-4 font-semibold">Payment History</div>
          {payments.length === 0 ? (
            <p className="p-6 text-sm text-slate-500">No payments yet.</p>
          ) : (
            payments.map((p) => (
              <div key={p.id} className="p-4 flex items-center justify-between text-sm">
                <div>
                  <p className="font-semibold">${p.amount} {p.currency}</p>
                  <p className="text-xs text-slate-500">Ref: {p.providerReference}</p>
                </div>
                <span className="px-2.5 py-1 rounded-lg bg-emerald-50 text-emerald-700 text-xs font-semibold">
                  {p.status}
                </span>
              </div>
            ))
          )}
        </div>
      )}

      {tab === 'profile' && (
        <form onSubmit={handleSaveProfile} className="bg-white p-6 rounded-2xl border border-slate-200 max-w-xl space-y-4">
          <h2 className="font-bold text-slate-900">Student Profile Settings</h2>
          <div>
            <label className="block text-xs font-semibold text-slate-600 mb-1">Full Name</label>
            <input
              type="text"
              value={profile.fullName || ''}
              onChange={(e) => setProfile({ ...profile, fullName: e.target.value })}
              className="w-full px-3 py-2 rounded-xl border border-slate-200 text-sm"
            />
          </div>
          <div>
            <label className="block text-xs font-semibold text-slate-600 mb-1">Grade Level</label>
            <input
              type="text"
              value={profile.gradeLevel || ''}
              onChange={(e) => setProfile({ ...profile, gradeLevel: e.target.value })}
              className="w-full px-3 py-2 rounded-xl border border-slate-200 text-sm"
            />
          </div>
          <div>
            <label className="block text-xs font-semibold text-slate-600 mb-1">Learning Goals</label>
            <textarea
              rows={3}
              value={profile.learningGoals || ''}
              onChange={(e) => setProfile({ ...profile, learningGoals: e.target.value })}
              className="w-full px-3 py-2 rounded-xl border border-slate-200 text-sm"
            />
          </div>
          <button type="submit" className="px-5 py-2.5 rounded-xl bg-brand-600 text-white text-sm font-semibold">
            Save Changes
          </button>
        </form>
      )}
    </DashboardLayout>
  );
}

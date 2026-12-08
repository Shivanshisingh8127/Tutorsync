import { useEffect, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import {
  LayoutDashboard, User, Clock, Calendar, BookOpen, DollarSign
} from 'lucide-react';
import DashboardLayout from '../components/DashboardLayout';
import { assignmentApi, bookingApi, paymentApi, sessionApi, userApi } from '../services/api';
import { useToast } from '../context/ToastContext';

const NAV = [
  { key: 'overview', label: 'Overview', icon: LayoutDashboard },
  { key: 'profile', label: 'Profile & Subjects', icon: User },
  { key: 'availability', label: 'Availability', icon: Clock },
  { key: 'bookings', label: 'Bookings & Sessions', icon: Calendar },
  { key: 'assignments', label: 'Assignments', icon: BookOpen },
  { key: 'earnings', label: 'Earnings', icon: DollarSign },
];

export default function TutorDashboard() {
  const [tab, setTab] = useState('overview');
  const [profile, setProfile] = useState({});
  const [subjects, setSubjects] = useState([]);
  const [selectedSubjects, setSelectedSubjects] = useState([]);
  const [availability, setAvailability] = useState([]);
  const [bookings, setBookings] = useState([]);
  const [assignments, setAssignments] = useState([]);
  const [submissionsByAssignment, setSubmissionsByAssignment] = useState({});
  const [gradeInputs, setGradeInputs] = useState({});
  const [earnings, setEarnings] = useState(0);
  const [newSlot, setNewSlot] = useState({ dayOfWeek: 1, startTime: '09:00', endTime: '17:00' });
  const [newAssign, setNewAssign] = useState({
    studentId: '', subjectName: 'Mathematics', title: '', description: '', dueAt: '', maxScore: 100,
  });
  const { addToast } = useToast();
  const navigate = useNavigate();

  const loadAll = async () => {
    try {
      const [me, subs, b, a, e] = await Promise.all([
        userApi.getMe(),
        userApi.getSubjects(),
        bookingApi.myBookings(),
        assignmentApi.list(),
        paymentApi.earnings(),
      ]);
      const p = me.data.data || {};
      setProfile(p);
      setSelectedSubjects((p.subjects || []).map((s) => s.id));
      setSubjects(subs.data.data || []);
      setBookings(b.data.data?.content || []);
      setAssignments(a.data.data?.content || []);
      setEarnings(e.data.data || 0);
      if (p.userId) {
        const av = await bookingApi.getTutorAvailability(p.userId);
        setAvailability(av.data.data || []);
      }
    } catch {
      // handled per request
    }
  };

  useEffect(() => {
    loadAll();
  }, []);

  const handleSaveProfile = async (e) => {
    e.preventDefault();
    try {
      await userApi.updateMe({
        fullName: profile.fullName,
        bio: profile.bio,
        qualifications: profile.qualifications,
        yearsOfExperience: Number(profile.yearsOfExperience || 0),
        hourlyRate: Number(profile.hourlyRate || 25),
      });
      if (selectedSubjects.length > 0) {
        await userApi.updateMySubjects(selectedSubjects);
      }
      addToast('Tutor profile updated');
      loadAll();
    } catch (err) {
      addToast(err.message, 'error');
    }
  };

  const handleAddSlot = async (e) => {
    e.preventDefault();
    try {
      await bookingApi.addAvailability({
        dayOfWeek: Number(newSlot.dayOfWeek),
        startTime: newSlot.startTime,
        endTime: newSlot.endTime,
      });
      addToast('Availability window added');
      loadAll();
    } catch (err) {
      addToast(err.message, 'error');
    }
  };

  const handleStartSession = async (bookingId) => {
    try {
      const res = await sessionApi.createOrGet(bookingId);
      await sessionApi.start(res.data.data.id);
      navigate(`/sessions/${res.data.data.id}`);
    } catch (err) {
      addToast(err.message, 'error');
    }
  };

  const handleCreateAssignment = async (e) => {
    e.preventDefault();
    try {
      await assignmentApi.create({
        ...newAssign,
        dueAt: new Date(newAssign.dueAt).toISOString(),
        maxScore: Number(newAssign.maxScore),
      });
      addToast('Assignment created');
      loadAll();
    } catch (err) {
      addToast(err.message, 'error');
    }
  };

  const handleLoadSubmissions = async (assignmentId) => {
    try {
      const res = await assignmentApi.getSubmissions(assignmentId);
      setSubmissionsByAssignment((prev) => ({ ...prev, [assignmentId]: res.data.data || [] }));
    } catch (err) {
      addToast(err.message, 'error');
    }
  };

  const handleEvaluate = async (assignmentId, submissionId) => {
    const input = gradeInputs[submissionId] || {};
    try {
      await assignmentApi.evaluate(submissionId, {
        score: Number(input.score ?? 100),
        feedback: input.feedback || 'Great job!',
      });
      addToast('Submission graded');
      handleLoadSubmissions(assignmentId);
      loadAll();
    } catch (err) {
      addToast(err.message, 'error');
    }
  };

  return (
    <DashboardLayout title="Tutor Dashboard" navItems={NAV} activeTab={tab} onSelectTab={setTab}>
      {tab === 'overview' && (
        <div className="space-y-4">
          {!profile.approved && (
            <div className="p-4 rounded-2xl bg-amber-50 border border-amber-200 text-amber-800 text-sm">
              Your tutor profile is pending Admin approval before appearing in public search results.
            </div>
          )}
          <div className="grid sm:grid-cols-3 gap-4">
            <div className="bg-white p-5 rounded-2xl border border-slate-200">
              <p className="text-xs font-semibold text-slate-500 uppercase">Total Earnings</p>
              <p className="text-3xl font-bold text-slate-900 mt-1">${earnings}</p>
            </div>
            <div className="bg-white p-5 rounded-2xl border border-slate-200">
              <p className="text-xs font-semibold text-slate-500 uppercase">Bookings</p>
              <p className="text-3xl font-bold text-slate-900 mt-1">{bookings.length}</p>
            </div>
            <div className="bg-white p-5 rounded-2xl border border-slate-200">
              <p className="text-xs font-semibold text-slate-500 uppercase">Average Rating</p>
              <p className="text-3xl font-bold text-slate-900 mt-1">{profile.avgRating || '0.00'}</p>
            </div>
          </div>
        </div>
      )}

      {tab === 'profile' && (
        <form onSubmit={handleSaveProfile} className="bg-white p-6 rounded-2xl border border-slate-200 max-w-2xl space-y-4">
          <h2 className="font-bold text-slate-900">Tutor Profile & Subjects</h2>
          <div className="grid sm:grid-cols-2 gap-4">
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
              <label className="block text-xs font-semibold text-slate-600 mb-1">Hourly Rate ($)</label>
              <input
                type="number"
                value={profile.hourlyRate || 25}
                onChange={(e) => setProfile({ ...profile, hourlyRate: e.target.value })}
                className="w-full px-3 py-2 rounded-xl border border-slate-200 text-sm"
              />
            </div>
          </div>
          <div className="grid sm:grid-cols-2 gap-4">
            <div>
              <label className="block text-xs font-semibold text-slate-600 mb-1">Qualifications</label>
              <input
                type="text"
                value={profile.qualifications || ''}
                onChange={(e) => setProfile({ ...profile, qualifications: e.target.value })}
                className="w-full px-3 py-2 rounded-xl border border-slate-200 text-sm"
              />
            </div>
            <div>
              <label className="block text-xs font-semibold text-slate-600 mb-1">Years Experience</label>
              <input
                type="number"
                value={profile.yearsOfExperience || 0}
                onChange={(e) => setProfile({ ...profile, yearsOfExperience: e.target.value })}
                className="w-full px-3 py-2 rounded-xl border border-slate-200 text-sm"
              />
            </div>
          </div>
          <div>
            <label className="block text-xs font-semibold text-slate-600 mb-1">Bio</label>
            <textarea
              rows={3}
              value={profile.bio || ''}
              onChange={(e) => setProfile({ ...profile, bio: e.target.value })}
              className="w-full px-3 py-2 rounded-xl border border-slate-200 text-sm"
            />
          </div>
          <div>
            <label className="block text-xs font-semibold text-slate-600 mb-2">Subjects Taught</label>
            <div className="flex flex-wrap gap-2">
              {subjects.map((s) => {
                const active = selectedSubjects.includes(s.id);
                return (
                  <button
                    type="button"
                    key={s.id}
                    onClick={() =>
                      setSelectedSubjects(
                        active ? selectedSubjects.filter((x) => x !== s.id) : [...selectedSubjects, s.id]
                      )
                    }
                    className={`px-3 py-1.5 rounded-xl text-xs font-semibold border ${
                      active ? 'bg-brand-600 text-white border-brand-600' : 'bg-slate-50 text-slate-700 border-slate-200'
                    }`}
                  >
                    {s.name}
                  </button>
                );
              })}
            </div>
          </div>
          <button type="submit" className="px-5 py-2.5 rounded-xl bg-brand-600 text-white text-sm font-semibold">
            Save Tutor Profile
          </button>
        </form>
      )}

      {tab === 'availability' && (
        <div className="space-y-6 max-w-2xl">
          <form onSubmit={handleAddSlot} className="bg-white p-6 rounded-2xl border border-slate-200 grid sm:grid-cols-4 gap-3 items-end">
            <div>
              <label className="block text-xs font-semibold text-slate-600 mb-1">Day (1=Mon..7=Sun)</label>
              <input
                type="number"
                min={1}
                max={7}
                value={newSlot.dayOfWeek}
                onChange={(e) => setNewSlot({ ...newSlot, dayOfWeek: e.target.value })}
                className="w-full px-3 py-2 rounded-xl border border-slate-200 text-sm"
              />
            </div>
            <div>
              <label className="block text-xs font-semibold text-slate-600 mb-1">Start (UTC)</label>
              <input
                type="time"
                value={newSlot.startTime}
                onChange={(e) => setNewSlot({ ...newSlot, startTime: e.target.value })}
                className="w-full px-3 py-2 rounded-xl border border-slate-200 text-sm"
              />
            </div>
            <div>
              <label className="block text-xs font-semibold text-slate-600 mb-1">End (UTC)</label>
              <input
                type="time"
                value={newSlot.endTime}
                onChange={(e) => setNewSlot({ ...newSlot, endTime: e.target.value })}
                className="w-full px-3 py-2 rounded-xl border border-slate-200 text-sm"
              />
            </div>
            <button type="submit" className="px-4 py-2 rounded-xl bg-brand-600 text-white text-sm font-semibold">
              Add Slot
            </button>
          </form>

          <div className="bg-white rounded-2xl border border-slate-200 divide-y divide-slate-100">
            {availability.map((a) => (
              <div key={a.id} className="p-4 flex items-center justify-between text-sm">
                <span>Day {a.dayOfWeek}: {a.startTime} – {a.endTime} UTC</span>
                <button
                  onClick={() => bookingApi.deleteAvailability(a.id).then(loadAll)}
                  className="text-red-600 text-xs font-semibold"
                >
                  Remove
                </button>
              </div>
            ))}
          </div>
        </div>
      )}

      {tab === 'bookings' && (
        <div className="bg-white rounded-2xl border border-slate-200 divide-y divide-slate-100">
          <div className="p-4 font-semibold">Scheduled Bookings</div>
          {bookings.map((b) => (
            <div key={b.id} className="p-4 flex flex-wrap items-center justify-between gap-4">
              <div>
                <p className="font-semibold text-slate-900">{b.subjectName}</p>
                <p className="text-xs text-slate-500">
                  Student: {b.studentId} • {new Date(b.startAt).toLocaleString()}
                </p>
              </div>
              <div className="flex items-center gap-2">
                <span className="px-2.5 py-1 rounded-lg bg-slate-100 text-xs font-semibold">{b.status}</span>
                {b.status === 'CONFIRMED' && (
                  <button
                    onClick={() => handleStartSession(b.id)}
                    className="px-3 py-1.5 rounded-lg bg-brand-600 text-white text-xs font-semibold"
                  >
                    Start Live Session
                  </button>
                )}
              </div>
            </div>
          ))}
        </div>
      )}

      {tab === 'assignments' && (
        <div className="space-y-6">
          <form onSubmit={handleCreateAssignment} className="bg-white p-6 rounded-2xl border border-slate-200 space-y-3 max-w-2xl">
            <h2 className="font-bold text-slate-900">Create Assignment</h2>
            <div className="grid sm:grid-cols-2 gap-3">
              <input
                type="text"
                required
                placeholder="Student UUID"
                value={newAssign.studentId}
                onChange={(e) => setNewAssign({ ...newAssign, studentId: e.target.value })}
                className="px-3 py-2 rounded-xl border border-slate-200 text-sm"
              />
              <input
                type="text"
                required
                placeholder="Subject"
                value={newAssign.subjectName}
                onChange={(e) => setNewAssign({ ...newAssign, subjectName: e.target.value })}
                className="px-3 py-2 rounded-xl border border-slate-200 text-sm"
              />
            </div>
            <input
              type="text"
              required
              placeholder="Assignment Title"
              value={newAssign.title}
              onChange={(e) => setNewAssign({ ...newAssign, title: e.target.value })}
              className="w-full px-3 py-2 rounded-xl border border-slate-200 text-sm"
            />
            <textarea
              rows={2}
              required
              placeholder="Instructions..."
              value={newAssign.description}
              onChange={(e) => setNewAssign({ ...newAssign, description: e.target.value })}
              className="w-full px-3 py-2 rounded-xl border border-slate-200 text-sm"
            />
            <div className="grid sm:grid-cols-2 gap-3">
              <input
                type="datetime-local"
                required
                value={newAssign.dueAt}
                onChange={(e) => setNewAssign({ ...newAssign, dueAt: e.target.value })}
                className="px-3 py-2 rounded-xl border border-slate-200 text-sm"
              />
              <input
                type="number"
                value={newAssign.maxScore}
                onChange={(e) => setNewAssign({ ...newAssign, maxScore: e.target.value })}
                className="px-3 py-2 rounded-xl border border-slate-200 text-sm"
              />
            </div>
            <button type="submit" className="px-4 py-2 rounded-xl bg-brand-600 text-white text-sm font-semibold">
              Publish Assignment
            </button>
          </form>

          <div className="bg-white rounded-2xl border border-slate-200 divide-y divide-slate-100">
            {assignments.map((a) => (
              <div key={a.id} className="p-4 space-y-3 text-sm">
                <div className="flex items-center justify-between">
                  <div>
                    <p className="font-semibold">{a.title}</p>
                    <p className="text-xs text-slate-500">Due {new Date(a.dueAt).toLocaleString()}</p>
                  </div>
                  <div className="flex items-center gap-2">
                    <span className="px-2.5 py-1 rounded-lg bg-slate-100 text-xs font-semibold">{a.status}</span>
                    <button
                      onClick={() => handleLoadSubmissions(a.id)}
                      className="px-3 py-1 rounded-lg border border-slate-200 text-xs font-semibold hover:bg-slate-50"
                    >
                      Submissions
                    </button>
                  </div>
                </div>
                {(submissionsByAssignment[a.id] || []).map((sub) => (
                  <div key={sub.id} className="p-3 rounded-xl bg-slate-50 border border-slate-200 space-y-2">
                    <p className="text-xs text-slate-700">{sub.submissionText}</p>
                    {sub.status === 'GRADED' ? (
                      <p className="text-xs font-semibold text-emerald-700">
                        Graded: {sub.score}/{a.maxScore} — {sub.feedback}
                      </p>
                    ) : (
                      <div className="flex flex-wrap gap-2">
                        <input
                          type="number"
                          placeholder={`Score (max ${a.maxScore})`}
                          value={gradeInputs[sub.id]?.score ?? ''}
                          onChange={(e) =>
                            setGradeInputs((prev) => ({
                              ...prev,
                              [sub.id]: { ...prev[sub.id], score: e.target.value },
                            }))
                          }
                          className="w-32 px-2.5 py-1.5 rounded-lg border border-slate-200 text-xs"
                        />
                        <input
                          type="text"
                          placeholder="Feedback..."
                          value={gradeInputs[sub.id]?.feedback ?? ''}
                          onChange={(e) =>
                            setGradeInputs((prev) => ({
                              ...prev,
                              [sub.id]: { ...prev[sub.id], feedback: e.target.value },
                            }))
                          }
                          className="flex-1 px-2.5 py-1.5 rounded-lg border border-slate-200 text-xs"
                        />
                        <button
                          onClick={() => handleEvaluate(a.id, sub.id)}
                          className="px-3 py-1.5 rounded-lg bg-brand-600 text-white text-xs font-semibold"
                        >
                          Grade
                        </button>
                      </div>
                    )}
                  </div>
                ))}
              </div>
            ))}
          </div>
        </div>
      )}

      {tab === 'earnings' && (
        <div className="bg-white p-6 rounded-2xl border border-slate-200">
          <p className="text-sm text-slate-500">Total Completed Tutor Earnings (after 10% platform fee)</p>
          <p className="text-4xl font-extrabold text-emerald-600 mt-2">${earnings}</p>
        </div>
      )}
    </DashboardLayout>
  );
}

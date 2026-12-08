import { useEffect, useState } from 'react';
import { useNavigate, useParams } from 'react-router-dom';
import { Star, Calendar, Clock } from 'lucide-react';
import Navbar from '../components/Navbar';
import { bookingApi, userApi } from '../services/api';
import { useAuth } from '../context/AuthContext';
import { useToast } from '../context/ToastContext';

const DAYS = ['', 'Mon', 'Tue', 'Wed', 'Thu', 'Fri', 'Sat', 'Sun'];

export default function TutorDetailsPage() {
  const { id } = useParams();
  const { user, primaryRole } = useAuth();
  const { addToast } = useToast();
  const navigate = useNavigate();

  const [tutor, setTutor] = useState(null);
  const [availability, setAvailability] = useState([]);
  const [reviews, setReviews] = useState([]);
  const [subjectName, setSubjectName] = useState('');
  const [startAt, setStartAt] = useState('');
  const [durationMinutes, setDurationMinutes] = useState(60);
  const [notes, setNotes] = useState('');
  const [submitting, setSubmitting] = useState(false);

  useEffect(() => {
    userApi.getTutor(id).then((res) => {
      const t = res.data.data;
      setTutor(t);
      if (t?.subjects?.length) setSubjectName(t.subjects[0].name);
      bookingApi.getTutorAvailability(t.userId).then((a) => setAvailability(a.data.data || [])).catch(() => {});
    });
    userApi.getTutorReviews(id).then((r) => setReviews(r.data.data?.content || [])).catch(() => {});
  }, [id]);

  const handleBook = async (e) => {
    e.preventDefault();
    if (!user) {
      navigate('/login');
      return;
    }
    if (primaryRole !== 'STUDENT') {
      addToast('Only students can book tutoring sessions', 'error');
      return;
    }
    setSubmitting(true);
    try {
      const start = new Date(startAt);
      const end = new Date(start.getTime() + Number(durationMinutes) * 60000);
      await bookingApi.create({
        tutorId: tutor.userId,
        subjectName: subjectName || 'General Tutoring',
        startAt: start.toISOString(),
        endAt: end.toISOString(),
        notes,
      });
      addToast('Booking created! Complete payment in your Student Dashboard.');
      navigate('/student');
    } catch (err) {
      addToast(err.message, 'error');
    } finally {
      setSubmitting(false);
    }
  };

  if (!tutor) {
    return (
      <div className="min-h-screen bg-slate-50">
        <Navbar />
        <div className="p-12 text-center text-slate-500">Loading tutor profile...</div>
      </div>
    );
  }

  return (
    <div className="min-h-screen bg-slate-50">
      <Navbar />
      <div className="max-w-6xl mx-auto px-4 py-10 grid lg:grid-cols-3 gap-8">
        <div className="lg:col-span-2 space-y-6">
          <div className="bg-white p-6 rounded-2xl border border-slate-200">
            <div className="flex flex-wrap items-start justify-between gap-4">
              <div>
                <h1 className="text-2xl font-bold text-slate-900">{tutor.fullName}</h1>
                <p className="text-slate-600 mt-1">{tutor.qualifications || 'Subject Matter Expert'}</p>
                <div className="mt-3 flex items-center gap-4 text-sm text-slate-600">
                  <span className="inline-flex items-center gap-1 font-semibold">
                    <Star className="w-4 h-4 text-amber-400 fill-amber-400" />
                    {tutor.avgRating} ({tutor.totalReviews} reviews)
                  </span>
                  <span className="inline-flex items-center gap-1">
                    <Clock className="w-4 h-4 text-slate-400" />
                    {tutor.yearsOfExperience} years experience
                  </span>
                </div>
              </div>
              <div className="text-right">
                <p className="text-2xl font-extrabold text-brand-600">${tutor.hourlyRate}</p>
                <p className="text-xs text-slate-500">per hour</p>
              </div>
            </div>

            <div className="mt-6">
              <h2 className="font-semibold text-slate-900">About</h2>
              <p className="mt-2 text-sm text-slate-600 leading-relaxed">{tutor.bio || 'No bio provided yet.'}</p>
            </div>

            <div className="mt-6">
              <h2 className="font-semibold text-slate-900">Subjects</h2>
              <div className="mt-2 flex flex-wrap gap-2">
                {(tutor.subjects || []).map((s) => (
                  <span key={s.id} className="px-3 py-1 rounded-lg bg-brand-50 text-brand-700 text-xs font-semibold">
                    {s.name}
                  </span>
                ))}
              </div>
            </div>
          </div>

          <div className="bg-white p-6 rounded-2xl border border-slate-200">
            <h2 className="font-semibold text-slate-900 flex items-center gap-2">
              <Calendar className="w-4 h-4 text-brand-600" /> Weekly Availability (UTC)
            </h2>
            {availability.length === 0 ? (
              <p className="mt-3 text-sm text-slate-500">Flexible schedule — pick any upcoming slot.</p>
            ) : (
              <div className="mt-3 grid sm:grid-cols-2 gap-2">
                {availability.map((slot) => (
                  <div key={slot.id} className="px-3 py-2 rounded-xl bg-slate-50 border border-slate-200 text-sm">
                    <span className="font-semibold text-slate-800">{DAYS[slot.dayOfWeek]}:</span>{' '}
                    {slot.startTime} – {slot.endTime} UTC
                  </div>
                ))}
              </div>
            )}
          </div>

          <div className="bg-white p-6 rounded-2xl border border-slate-200">
            <h2 className="font-semibold text-slate-900">Student Reviews</h2>
            {reviews.length === 0 ? (
              <p className="mt-3 text-sm text-slate-500">No reviews yet.</p>
            ) : (
              <div className="mt-4 space-y-4">
                {reviews.map((r) => (
                  <div key={r.id} className="border-b border-slate-100 pb-3 last:border-none">
                    <div className="flex items-center justify-between text-sm">
                      <span className="font-semibold text-slate-800">{r.studentName}</span>
                      <span className="text-amber-500 font-semibold">★ {r.rating}/5</span>
                    </div>
                    <p className="text-sm text-slate-600 mt-1">{r.comment}</p>
                  </div>
                ))}
              </div>
            )}
          </div>
        </div>

        <div>
          <form onSubmit={handleBook} className="bg-white p-6 rounded-2xl border border-slate-200 shadow-sm sticky top-24 space-y-4">
            <h2 className="text-lg font-bold text-slate-900">Book a Session</h2>
            <div>
              <label className="block text-xs font-semibold text-slate-600 mb-1">Subject</label>
              <input
                type="text"
                required
                value={subjectName}
                onChange={(e) => setSubjectName(e.target.value)}
                placeholder="e.g. Mathematics"
                className="w-full px-3 py-2 rounded-xl border border-slate-200 text-sm"
              />
            </div>
            <div>
              <label className="block text-xs font-semibold text-slate-600 mb-1">Start Date & Time</label>
              <input
                type="datetime-local"
                required
                value={startAt}
                onChange={(e) => setStartAt(e.target.value)}
                className="w-full px-3 py-2 rounded-xl border border-slate-200 text-sm"
              />
            </div>
            <div>
              <label className="block text-xs font-semibold text-slate-600 mb-1">Duration</label>
              <select
                value={durationMinutes}
                onChange={(e) => setDurationMinutes(e.target.value)}
                className="w-full px-3 py-2 rounded-xl border border-slate-200 text-sm"
              >
                <option value={30}>30 minutes</option>
                <option value={60}>60 minutes</option>
                <option value={90}>90 minutes</option>
                <option value={120}>120 minutes</option>
              </select>
            </div>
            <div>
              <label className="block text-xs font-semibold text-slate-600 mb-1">Learning Goals / Notes</label>
              <textarea
                rows={3}
                value={notes}
                onChange={(e) => setNotes(e.target.value)}
                placeholder="Topics you want to cover..."
                className="w-full px-3 py-2 rounded-xl border border-slate-200 text-sm"
              />
            </div>
            <button
              type="submit"
              disabled={submitting}
              className="w-full py-3 rounded-xl bg-brand-600 text-white font-semibold text-sm hover:bg-brand-700 disabled:opacity-50 transition"
            >
              {submitting ? 'Booking...' : 'Request Booking'}
            </button>
          </form>
        </div>
      </div>
    </div>
  );
}

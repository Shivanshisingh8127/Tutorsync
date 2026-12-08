import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { Search, Star, Clock } from 'lucide-react';
import Navbar from '../components/Navbar';
import { userApi } from '../services/api';

export default function BrowseTutorsPage() {
  const [tutors, setTutors] = useState([]);
  const [subjects, setSubjects] = useState([]);
  const [keyword, setKeyword] = useState('');
  const [subject, setSubject] = useState('');
  const [maxRate, setMaxRate] = useState('');
  const [loading, setLoading] = useState(true);

  const loadTutors = async () => {
    setLoading(true);
    try {
      const res = await userApi.searchTutors({
        keyword: keyword || undefined,
        subject: subject || undefined,
        maxRate: maxRate || undefined,
      });
      setTutors(res.data.data?.content || []);
    } catch {
      setTutors([]);
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    userApi.getSubjects().then((r) => setSubjects(r.data.data || [])).catch(() => {});
    loadTutors();
  }, []);

  const handleSearch = (e) => {
    e.preventDefault();
    loadTutors();
  };

  return (
    <div className="min-h-screen bg-slate-50">
      <Navbar />
      <div className="max-w-7xl mx-auto px-4 sm:px-6 py-10">
        <h1 className="text-3xl font-bold text-slate-900">Find Your Ideal Tutor</h1>
        <p className="text-slate-600 mt-1">Filter verified tutors by subject, keyword, and hourly rate.</p>

        <form onSubmit={handleSearch} className="mt-6 bg-white p-4 rounded-2xl border border-slate-200 grid sm:grid-cols-4 gap-3">
          <div className="relative">
            <Search className="w-4 h-4 text-slate-400 absolute left-3 top-3.5" />
            <input
              type="text"
              placeholder="Name or keyword..."
              value={keyword}
              onChange={(e) => setKeyword(e.target.value)}
              className="w-full pl-9 pr-3 py-2.5 rounded-xl border border-slate-200 text-sm focus:outline-none focus:ring-2 focus:ring-brand-500"
            />
          </div>
          <select
            value={subject}
            onChange={(e) => setSubject(e.target.value)}
            className="px-3 py-2.5 rounded-xl border border-slate-200 text-sm focus:outline-none focus:ring-2 focus:ring-brand-500"
          >
            <option value="">All Subjects</option>
            {subjects.map((s) => (
              <option key={s.id} value={s.name}>{s.name}</option>
            ))}
          </select>
          <input
            type="number"
            placeholder="Max hourly rate ($)"
            value={maxRate}
            onChange={(e) => setMaxRate(e.target.value)}
            className="px-3 py-2.5 rounded-xl border border-slate-200 text-sm focus:outline-none focus:ring-2 focus:ring-brand-500"
          />
          <button
            type="submit"
            className="px-4 py-2.5 rounded-xl bg-brand-600 text-white text-sm font-semibold hover:bg-brand-700 transition"
          >
            Search Tutors
          </button>
        </form>

        {loading ? (
          <div className="mt-12 text-center text-slate-500">Loading tutors...</div>
        ) : tutors.length === 0 ? (
          <div className="mt-12 bg-white p-10 rounded-2xl border border-slate-200 text-center text-slate-500">
            No approved tutors matched your filters yet.
          </div>
        ) : (
          <div className="mt-8 grid sm:grid-cols-2 lg:grid-cols-3 gap-6">
            {tutors.map((t) => (
              <div key={t.id} className="bg-white p-6 rounded-2xl border border-slate-200 shadow-sm flex flex-col">
                <div className="flex items-start justify-between gap-2">
                  <div>
                    <h3 className="font-bold text-lg text-slate-900">{t.fullName}</h3>
                    <p className="text-xs text-slate-500">{t.qualifications || 'Verified Tutor'}</p>
                  </div>
                  <span className="px-2.5 py-1 rounded-lg bg-brand-50 text-brand-700 font-bold text-sm">
                    ${t.hourlyRate}/hr
                  </span>
                </div>

                <p className="mt-3 text-sm text-slate-600 line-clamp-3 flex-1">
                  {t.bio || 'Experienced online tutor ready to help you achieve your academic goals.'}
                </p>

                <div className="mt-4 flex flex-wrap gap-1.5">
                  {(t.subjects || []).map((s) => (
                    <span key={s.id} className="px-2 py-0.5 rounded-md bg-slate-100 text-slate-700 text-xs font-medium">
                      {s.name}
                    </span>
                  ))}
                </div>

                <div className="mt-5 pt-4 border-t border-slate-100 flex items-center justify-between text-sm">
                  <div className="flex items-center gap-3 text-slate-600">
                    <span className="inline-flex items-center gap-1 font-medium">
                      <Star className="w-4 h-4 text-amber-400 fill-amber-400" />
                      {t.avgRating || '0.00'} ({t.totalReviews || 0})
                    </span>
                    <span className="inline-flex items-center gap-1">
                      <Clock className="w-4 h-4 text-slate-400" />
                      {t.yearsOfExperience} yrs
                    </span>
                  </div>
                  <Link
                    to={`/tutors/${t.id}`}
                    className="font-semibold text-brand-600 hover:text-brand-700"
                  >
                    View Profile →
                  </Link>
                </div>
              </div>
            ))}
          </div>
        )}
      </div>
    </div>
  );
}

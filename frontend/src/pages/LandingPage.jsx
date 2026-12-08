import { Link } from 'react-router-dom';
import { Video, Calendar, Award, ShieldCheck, ArrowRight } from 'lucide-react';
import Navbar from '../components/Navbar';

export default function LandingPage() {
  const features = [
    {
      icon: Calendar,
      title: 'Smart Conflict-Free Scheduling',
      desc: 'Book verified tutors in real time with automatic UTC timezone alignment and overlap protection.',
    },
    {
      icon: Video,
      title: 'Live WebRTC Classrooms',
      desc: 'HD video, real-time WebSocket chat, and cloud session recordings stored securely on AWS S3.',
    },
    {
      icon: Award,
      title: 'Assignments & Progress',
      desc: 'Tutors assign practice work, students submit before deadlines, and receive graded feedback.',
    },
    {
      icon: ShieldCheck,
      title: 'Verified Tutors & Secure Pay',
      desc: 'Every tutor is admin-vetted, and payments are protected with idempotency controls.',
    },
  ];

  return (
    <div className="min-h-screen flex flex-col bg-slate-50">
      <Navbar />

      <main className="flex-1">
        <section className="bg-gradient-to-br from-brand-900 via-brand-700 to-indigo-600 text-white py-20 px-4">
          <div className="max-w-5xl mx-auto text-center">
            <span className="inline-block px-3 py-1 rounded-full bg-white/15 text-xs font-semibold tracking-wider uppercase mb-5">
              Personalized 1-on-1 Online Learning
            </span>
            <h1 className="text-4xl sm:text-6xl font-extrabold tracking-tight leading-tight">
              Master Any Subject with Top Vetted Tutors
            </h1>
            <p className="mt-6 text-lg text-indigo-100 max-w-2xl mx-auto">
              TutorSync connects ambitious students with subject-matter experts for live interactive sessions,
              structured assignments, and measurable academic growth.
            </p>
            <div className="mt-10 flex flex-wrap justify-center gap-4">
              <Link
                to="/tutors"
                className="inline-flex items-center gap-2 px-6 py-3.5 rounded-xl bg-white text-brand-700 font-semibold shadow-lg hover:bg-indigo-50 transition"
              >
                Find a Tutor <ArrowRight className="w-4 h-4" />
              </Link>
              <Link
                to="/register/tutor"
                className="inline-flex items-center gap-2 px-6 py-3.5 rounded-xl bg-brand-600/40 border border-white/30 text-white font-semibold hover:bg-white/10 transition"
              >
                Become a Tutor
              </Link>
            </div>
          </div>
        </section>

        <section className="max-w-7xl mx-auto px-4 sm:px-6 py-20">
          <h2 className="text-3xl font-bold text-center text-slate-900">Everything You Need to Teach & Learn</h2>
          <p className="text-center text-slate-600 mt-2 max-w-xl mx-auto">
            Built with an enterprise microservices architecture for reliability, security, and low-latency live sessions.
          </p>

          <div className="mt-12 grid sm:grid-cols-2 lg:grid-cols-4 gap-6">
            {features.map((f) => {
              const Icon = f.icon;
              return (
                <div key={f.title} className="bg-white p-6 rounded-2xl border border-slate-200 shadow-sm">
                  <div className="w-11 h-11 rounded-xl bg-brand-50 text-brand-600 flex items-center justify-center mb-4">
                    <Icon className="w-6 h-6" />
                  </div>
                  <h3 className="font-semibold text-slate-900">{f.title}</h3>
                  <p className="text-sm text-slate-600 mt-2 leading-relaxed">{f.desc}</p>
                </div>
              );
            })}
          </div>
        </section>
      </main>

      <footer className="bg-white border-t border-slate-200 py-8 text-center text-sm text-slate-500">
        © {new Date().getFullYear()} TutorSync Online Tutoring Platform. Built with Spring Boot & React.
      </footer>
    </div>
  );
}

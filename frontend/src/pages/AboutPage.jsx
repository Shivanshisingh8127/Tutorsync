import Navbar from '../components/Navbar';

export default function AboutPage() {
  return (
    <div className="min-h-screen bg-slate-50">
      <Navbar />
      <div className="max-w-4xl mx-auto px-4 py-16">
        <h1 className="text-3xl font-bold text-slate-900">About TutorSync</h1>
        <p className="mt-4 text-slate-600 leading-relaxed">
          TutorSync is an online tutoring platform engineered to make personalized 1-on-1 education accessible,
          structured, and measurable. Students can discover approved tutors across STEM, Technology, and Humanities,
          schedule conflict-free sessions, join live WebRTC classrooms with real-time chat, and track assignment grades.
        </p>
        <div className="mt-8 grid sm:grid-cols-3 gap-6">
          <div className="bg-white p-6 rounded-2xl border border-slate-200">
            <h3 className="font-semibold text-slate-900">For Students</h3>
            <p className="text-sm text-slate-600 mt-2">
              Search vetted tutors by rate and rating, pay securely, and review session recordings anytime.
            </p>
          </div>
          <div className="bg-white p-6 rounded-2xl border border-slate-200">
            <h3 className="font-semibold text-slate-900">For Tutors</h3>
            <p className="text-sm text-slate-600 mt-2">
              Set your own hourly rate, weekly availability, assign homework, and monitor your earnings.
            </p>
          </div>
          <div className="bg-white p-6 rounded-2xl border border-slate-200">
            <h3 className="font-semibold text-slate-900">Platform Trust</h3>
            <p className="text-sm text-slate-600 mt-2">
              Admin-reviewed tutor onboarding, idempotent payments, and role-based access control.
            </p>
          </div>
        </div>
      </div>
    </div>
  );
}

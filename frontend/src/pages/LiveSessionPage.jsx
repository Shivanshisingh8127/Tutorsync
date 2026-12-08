import { useEffect, useRef, useState } from 'react';
import { useParams, useNavigate } from 'react-router-dom';
import { Video, VideoOff, Mic, MicOff, PhoneOff, Send, Upload } from 'lucide-react';
import { sessionApi } from '../services/api';
import { useAuth } from '../context/AuthContext';
import { useToast } from '../context/ToastContext';

export default function LiveSessionPage() {
  const { id } = useParams();
  const { user, primaryRole } = useAuth();
  const { addToast } = useToast();
  const navigate = useNavigate();

  const [session, setSession] = useState(null);
  const [camOn, setCamOn] = useState(true);
  const [micOn, setMicOn] = useState(true);
  const [messages, setMessages] = useState([]);
  const [chatInput, setChatInput] = useState('');
  const localVideoRef = useRef(null);
  const streamRef = useRef(null);

  useEffect(() => {
    sessionApi.getById(id).then((res) => setSession(res.data.data)).catch((err) => {
      addToast(err.message, 'error');
      navigate(-1);
    });

    navigator.mediaDevices?.getUserMedia({ video: true, audio: true })
      .then((stream) => {
        streamRef.current = stream;
        if (localVideoRef.current) {
          localVideoRef.current.srcObject = stream;
        }
      })
      .catch(() => {});

    return () => {
      streamRef.current?.getTracks().forEach((t) => t.stop());
    };
  }, [id]);

  const toggleCam = () => {
    streamRef.current?.getVideoTracks().forEach((t) => (t.enabled = !camOn));
    setCamOn(!camOn);
  };

  const toggleMic = () => {
    streamRef.current?.getAudioTracks().forEach((t) => (t.enabled = !micOn));
    setMicOn(!micOn);
  };

  const handleEndSession = async () => {
    try {
      if (primaryRole === 'TUTOR') {
        await sessionApi.end(id);
        addToast('Session ended');
      }
      navigate(primaryRole === 'TUTOR' ? '/tutor' : '/student');
    } catch (err) {
      addToast(err.message, 'error');
    }
  };

  const sendMessage = (e) => {
    e.preventDefault();
    if (!chatInput.trim()) return;
    setMessages((prev) => [
      ...prev,
      { sender: user?.fullName || 'You', text: chatInput, time: new Date().toLocaleTimeString() },
    ]);
    setChatInput('');
  };

  const handleRecordingUpload = async (e) => {
    const file = e.target.files?.[0];
    if (!file) return;
    try {
      await sessionApi.uploadRecording(id, file);
      addToast('Recording uploaded to storage!');
    } catch (err) {
      addToast(err.message, 'error');
    }
  };

  return (
    <div className="min-h-screen bg-slate-950 text-white flex flex-col">
      <header className="h-14 px-6 border-b border-slate-800 flex items-center justify-between">
        <div>
          <span className="font-bold text-brand-400">TutorSync Live</span>
          {session && <span className="ml-3 text-xs text-slate-400">Room: {session.roomCode} ({session.status})</span>}
        </div>
        <label className="inline-flex items-center gap-2 px-3 py-1.5 rounded-lg bg-slate-800 hover:bg-slate-700 text-xs cursor-pointer">
          <Upload className="w-3.5 h-3.5" /> Upload Recording
          <input type="file" accept="video/*" className="hidden" onChange={handleRecordingUpload} />
        </label>
      </header>

      <div className="flex-1 grid lg:grid-cols-4 gap-4 p-4">
        <div className="lg:col-span-3 bg-slate-900 rounded-2xl border border-slate-800 flex flex-col justify-between p-4">
          <div className="flex-1 flex items-center justify-center">
            <video ref={localVideoRef} autoPlay muted playsInline className="max-h-[65vh] rounded-xl bg-black w-full object-cover" />
          </div>
          <div className="mt-4 flex justify-center gap-4">
            <button onClick={toggleMic} className="p-3 rounded-full bg-slate-800 hover:bg-slate-700">
              {micOn ? <Mic className="w-5 h-5" /> : <MicOff className="w-5 h-5 text-red-400" />}
            </button>
            <button onClick={toggleCam} className="p-3 rounded-full bg-slate-800 hover:bg-slate-700">
              {camOn ? <Video className="w-5 h-5" /> : <VideoOff className="w-5 h-5 text-red-400" />}
            </button>
            <button onClick={handleEndSession} className="px-5 py-3 rounded-full bg-red-600 hover:bg-red-700 flex items-center gap-2 text-sm font-semibold">
              <PhoneOff className="w-4 h-4" /> {primaryRole === 'TUTOR' ? 'End Session' : 'Leave'}
            </button>
          </div>
        </div>

        <div className="bg-slate-900 rounded-2xl border border-slate-800 flex flex-col">
          <div className="p-3 border-b border-slate-800 font-semibold text-sm">Live Chat</div>
          <div className="flex-1 p-3 space-y-2 overflow-y-auto text-sm">
            {messages.map((m, idx) => (
              <div key={idx} className="bg-slate-800/70 p-2.5 rounded-xl">
                <span className="font-semibold text-brand-400 text-xs">{m.sender}</span>
                <p className="text-slate-200 mt-0.5">{m.text}</p>
              </div>
            ))}
          </div>
          <form onSubmit={sendMessage} className="p-3 border-t border-slate-800 flex gap-2">
            <input
              type="text"
              value={chatInput}
              onChange={(e) => setChatInput(e.target.value)}
              placeholder="Send a message..."
              className="flex-1 px-3 py-2 rounded-xl bg-slate-800 text-sm outline-none"
            />
            <button type="submit" className="p-2 rounded-xl bg-brand-600 hover:bg-brand-700">
              <Send className="w-4 h-4" />
            </button>
          </form>
        </div>
      </div>
    </div>
  );
}

import React, { useEffect, useState } from 'react';
import { useParams, Link } from 'react-router-dom';
import { 
  ArrowLeft, 
  Send, 
  Paperclip, 
  Image as ImageIcon, 
  Loader2, 
  Shield, 
  User, 
  AlertCircle 
} from 'lucide-react';
import Button from '../../components/common/Button';
import Badge from '../../components/common/Badge';
import Modal from '../../components/common/Modal';
import { studentApi } from '../../services/api/student';
import { getAttachmentUrl } from '../../services/api/client';

export default function StudentComplaintDetailPage() {
  const { id } = useParams();
  const [complaint, setComplaint] = useState(null);
  const [replies, setReplies] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  // Reply state
  const [replyText, setReplyText] = useState('');
  const [replyAttachment, setReplyAttachment] = useState('');
  const [actionLoading, setActionLoading] = useState(false);
  const [uploading, setUploading] = useState(false);

  // Attachment image viewer modal
  const [previewImage, setPreviewImage] = useState(null);

  const fetchDetails = async () => {
    setLoading(true);
    setError('');
    try {
      const data = await studentApi.getComplaintDetails(id);
      setComplaint(data?.complaint || data);
      setReplies(data?.replies || []);
    } catch (err) {
      setError(err.message || 'Failed to load support ticket.');
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    fetchDetails();
  }, [id]);

  const handleFileUpload = async (e) => {
    const file = e.target.files?.[0];
    if (!file) return;
    setUploading(true);
    try {
      const res = await studentApi.uploadAttachment(file);
      const filename = res?.filename || res?.file || res?.url;
      if (filename) setReplyAttachment(filename);
    } catch (err) {
      alert(err.message || 'Failed to upload screenshot.');
    } finally {
      setUploading(false);
      e.target.value = '';
    }
  };

  const handleSendReply = async (e) => {
    e.preventDefault();
    if (!replyText.trim()) return;
    setActionLoading(true);
    try {
      await studentApi.replyComplaint({
        complaintId: id,
        message: replyText.trim(),
        attachment_url: replyAttachment,
      });
      setReplyText('');
      setReplyAttachment('');
      fetchDetails();
    } catch (err) {
      alert(err.message || 'Failed to dispatch reply.');
    } finally {
      setActionLoading(false);
    }
  };

  const parseAttachments = (rawUrl) => {
    if (!rawUrl) return [];
    if (Array.isArray(rawUrl)) return rawUrl;
    return rawUrl.split(',').map((s) => s.trim()).filter(Boolean);
  };

  if (loading) {
    return (
      <div className="py-24 flex flex-col items-center justify-center space-y-2">
        <Loader2 className="w-8 h-8 text-brand-600 animate-spin" />
        <p className="text-xs text-slate-500">Loading conversation thread...</p>
      </div>
    );
  }

  if (error || !complaint) {
    return (
      <div className="p-8 text-center space-y-4">
        <p className="text-rose-600 text-sm font-semibold">{error || 'Ticket not found.'}</p>
        <Link to="/student/complaints">
          <Button size="sm" variant="outline">Back to Support</Button>
        </Link>
      </div>
    );
  }

  const initialAttachments = parseAttachments(complaint.attachment_url);
  const isResolvedOrClosed = complaint.status === 'RESOLVED' || complaint.status === 'CLOSED';

  return (
    <div className="max-w-4xl mx-auto space-y-6">
      {/* Image Preview Modal */}
      <Modal
        isOpen={!!previewImage}
        onClose={() => setPreviewImage(null)}
        title="Screenshot Attachment"
        maxWidth="max-w-3xl"
      >
        {previewImage && (
          <div className="flex flex-col items-center gap-3">
            <img
              src={getAttachmentUrl(previewImage)}
              alt="Screenshot attachment"
              className="max-h-[70vh] rounded-lg object-contain bg-slate-900 border border-slate-700"
            />
          </div>
        )}
      </Modal>

      {/* Top Header */}
      <div>
        <Link
          to="/student/complaints"
          className="inline-flex items-center gap-1.5 text-xs text-slate-500 hover:text-slate-800 font-semibold mb-2"
        >
          <ArrowLeft className="w-4 h-4" /> Back to Support Tickets
        </Link>

        <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-4">
          <div>
            <div className="flex items-center gap-2">
              <span className="text-xs font-bold text-slate-400">Ticket #{complaint.id}</span>
              <Badge variant="blue" size="sm">{complaint.category || 'General'}</Badge>
              <Badge
                variant={
                  complaint.status === 'RESOLVED'
                    ? 'green'
                    : complaint.status === 'IN_PROGRESS'
                    ? 'amber'
                    : 'blue'
                }
                dot
                size="sm"
              >
                {complaint.status || 'OPEN'}
              </Badge>
            </div>
            <h1 className="text-2xl font-bold text-slate-900 mt-1">{complaint.subject}</h1>
          </div>
        </div>
      </div>

      {/* Original Ticket Box */}
      <div className="bg-white rounded-xl border border-slate-200/90 shadow-sm p-6 space-y-4">
        <div className="flex items-center justify-between border-b border-slate-100 pb-3 text-xs">
          <span className="font-semibold text-slate-700">Your Initial Submission</span>
          <span className="text-slate-400 text-[11px]">{complaint.created_at}</span>
        </div>

        <p className="text-xs text-slate-700 whitespace-pre-wrap leading-relaxed">
          {complaint.description}
        </p>

        {initialAttachments.length > 0 && (
          <div className="pt-3 border-t border-slate-100 space-y-2">
            <p className="text-[11px] font-bold uppercase tracking-wider text-slate-500">
              Attached Screenshots ({initialAttachments.length})
            </p>
            <div className="flex flex-wrap gap-2">
              {initialAttachments.map((file, i) => (
                <button
                  key={i}
                  type="button"
                  onClick={() => setPreviewImage(file)}
                  className="flex items-center gap-1.5 p-2 rounded-lg border border-slate-200 hover:border-brand-500 bg-slate-50 text-xs transition-colors group"
                >
                  <ImageIcon className="w-4 h-4 text-brand-600" />
                  <span className="font-medium text-slate-700 group-hover:text-brand-600 truncate max-w-[140px]">
                    {file}
                  </span>
                </button>
              ))}
            </div>
          </div>
        )}
      </div>

      {/* Conversation Thread */}
      <div className="space-y-4">
        <h3 className="text-sm font-bold text-slate-900 uppercase tracking-wider">Conversation Thread</h3>

        {replies.length === 0 ? (
          <div className="p-4 bg-slate-50 rounded-xl text-xs text-slate-500 text-center">
            Awaiting administrator review. You will receive an alert once staff responds.
          </div>
        ) : (
          replies.map((reply) => {
            const isAdmin = reply.user_role === 'ADMIN' || reply.is_admin === true || reply.is_admin === 1;
            const replyAttachments = parseAttachments(reply.attachment_url);
            return (
              <div
                key={reply.id}
                className={`p-4 rounded-xl border text-xs space-y-2 ${
                  isAdmin
                    ? 'bg-indigo-50/60 border-indigo-200 text-slate-800'
                    : 'bg-white border-slate-200 text-slate-800'
                }`}
              >
                <div className="flex items-center justify-between font-semibold">
                  <div className="flex items-center gap-2">
                    {isAdmin ? (
                      <Shield className="w-3.5 h-3.5 text-indigo-600" />
                    ) : (
                      <User className="w-3.5 h-3.5 text-slate-500" />
                    )}
                    <span>{isAdmin ? 'Instructor / Administrator' : 'You'}</span>
                  </div>
                  <span className="text-[10px] text-slate-400 font-normal">{reply.created_at}</span>
                </div>

                <p className="whitespace-pre-wrap leading-relaxed">{reply.message}</p>

                {replyAttachments.length > 0 && (
                  <div className="pt-2 flex flex-wrap gap-2">
                    {replyAttachments.map((f, i) => (
                      <button
                        key={i}
                        type="button"
                        onClick={() => setPreviewImage(f)}
                        className="text-[10px] text-brand-600 bg-white border border-slate-200 px-2 py-1 rounded hover:underline"
                      >
                        Preview Attachment
                      </button>
                    ))}
                  </div>
                )}
              </div>
            );
          })
        )}
      </div>

      {/* Reply Composer */}
      <div className="bg-white rounded-xl border border-slate-200 p-5 space-y-4 shadow-sm">
        <h4 className="text-xs font-bold uppercase tracking-wider text-slate-700">Send Follow-Up Reply</h4>

        {isResolvedOrClosed ? (
          <div className="p-3 bg-emerald-50 rounded-lg border border-emerald-200 text-xs text-emerald-800 flex items-center gap-2">
            <CheckCircle2 className="w-4 h-4 shrink-0 text-emerald-600" />
            <span>This inquiry has been resolved by faculty. If you have an unrelated question, please open a new ticket.</span>
          </div>
        ) : (
          <form onSubmit={handleSendReply} className="space-y-3">
            <textarea
              rows={3}
              required
              placeholder="Type your message to the instructor..."
              value={replyText}
              onChange={(e) => setReplyText(e.target.value)}
              className="w-full text-xs p-3 rounded-lg border border-slate-300 focus:outline-none focus:ring-2 focus:ring-brand-500"
            />

            <div className="flex items-center justify-between">
              <div className="flex items-center gap-2">
                <input
                  type="file"
                  id="reply-file"
                  accept="image/*"
                  onChange={handleFileUpload}
                  className="hidden"
                />
                <label
                  htmlFor="reply-file"
                  className="inline-flex items-center gap-1.5 px-2.5 py-1.5 rounded-lg border border-slate-300 text-xs font-semibold cursor-pointer hover:bg-slate-50 text-slate-600"
                >
                  <Paperclip className="w-3.5 h-3.5" />
                  <span>{uploading ? 'Uploading...' : 'Attach Image'}</span>
                </label>
                {replyAttachment && (
                  <span className="text-[11px] text-brand-600 truncate max-w-[150px]">
                    {replyAttachment}
                  </span>
                )}
              </div>

              <Button
                type="submit"
                variant="primary"
                size="sm"
                icon={Send}
                loading={actionLoading}
              >
                Send Reply
              </Button>
            </div>
          </form>
        )}
      </div>
    </div>
  );
}

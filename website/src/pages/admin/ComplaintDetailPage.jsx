import React, { useEffect, useState } from 'react';
import { useParams, Link } from 'react-router-dom';
import { 
  ArrowLeft, 
  LifeBuoy, 
  Send, 
  Paperclip, 
  Image as ImageIcon, 
  CheckCircle2, 
  AlertCircle, 
  Loader2, 
  Clock, 
  User, 
  Shield 
} from 'lucide-react';
import Button from '../../components/common/Button';
import Badge from '../../components/common/Badge';
import Modal from '../../components/common/Modal';
import { adminApi } from '../../services/api/admin';
import { getAttachmentUrl } from '../../services/api/client';

export default function ComplaintDetailPage() {
  const { id } = useParams();
  const [complaint, setComplaint] = useState(null);
  const [replies, setReplies] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  // Reply state
  const [replyText, setReplyText] = useState('');
  const [actionLoading, setActionLoading] = useState(false);
  const [statusUpdating, setStatusUpdating] = useState(false);

  // Attachment image viewer modal
  const [previewImage, setPreviewImage] = useState(null);

  const fetchDetails = async () => {
    setLoading(true);
    setError('');
    try {
      const data = await adminApi.getComplaintDetails(id);
      setComplaint(data?.complaint || data);
      setReplies(data?.replies || []);
    } catch (err) {
      setError(err.message || 'Failed to load support ticket details.');
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    fetchDetails();
  }, [id]);

  const handleStatusChange = async (newStatus) => {
    setStatusUpdating(true);
    try {
      await adminApi.updateComplaintStatus({ complaintId: id, status: newStatus });
      setComplaint({ ...complaint, status: newStatus });
    } catch (err) {
      alert(err.message || 'Failed to update status.');
    } finally {
      setStatusUpdating(false);
    }
  };

  const handleSendReply = async (e) => {
    e.preventDefault();
    if (!replyText.trim()) return;
    setActionLoading(true);
    try {
      await adminApi.replyComplaint({
        complaintId: id,
        message: replyText.trim(),
        attachments: [],
      });
      setReplyText('');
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
        <p className="text-xs text-slate-500">Loading ticket thread...</p>
      </div>
    );
  }

  if (error || !complaint) {
    return (
      <div className="p-8 text-center space-y-4">
        <p className="text-rose-600 text-sm font-semibold">{error || 'Ticket not found.'}</p>
        <Link to="/admin/complaints">
          <Button size="sm" variant="outline">Back to Inbox</Button>
        </Link>
      </div>
    );
  }

  const initialAttachments = parseAttachments(complaint.attachment_url);
  const isReadOnly = complaint.status === 'CLOSED';

  return (
    <div className="max-w-4xl mx-auto space-y-6">
      {/* Image Preview Modal */}
      <Modal
        isOpen={!!previewImage}
        onClose={() => setPreviewImage(null)}
        title="Attachment Inspection"
        maxWidth="max-w-3xl"
      >
        {previewImage && (
          <div className="flex flex-col items-center gap-4">
            <img
              src={getAttachmentUrl(previewImage)}
              alt="Attachment"
              className="max-h-[70vh] rounded-lg object-contain bg-slate-900 border border-slate-700"
            />
            <a
              href={getAttachmentUrl(previewImage)}
              target="_blank"
              rel="noopener noreferrer"
              className="text-xs text-brand-600 font-semibold hover:underline"
            >
              Open raw file in new tab
            </a>
          </div>
        )}
      </Modal>

      {/* Top Header */}
      <div>
        <Link
          to="/admin/complaints"
          className="inline-flex items-center gap-1.5 text-xs text-slate-500 hover:text-slate-800 font-semibold mb-2"
        >
          <ArrowLeft className="w-4 h-4" /> Back to Complaints Inbox
        </Link>

        <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-4">
          <div>
            <div className="flex items-center gap-2">
              <span className="text-xs font-bold text-slate-400">Ticket #{complaint.id}</span>
              <Badge variant="blue" size="sm">{complaint.category || 'General'}</Badge>
              <Badge variant={complaint.priority === 'HIGH' ? 'red' : 'slate'} size="sm">
                {complaint.priority || 'NORMAL'} Priority
              </Badge>
            </div>
            <h1 className="text-2xl font-bold text-slate-900 mt-1">
              {complaint.title || complaint.subject || complaint.complaint_code || `Ticket #${complaint.id}`}
            </h1>
          </div>

          <div className="flex items-center gap-3">
            <label className="text-xs font-semibold text-slate-500">Status:</label>
            <select
              value={complaint.status}
              disabled={statusUpdating}
              onChange={(e) => handleStatusChange(e.target.value)}
              className="text-xs font-bold bg-white border border-slate-300 rounded-lg px-3 py-2 text-slate-800 focus:outline-none focus:ring-2 focus:ring-brand-500"
            >
              <option value="OPEN">OPEN</option>
              <option value="IN_PROGRESS">IN_PROGRESS</option>
              <option value="RESOLVED">RESOLVED</option>
              <option value="CLOSED">CLOSED</option>
            </select>
          </div>
        </div>
      </div>

      {/* Ticket Details Box */}
      <div className="bg-white rounded-xl border border-slate-200/90 shadow-sm p-6 space-y-4">
        <div className="flex items-center justify-between border-b border-slate-100 pb-3 text-xs">
          <div className="flex items-center gap-2">
            <div className="w-7 h-7 rounded-full bg-brand-50 text-brand-700 font-bold flex items-center justify-center text-xs">
              {(complaint.student_first_name?.[0] || complaint.student_name?.[0] || 'S').toUpperCase()}
            </div>
            <div>
              <p className="font-semibold text-slate-800">
                {complaint.student_first_name ? `${complaint.student_first_name} ${complaint.student_last_name || ''}` : (complaint.student_name || complaint.user_name || `Student #${complaint.user_id || complaint.id}`)}
              </p>
              <p className="text-[10px] text-slate-400">{complaint.student_email || complaint.email}</p>
            </div>
          </div>
          <span className="text-slate-400 text-[11px]">{complaint.created_at}</span>
        </div>

        <p className="text-xs text-slate-700 whitespace-pre-wrap leading-relaxed">
          {complaint.description}
        </p>

        {/* Attachments */}
        {initialAttachments.length > 0 && (
          <div className="pt-3 border-t border-slate-100 space-y-2">
            <p className="text-[11px] font-bold uppercase tracking-wider text-slate-500">
              Attached Screenshots ({initialAttachments.length})
            </p>
            <div className="flex flex-wrap gap-3">
              {initialAttachments.map((file, i) => (
                <button
                  key={i}
                  type="button"
                  onClick={() => setPreviewImage(file)}
                  className="flex items-center gap-2 p-2 rounded-lg border border-slate-200 hover:border-brand-500 bg-slate-50 text-xs transition-colors group"
                >
                  <ImageIcon className="w-4 h-4 text-brand-600" />
                  <span className="font-medium text-slate-700 group-hover:text-brand-600 truncate max-w-[150px]">
                    {file}
                  </span>
                </button>
              ))}
            </div>
          </div>
        )}
      </div>

      {/* Thread Messages */}
      <div className="space-y-4">
        <h3 className="text-sm font-bold text-slate-900 uppercase tracking-wider">Conversation History</h3>

        {replies.length === 0 ? (
          <div className="p-4 bg-slate-50 rounded-xl text-xs text-slate-500 text-center">
            No replies recorded yet. Submit your response below.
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
                    ? 'bg-indigo-50/50 border-indigo-200 text-slate-800 ml-6'
                    : 'bg-white border-slate-200 text-slate-800 mr-6'
                }`}
              >
                <div className="flex items-center justify-between font-semibold">
                  <div className="flex items-center gap-2">
                    {isAdmin ? (
                      <Shield className="w-3.5 h-3.5 text-indigo-600" />
                    ) : (
                      <User className="w-3.5 h-3.5 text-slate-500" />
                    )}
                    <span>{isAdmin ? 'Administrator' : reply.user_name || 'Student'}</span>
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
                        Preview {f}
                      </button>
                    ))}
                  </div>
                )}
              </div>
            );
          })
        )}
      </div>

      {/* Reply Box */}
      <div className="bg-white rounded-xl border border-slate-200 p-5 space-y-4 shadow-sm">
        <h4 className="text-xs font-bold uppercase tracking-wider text-slate-700">Compose Administrator Reply</h4>

        {isReadOnly ? (
          <p className="text-xs text-slate-400 italic">
            This ticket is CLOSED. Change status to OPEN or IN_PROGRESS to send additional replies.
          </p>
        ) : (
          <form onSubmit={handleSendReply} className="space-y-3">
            <textarea
              rows={3}
              required
              placeholder="Type your official response to the student..."
              value={replyText}
              onChange={(e) => setReplyText(e.target.value)}
              className="w-full text-xs p-3 rounded-lg border border-slate-300 focus:outline-none focus:ring-2 focus:ring-brand-500"
            />

            <div className="flex justify-end">
              <Button
                type="submit"
                variant="primary"
                size="sm"
                icon={Send}
                loading={actionLoading}
              >
                Dispatch Reply to Student
              </Button>
            </div>
          </form>
        )}
      </div>
    </div>
  );
}

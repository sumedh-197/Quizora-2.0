import React, { useEffect, useState } from 'react';
import { useParams, Link } from 'react-router-dom';
import { ArrowLeft, Send, Loader2, AlertCircle } from 'lucide-react';
import Card from '../../components/common/Card';
import Button from '../../components/common/Button';
import Badge from '../../components/common/Badge';
import Select from '../../components/common/Select';
import { adminApi } from '../../services/api/admin';
import { getAttachmentUrl } from '../../services/api/client';
import { formatDateTime } from '../../utils/formatters';

export default function ComplaintDetailPage() {
  const { id } = useParams();
  const [complaint, setComplaint] = useState(null);
  const [messages, setMessages] = useState([]);
  const [reply, setReply] = useState('');
  const [loading, setLoading] = useState(true);
  const [sending, setSending] = useState(false);
  const [error, setError] = useState('');

  const loadDetails = async () => {
    setLoading(true);
    try {
      const res = await adminApi.getComplaintDetails(id);
      setComplaint(res?.complaint || null);
      setMessages(res?.messages || []);
    } catch (err) {
      setError(err?.message || 'Failed to load ticket details.');
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadDetails();
  }, [id]);

  const handleReply = async (e) => {
    e.preventDefault();
    if (!reply.trim()) return;
    setSending(true);
    try {
      await adminApi.replyComplaint({ complaintId: Number(id), message: reply.trim() });
      setReply('');
      loadDetails();
    } catch (err) {
      setError(err?.message || 'Failed to send reply.');
    } finally {
      setSending(false);
    }
  };

  const handleStatusChange = async (nextStatus) => {
    try {
      await adminApi.updateComplaintStatus({ complaintId: Number(id), status: nextStatus });
      loadDetails();
    } catch (err) {
      setError(err?.message || 'Failed to update status.');
    }
  };

  if (loading) {
    return (
      <div className="flex justify-center py-20"><Loader2 className="w-7 h-7 animate-spin text-brand-600" /></div>
    );
  }

  return (
    <div className="space-y-6">
      <div className="flex flex-wrap items-center justify-between gap-4">
        <div className="flex items-center gap-3">
          <Link to="/admin/complaints">
            <Button variant="outline" size="sm" icon={ArrowLeft}>Inbox</Button>
          </Link>
          <div>
            <h1 className="text-xl font-black text-slate-900">{complaint?.title || `Ticket #${id}`}</h1>
            <p className="text-xs text-slate-500">
              {complaint?.complaint_code || `#${id}`} • Submitted by {complaint?.student_name || complaint?.email}
            </p>
          </div>
        </div>
        {complaint && (
          <div className="w-48">
            <Select
              value={complaint.status}
              onChange={(e) => handleStatusChange(e.target.value)}
              options={[
                { value: 'OPEN', label: 'OPEN' },
                { value: 'IN_PROGRESS', label: 'IN_PROGRESS' },
                { value: 'RESOLVED', label: 'RESOLVED' },
                { value: 'CLOSED', label: 'CLOSED' },
              ]}
            />
          </div>
        )}
      </div>

      {error && (
        <div className="p-3 rounded-xl bg-rose-50 border border-rose-200 text-rose-700 text-xs flex items-center gap-2">
          <AlertCircle className="w-4 h-4 shrink-0" />
          <span>{error}</span>
        </div>
      )}

      {complaint && (
        <Card>
          <div className="space-y-3">
            <div className="flex items-center gap-2">
              <Badge variant="primary">{complaint.category || 'GENERAL'}</Badge>
              <Badge variant={complaint.status === 'RESOLVED' ? 'success' : 'warning'}>{complaint.status}</Badge>
            </div>
            <p className="text-sm text-slate-700 whitespace-pre-wrap">{complaint.description}</p>
            {complaint.attachment_url && (
              <div className="pt-2">
                <a
                  href={getAttachmentUrl(complaint.attachment_url.split(',')[0])}
                  target="_blank"
                  rel="noreferrer"
                  className="text-xs font-semibold text-brand-600 hover:underline"
                >
                  View Attached Screenshot
                </a>
              </div>
            )}
          </div>
        </Card>
      )}

      <Card title="Conversation Thread">
        <div className="space-y-3 mb-6">
          {messages.length === 0 ? (
            <p className="text-xs text-slate-500">No replies yet.</p>
          ) : (
            messages.map((m, idx) => (
              <div
                key={m.id || idx}
                className={`p-3.5 rounded-xl border text-sm ${
                  m.sender_role === 'ADMIN' ? 'bg-brand-50/60 border-brand-200 ml-6' : 'bg-slate-50 border-slate-200 mr-6'
                }`}
              >
                <div className="flex items-center justify-between text-xs text-slate-500 mb-1">
                  <span className="font-bold text-slate-800">{m.sender_name || m.sender_role}</span>
                  <span>{formatDateTime(m.created_at)}</span>
                </div>
                <p className="text-slate-800 whitespace-pre-wrap">{m.message}</p>
              </div>
            ))
          )}
        </div>

        <form onSubmit={handleReply} className="space-y-3 pt-4 border-t border-slate-100">
          <textarea
            rows={3}
            required
            value={reply}
            onChange={(e) => setReply(e.target.value)}
            placeholder="Write an administrator response..."
            className="w-full rounded-xl border border-slate-200 px-3.5 py-2.5 text-sm focus:outline-none focus:ring-2 focus:ring-brand-500/20 focus:border-brand-500"
          />
          <Button type="submit" variant="primary" icon={Send} loading={sending}>
            Send Reply
          </Button>
        </form>
      </Card>
    </div>
  );
}

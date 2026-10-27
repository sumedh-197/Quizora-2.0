import React, { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { 
  LifeBuoy, 
  Plus, 
  Paperclip, 
  RefreshCw, 
  Loader2, 
  Image as ImageIcon, 
  CheckCircle2, 
  AlertCircle,
  Clock 
} from 'lucide-react';
import Button from '../../components/common/Button';
import Input from '../../components/common/Input';
import Badge from '../../components/common/Badge';
import Modal from '../../components/common/Modal';
import EmptyState from '../../components/common/EmptyState';
import { studentApi } from '../../services/api/student';

export default function StudentComplaintsPage() {
  const [complaints, setComplaints] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  // Create ticket modal
  const [createModalOpen, setCreateModalOpen] = useState(false);
  const [actionLoading, setActionLoading] = useState(false);
  const [uploadingFiles, setUploadingFiles] = useState(false);

  const [subject, setSubject] = useState('');
  const [category, setCategory] = useState('EXAMINATION');
  const [priority, setPriority] = useState('NORMAL');
  const [description, setDescription] = useState('');
  const [attachments, setAttachments] = useState([]); // Array of uploaded filenames

  const fetchComplaints = async () => {
    setLoading(true);
    setError('');
    try {
      const data = await studentApi.getComplaints();
      const list = data?.complaints || (Array.isArray(data) ? data : []);
      setComplaints(list);
    } catch (err) {
      setError(err.message || 'Failed to load support tickets.');
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    fetchComplaints();
  }, []);

  const handleFileUpload = async (e) => {
    const files = Array.from(e.target.files || []);
    if (files.length === 0) return;
    if (attachments.length + files.length > 3) {
      alert('You may attach a maximum of 3 screenshots per ticket.');
      return;
    }

    setUploadingFiles(true);
    try {
      for (const file of files) {
        const res = await studentApi.uploadAttachment(file);
        const attachmentPath = res?.attachment_url || res?.file_name || res?.filename || res?.url;
        if (attachmentPath) {
          setAttachments((prev) => [...prev, attachmentPath]);
        }
      }
    } catch (err) {
      alert(err.message || 'Failed to upload attachment screenshot.');
    } finally {
      setUploadingFiles(false);
      e.target.value = '';
    }
  };

  const handleRemoveAttachment = (index) => {
    setAttachments(attachments.filter((_, i) => i !== index));
  };

  const handleCreateTicket = async (e) => {
    e.preventDefault();
    setActionLoading(true);
    try {
      await studentApi.createComplaint({
        title: subject.trim(),
        subject: subject.trim(),
        category,
        priority,
        description: description.trim(),
        attachment_url: attachments.join(','),
        attachment_urls: attachments,
      });

      setCreateModalOpen(false);
      setSubject('');
      setDescription('');
      setAttachments([]);
      fetchComplaints();
    } catch (err) {
      alert(err.message || 'Failed to submit support ticket.');
    } finally {
      setActionLoading(false);
    }
  };

  return (
    <div className="space-y-6">
      {/* Create Ticket Modal */}
      <Modal
        isOpen={createModalOpen}
        onClose={() => setCreateModalOpen(false)}
        title="Open Support Ticket"
        subtitle="Submit a dispute, report a question issue, or request technical help"
      >
        <form onSubmit={handleCreateTicket} className="space-y-4">
          <Input
            label="Subject"
            required
            placeholder="e.g. Question 4 Option Ambiguity in Midterm"
            value={subject}
            onChange={(e) => setSubject(e.target.value)}
          />

          <div className="grid grid-cols-2 gap-3">
            <div>
              <label className="block text-xs font-semibold text-slate-700 uppercase tracking-wider mb-1.5">
                Category
              </label>
              <select
                value={category}
                onChange={(e) => setCategory(e.target.value)}
                className="w-full text-xs p-2.5 rounded-lg border border-slate-300 bg-white"
              >
                <option value="EXAMINATION">Examination Issue</option>
                <option value="GRADING">Grade Dispute</option>
                <option value="ACCOUNT">Account / PIN</option>
                <option value="TECHNICAL">Technical Glitch</option>
              </select>
            </div>

            <div>
              <label className="block text-xs font-semibold text-slate-700 uppercase tracking-wider mb-1.5">
                Priority
              </label>
              <select
                value={priority}
                onChange={(e) => setPriority(e.target.value)}
                className="w-full text-xs p-2.5 rounded-lg border border-slate-300 bg-white"
              >
                <option value="NORMAL">Normal</option>
                <option value="HIGH">High</option>
                <option value="URGENT">Urgent</option>
              </select>
            </div>
          </div>

          <div>
            <label className="block text-xs font-semibold text-slate-700 uppercase tracking-wider mb-1.5">
              Description <span className="text-rose-500">*</span>
            </label>
            <textarea
              rows={4}
              required
              placeholder="Provide specific details about the question or error..."
              value={description}
              onChange={(e) => setDescription(e.target.value)}
              className="w-full text-xs p-3 rounded-lg border border-slate-300 focus:ring-2 focus:ring-brand-500"
            />
          </div>

          {/* Screenshots Uploader */}
          <div className="space-y-2">
            <label className="block text-xs font-semibold text-slate-700 uppercase tracking-wider">
              Attach Screenshots (Max 3, PNG/JPG/WEBP)
            </label>

            <div className="flex items-center gap-3">
              <input
                type="file"
                id="ticket-file-input"
                accept="image/*"
                multiple
                onChange={handleFileUpload}
                disabled={uploadingFiles || attachments.length >= 3}
                className="hidden"
              />
              <label
                htmlFor="ticket-file-input"
                className={`inline-flex items-center gap-2 px-3 py-2 rounded-lg border border-slate-300 text-xs font-semibold cursor-pointer hover:bg-slate-50 transition-colors ${
                  uploadingFiles || attachments.length >= 3 ? 'opacity-50 cursor-not-allowed' : ''
                }`}
              >
                {uploadingFiles ? (
                  <Loader2 className="w-4 h-4 animate-spin text-brand-600" />
                ) : (
                  <Paperclip className="w-4 h-4 text-slate-500" />
                )}
                <span>Upload Screenshot</span>
              </label>

              <span className="text-[11px] text-slate-400">
                {attachments.length} of 3 attached
              </span>
            </div>

            {attachments.length > 0 && (
              <div className="flex flex-wrap gap-2 pt-1">
                {attachments.map((file, idx) => (
                  <span
                    key={idx}
                    className="inline-flex items-center gap-1.5 px-2.5 py-1 rounded bg-slate-100 text-slate-700 text-[11px] font-medium"
                  >
                    <ImageIcon className="w-3.5 h-3.5 text-brand-600" />
                    <span className="truncate max-w-[120px]">{file}</span>
                    <button
                      type="button"
                      onClick={() => handleRemoveAttachment(idx)}
                      className="text-slate-400 hover:text-rose-600 ml-1"
                    >
                      ×
                    </button>
                  </span>
                ))}
              </div>
            )}
          </div>

          <div className="flex justify-end gap-3 pt-3 border-t border-slate-100">
            <Button size="sm" variant="outline" onClick={() => setCreateModalOpen(false)}>
              Cancel
            </Button>
            <Button size="sm" variant="primary" type="submit" loading={actionLoading}>
              Submit Ticket
            </Button>
          </div>
        </form>
      </Modal>

      {/* Header */}
      <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-4">
        <div>
          <h1 className="text-2xl font-bold text-slate-900 tracking-tight">Support Tickets & Inquiries</h1>
          <p className="text-xs text-slate-500">
            File academic disputes, report question errors, and chat with instructors
          </p>
        </div>
        <div className="flex items-center gap-3">
          <Button size="sm" variant="outline" icon={RefreshCw} onClick={fetchComplaints}>
            Refresh
          </Button>
          <Button size="sm" variant="primary" icon={Plus} onClick={() => setCreateModalOpen(true)}>
            Open New Ticket
          </Button>
        </div>
      </div>

      {loading ? (
        <div className="py-20 flex flex-col items-center justify-center space-y-2">
          <Loader2 className="w-8 h-8 text-brand-600 animate-spin" />
          <p className="text-xs text-slate-500">Loading your support tickets...</p>
        </div>
      ) : complaints.length === 0 ? (
        <EmptyState
          icon={LifeBuoy}
          title="No support tickets opened"
          description="If you encounter any issues during an exam, you can open a ticket and attach screenshot evidence."
          actionLabel="Open New Ticket"
          onAction={() => setCreateModalOpen(true)}
        />
      ) : (
        <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-6">
          {complaints.map((ticket) => (
            <div
              key={ticket.id}
              className="bg-white rounded-xl border border-slate-200/90 shadow-sm p-5 space-y-4 flex flex-col justify-between hover:shadow-md transition-shadow"
            >
              <div className="space-y-3">
                <div className="flex items-center justify-between">
                  <Badge
                    variant={
                      ticket.status === 'RESOLVED'
                        ? 'green'
                        : ticket.status === 'IN_PROGRESS'
                        ? 'amber'
                        : 'blue'
                    }
                    size="sm"
                    dot
                  >
                    {ticket.status || 'OPEN'}
                  </Badge>
                  <span className="text-[10px] text-slate-400">#{ticket.id}</span>
                </div>

                <div>
                  <h3 className="text-base font-bold text-slate-900 line-clamp-1">{ticket.subject}</h3>
                  <p className="text-xs text-slate-500 mt-1 line-clamp-2">{ticket.description}</p>
                </div>

                <div className="flex items-center gap-2 pt-1 text-[11px] text-slate-400">
                  <span>{ticket.category || 'General'}</span>
                  <span>•</span>
                  <span>{ticket.created_at}</span>
                </div>
              </div>

              <div className="pt-3 border-t border-slate-100 flex items-center justify-between">
                <span className="text-xs font-semibold text-slate-500">
                  {ticket.priority || 'NORMAL'}
                </span>
                <Link to={`/student/complaints/${ticket.id}`}>
                  <Button size="sm" variant="ghost">
                    View Conversation
                  </Button>
                </Link>
              </div>
            </div>
          ))}
        </div>
      )}
    </div>
  );
}

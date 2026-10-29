import React, { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { 
  LifeBuoy, 
  Search, 
  Filter, 
  RefreshCw, 
  Loader2, 
  MessageSquare, 
  Paperclip, 
  Clock, 
  CheckCircle2, 
  AlertCircle 
} from 'lucide-react';
import Button from '../../components/common/Button';
import Badge from '../../components/common/Badge';
import EmptyState from '../../components/common/EmptyState';
import { adminApi } from '../../services/api/admin';

export default function ComplaintsInboxPage() {
  const [complaints, setComplaints] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [statusFilter, setStatusFilter] = useState('ALL');
  const [search, setSearch] = useState('');

  const fetchComplaints = async () => {
    setLoading(true);
    setError('');
    try {
      const data = await adminApi.getComplaints();
      const list = data?.complaints || (Array.isArray(data) ? data : []);
      setComplaints(list);
    } catch (err) {
      setError(err.message || 'Failed to fetch support tickets.');
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    fetchComplaints();
  }, []);

  const filteredComplaints = complaints.filter((c) => {
    const matchesStatus = statusFilter === 'ALL' || c.status === statusFilter;
    const title = c.title || c.subject || c.complaint_code || '';
    const studentName = c.student_first_name ? `${c.student_first_name} ${c.student_last_name || ''}` : (c.student_name || '');
    const query = (search || '').toLowerCase();
    const matchesSearch =
      title.toLowerCase().includes(query) ||
      studentName.toLowerCase().includes(query) ||
      (c.description || '').toLowerCase().includes(query);
    return matchesStatus && matchesSearch;
  });

  const getPriorityBadge = (priority) => {
    switch (priority) {
      case 'HIGH':
      case 'URGENT':
        return <Badge variant="red" size="sm">{priority}</Badge>;
      case 'MEDIUM':
        return <Badge variant="amber" size="sm">{priority}</Badge>;
      default:
        return <Badge variant="slate" size="sm">{priority || 'NORMAL'}</Badge>;
    }
  };

  const getStatusBadge = (status) => {
    switch (status) {
      case 'OPEN':
        return <Badge variant="blue" dot size="sm">OPEN</Badge>;
      case 'IN_PROGRESS':
        return <Badge variant="amber" dot size="sm">IN PROGRESS</Badge>;
      case 'RESOLVED':
        return <Badge variant="green" dot size="sm">RESOLVED</Badge>;
      case 'CLOSED':
        return <Badge variant="slate" size="sm">CLOSED</Badge>;
      default:
        return <Badge variant="slate" size="sm">{status || 'OPEN'}</Badge>;
    }
  };

  return (
    <div className="space-y-6">
      {/* Header */}
      <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-4">
        <div>
          <h1 className="text-2xl font-bold text-slate-900 tracking-tight">Support Complaints & Helpdesk</h1>
          <p className="text-xs text-slate-500">
            Resolve student technical inquiries, dispute questions, and review screenshot attachments
          </p>
        </div>
        <Button size="sm" variant="outline" icon={RefreshCw} onClick={fetchComplaints}>
          Refresh Inbox
        </Button>
      </div>

      {/* Filter and Search Bar */}
      <div className="bg-white p-4 rounded-xl border border-slate-200/80 shadow-sm flex flex-col sm:flex-row items-center justify-between gap-4">
        <div className="relative w-full sm:w-80">
          <Search className="w-4 h-4 absolute left-3 top-3 text-slate-400" />
          <input
            type="text"
            placeholder="Search by ticket subject or student..."
            value={search}
            onChange={(e) => setSearch(e.target.value)}
            className="w-full pl-9 pr-3 py-2 bg-slate-50 border border-slate-200 rounded-lg text-xs focus:outline-none focus:ring-2 focus:ring-brand-500"
          />
        </div>

        <select
          value={statusFilter}
          onChange={(e) => setStatusFilter(e.target.value)}
          className="text-xs bg-slate-50 border border-slate-200 rounded-lg px-3 py-2 text-slate-700 focus:outline-none focus:ring-2 focus:ring-brand-500"
        >
          <option value="ALL">All Ticket Statuses</option>
          <option value="OPEN">Open Only</option>
          <option value="IN_PROGRESS">In Progress</option>
          <option value="RESOLVED">Resolved</option>
          <option value="CLOSED">Closed</option>
        </select>
      </div>

      {loading ? (
        <div className="py-20 flex flex-col items-center justify-center space-y-2">
          <Loader2 className="w-8 h-8 text-brand-600 animate-spin" />
          <p className="text-xs text-slate-500">Loading support inbox...</p>
        </div>
      ) : filteredComplaints.length === 0 ? (
        <EmptyState
          icon={LifeBuoy}
          title="No support tickets found"
          description="There are currently no tickets matching your filter criteria."
        />
      ) : (
        <div className="bg-white rounded-xl border border-slate-200/90 shadow-sm overflow-hidden text-xs">
          <div className="overflow-x-auto">
            <table className="w-full text-left">
              <thead>
                <tr className="bg-slate-50 border-b border-slate-200 text-[11px] font-bold uppercase tracking-wider text-slate-500">
                  <th className="py-3 px-4">Ticket</th>
                  <th className="py-3 px-4">Student</th>
                  <th className="py-3 px-4">Category</th>
                  <th className="py-3 px-4">Priority</th>
                  <th className="py-3 px-4">Status</th>
                  <th className="py-3 px-4">Created</th>
                  <th className="py-3 px-4 text-right">Action</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-slate-100">
                {filteredComplaints.map((ticket) => (
                  <tr key={ticket.id} className="hover:bg-slate-50/70">
                    <td className="py-3.5 px-4 font-semibold text-slate-900 max-w-xs truncate">
                      <div className="flex items-center gap-2">
                        <span>{ticket.title || ticket.subject || ticket.complaint_code || `Ticket #${ticket.id}`}</span>
                        {ticket.attachment_url && (
                          <Paperclip className="w-3.5 h-3.5 text-slate-400 shrink-0" title="Has attachment" />
                        )}
                      </div>
                    </td>
                    <td className="py-3.5 px-4 text-slate-700">
                      {ticket.student_first_name ? `${ticket.student_first_name} ${ticket.student_last_name || ''}` : (ticket.student_name || ticket.user_name || `Student #${ticket.user_id || ticket.id}`)}
                    </td>
                    <td className="py-3.5 px-4 text-slate-500">{ticket.category || 'General'}</td>
                    <td className="py-3.5 px-4">{getPriorityBadge(ticket.priority)}</td>
                    <td className="py-3.5 px-4">{getStatusBadge(ticket.status)}</td>
                    <td className="py-3.5 px-4 text-slate-400 text-[11px]">{ticket.created_at}</td>
                    <td className="py-3.5 px-4 text-right">
                      <Link to={`/admin/complaints/${ticket.id}`}>
                        <Button size="sm" variant="ghost">
                          Open Thread
                        </Button>
                      </Link>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </div>
      )}
    </div>
  );
}

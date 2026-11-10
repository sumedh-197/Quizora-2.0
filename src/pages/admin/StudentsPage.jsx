import React, { useEffect, useState } from 'react';
import { 
  Users, 
  Search, 
  Filter, 
  ShieldCheck, 
  ShieldAlert, 
  CheckCircle2, 
  XCircle, 
  RefreshCw, 
  Loader2,
  Mail,
  Phone,
  MapPin,
  BookOpen
} from 'lucide-react';
import Button from '../../components/common/Button';
import Input from '../../components/common/Input';
import Badge from '../../components/common/Badge';
import Modal from '../../components/common/Modal';
import EmptyState from '../../components/common/EmptyState';
import { adminApi } from '../../services/api/admin';

export default function StudentsPage() {
  const [students, setStudents] = useState([]);
  const [loading, setLoading] = useState(true);
  const [search, setSearch] = useState('');
  const [statusFilter, setStatusFilter] = useState('ALL');
  const [approvalFilter, setApprovalFilter] = useState('ALL');
  const [error, setError] = useState('');
  const [actionLoading, setActionLoading] = useState(false);
  const [selectedStudent, setSelectedStudent] = useState(null);

  const fetchStudents = async () => {
    setLoading(true);
    setError('');
    try {
      const data = await adminApi.getStudents();
      const list = data?.students || (Array.isArray(data) ? data : []);
      setStudents(list);
    } catch (err) {
      setError(err.message || 'Failed to load students directory.');
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    fetchStudents();
  }, []);

  const handleToggleStatus = async (student) => {
    const nextStatus = student.status === 'ACTIVE' ? 'INACTIVE' : 'ACTIVE';
    setActionLoading(true);
    try {
      await adminApi.setStudentStatus(student.id, nextStatus);
      setStudents(students.map((s) => (s.id === student.id ? { ...s, status: nextStatus } : s)));
      if (selectedStudent?.id === student.id) {
        setSelectedStudent({ ...selectedStudent, status: nextStatus });
      }
    } catch (err) {
      alert(err.message || 'Failed to update student status.');
    } finally {
      setActionLoading(false);
    }
  };

  const filteredStudents = students.filter((s) => {
    const fullName = `${s.first_name || ''} ${s.last_name || ''}`.toLowerCase();
    const email = (s.email || '').toLowerCase();
    const query = search.toLowerCase();
    const matchesSearch = fullName.includes(query) || email.includes(query);

    const matchesStatus = statusFilter === 'ALL' || s.status === statusFilter;
    const matchesApproval = approvalFilter === 'ALL' || s.approval_status === approvalFilter;

    return matchesSearch && matchesStatus && matchesApproval;
  });

  return (
    <div className="space-y-6">
      {/* Student Details Modal */}
      <Modal
        isOpen={!!selectedStudent}
        onClose={() => setSelectedStudent(null)}
        title="Student Details"
        subtitle={`ID: #${selectedStudent?.id}`}
      >
        {selectedStudent && (
          <div className="space-y-5 text-xs">
            <div className="flex items-center gap-3 p-4 bg-slate-50 rounded-xl border border-slate-100">
              <div className="w-12 h-12 rounded-full bg-brand-100 text-brand-700 font-bold flex items-center justify-center text-base">
                {(selectedStudent.first_name?.[0] || 'S').toUpperCase()}
              </div>
              <div>
                <h4 className="text-sm font-bold text-slate-900">
                  {selectedStudent.first_name} {selectedStudent.last_name}
                </h4>
                <p className="text-slate-500">{selectedStudent.email}</p>
                <div className="flex gap-2 mt-1">
                  <Badge variant={selectedStudent.status === 'ACTIVE' ? 'green' : 'red'}>
                    {selectedStudent.status || 'ACTIVE'}
                  </Badge>
                  <Badge variant={selectedStudent.approval_status === 'APPROVED' ? 'green' : 'amber'}>
                    {selectedStudent.approval_status || 'APPROVED'}
                  </Badge>
                </div>
              </div>
            </div>

            <div className="space-y-3">
              <div className="flex items-center justify-between py-1.5 border-b border-slate-100">
                <span className="text-slate-500">Academic Class:</span>
                <span className="font-semibold text-slate-800">{selectedStudent.class_name || 'N/A'}</span>
              </div>
              <div className="flex items-center justify-between py-1.5 border-b border-slate-100">
                <span className="text-slate-500">Mobile Number:</span>
                <span className="font-semibold text-slate-800">{selectedStudent.mobile_number || 'N/A'}</span>
              </div>
              <div className="flex items-center justify-between py-1.5 border-b border-slate-100">
                <span className="text-slate-500">Location:</span>
                <span className="font-semibold text-slate-800">{selectedStudent.location || 'N/A'}</span>
              </div>
              <div className="flex items-center justify-between py-1.5 border-b border-slate-100">
                <span className="text-slate-500">Registered On:</span>
                <span className="font-semibold text-slate-800">{selectedStudent.created_at || 'N/A'}</span>
              </div>
            </div>

            <div className="pt-3 border-t border-slate-100 flex justify-end gap-3">
              <Button
                size="sm"
                variant={selectedStudent.status === 'ACTIVE' ? 'danger' : 'success'}
                loading={actionLoading}
                onClick={() => handleToggleStatus(selectedStudent)}
              >
                {selectedStudent.status === 'ACTIVE' ? 'Deactivate Student' : 'Activate Student'}
              </Button>
            </div>
          </div>
        )}
      </Modal>

      {/* Header */}
      <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-4">
        <div>
          <h1 className="text-2xl font-bold text-slate-900 tracking-tight">Student Directory</h1>
          <p className="text-xs text-slate-500">Manage enrolled student rosters, access states, and credentials</p>
        </div>
        <div className="flex items-center gap-2">
          <Button size="sm" variant="outline" icon={RefreshCw} onClick={fetchStudents}>
            Refresh
          </Button>
        </div>
      </div>

      {/* Filter and Search Bar */}
      <div className="bg-white p-4 rounded-xl border border-slate-200/80 shadow-sm flex flex-col sm:flex-row items-center justify-between gap-4">
        <div className="relative w-full sm:w-80">
          <Search className="w-4 h-4 absolute left-3 top-3 text-slate-400" />
          <input
            type="text"
            placeholder="Search by student name or email..."
            value={search}
            onChange={(e) => setSearch(e.target.value)}
            className="w-full pl-9 pr-3 py-2 bg-slate-50 border border-slate-200 rounded-lg text-xs focus:outline-none focus:ring-2 focus:ring-brand-500"
          />
        </div>

        <div className="flex items-center gap-3 w-full sm:w-auto">
          <select
            value={statusFilter}
            onChange={(e) => setStatusFilter(e.target.value)}
            className="text-xs bg-slate-50 border border-slate-200 rounded-lg px-3 py-2 text-slate-700 focus:outline-none focus:ring-2 focus:ring-brand-500"
          >
            <option value="ALL">All Account States</option>
            <option value="ACTIVE">Active Only</option>
            <option value="INACTIVE">Inactive Only</option>
          </select>

          <select
            value={approvalFilter}
            onChange={(e) => setApprovalFilter(e.target.value)}
            className="text-xs bg-slate-50 border border-slate-200 rounded-lg px-3 py-2 text-slate-700 focus:outline-none focus:ring-2 focus:ring-brand-500"
          >
            <option value="ALL">All Approvals</option>
            <option value="APPROVED">Approved</option>
            <option value="PENDING">Pending</option>
            <option value="REJECTED">Rejected</option>
          </select>
        </div>
      </div>

      {/* Students Table */}
      {loading ? (
        <div className="py-20 flex flex-col items-center justify-center space-y-2">
          <Loader2 className="w-8 h-8 text-brand-600 animate-spin" />
          <p className="text-xs text-slate-500">Loading student directory...</p>
        </div>
      ) : filteredStudents.length === 0 ? (
        <EmptyState
          icon={Users}
          title="No students found"
          description="Try adjusting your search criteria or approval filter."
        />
      ) : (
        <div className="bg-white rounded-xl border border-slate-200/80 shadow-sm overflow-hidden">
          <div className="overflow-x-auto">
            <table className="w-full text-left border-collapse text-xs">
              <thead>
                <tr className="bg-slate-50 border-b border-slate-200/80 text-[11px] font-bold uppercase tracking-wider text-slate-500">
                  <th className="py-3.5 px-4">Student</th>
                  <th className="py-3.5 px-4">Class</th>
                  <th className="py-3.5 px-4">Approval</th>
                  <th className="py-3.5 px-4">Account Status</th>
                  <th className="py-3.5 px-4 text-right">Actions</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-slate-100">
                {filteredStudents.map((student) => (
                  <tr key={student.id} className="hover:bg-slate-50/70 transition-colors">
                    <td className="py-3 px-4">
                      <div className="flex items-center gap-3">
                        <div className="w-8 h-8 rounded-full bg-brand-50 text-brand-700 font-bold flex items-center justify-center text-xs">
                          {(student.first_name?.[0] || 'S').toUpperCase()}
                        </div>
                        <div>
                          <p className="font-semibold text-slate-900">
                            {student.first_name} {student.last_name}
                          </p>
                          <p className="text-[11px] text-slate-400">{student.email}</p>
                        </div>
                      </div>
                    </td>
                    <td className="py-3 px-4 text-slate-600 font-medium">
                      {student.class_name || 'Unassigned'}
                    </td>
                    <td className="py-3 px-4">
                      <Badge
                        variant={
                          student.approval_status === 'APPROVED'
                            ? 'green'
                            : student.approval_status === 'PENDING'
                            ? 'amber'
                            : 'red'
                        }
                        size="sm"
                      >
                        {student.approval_status || 'APPROVED'}
                      </Badge>
                    </td>
                    <td className="py-3 px-4">
                      <Badge
                        variant={student.status === 'ACTIVE' ? 'green' : 'slate'}
                        size="sm"
                        dot
                      >
                        {student.status || 'ACTIVE'}
                      </Badge>
                    </td>
                    <td className="py-3 px-4 text-right">
                      <div className="flex items-center justify-end gap-2">
                        <Button
                          size="sm"
                          variant="ghost"
                          onClick={() => setSelectedStudent(student)}
                        >
                          View
                        </Button>
                        <Button
                          size="sm"
                          variant={student.status === 'ACTIVE' ? 'outline' : 'success'}
                          onClick={() => handleToggleStatus(student)}
                          className="text-[11px]"
                        >
                          {student.status === 'ACTIVE' ? 'Deactivate' : 'Activate'}
                        </Button>
                      </div>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
          <div className="p-3 bg-slate-50 border-t border-slate-100 text-[11px] text-slate-500 flex items-center justify-between">
            <span>Showing {filteredStudents.length} students</span>
            <span>Single-device session active policy</span>
          </div>
        </div>
      )}
    </div>
  );
}

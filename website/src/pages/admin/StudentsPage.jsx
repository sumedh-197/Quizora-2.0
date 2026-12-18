import React, { useEffect, useState } from 'react';
import { Search, Users, AlertCircle, Loader2, ShieldAlert } from 'lucide-react';
import Card from '../../components/common/Card';
import Input from '../../components/common/Input';
import Select from '../../components/common/Select';
import Badge from '../../components/common/Badge';
import Button from '../../components/common/Button';
import EmptyState from '../../components/common/EmptyState';
import { adminApi } from '../../services/api/admin';
import { useDebounce } from '../../hooks/useDebounce';

export default function StudentsPage() {
  const [students, setStudents] = useState([]);
  const [classes, setClasses] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [search, setSearch] = useState('');
  const [classFilter, setClassFilter] = useState('');
  const [approvalFilter, setApprovalFilter] = useState('');
  const [updatingId, setUpdatingId] = useState(null);
  const debouncedSearch = useDebounce(search, 250);

  const loadData = async () => {
    setLoading(true);
    setError('');
    try {
      const [studentsRes, classesRes] = await Promise.all([
        adminApi.getStudents({
          ...(classFilter ? { class_id: classFilter } : {}),
          ...(approvalFilter ? { approval_status: approvalFilter } : {}),
        }),
        adminApi.getClasses(),
      ]);
      setStudents(studentsRes?.students || []);
      setClasses(classesRes?.classes || []);
    } catch (err) {
      setError(err?.message || 'Failed to load students directory.');
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadData();
  }, [classFilter, approvalFilter]);

  const handleToggleStatus = async (student) => {
    const nextStatus = student.status === 'ACTIVE' ? 'INACTIVE' : 'ACTIVE';
    setUpdatingId(student.id);
    try {
      await adminApi.setStudentStatus(student.id, nextStatus);
      setStudents((prev) =>
        prev.map((s) => (s.id === student.id ? { ...s, status: nextStatus } : s))
      );
    } catch (err) {
      setError(err?.message || 'Failed to update student status.');
    } finally {
      setUpdatingId(null);
    }
  };

  const filtered = students.filter((s) => {
    if (!debouncedSearch) return true;
    const q = debouncedSearch.toLowerCase();
    return (
      `${s.first_name || ''} ${s.last_name || ''}`.toLowerCase().includes(q) ||
      (s.email || '').toLowerCase().includes(q) ||
      (s.mobile_number || '').includes(q)
    );
  });

  return (
    <div className="space-y-6">
      <div>
        <h1 className="text-2xl font-black text-slate-900">Students Directory</h1>
        <p className="text-xs text-slate-500 mt-0.5">Search enrolled students, inspect status, and manage account access</p>
      </div>

      {error && (
        <div className="p-3 rounded-xl bg-rose-50 border border-rose-200 text-rose-700 text-xs flex items-center gap-2">
          <AlertCircle className="w-4 h-4 shrink-0" />
          <span>{error}</span>
        </div>
      )}

      <Card>
        <div className="grid grid-cols-1 md:grid-cols-3 gap-4 mb-6">
          <Input
            icon={Search}
            placeholder="Search by name, email, or phone..."
            value={search}
            onChange={(e) => setSearch(e.target.value)}
          />
          <Select
            placeholder="All Classes"
            value={classFilter}
            onChange={(e) => setClassFilter(e.target.value)}
            options={classes.map((c) => ({ value: c.id, label: c.class_name }))}
          />
          <Select
            placeholder="All Approval States"
            value={approvalFilter}
            onChange={(e) => setApprovalFilter(e.target.value)}
            options={[
              { value: 'APPROVED', label: 'Approved' },
              { value: 'PENDING', label: 'Pending' },
              { value: 'REJECTED', label: 'Rejected' },
            ]}
          />
        </div>

        {loading ? (
          <div className="flex justify-center py-12">
            <Loader2 className="w-6 h-6 animate-spin text-brand-600" />
          </div>
        ) : filtered.length === 0 ? (
          <EmptyState icon={Users} title="No matching students" description="Try adjusting your filters or search query." />
        ) : (
          <div className="overflow-x-auto">
            <table className="w-full text-left text-sm">
              <thead>
                <tr className="border-b border-slate-200 text-xs uppercase text-slate-500">
                  <th className="py-3 px-3">Student</th>
                  <th className="py-3 px-3">Class</th>
                  <th className="py-3 px-3">Approval</th>
                  <th className="py-3 px-3">Account Status</th>
                  <th className="py-3 px-3 text-right">Actions</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-slate-100">
                {filtered.map((s) => (
                  <tr key={s.id} className="hover:bg-slate-50/70">
                    <td className="py-3 px-3">
                      <p className="font-bold text-slate-900">{s.first_name} {s.last_name}</p>
                      <p className="text-xs text-slate-500">{s.email} {s.mobile_number ? `• ${s.mobile_number}` : ''}</p>
                    </td>
                    <td className="py-3 px-3 text-xs text-slate-700">{s.class_name || 'Unassigned'}</td>
                    <td className="py-3 px-3">
                      <Badge variant={s.approval_status === 'APPROVED' ? 'success' : s.approval_status === 'REJECTED' ? 'danger' : 'warning'}>
                        {s.approval_status || 'PENDING'}
                      </Badge>
                    </td>
                    <td className="py-3 px-3">
                      <Badge variant={s.status === 'ACTIVE' ? 'success' : 'danger'}>
                        {s.status || 'ACTIVE'}
                      </Badge>
                    </td>
                    <td className="py-3 px-3 text-right">
                      <Button
                        size="xs"
                        variant={s.status === 'ACTIVE' ? 'outline' : 'primary'}
                        loading={updatingId === s.id}
                        icon={ShieldAlert}
                        onClick={() => handleToggleStatus(s)}
                      >
                        {s.status === 'ACTIVE' ? 'Deactivate' : 'Activate'}
                      </Button>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </Card>
    </div>
  );
}

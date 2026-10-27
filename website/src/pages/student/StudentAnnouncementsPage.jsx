import React, { useEffect, useState } from 'react';
import { Bell, CheckCircle2, Clock, RefreshCw, Loader2, AlertCircle } from 'lucide-react';
import Button from '../../components/common/Button';
import Badge from '../../components/common/Badge';
import EmptyState from '../../components/common/EmptyState';
import { studentApi } from '../../services/api/student';

export default function StudentAnnouncementsPage() {
  const [notifications, setNotifications] = useState([]);
  const [loading, setLoading] = useState(true);

  const fetchNotifications = async () => {
    setLoading(true);
    try {
      const data = await studentApi.getNotifications();
      const list = data?.notifications || (Array.isArray(data) ? data : []);
      setNotifications(list);
    } catch (err) {
      setNotifications([]);
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    fetchNotifications();
  }, []);

  const handleMarkAsRead = async (id) => {
    try {
      await studentApi.markNotificationRead(id);
      setNotifications(
        notifications.map((n) => (n.id === id ? { ...n, is_read: 1 } : n))
      );
    } catch (err) {
      //
    }
  };

  return (
    <div className="max-w-4xl mx-auto space-y-6">
      <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-4">
        <div>
          <h1 className="text-2xl font-bold text-slate-900 tracking-tight">Academic Announcements</h1>
          <p className="text-xs text-slate-500">
            Real-time examination notices, faculty updates, and institutional broadcasts
          </p>
        </div>
        <Button size="sm" variant="outline" icon={RefreshCw} onClick={fetchNotifications}>
          Refresh
        </Button>
      </div>

      {loading ? (
        <div className="py-20 flex flex-col items-center justify-center space-y-2">
          <Loader2 className="w-8 h-8 text-brand-600 animate-spin" />
          <p className="text-xs text-slate-500">Loading notices...</p>
        </div>
      ) : notifications.length === 0 ? (
        <EmptyState
          icon={Bell}
          title="No announcements right now"
          description="When faculty broadcast schedule updates or examination instructions, they will appear in this feed."
        />
      ) : (
        <div className="space-y-4">
          {notifications.map((item) => {
            const isRead = item.is_read === 1 || item.is_read === true || item.is_read === '1';
            return (
              <div
                key={item.id}
                className={`p-5 rounded-2xl border transition-all ${
                  isRead
                    ? 'bg-white border-slate-200/80 shadow-sm opacity-85'
                    : 'bg-brand-50/30 border-brand-200 shadow-md ring-1 ring-brand-300'
                }`}
              >
                <div className="flex items-start justify-between gap-4">
                  <div className="space-y-1">
                    <div className="flex items-center gap-2">
                      <Badge
                        variant={
                          item.category === 'URGENT'
                            ? 'red'
                            : item.category === 'EXAM'
                            ? 'blue'
                            : 'slate'
                        }
                        size="sm"
                      >
                        {item.category || 'NOTICE'}
                      </Badge>
                      {!isRead && (
                        <span className="w-2 h-2 rounded-full bg-brand-600 animate-pulse" />
                      )}
                      <span className="text-[11px] text-slate-400">{item.created_at}</span>
                    </div>
                    <h3 className="text-sm font-bold text-slate-900 mt-1">{item.title}</h3>
                  </div>

                  {!isRead && (
                    <Button
                      size="sm"
                      variant="ghost"
                      onClick={() => handleMarkAsRead(item.id)}
                      className="text-[11px] text-brand-600 hover:text-brand-800"
                    >
                      Mark as Read
                    </Button>
                  )}
                </div>

                <p className="text-xs text-slate-700 mt-3 whitespace-pre-wrap leading-relaxed">
                  {item.message}
                </p>
              </div>
            );
          })}
        </div>
      )}
    </div>
  );
}

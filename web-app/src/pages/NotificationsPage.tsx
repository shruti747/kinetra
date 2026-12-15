import { useCallback, useEffect, useMemo, useState } from 'react';
import { Link } from 'react-router-dom';
import { Bell, Calendar, CheckCheck, RefreshCw } from 'lucide-react';
import {
  EmptyState,
  KinetraBadge,
  KinetraBanner,
  KinetraButton,
  KinetraCard,
  Skeleton,
} from '../components/ui';
import { useAuth } from '../context/AuthContext';
import { useDocumentTitle } from '../hooks/useDocumentTitle';
import { useToast } from '../hooks/useToast';
import { normalizeAxiosError, profileService } from '../services';
import type { NotificationItemDto } from '../types/api';
import { envConfig } from '../utils/env';
import { formatDateShort } from '../utils/formatters';

export function NotificationsPage() {
  useDocumentTitle(`Notifications — ${envConfig.appName}`);
  const { user } = useAuth();
  const toast = useToast();

  const [items, setItems] = useState<NotificationItemDto[]>([]);
  const [unreadCount, setUnreadCount] = useState(0);
  const [filter, setFilter] = useState<'all' | 'unread'>('all');
  const [isLoading, setIsLoading] = useState(true);
  const [isUpdating, setIsUpdating] = useState(false);
  const [errorMsg, setErrorMsg] = useState<string | null>(null);

  const loadNotifications = useCallback(async () => {
    if (!user?.id) return;
    setIsLoading(true);
    setErrorMsg(null);
    try {
      const res = await profileService.getNotifications(user.id);
      setItems(res.notifications ?? []);
      setUnreadCount(res.unread_count ?? 0);
    } catch (err) {
      setErrorMsg(normalizeAxiosError(err).message);
    } finally {
      setIsLoading(false);
    }
  }, [user?.id]);

  useEffect(() => {
    void loadNotifications();
  }, [loadNotifications]);

  const handleMarkRead = async (notificationId: number) => {
    if (!user?.id) return;
    setIsUpdating(true);
    try {
      await profileService.markNotificationRead({
        user_id: user.id,
        notification_id: notificationId,
      });
      setItems((prev) =>
        prev.map((item) =>
          item.id === notificationId ? { ...item, is_read: true } : item,
        ),
      );
      setUnreadCount((prev) => Math.max(0, prev - 1));
    } catch (err) {
      toast.error('Failed to update', normalizeAxiosError(err).message);
    } finally {
      setIsUpdating(false);
    }
  };

  const handleMarkAllRead = async () => {
    if (!user?.id || unreadCount === 0) return;
    setIsUpdating(true);
    try {
      await profileService.markNotificationRead({
        user_id: user.id,
        mark_all: true,
      });
      setItems((prev) => prev.map((item) => ({ ...item, is_read: true })));
      setUnreadCount(0);
      toast.success('All caught up', 'All notifications marked as read.');
    } catch (err) {
      toast.error('Failed to update', normalizeAxiosError(err).message);
    } finally {
      setIsUpdating(false);
    }
  };

  const visibleItems = useMemo(() => {
    if (filter === 'unread') return items.filter((i) => !i.is_read);
    return items;
  }, [items, filter]);

  return (
    <div className="space-y-6">
      <KinetraCard padding="md">
        <div className="flex flex-wrap items-center justify-between gap-3">
          <div className="flex items-center gap-2">
            <KinetraBadge tone="brand">{unreadCount} Unread</KinetraBadge>
            <div className="inline-flex rounded-full border border-surface-border bg-surface-base p-0.5 text-xs">
              <button
                type="button"
                onClick={() => setFilter('all')}
                className={`rounded-full px-3 py-1 font-semibold ${
                  filter === 'all'
                    ? 'bg-brand-primary text-brand-onPrimary'
                    : 'text-ink-gray'
                }`}
              >
                All ({items.length})
              </button>
              <button
                type="button"
                onClick={() => setFilter('unread')}
                className={`rounded-full px-3 py-1 font-semibold ${
                  filter === 'unread'
                    ? 'bg-brand-primary text-brand-onPrimary'
                    : 'text-ink-gray'
                }`}
              >
                Unread ({unreadCount})
              </button>
            </div>
          </div>

          <div className="flex flex-wrap gap-2">
            <KinetraButton
              size="sm"
              variant="outline"
              leftIcon={<RefreshCw size={14} />}
              onClick={() => void loadNotifications()}
            >
              Refresh
            </KinetraButton>
            <KinetraButton
              size="sm"
              disabled={unreadCount === 0 || isUpdating}
              leftIcon={<CheckCheck size={14} />}
              onClick={() => void handleMarkAllRead()}
            >
              Mark All Read
            </KinetraButton>
          </div>
        </div>
      </KinetraCard>

      {errorMsg ? (
        <KinetraBanner
          tone="error"
          action={
            <KinetraButton size="sm" variant="outline" onClick={() => void loadNotifications()}>
              Retry
            </KinetraButton>
          }
        >
          {errorMsg}
        </KinetraBanner>
      ) : null}

      {isLoading ? (
        <div className="space-y-3">
          <Skeleton className="h-20 w-full" />
          <Skeleton className="h-20 w-full" />
          <Skeleton className="h-20 w-full" />
        </div>
      ) : visibleItems.length === 0 ? (
        <KinetraCard>
          <EmptyState
            icon={<Bell size={20} />}
            title={filter === 'unread' ? 'No unread notifications' : 'No notifications yet'}
            description="Training reminders, club updates, and event notifications will appear here."
          />
        </KinetraCard>
      ) : (
        <div className="space-y-3">
          {visibleItems.map((item) => (
            <KinetraCard
              key={item.id}
              variant={item.is_read ? 'default' : 'tinted'}
              padding="md"
            >
              <div className="flex flex-wrap items-start justify-between gap-3">
                <div className="min-w-0 flex-1">
                  <div className="flex flex-wrap items-center gap-2">
                    <KinetraBadge
                      size="sm"
                      tone={
                        item.category === 'alert'
                          ? 'danger'
                          : item.category === 'update'
                            ? 'brand'
                            : 'neutral'
                      }
                    >
                      {item.category}
                    </KinetraBadge>
                    <span className="text-[11px] text-ink-muted">
                      {formatDateShort(item.created_at)}
                    </span>
                    {!item.is_read ? (
                      <KinetraBadge size="sm" tone="success">
                        New
                      </KinetraBadge>
                    ) : null}
                  </div>
                  <h3 className="mt-1.5 text-sm font-bold text-ink-primary">
                    {item.title}
                  </h3>
                  <p className="mt-1 text-xs leading-relaxed text-ink-gray">
                    {item.message}
                  </p>
                </div>

                <div className="flex flex-wrap items-center gap-2">
                  {item.notification_type === 'nearby_event' && item.event_id ? (
                    <Link
                      to={`/events/${item.event_id}`}
                      onClick={() => {
                        if (!item.is_read) void handleMarkRead(item.id);
                      }}
                    >
                      <KinetraButton size="sm" leftIcon={<Calendar size={13} />}>
                        View Event
                      </KinetraButton>
                    </Link>
                  ) : item.deep_link?.startsWith('kinetra://community/') ? (
                    <Link
                      to={
                        item.deep_link.startsWith('kinetra://community/club/')
                          ? `/community/clubs/${item.deep_link.split('/').pop()}`
                          : item.deep_link.startsWith('kinetra://community/challenge/')
                            ? `/community/challenges/${item.deep_link.split('/').pop()}`
                            : '/community'
                      }
                      onClick={() => {
                        if (!item.is_read) void handleMarkRead(item.id);
                      }}
                    >
                      <KinetraButton size="sm" variant="outline">
                        Open
                      </KinetraButton>
                    </Link>
                  ) : null}
                  {!item.is_read ? (
                    <KinetraButton
                      size="sm"
                      variant="outline"
                      disabled={isUpdating}
                      onClick={() => void handleMarkRead(item.id)}
                    >
                      Mark Read
                    </KinetraButton>
                  ) : null}
                </div>
              </div>
            </KinetraCard>
          ))}
        </div>
      )}
    </div>
  );
}

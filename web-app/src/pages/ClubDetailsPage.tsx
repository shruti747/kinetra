import { useCallback, useEffect, useState } from 'react';
import { Link, useNavigate, useParams } from 'react-router-dom';
import { ArrowLeft, Check, Shield, Trash2, Users, X } from 'lucide-react';
import {
  ConfirmDialog,
  DataTable,
  EmptyState,
  KinetraBadge,
  KinetraBanner,
  KinetraButton,
  KinetraCard,
  KinetraInput,
  KinetraTextarea,
  ModalDialog,
  Skeleton,
  type DataTableColumn,
} from '../components/ui';
import { OptimizedImage } from '../components/OptimizedImage';
import { useDocumentTitle } from '../hooks/useDocumentTitle';
import { useToast } from '../hooks/useToast';
import { ROUTE_PATHS } from '../routes/routePaths';
import { communityService, normalizeAxiosError } from '../services';
import type {
  ClubChallengeSummaryDto,
  ClubDetailsResponse,
  ClubDto,
  ClubMemberDto,
  ClubRequestDto,
} from '../types/api';
import { envConfig } from '../utils/env';
import { resolveMediaUrl } from '../utils/media';

export function ClubDetailsPage() {
  const { clubId } = useParams<{ clubId: string }>();
  const navigate = useNavigate();
  const toast = useToast();

  const [club, setClub] = useState<ClubDto | null>(null);
  const [data, setData] = useState<ClubDetailsResponse | null>(null);
  const [members, setMembers] = useState<ClubMemberDto[]>([]);
  const [requests, setRequests] = useState<ClubRequestDto[]>([]);
  const [challenges, setChallenges] = useState<ClubChallengeSummaryDto[]>([]);
  const [isLoading, setIsLoading] = useState(true);
  const [errorMsg, setErrorMsg] = useState<string | null>(null);

  const [editOpen, setEditOpen] = useState(false);
  const [editName, setEditName] = useState('');
  const [editDesc, setEditDesc] = useState('');
  const [archiveConfirm, setArchiveConfirm] = useState(false);

  useDocumentTitle(`${club?.name ?? 'Club Details'} — ${envConfig.appName}`);

  const [annTitle, setAnnTitle] = useState('');
  const [annMessage, setAnnMessage] = useState('');
  const [postingAnn, setPostingAnn] = useState(false);

  const loadDetails = useCallback(async () => {
    const id = Number(clubId);
    if (!id) return;
    setIsLoading(true);
    setErrorMsg(null);
    try {
      const res = await communityService.getClubDetails(id);
      setData(res);
      setClub(res.club ?? null);
      setMembers(res.members ?? []);
      setRequests(res.pending_requests ?? []);
      setChallenges(res.challenges ?? []);
      if (res.club) {
        setEditName(res.club.name);
        setEditDesc(res.club.description);
      }
    } catch (err) {
      setErrorMsg(normalizeAxiosError(err).message);
    } finally {
      setIsLoading(false);
    }
  }, [clubId]);

  useEffect(() => {
    void loadDetails();
  }, [loadDetails]);

  const handleRequestAction = async (
    requestId: number,
    action: 'approve_request' | 'reject_request',
  ) => {
    if (!club) return;
    try {
      await communityService.manageClubMembership({
        club_id: club.id,
        action,
        request_id: requestId,
      });
      toast.success(action === 'approve_request' ? 'Approved' : 'Rejected');
      void loadDetails();
    } catch (err) {
      toast.error('Action Failed', normalizeAxiosError(err).message);
    }
  };

  const handleUpdateClub = async () => {
    if (!club || !editName.trim()) return;
    try {
      await communityService.updateClub({
        club_id: club.id,
        action: 'edit',
        name: editName.trim(),
        description: editDesc.trim(),
      });
      toast.success('Club Updated');
      setEditOpen(false);
      void loadDetails();
    } catch (err) {
      toast.error('Update Failed', normalizeAxiosError(err).message);
    }
  };

  const handleArchiveClub = async () => {
    if (!club) return;
    try {
      await communityService.updateClub({ club_id: club.id, action: 'archive' });
      toast.success('Club Archived');
      navigate(ROUTE_PATHS.COMMUNITY);
    } catch (err) {
      toast.error('Archive Failed', normalizeAxiosError(err).message);
    }
  };

  if (isLoading) return <Skeleton className="h-56 w-full" />;
  if (errorMsg) return <KinetraBanner tone="error">{errorMsg}</KinetraBanner>;
  if (!club) {
    return (
      <KinetraCard>
        <EmptyState title="Club not found" />
      </KinetraCard>
    );
  }

  const isAdmin = club.membership_status === 'admin';
  const isModOrAdmin = isAdmin || club.membership_status === 'moderator';
  const isMember = ['member', 'moderator', 'admin'].includes(club.membership_status);
  const coverImg = resolveMediaUrl(club.image_url);

  const handleJoinOrLeave = async () => {
    const action = isMember
      ? 'leave'
      : club.visibility === 'private'
        ? 'request'
        : 'join';
    try {
      const res = await communityService.manageClubMembership({
        club_id: club.id,
        action,
      });
      toast.success('Membership Updated', res.message ?? `Action ${action} succeeded.`);
      void loadDetails();
    } catch (err) {
      toast.error('Membership Update Failed', normalizeAxiosError(err).message);
    }
  };

  const memberCols: DataTableColumn<ClubMemberDto>[] = [
    { key: 'name', header: 'Athlete', render: (r) => r.name },
    {
      key: 'role',
      header: 'Role',
      render: (r) => (
        <KinetraBadge size="sm" tone={r.role === 'admin' ? 'brand' : 'neutral'}>
          {r.role}
        </KinetraBadge>
      ),
    },
    { key: 'location', header: 'Location', render: (r) => r.location || '—' },
  ];

  return (
    <div className="space-y-6">
      <div className="flex items-center justify-between">
        <Link to={ROUTE_PATHS.COMMUNITY}>
          <KinetraButton variant="ghost" size="sm" leftIcon={<ArrowLeft size={14} />}>
            Back to Community
          </KinetraButton>
        </Link>

        {isAdmin ? (
          <div className="flex gap-2">
            <KinetraButton size="sm" variant="outline" onClick={() => setEditOpen(true)}>
              Edit Club
            </KinetraButton>
            <KinetraButton
              size="sm"
              variant="danger"
              leftIcon={<Trash2 size={13} />}
              onClick={() => setArchiveConfirm(true)}
            >
              Archive
            </KinetraButton>
          </div>
        ) : (
          <KinetraButton
            size="sm"
            variant={isMember ? 'secondary' : 'primary'}
            disabled={club.membership_status === 'pending'}
            onClick={() => void handleJoinOrLeave()}
          >
            {isMember
              ? 'Leave Club'
              : club.membership_status === 'pending'
                ? 'Request Pending'
                : club.visibility === 'private'
                  ? 'Request to Join'
                  : 'Join Club'}
          </KinetraButton>
        )}
      </div>

      <KinetraCard padding="lg" className="space-y-3">
        <OptimizedImage
          src={coverImg}
          alt={club.name}
          className="h-44 w-full rounded-k-chip object-cover border border-surface-border"
        />

        <div className="flex flex-wrap items-center gap-2">
          <KinetraBadge tone="brand">{club.category}</KinetraBadge>
          {club.location ? <KinetraBadge tone="neutral">{club.location}</KinetraBadge> : null}
          <KinetraBadge tone="neutral" icon={<Users size={12} />}>
            {club.member_count} members
          </KinetraBadge>
          <KinetraBadge tone="neutral">{club.visibility}</KinetraBadge>
          {club.invite_code ? (
            <KinetraBadge tone="success">Invite: {club.invite_code}</KinetraBadge>
          ) : null}
        </div>
        <h2 className="text-2xl font-extrabold text-ink-primary">{club.name}</h2>
        <p className="text-sm text-ink-secondary leading-relaxed">{club.description}</p>

        {data?.my_pending_invite ? (
          <div className="flex flex-wrap items-center justify-between gap-2 rounded-k-chip border border-brand-primary/40 bg-brand-primary/10 p-3 text-xs">
            <span>
              <strong>{data.my_pending_invite.inviter_name}</strong> invited you to join this club.
            </span>
            <div className="flex gap-2">
              <KinetraButton
                size="sm"
                onClick={async () => {
                  await communityService.manageClubMembership({ club_id: club.id, action: 'accept_invite' });
                  toast.success('Joined Club', `You joined ${club.name}.`);
                  void loadDetails();
                }}
              >
                Accept Invite
              </KinetraButton>
              <KinetraButton
                size="sm"
                variant="outline"
                onClick={async () => {
                  await communityService.manageClubMembership({ club_id: club.id, action: 'decline_invite' });
                  void loadDetails();
                }}
              >
                Decline
              </KinetraButton>
            </div>
          </div>
        ) : null}

        {data?.activity_summary ? (
          <div className="grid grid-cols-3 gap-2 rounded-k-chip border border-surface-border bg-surface-base p-3 text-center text-xs">
            <div>
              <div className="font-bold text-ink-primary">{data.activity_summary.total_workouts}</div>
              <div className="text-ink-muted">30d Workouts</div>
            </div>
            <div>
              <div className="font-bold text-brand-primary">{data.activity_summary.total_distance_km.toFixed(1)} km</div>
              <div className="text-ink-muted">30d Distance</div>
            </div>
            <div>
              <div className="font-bold text-ink-primary">{data.activity_summary.active_members}</div>
              <div className="text-ink-muted">Active Members</div>
            </div>
          </div>
        ) : null}
      </KinetraCard>

      {isMember && (data?.invitable_connections?.length ?? 0) > 0 && (!club.visibility.includes('private') || isModOrAdmin) ? (
        <KinetraCard padding="md" className="space-y-2">
          <div className="font-bold text-sm text-ink-primary">Invite Connections</div>
          <div className="flex flex-wrap gap-2">
            {(data?.invitable_connections ?? []).map((ic) => (
              <KinetraButton
                key={ic.user_id}
                size="sm"
                variant="outline"
                onClick={async () => {
                  try {
                    const res = await communityService.manageClubMembership({
                      club_id: club.id,
                      action: 'invite_connection',
                      target_user_id: ic.user_id,
                    });
                    toast.success('Invited', res.message ?? `Invited ${ic.name}`);
                    void loadDetails();
                  } catch (err) {
                    toast.error('Invite Failed', normalizeAxiosError(err).message);
                  }
                }}
              >
                + {ic.name}
              </KinetraButton>
            ))}
          </div>
        </KinetraCard>
      ) : null}

      <KinetraCard padding="md" className="space-y-3">
        <div className="font-bold text-sm text-ink-primary">Club Announcements</div>
        {isModOrAdmin ? (
          <form
            className="space-y-2"
            onSubmit={async (e) => {
              e.preventDefault();
              if (!annTitle.trim() || !annMessage.trim()) return;
              setPostingAnn(true);
              try {
                await communityService.manageClubMembership({
                  club_id: club.id,
                  action: 'post_announcement',
                  title: annTitle.trim(),
                  message: annMessage.trim(),
                });
                setAnnTitle('');
                setAnnMessage('');
                toast.success('Published', 'Club announcement posted.');
                void loadDetails();
              } catch (err) {
                toast.error('Failed', normalizeAxiosError(err).message);
              } finally {
                setPostingAnn(false);
              }
            }}
          >
            <KinetraInput
              placeholder="Announcement title"
              value={annTitle}
              onChange={(e) => setAnnTitle(e.target.value)}
            />
            <KinetraTextarea
              placeholder="Share a meetup time, route tip, or club update..."
              rows={2}
              value={annMessage}
              onChange={(e) => setAnnMessage(e.target.value)}
            />
            <KinetraButton type="submit" size="sm" loading={postingAnn}>
              Post Announcement
            </KinetraButton>
          </form>
        ) : null}
        {(data?.announcements?.length ?? 0) === 0 ? (
          <p className="text-xs text-ink-muted">No announcements yet.</p>
        ) : (
          <div className="space-y-2">
            {(data?.announcements ?? []).map((ann) => (
              <div key={ann.id} className="rounded-k-chip border border-surface-border bg-surface-base p-3 text-xs">
                <div className="font-bold text-ink-primary">{ann.title}</div>
                <div className="mt-1 text-ink-secondary">{ann.message}</div>
                <div className="mt-1 text-[11px] text-ink-muted">
                  {ann.author_name} · {ann.created_at}
                </div>
              </div>
            ))}
          </div>
        )}
      </KinetraCard>

      {isModOrAdmin && requests.length > 0 ? (
        <KinetraCard padding="md" className="space-y-3">
          <div className="flex items-center gap-2 font-bold text-sm text-ink-primary">
            <Shield size={15} className="text-brand-primary" />
            <span>Pending Membership Requests ({requests.length})</span>
          </div>
          <div className="space-y-2">
            {requests.map((req) => (
              <div
                key={req.request_id}
                className="flex flex-wrap items-center justify-between gap-2 rounded-k-chip border border-surface-border bg-surface-base p-3 text-xs"
              >
                <div>
                  <div className="font-bold text-ink-primary">{req.user_name}</div>
                  {req.message ? <div className="text-ink-gray">{req.message}</div> : null}
                </div>
                <div className="flex gap-1.5">
                  <KinetraButton
                    size="sm"
                    leftIcon={<Check size={13} />}
                    onClick={() =>
                      void handleRequestAction(req.request_id, 'approve_request')
                    }
                  >
                    Approve
                  </KinetraButton>
                  <KinetraButton
                    size="sm"
                    variant="outline"
                    leftIcon={<X size={13} />}
                    onClick={() =>
                      void handleRequestAction(req.request_id, 'reject_request')
                    }
                  >
                    Reject
                  </KinetraButton>
                </div>
              </div>
            ))}
          </div>
        </KinetraCard>
      ) : null}

      <div className="grid gap-6 lg:grid-cols-12">
        <div className="lg:col-span-7 space-y-3">
          <h3 className="text-base font-bold text-ink-primary">
            Members ({members.length})
          </h3>
          <DataTable
            columns={memberCols}
            data={members}
            rowKey={(r) => r.user_id}
            emptyTitle="No members listed"
          />
        </div>

        <div className="lg:col-span-5 space-y-3">
          <h3 className="text-base font-bold text-ink-primary">
            Club Challenges ({challenges.length})
          </h3>
          {challenges.length === 0 ? (
            <KinetraCard>
              <EmptyState title="No club challenges yet" className="py-6" />
            </KinetraCard>
          ) : (
            <div className="space-y-2.5">
              {challenges.map((ch) => (
                <Link
                  key={ch.id}
                  to={`/community/challenges/${ch.id}`}
                  className="block rounded-k-card border border-surface-border bg-surface-card p-3.5 hover:border-brand-primary/50"
                >
                  <div className="font-bold text-sm text-ink-primary">{ch.title}</div>
                  <div className="mt-1 text-xs text-ink-gray">
                    {ch.sport_category} · Target: {ch.target_value} {ch.goal_metric}
                  </div>
                </Link>
              ))}
            </div>
          )}
        </div>
      </div>

      <ModalDialog
        open={editOpen}
        onClose={() => setEditOpen(false)}
        title="Edit Club"
        footer={
          <>
            <KinetraButton variant="outline" onClick={() => setEditOpen(false)}>
              Cancel
            </KinetraButton>
            <KinetraButton onClick={() => void handleUpdateClub()}>Save</KinetraButton>
          </>
        }
      >
        <div className="space-y-3">
          <KinetraInput
            label="Club Name"
            value={editName}
            onChange={(e) => setEditName(e.target.value)}
          />
          <KinetraTextarea
            label="Description"
            value={editDesc}
            onChange={(e) => setEditDesc(e.target.value)}
          />
        </div>
      </ModalDialog>

      <ConfirmDialog
        open={archiveConfirm}
        onClose={() => setArchiveConfirm(false)}
        onConfirm={() => void handleArchiveClub()}
        title="Archive this club?"
        description="Archived clubs are removed from active discovery."
        confirmLabel="Archive Club"
        tone="danger"
      />
    </div>
  );
}

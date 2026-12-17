import { useState, type FormEvent } from 'react';
import { Link, useSearchParams } from 'react-router-dom';
import { api } from '../api';
import { useNotify, useSession } from '../app-context';
import { Empty, Loading, PageHeader, ROLES, useLoad } from '../components/ui';
import type { PlayerListItem, Team } from '../types';

const FILTERS = [
  { value: 'all', label: 'Все игроки' },
  { value: 'free', label: 'Без команды' },
  { value: 'teams', label: 'В командах' },
];


export default function PlayersPage() {
  const { data, error, reload } = useLoad(() => api.get<PlayerListItem[]>('/players'), []);
  const teams = useLoad(() => api.get<Team[]>('/teams'), []);
  const { myTeam, requests, reload: reloadSession } = useSession();
  const notify = useNotify();
  const [params, setParams] = useSearchParams();
  const [q, setQ] = useState('');
  const [inviting, setInviting] = useState<number | null>(null);
  const [form, setForm] = useState({ role: 'rifler', message: '' });
  const filter = params.get('show') ?? (params.get('free') === '1' ? 'free' : 'all');

  const myTeamInfo = teams.data?.find((t) => t.teamId === myTeam?.teamId);
  const canInvite = !!myTeam?.captain && !!myTeamInfo && myTeamInfo.openSlots > 0;

  const list = (data ?? [])
    .filter((p) => filter === 'free' ? p.teamId == null : filter === 'teams' ? p.teamId != null : true)
    .filter((p) => `${p.nickname} ${p.login} ${p.teamName ?? ''} ${p.role ?? ''}`.toLowerCase().includes(q.toLowerCase()));

  const invited = new Set(requests.filter((r) => r.kind === 'invitation' && r.status === 'pending' && r.direction === 'outgoing').map((r) => r.playerId));
  const applied = new Set(requests.filter((r) => r.kind === 'application' && r.status === 'pending' && r.direction === 'incoming').map((r) => r.playerId));

  async function submitInvite(e: FormEvent, playerId: number) {
    e.preventDefault();
    try {
      await api.post('/teams/my/invitations', { playerId, ...form });
      notify.ok('Приглашение отправлено');
      setInviting(null); setForm({ role: 'rifler', message: '' });
      await reloadSession(); reload();
    } catch (err) { notify.fail(err); }
  }

  return (
    <>
      <PageHeader title="Игроки" subtitle="Нажмите на ник, чтобы посмотреть статистику">
        <select className="filter" value={filter} onChange={(e) => setParams(e.target.value === 'all' ? {} : { show: e.target.value })}>
          {FILTERS.map((f) => <option key={f.value} value={f.value}>{f.label}</option>)}
        </select>
        <input style={{ width: 240 }} placeholder="Ник, логин или команда" value={q} onChange={(e) => setQ(e.target.value)} />
      </PageHeader>
      {myTeam?.captain && myTeamInfo && !canInvite && (
        <p className="note">В вашей команде уже пять игроков - приглашать больше некого. Освободится место, и кнопки вернутся.</p>
      )}
      {error && <Empty>{error}</Empty>}
      {!data && !error && <Loading />}
      {data && (
        <div className="card">
          <table>
            <thead><tr><th>Игрок</th><th>Логин</th><th>Команда</th><th>Роль</th>{canInvite && <th></th>}</tr></thead>
            <tbody>
              {list.map((p) => (
                <tr key={p.playerId}>
                  <td><Link to={`/players/${p.playerId}`}>{p.nickname}</Link> {p.captain && <span title="Капитан">👑</span>}</td>
                  <td className="muted">{p.login}</td>
                  <td>
                    {p.teamName
                      ? <><span className="tag">{p.teamTag}</span> {p.teamName}{p.teamId === myTeam?.teamId && <span className="mine"> (ваша)</span>}</>
                      : <span className="free">свободный агент</span>}
                  </td>
                  <td>{p.role ? <span className="tag">{p.role}</span> : '-'}</td>
                  {canInvite && (
                    <td className="num">
                      {p.teamId != null ? null
                        : applied.has(p.playerId) ? <Link to="/requests" className="small">просится к вам</Link>
                        : invited.has(p.playerId) ? <span className="muted small">приглашён</span>
                        : inviting === p.playerId ? (
                          <form className="row inline-invite" onSubmit={(e) => submitInvite(e, p.playerId)}>
                            <select value={form.role} onChange={(e) => setForm({ ...form, role: e.target.value })}>{ROLES.map((r) => <option key={r}>{r}</option>)}</select>
                            <input placeholder="Сообщение (до 255 знаков)" maxLength={255} value={form.message} onChange={(e) => setForm({ ...form, message: e.target.value })} />
                            <button className="small">Отправить</button>
                            <button type="button" className="ghost small" onClick={() => setInviting(null)}>Отмена</button>
                          </form>
                        ) : <button className="small ghost" onClick={() => setInviting(p.playerId)}>Позвать</button>}
                    </td>
                  )}
                </tr>
              ))}
            </tbody>
          </table>
          {list.length === 0 && <Empty>Никого не нашли</Empty>}
        </div>
      )}
    </>
  );
}

import { useState, type FormEvent } from 'react';
import { Link, useParams } from 'react-router-dom';
import { api } from '../api';
import { useConfirm, useNotify, useSession } from '../app-context';
import MatchCard from '../components/MatchCard';
import ResultForm from '../components/ResultForm';
import { Empty, formatDate, Loading, PageHeader, StatusBadge, stageTitle, useLoad } from '../components/ui';
import { useTopic, type UpdateEvent } from '../live';
import type { Match, MatchResult, Registration, TeamRef, Tournament } from '../types';

async function loadAll(id: number) {
  const [tournament, registrations, matches] = await Promise.all([
    api.get<Tournament>(`/tournaments/${id}`),
    api.get<Registration[]>(`/tournaments/${id}/registrations`),
    api.get<Match[]>(`/tournaments/${id}/matches`),
  ]);
  const found = await Promise.all(matches.map((m) => api.get<MatchResult | undefined>(`/matches/${m.matchId}/result`)));
  const results: Record<number, MatchResult> = {};
  found.forEach((r, i) => { if (r) results[matches[i].matchId] = r; });
  return { tournament, registrations, matches, results };
}


export default function TournamentPage() {
  const id = Number(useParams().id);
  const { login, myTeam } = useSession();
  const notify = useNotify();
  const confirm = useConfirm();
  const { data, error, reload } = useLoad(() => loadAll(id), [id]);
  const live = useTopic<UpdateEvent>('/topic/updates', () => reload());
  const [editing, setEditing] = useState(false);
  const [edit, setEdit] = useState({ name: '', description: '' });
  const [resultFor, setResultFor] = useState<Match | null>(null);

  const active = data?.tournament.status === 'active';
  const remaining = useLoad(() => (active ? api.get<TeamRef[]>(`/tournaments/${id}/remaining-teams`) : Promise.resolve([])),
    [id, active, data?.matches.length, data?.registrations.length]);
  const opponent = useLoad(() => (active && myTeam ? api.get<TeamRef | undefined>(`/tournaments/${id}/next-opponent?teamId=${myTeam.teamId}`) : Promise.resolve(undefined)),
    [id, active, myTeam?.teamId, data?.matches.length]);

  if (error) return <Empty>{error}</Empty>;
  if (!data) return <Loading />;
  const { tournament: t, registrations, matches, results } = data;
  const organizer = t.creatorLogin === login;
  const alreadyIn = !!myTeam && registrations.some((r) => r.teamId === myTeam.teamId);
  const champion = registrations.find((r) => r.status === 'champion');

  async function run(action: () => Promise<unknown>, okText: string) {
    try { await action(); notify.ok(okText); reload(); } catch (e) { notify.fail(e); }
  }

  async function saveEdit(e: FormEvent) {
    e.preventDefault();
    await run(() => api.put(`/tournaments/${id}`, edit), 'Турнир обновлён');
    setEditing(false);
  }


  const firstRound = matches.filter((m) => m.stage === 'round_1').length;
  const totalRounds = firstRound > 0 ? Math.round(Math.log2(firstRound * 2)) : undefined;


  const stages: { stage: string | null; items: Match[] }[] = [];
  [...matches].sort((x, y) => x.matchId - y.matchId).forEach((m) => {
    const g = stages.find((s) => s.stage === m.stage);
    if (g) g.items.push(m); else stages.push({ stage: m.stage, items: [m] });
  });

  return (
    <>
      <PageHeader title={t.name} subtitle={t.description ?? undefined}>
        {t.status !== 'finished' && (
            <span className={`live ${live ? 'on' : ''}`}><span className="dot" />{live ? 'обновляется онлайн' : 'нет связи'}</span>
        )}
        <StatusBadge status={t.status} />
      </PageHeader>

      <div className="row muted small" style={{ marginBottom: 18, gap: 22 }}>
        <span>📅 Начало: {formatDate(t.startDate)}</span>
        <span>👤 Организатор: {t.creatorLogin}</span>
        <span>🏆 Олимпийская система</span>
      </div>

      {champion && (
        <div className="champion"><span className="trophy">🏆</span><div><div className="muted small">ЧЕМПИОН ТУРНИРА</div><h3><Link to={`/teams/${champion.teamId}`}>{champion.teamName}</Link></h3></div></div>
      )}

      <div className="row" style={{ marginBottom: 22 }}>
        {t.status === 'planned' && myTeam?.captain && !alreadyIn && (
          <button onClick={() => run(() => api.post(`/tournaments/${id}/registrations`, { teamId: myTeam.teamId }), 'Заявка подана')}>
            Подать заявку: {myTeam.name}
          </button>
        )}
        {t.status === 'planned' && alreadyIn && <span className="badge green">Ваша команда подала заявку</span>}
        {t.status === 'planned' && alreadyIn && myTeam?.captain && (
          <button className="ghost" onClick={async () => {
            if (await confirm({ title: 'Отозвать заявку?', text: 'Команда уйдёт из списка участников, состав снова можно будет менять.', confirmText: 'Отозвать', danger: true })) {
              await run(() => api.del(`/tournaments/${id}/registrations/${myTeam.teamId}`), 'Заявка отозвана');
            }
          }}>Отозвать заявку</button>
        )}
        {organizer && t.status === 'planned' && (
          <button onClick={() => run(() => api.post(`/tournaments/${id}/start`), 'Турнир запущен, сетка сформирована')}>▶ Запустить турнир</button>
        )}
        {organizer && t.status === 'planned' && <span className="muted small">Допущенных команд должно быть 2, 4, 8, 16... (сейчас {registrations.filter((r) => r.status === 'approved').length})</span>}
        {organizer && t.status !== 'finished' && (
          <button className="ghost" onClick={() => { setEdit({ name: t.name, description: t.description ?? '' }); setEditing(!editing); }}>Редактировать</button>
        )}
        {active && opponent.data && <span className="badge blue">Следующий соперник: {opponent.data.name}</span>}
      </div>

      {editing && (
        <form className="card form" style={{ marginBottom: 22 }} onSubmit={saveEdit}>
          <label>Название<input value={edit.name} onChange={(e) => setEdit({ ...edit, name: e.target.value })} required /></label>
          <label>Описание<textarea rows={2} value={edit.description} onChange={(e) => setEdit({ ...edit, description: e.target.value })} /></label>
          <div><button>Сохранить</button></div>
        </form>
      )}

      {resultFor && (
        <div className="modal-backdrop" onClick={() => setResultFor(null)}>
          <div className="modal wide-modal" role="dialog" aria-modal onClick={(e) => e.stopPropagation()}>
            <div className="card-title">
              <h2>Результат: {resultFor.teamAName} - {resultFor.teamBName}</h2>
              <button className="ghost small" onClick={() => setResultFor(null)}>Закрыть</button>
            </div>
            <ResultForm match={resultFor} onDone={() => { setResultFor(null); reload(); }} />
          </div>
        </div>
      )}

      <div className="two">
        <div className="card">
          <div className="card-title"><h2>Турнирная сетка</h2></div>
          {matches.length === 0
            ? <Empty>{t.status === 'planned' ? 'Сетка появится после запуска турнира' : 'Матчей нет'}</Empty>
            : (
              <div className="bracket">
                {stages.map((g) => (
                  <div className="round" key={g.stage ?? 'none'}>
                    <h2>{stageTitle(g.stage, totalRounds)}</h2>
                    <div className="round-body">
                      {g.items.map((m) => (
                        <MatchCard key={m.matchId} match={m} result={results[m.matchId]} organizer={organizer} onResult={(match) => setResultFor(match)}
                          mine={!!myTeam && (m.teamAId === myTeam.teamId || m.teamBId === myTeam.teamId)} />
                      ))}
                    </div>
                  </div>
                ))}
              </div>
            )}
        </div>

        <div className="stack">
          <div className="card">
            <div className="card-title"><h2>Заявки</h2><span className="muted small">{registrations.length}</span></div>
            {registrations.length === 0 ? <Empty>Пока нет заявок</Empty> : (
              <table><tbody>
                {registrations.map((r) => (
                  <tr key={r.registrationId}><td><Link to={`/teams/${r.teamId}`}>{r.teamName}</Link></td><td className="num"><StatusBadge status={r.status} /></td></tr>
                ))}
              </tbody></table>
            )}
          </div>
          {active && (
            <div className="card">
              <div className="card-title"><h2>Остались в борьбе</h2></div>
              <div className="row">{(remaining.data ?? []).map((tm) => <Link key={tm.teamId} to={`/teams/${tm.teamId}`} className="badge orange">{tm.name}</Link>)}</div>
            </div>
          )}
        </div>
      </div>
    </>
  );
}

import { useState, type FormEvent } from 'react';
import { Link } from 'react-router-dom';
import { api } from '../api';
import { useConfirm, useNotify, useSession } from '../app-context';
import { Empty, Loading, PageHeader, ROLES, useLoad } from '../components/ui';
import type { Member, Team } from '../types';

const LINEUP = 5;

function Slots({ count }: { count: number }) {
  return <span className="slots" aria-hidden>{Array.from({ length: LINEUP }, (_, i) => <i key={i} className={i < count ? 'filled' : ''} />)}</span>;
}


export default function TeamsPage() {
  const { myTeam, me, reload: reloadSession } = useSession();
  const notify = useNotify();
  const confirm = useConfirm();
  const teams = useLoad(() => api.get<Team[]>('/teams'), []);
  const [openId, setOpenId] = useState<number | null>(null);
  const roster = useLoad(() => (openId ? api.get<Member[]>(`/teams/${openId}/members`) : Promise.resolve([] as Member[])), [openId]);
  const myRoster = useLoad(() => (myTeam ? api.get<Member[]>(`/teams/${myTeam.teamId}/members`) : Promise.resolve([] as Member[])), [myTeam?.teamId]);

  const [create, setCreate] = useState({ name: '', tag: '', captainRole: 'igl' });
  const [edit, setEdit] = useState<{ name: string; tag: string } | null>(null);
  const [applyTo, setApplyTo] = useState<number | null>(null);
  const [application, setApplication] = useState({ role: 'rifler', message: '' });

  async function run(action: () => Promise<unknown>, okText: string) {
    try { await action(); notify.ok(okText); teams.reload(); myRoster.reload(); roster.reload(); await reloadSession(); return true; }
    catch (e) { notify.fail(e); return false; }
  }

  async function submitCreate(e: FormEvent) {
    e.preventDefault();
    if (await run(() => api.post('/teams', create), 'Команда создана')) setCreate({ name: '', tag: '', captainRole: 'igl' });
  }
  async function submitApply(e: FormEvent, teamId: number) {
    e.preventDefault();
    if (await run(() => api.post(`/teams/${teamId}/applications`, application), 'Заявка отправлена капитану')) {
      setApplyTo(null); setApplication({ role: 'rifler', message: '' });
    }
  }
  async function submitEdit(e: FormEvent) {
    e.preventDefault();
    if (edit && await run(() => api.put('/teams/my', edit), 'Команда обновлена')) setEdit(null);
  }
  async function disband() {
    const ok = await confirm({ title: 'Расформировать команду?', text: 'Все игроки выйдут из состава, приглашения и заявки будут закрыты. Вернуть команду нельзя.', confirmText: 'Расформировать', danger: true });
    if (ok) await run(() => api.del('/teams/my'), 'Команда расформирована');
  }
  async function leave() {
    const ok = await confirm({ title: 'Покинуть команду?', text: `Вы выйдете из ${myTeam?.name}. Вернуться можно будет только по приглашению или заявке.`, confirmText: 'Покинуть', danger: true });
    if (ok) await run(() => api.post('/teams/my/leave'), 'Вы покинули команду');
  }
  async function kick(m: Member) {
    const ok = await confirm({ title: `Исключить ${m.nickname}?`, text: 'Игрок покинет команду и станет свободным агентом.', confirmText: 'Исключить', danger: true });
    if (ok) await run(() => api.del(`/teams/my/members/${m.playerId}`), 'Игрок исключён');
  }
  async function makeCaptain(m: Member) {
    const ok = await confirm({ title: `Передать капитанство игроку ${m.nickname}?`, text: 'Вы останетесь в команде обычным игроком. Управлять составом сможет только новый капитан.', confirmText: 'Передать' });
    if (ok) await run(() => api.post('/teams/my/captain', { playerId: m.playerId }), 'Капитанство передано');
  }

  /** Состав с пустыми строками на месте недостающих игроков основного состава. */
  const rosterTable = (list: Member[] | null, mine: boolean, team?: Team) => {
    if (!list) return <Loading />;
    const vacant = Math.max(0, LINEUP - list.length);
    const canApply = !mine && !!me && !myTeam && !!team && team.openSlots > 0;
    return (
      <table className="roster"><tbody>
        {list.map((m) => (
          <tr key={m.playerId}>
            <td><Link to={`/players/${m.playerId}`}>{m.nickname}</Link> {m.captain && <span title="Капитан">👑</span>}</td>
            <td className="muted">{m.login}</td>
            <td className="num"><span className="tag">{m.role}</span></td>
            {mine && myTeam?.captain && (
              <td className="num">
                {!m.captain && (
                  <span className="row member-actions">
                    <button className="ghost small icon" title="Передать капитанство" onClick={() => makeCaptain(m)}>👑</button>
                    <button className="danger small icon" title="Исключить из команды" onClick={() => kick(m)}>✕</button>
                  </span>
                )}
              </td>
            )}
          </tr>
        ))}
        {Array.from({ length: vacant }, (_, i) => (
          <tr className="vacant" key={`v${i}`}>
            <td colSpan={mine && myTeam?.captain ? 3 : 2}>свободное место</td>
            <td className="num">
              {canApply && i === 0 && <button className="small" onClick={() => setApplyTo(team!.teamId)}>Подать заявку</button>}
              {mine && myTeam?.captain && i === 0 && <Link to="/players?show=free" className="small">Найти игрока</Link>}
            </td>
          </tr>
        ))}
      </tbody></table>
    );
  };

  const editChanged = !!edit && !!myTeam && (edit.name.trim() !== myTeam.name || edit.tag.trim() !== myTeam.tag);
  const myTeamInfo = teams.data?.find((t) => t.teamId === myTeam?.teamId);

  return (
    <>
      <PageHeader title="Команды" subtitle="Основной состав - пять игроков. В команды, где не хватает игроков, можно подать заявку" />
      <div className="two">
        <div className="stack">
          {teams.error && <Empty>{teams.error}</Empty>}
          {!teams.data && !teams.error && <Loading />}
          {teams.data?.length === 0 && <Empty>Активных команд пока нет</Empty>}
          {teams.data?.map((t) => (
            <div className="card" key={t.teamId}>
              <div className="card-title" style={{ marginBottom: openId === t.teamId || applyTo === t.teamId ? 14 : 0 }}>
                <div>
                  <h3><span className="tag">{t.tag}</span> <Link to={`/teams/${t.teamId}`}>{t.name}</Link> {myTeam?.teamId === t.teamId && <span className="badge orange">моя</span>}</h3>
                  <p className="muted small">
                    <Slots count={t.membersCount} />
                    {t.openSlots > 0
                      ? <span className="badge orange">не хватает {t.openSlots}</span>
                      : <span className="badge green">состав полный</span>}
                    {' '}Капитан: {t.captainNickname ?? '-'} · игроков: {t.membersCount}
                  </p>
                </div>
                <div className="row">
                  {me && !myTeam && t.openSlots > 0 && applyTo !== t.teamId && (
                    <button className="small" onClick={() => { setApplyTo(t.teamId); setOpenId(t.teamId); }}>Подать заявку</button>
                  )}
                  <button className="ghost small" onClick={() => setOpenId(openId === t.teamId ? null : t.teamId)}>{openId === t.teamId ? 'Скрыть' : 'Состав'}</button>
                </div>
              </div>
              {applyTo === t.teamId && (
                <form className="form cols" onSubmit={(e) => submitApply(e, t.teamId)} style={{ marginBottom: 14 }}>
                  <label>Желаемая роль<select value={application.role} onChange={(e) => setApplication({ ...application, role: e.target.value })}>{ROLES.map((r) => <option key={r}>{r}</option>)}</select></label>
                  <label>Сообщение капитану<input maxLength={255} value={application.message} onChange={(e) => setApplication({ ...application, message: e.target.value })} /></label>
                  <div className="wide row"><button>Отправить заявку</button><button type="button" className="ghost" onClick={() => setApplyTo(null)}>Отмена</button></div>
                </form>
              )}
              {openId === t.teamId && rosterTable(roster.data, false, t)}
            </div>
          ))}
        </div>

        <div className="stack">
          {!me && <div className="card"><Empty>У этой учётной записи нет игрового профиля - создавать команды нельзя.</Empty></div>}
          {me && !myTeam && (
            <form className="card form" onSubmit={submitCreate}>
              <h2>Создать команду</h2>
              <p className="muted small">Вы станете капитаном автоматически. Игроков в команду вы сможете пригласить, а они - принять приглашение.</p>
              <label>Название<input value={create.name} onChange={(e) => setCreate({ ...create, name: e.target.value })} required /></label>
              <div className="form cols">
                <label>Тег<input value={create.tag} onChange={(e) => setCreate({ ...create, tag: e.target.value })} required maxLength={16} /></label>
                <label>Ваша роль<select value={create.captainRole} onChange={(e) => setCreate({ ...create, captainRole: e.target.value })}>{ROLES.map((r) => <option key={r}>{r}</option>)}</select></label>
              </div>
              <button>Создать</button>
            </form>
          )}
          {myTeam && (
            <div className="card stack">
              <div className="card-title" style={{ marginBottom: 0 }}><h2>Моя команда</h2><span className="tag">{myTeam.tag}</span></div>
              <h3>{myTeam.name}</h3>
              {myTeamInfo && myTeamInfo.openSlots > 0 && (
                <div className="callout">
                  В команде {myTeamInfo.membersCount} из {LINEUP} игроков - не хватает {myTeamInfo.openSlots}.
                  {myTeam.captain
                    ? <> <Link to="/players?show=free">Найти игроков</Link> · <Link to="/requests">Приглашения и заявки</Link></>
                    : ' Капитан ищет игроков.'}
                </div>
              )}
              {rosterTable(myRoster.data, true)}
              {!myTeam.captain && <div className="row"><button className="danger" onClick={leave}>Покинуть команду</button></div>}
              {myTeam.captain && (
                edit ? (
                  <form className="form cols" onSubmit={submitEdit}>
                    <label>Название<input value={edit.name} onChange={(e) => setEdit({ ...edit, name: e.target.value })} required /></label>
                    <label>Тег<input value={edit.tag} onChange={(e) => setEdit({ ...edit, tag: e.target.value })} required /></label>
                    <div className="wide row"><button disabled={!editChanged}>Сохранить</button><button type="button" className="ghost" onClick={() => setEdit(null)}>Отмена</button></div>
                  </form>
                ) : (
                  <div className="row">
                    <button className="ghost" onClick={() => setEdit({ name: myTeam.name, tag: myTeam.tag })}>Изменить название/тег</button>
                    <button className="danger" onClick={disband}>Расформировать</button>
                  </div>
                )
              )}
              {myTeam.captain && <p className="muted small">Капитан не может выйти из команды: сначала передайте капитанство другому игроку или расформируйте команду.</p>}
            </div>
          )}
        </div>
      </div>
    </>
  );
}

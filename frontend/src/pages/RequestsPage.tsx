import { useState, type FormEvent } from 'react';
import { Link } from 'react-router-dom';
import { api } from '../api';
import { useNotify, useSession } from '../app-context';
import { Empty, formatDateTime, PageHeader, ROLES, useLoad } from '../components/ui';
import type { Team, TeamRequest } from '../types';

const STATUS_TEXT: Record<string, string> = { accepted: 'принято', declined: 'отклонено', cancelled: 'отозвано' };
const STATUS_KIND: Record<string, string> = { accepted: 'green', declined: 'red', cancelled: 'gray' };


export default function RequestsPage() {
  const { myTeam, requests, reload } = useSession();
  const notify = useNotify();
  const teams = useLoad(() => api.get<Team[]>('/teams'), [myTeam?.teamId, requests.length]);
  const full = (teams.data?.find((t) => t.teamId === myTeam?.teamId)?.openSlots ?? 1) === 0;
  const [invite, setInvite] = useState({ playerLogin: '', role: 'rifler', message: '' });

  async function act(r: TeamRequest, action: 'accept' | 'decline' | 'cancel', okText: string) {
    try {
      await api.post(`/team-requests/${r.requestId}/${action}`);
      notify.ok(okText);
      await reload();
    } catch (e) { notify.fail(e); await reload(); }
  }

  async function submitInvite(e: FormEvent) {
    e.preventDefault();
    try {
      await api.post('/teams/my/invitations', invite);
      notify.ok('Приглашение отправлено');
      setInvite({ playerLogin: '', role: 'rifler', message: '' });
      await reload();
    } catch (err) { notify.fail(err); }
  }

  const incoming = requests.filter((r) => r.status === 'pending' && r.direction === 'incoming');
  const outgoing = requests.filter((r) => r.status === 'pending' && r.direction === 'outgoing');
  const history = requests.filter((r) => r.status !== 'pending');

  /** Подпись запроса с точки зрения пользователя. */
  function title(r: TeamRequest) {
    if (r.kind === 'invitation') {
      return r.direction === 'incoming'
        ? <>Команда <b>{r.teamName}</b> <span className="tag">{r.teamTag}</span> приглашает вас</>
        : <>Приглашение игроку <b>{r.playerNickname}</b> <span className="muted">({r.playerLogin})</span></>;
    }
    return r.direction === 'incoming'
      ? <>Заявка от <b>{r.playerNickname}</b> <span className="muted">({r.playerLogin})</span></>
      : <>Ваша заявка в команду <b>{r.teamName}</b> <span className="tag">{r.teamTag}</span></>;
  }

  const details = (r: TeamRequest) => (
    <p className="muted small">
      {r.role && <>роль: <span className="tag">{r.role}</span> · </>}
      {formatDateTime(r.creationTime)}
      {r.message && <> · «{r.message}»</>}
    </p>
  );

  return (
    <>
      <PageHeader title="Приглашения и заявки" subtitle="В команду можно попасть только по согласию обеих сторон: капитан приглашает - игрок принимает; игрок подаёт заявку - капитан принимает" />
      <div className="two">
        <div className="stack">
          <div className="card">
            <div className="card-title"><h2>Ждут вашего ответа</h2></div>
            {incoming.length === 0 && <Empty>Пока тихо: никто не звал и не просился</Empty>}
            {incoming.map((r) => (
              <div className="request" key={r.requestId}>
                <div>{title(r)}{details(r)}</div>
                <div className="row">
                  <button onClick={() => act(r, 'accept', r.kind === 'invitation' ? 'Вы вступили в команду' : 'Игрок принят в команду')}>Принять</button>
                  <button className="ghost" onClick={() => act(r, 'decline', 'Отклонено')}>Отклонить</button>
                </div>
              </div>
            ))}
          </div>

          <div className="card">
            <div className="card-title"><h2>Отправлено, ждут ответа</h2></div>
            {outgoing.length === 0 && <Empty>Вы никому ничего не отправляли</Empty>}
            {outgoing.map((r) => (
              <div className="request" key={r.requestId}>
                <div>{title(r)}{details(r)}</div>
                <button className="ghost small" onClick={() => act(r, 'cancel', 'Отозвано')}>Отозвать</button>
              </div>
            ))}
          </div>

          {history.length > 0 && (
            <div className="card">
              <div className="card-title"><h2>История</h2></div>
              {history.map((r) => (
                <div className="request" key={r.requestId}>
                  <div>{title(r)}{details(r)}</div>
                  <span className={`badge ${STATUS_KIND[r.status]}`}>{STATUS_TEXT[r.status]}</span>
                </div>
              ))}
            </div>
          )}
        </div>

        <div className="stack">
          {myTeam?.captain && full ? (
            <div className="card stack"><h2>Состав собран</h2><p className="muted small">В команде уже пять игроков, приглашать больше некого.</p></div>
          ) : myTeam?.captain ? (
            <form className="card form" onSubmit={submitInvite}>
              <h2>Пригласить игрока</h2>
              <p className="muted small">
                Логин игрока можно посмотреть в <Link to="/players?show=free">списке игроков без команды</Link> - там же есть кнопка «Пригласить».
              </p>
              <label>Логин игрока<input value={invite.playerLogin} onChange={(e) => setInvite({ ...invite, playerLogin: e.target.value })} required /></label>
              <label>Роль в команде<select value={invite.role} onChange={(e) => setInvite({ ...invite, role: e.target.value })}>{ROLES.map((r) => <option key={r}>{r}</option>)}</select></label>
              <label>Сообщение (необязательно)<input value={invite.message} maxLength={255} onChange={(e) => setInvite({ ...invite, message: e.target.value })} /></label>
              <button>Отправить приглашение</button>
            </form>
          ) : (
            <div className="card stack">
              <h2>{myTeam ? 'Вы в команде' : 'Вы без команды'}</h2>
              {myTeam
                ? <p className="muted small">Приглашать игроков и рассматривать заявки может только капитан команды «{myTeam.name}».</p>
                : <p className="muted small">Найдите команду, в которой не хватает игроков, и <Link to="/teams">подайте заявку</Link> - или дождитесь приглашения от капитана.</p>}
            </div>
          )}
        </div>
      </div>
    </>
  );
}

import { Link, useParams } from 'react-router-dom';
import { api } from '../api';
import { Empty, Loading, PageHeader, StatusBadge, stageTitle, useLoad } from '../components/ui';
import type { Member, TeamCard } from '../types';


export default function TeamPage() {
  const id = Number(useParams().id);
  const card = useLoad(() => api.get<TeamCard>(`/teams/${id}/card`), [id]);
  const roster = useLoad(() => api.get<Member[]>(`/teams/${id}/members`), [id]);
  const c = card.data;

  return (
    <>
      <PageHeader title={c ? `${c.team.name}` : 'Команда'} subtitle={c ? `тег: ${c.team.tag} · капитан: ${c.team.captainNickname ?? '-'}` : ''}>
        <Link to="/teams"><button className="ghost">← К командам</button></Link>
      </PageHeader>
      {card.error && <Empty>{card.error}</Empty>}
      {!c && !card.error && <Loading />}
      {c && (
        <div className="two">
          <div className="stack">
            <div className="card">
              <div className="card-title"><h2>Состав</h2><span className="muted small">{c.team.membersCount} из 5</span></div>
              {!c.team.active && <p className="muted small">Команда распущена</p>}
              {roster.data?.length === 0 && <Empty>В команде сейчас никого нет</Empty>}
              <table><tbody>
                {roster.data?.map((m) => (
                  <tr key={m.playerId}>
                    <td><Link to={`/players/${m.playerId}`}>{m.nickname}</Link> {m.captain && <span title="Капитан">👑</span>}</td>
                    <td className="muted small">{m.login}</td>
                    <td className="muted small">{m.role}</td>
                  </tr>
                ))}
              </tbody></table>
              {c.team.active && c.team.openSlots > 0 && <p className="small"><span className="badge orange">не хватает {c.team.openSlots}</span></p>}
            </div>
            <div className="card">
              <div className="card-title"><h2>Турниры</h2></div>
              {c.tournaments.length === 0 && <Empty>Пока не участвовала в турнирах</Empty>}
              <table><tbody>
                {c.tournaments.map((t) => (
                  <tr key={t.tournamentId}>
                    <td><Link to={`/tournaments/${t.tournamentId}`}>{t.tournamentName}</Link></td>
                    <td className="num"><StatusBadge status={t.registrationStatus} /></td>
                  </tr>
                ))}
              </tbody></table>
            </div>
          </div>
          <div className="card">
            <div className="card-title"><h2>Матчи</h2></div>
            {c.matches.length === 0 && <Empty>Матчей ещё не было</Empty>}
            {c.matches.map((m) => (
              <div className="request" key={m.matchId}>
                <div>
                  <b>{m.opponentId ? <Link to={`/teams/${m.opponentId}`}>{m.opponentName}</Link> : 'Ожидает соперника'}</b>
                  <p className="muted small"><Link to={`/tournaments/${m.tournamentId}`}>{m.tournamentName}</Link> · {stageTitle(m.stage)}</p>
                </div>
                {m.result
                  ? <span className={`badge ${m.result === 'win' ? 'green' : 'gray'}`}>{m.result === 'win' ? 'победа' : 'поражение'} {m.ownScore}:{m.opponentScore}</span>
                  : <span className="badge blue">не сыгран</span>}
              </div>
            ))}
          </div>
        </div>
      )}
    </>
  );
}

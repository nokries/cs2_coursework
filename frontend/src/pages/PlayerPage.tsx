import { Link, useParams } from 'react-router-dom';
import { api } from '../api';
import StatsView from '../components/StatsView';
import { Empty, formatDate, Loading, PageHeader, useLoad } from '../components/ui';
import type { PlayerCard } from '../types';


export default function PlayerPage() {
  const id = Number(useParams().id);
  const card = useLoad(() => api.get<PlayerCard>(`/players/${id}/card`), [id]);
  const c = card.data;

  return (
    <>
      <PageHeader title={c?.nickname ?? 'Игрок'} subtitle={c ? `логин: ${c.login}` : ''}>
        <Link to="/players"><button className="ghost">← К списку</button></Link>
      </PageHeader>
      <div className="two">
        <StatsView playerId={id} />
        <div className="stack">
          <div className="card">
            <div className="card-title"><h2>Сейчас в команде</h2></div>
            {card.error && <Empty>{card.error}</Empty>}
            {!c && !card.error && <Loading />}
            {c && (c.currentTeam ? (
              <div>
                <h3><span className="tag">{c.currentTeam.teamTag}</span> {c.currentTeam.teamName} {c.currentTeam.captain && <span title="Капитан">👑</span>}</h3>
                <p className="muted small">{c.currentTeam.role && <>роль: {c.currentTeam.role} · </>}с {formatDate(c.currentTeam.joinTime)}</p>
              </div>
            ) : <p className="free">Свободный агент: ищет команду</p>)}
          </div>
          <div className="card">
            <div className="card-title"><h2>Прошлые команды</h2></div>
            {c && c.history.length === 0 && <Empty>Других команд не было</Empty>}
            {c?.history.map((h, i) => (
              <div className="request" key={i}>
                <div>
                  <b><span className="tag">{h.teamTag}</span> {h.teamName}</b>
                  <p className="muted small">{h.role && <>{h.role} · </>}{formatDate(h.joinTime)} - {formatDate(h.leaveTime)}</p>
                </div>
                {h.captain && <span title="Был капитаном">👑</span>}
              </div>
            ))}
          </div>
        </div>
      </div>
    </>
  );
}

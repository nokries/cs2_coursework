import { Link } from 'react-router-dom';
import { api } from '../api';
import { Empty, Loading, useLoad } from './ui';
import type { PlayerStats } from '../types';


export default function StatsView({ playerId }: { playerId: number }) {
  const { data, error } = useLoad(() => api.get<PlayerStats>(`/players/${playerId}/statistics`), [playerId]);
  if (error) return <Empty>{error}</Empty>;
  if (!data) return <Loading />;

  const tile = (label: string, value: string | number) => (
    <div className="stat"><div className="v">{value}</div><div className="l">{label}</div></div>
  );
  return (
    <div className="stack">
      <div className="card">
        <div className="card-title"><h2>{data.nickname}</h2></div>
        <div className="stat-grid">
          {tile('Игр', data.gamesPlayed)}{tile('Побед', data.wins)}{tile('Поражений', data.loses)}
          {tile('Винрейт', `${Math.round(data.winRate)}%`)}{tile('K/D', data.kdRatio.toFixed(2))}
          {tile('Убийств', data.kills)}{tile('Смертей', data.deaths)}{tile('Ассистов', data.assists)}
        </div>
        <div className="bar" style={{ marginTop: 16 }} title="Винрейт"><i style={{ width: `${Math.min(100, data.winRate)}%` }} /></div>
      </div>
      <div className="card">
        <div className="card-title"><h2>По турнирам</h2></div>
        {data.tournaments.length === 0 ? <Empty>Сыгранных матчей пока нет</Empty> : (
          <table>
            <thead><tr><th>Турнир</th><th className="num">Игр</th><th className="num">В</th><th className="num">П</th><th className="num">K</th><th className="num">D</th><th className="num">A</th></tr></thead>
            <tbody>
              {data.tournaments.map((t) => (
                <tr key={t.tournamentId}>
                  <td><Link to={`/tournaments/${t.tournamentId}`}>{t.tournamentName}</Link></td>
                  <td className="num">{t.gamesPlayed}</td><td className="num">{t.wins}</td><td className="num">{t.loses}</td>
                  <td className="num">{t.kills}</td><td className="num">{t.deaths}</td><td className="num">{t.assists}</td>
                </tr>
              ))}
            </tbody>
          </table>
        )}
      </div>
    </div>
  );
}

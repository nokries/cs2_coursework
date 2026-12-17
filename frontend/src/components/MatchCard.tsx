import { Link } from 'react-router-dom';
import { formatDateTime } from './ui';
import type { Match, MatchResult } from '../types';

interface Props {
  match: Match;
  result?: MatchResult;
  mine: boolean;
  organizer: boolean;
  onResult: (match: Match) => void;
}


export default function MatchCard({ match, result, mine, organizer, onResult }: Props) {
  const side = (name: string | null, id: number | null, score?: number) => {
    const cls = !result ? '' : result.winnerTeamId === id ? 'win' : 'lose';
    return (
      <div className={`side ${cls}`}>
        <span className={name ? '' : 'tbd'}>{name && id != null ? <Link to={`/teams/${id}`}>{name}</Link> : 'Ожидает соперника'}</span>
        {score !== undefined && <span className="score">{score}</span>}
      </div>
    );
  };

  return (
    <div className={`match ${mine ? 'mine' : ''}`}>
      {side(match.teamAName, match.teamAId, result?.teamAScore)}
      {side(match.teamBName, match.teamBId, result?.teamBScore)}
      <div className="meta">
        <span>{formatDateTime(match.scheduleTime)}</span>
        <span className="row" style={{ gap: 6 }}>
          {match.teamBId != null && !result && (
            <Link to={`/tournaments/${match.tournamentId}/matches/${match.matchId}/veto`}>Вето карт →</Link>
          )}
          {organizer && match.teamBId != null && !result && (
            <button className="ghost small" onClick={() => onResult(match)}>Результат</button>
          )}
          {result && <span>{result.durationMinutes} мин</span>}
        </span>
      </div>
    </div>
  );
}

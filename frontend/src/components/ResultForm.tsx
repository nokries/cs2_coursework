import { useState, type FormEvent } from 'react';
import { api } from '../api';
import { useNotify } from '../app-context';
import type { Match, MatchResult, Member } from '../types';

type Kda = { kills: string; deaths: string; assists: string };


export function cs2ScoreError(a: number, b: number): string | null {
  if (!Number.isInteger(a) || !Number.isInteger(b) || a < 0 || b < 0) return 'Введите целые числа раундов';
  if (a === b) return 'Ничьих в CS2 не бывает';
  const win = Math.max(a, b);
  const lose = Math.min(a, b);
  if (win === 13 && lose <= 11) return null;
  if (win >= 16 && (win - 13) % 3 === 0 && lose >= win - 4 && lose <= win - 2) return null;
  return `Счёт ${a}:${b} невозможен: победителю нужно 13 раундов (сопернику 0-11), в овертайме - 16:12-16:14, 19:15-19:17 и так далее`;
}


export default function ResultForm({ match, onDone }: { match: Match; onDone: () => void }) {
  const notify = useNotify();
  const [scoreA, setScoreA] = useState('13');
  const [scoreB, setScoreB] = useState('');
  const [duration, setDuration] = useState('40');
  const [withKda, setWithKda] = useState(false);
  const [rosters, setRosters] = useState<{ A: Member[]; B: Member[] } | null>(null);
  const [kda, setKda] = useState<Record<number, Kda>>({});
  const [busy, setBusy] = useState(false);

  const a = Number(scoreA);
  const b = Number(scoreB);
  const filled = scoreA !== '' && scoreB !== '';
  const scoreError = filled ? cs2ScoreError(a, b) : null;
  const winnerId = !filled || scoreError ? null : a > b ? match.teamAId : match.teamBId;
  const winnerName = !filled || scoreError ? null : a > b ? match.teamAName : match.teamBName;

  async function toggleKda(on: boolean) {
    setWithKda(on);
    if (on && !rosters && match.teamBId != null) {
      try {
        const [ra, rb] = await Promise.all([
          api.get<Member[]>(`/teams/${match.teamAId}/members`),
          api.get<Member[]>(`/teams/${match.teamBId}/members`),
        ]);
        setRosters({ A: ra, B: rb });
      } catch (e) { notify.fail(e); setWithKda(false); }
    }
  }

  const cell = (id: number) => kda[id] ?? { kills: '0', deaths: '0', assists: '0' };
  const setCell = (id: number, key: keyof Kda, value: string) => setKda({ ...kda, [id]: { ...cell(id), [key]: value } });

  async function submit(e: FormEvent) {
    e.preventDefault();
    if (winnerId == null) { notify.fail(new Error(scoreError ?? 'Введите счёт матча')); return; }
    setBusy(true);
    try {
      const players = withKda && rosters
        ? [...rosters.A, ...rosters.B].map((m) => ({
            playerId: m.playerId, kills: Number(cell(m.playerId).kills),
            deaths: Number(cell(m.playerId).deaths), assists: Number(cell(m.playerId).assists),
          }))
        : undefined;
      const r = await api.post<MatchResult>(`/matches/${match.matchId}/result`, {
        winnerTeamId: winnerId, teamAScore: a, teamBScore: b, durationMinutes: Number(duration), players,
      });
      notify.ok(r.championTeamId ? 'Результат сохранён - определён чемпион!' : 'Результат сохранён');
      onDone();
    } catch (err) { notify.fail(err); } finally { setBusy(false); }
  }

  const roster = (title: string, list: Member[]) => (
    <table className="small">
      <thead><tr><th>{title}</th><th>K</th><th>D</th><th>A</th></tr></thead>
      <tbody>
        {list.map((m) => (
          <tr key={m.playerId}>
            <td>{m.nickname}</td>
            {(['kills', 'deaths', 'assists'] as const).map((k) => (
              <td key={k}><input type="number" min={0} style={{ padding: '4px 6px', width: 62 }} value={cell(m.playerId)[k]} onChange={(e) => setCell(m.playerId, k, e.target.value)} /></td>
            ))}
          </tr>
        ))}
      </tbody>
    </table>
  );

  return (
    <form className="form" onSubmit={submit}>
      <div className="form cols" style={{ maxWidth: 560 }}>
        <label>{match.teamAName}<input type="number" min={0} max={99} value={scoreA} onChange={(e) => setScoreA(e.target.value)} required /></label>
        <label>{match.teamBName}<input type="number" min={0} max={99} value={scoreB} onChange={(e) => setScoreB(e.target.value)} required /></label>
        <label>Минут<input type="number" min={1} value={duration} onChange={(e) => setDuration(e.target.value)} required /></label>
      </div>
      <p className="small muted">Счёт карты в раундах: 13:0-13:11, при 12:12 - овертайм (16:12-16:14, 19:15-19:17...).</p>
      {scoreError && <p className="small" style={{ color: 'var(--danger, #c0392b)' }}>{scoreError}</p>}
      <p className="small">{winnerName ? <>Победитель: <b>{winnerName}</b></> : <span className="muted">Победитель определится по счёту</span>}</p>
      <label style={{ flexDirection: 'row', alignItems: 'center', textTransform: 'none' }}>
        <input type="checkbox" style={{ width: 'auto' }} checked={withKda} onChange={(e) => void toggleKda(e.target.checked)} />
        Указать K/D/A игроков (для статистики)
      </label>
      {withKda && rosters && (
        <div className="two" style={{ gap: 14, gridTemplateColumns: '1fr 1fr' }}>{roster(match.teamAName, rosters.A)}{roster(match.teamBName ?? '', rosters.B)}</div>
      )}
      <button disabled={busy || winnerId == null}>Сохранить результат</button>
    </form>
  );
}

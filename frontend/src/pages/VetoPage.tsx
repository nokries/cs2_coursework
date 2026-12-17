import { Fragment, useState } from 'react';
import { Link, useParams } from 'react-router-dom';
import { ApiError, api } from '../api';
import { useNotify, useSession } from '../app-context';
import { Empty, Loading, PageHeader, useLoad } from '../components/ui';
import { useTopic } from '../live';
import type { Match, VetoAction, VetoState } from '../types';

const MAP_COLORS: Record<string, [string, string]> = {
  mirage: ['#d3a967', '#6e4f26'], inferno: ['#c2592b', '#3f160e'], nuke: ['#6a9a9c', '#1b3236'],
  ancient: ['#58a352', '#16301b'], anubis: ['#e0b13f', '#503a0c'], dust2: ['#e0c081', '#6d5328'],
  train: ['#7686a0', '#1d2530'], vertigo: ['#5eaae6', '#17355c'], overpass: ['#98aa4f', '#2b3817'],
};
const mapStyle = (name: string) => {
  const [a, b] = MAP_COLORS[name.toLowerCase()] ?? ['#667085', '#1d2330'];
  return { backgroundImage: `linear-gradient(135deg, ${a}, ${b})` };
};

async function loadState(matchId: number): Promise<{ state: VetoState | null }> {
  try {
    return { state: await api.get<VetoState>(`/matches/${matchId}/veto`) };
  } catch (e) {
    if (e instanceof ApiError && e.status === 404) return { state: null }; // вето ещё не начато
    throw e;
  }
}

export default function VetoPage() {
  const tid = Number(useParams().id);
  const mid = Number(useParams().matchId);
  const { myTeam } = useSession();
  const notify = useNotify();
  const matchLoad = useLoad(async () => (await api.get<Match[]>(`/tournaments/${tid}/matches`)).find((m) => m.matchId === mid) ?? null, [tid, mid]);
  const stateLoad = useLoad(() => loadState(mid), [mid]);
  const [pushed, setPushed] = useState<VetoState | null>(null);
  const [selected, setSelected] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);
  const live = useTopic<VetoState>(`/topic/veto/${mid}`, (s) => { setPushed(s); setSelected(null); });

  const match = matchLoad.data;
  if (matchLoad.error) return <Empty>{matchLoad.error}</Empty>;
  if (!match || (!stateLoad.data && !stateLoad.error)) return <Loading />;
  if (match.teamBId == null) return <Empty>Соперник в этом матче ещё не определён</Empty>;

  const state = pushed ?? stateLoad.data?.state ?? null;
  const mySide: 'A' | 'B' | null = !myTeam || !myTeam.captain ? null
    : myTeam.teamId === match.teamAId ? 'A' : myTeam.teamId === match.teamBId ? 'B' : null;
  const joined = state ? (mySide === 'A' ? state.teamA.joined : mySide === 'B' ? state.teamB.joined : false) : false;
  const myTurn = !!state && state.status === 'active' && state.currentTurn === mySide;
  const teamName = (s: 'A' | 'B') => (s === 'A' ? match.teamAName : match.teamBName ?? '');

  async function call(path: string, body?: unknown) {
    setBusy(true);
    try {
      setPushed(await api.post<VetoState>(`/matches/${mid}/veto/${path}`, body));
      setSelected(null);
    } catch (e) { notify.fail(e); } finally { setBusy(false); }
  }

  const byMap = new Map<string, VetoAction>();
  state?.actions.forEach((a) => byMap.set(a.mapName, a));
  const allMaps = state ? [...state.availableMaps, ...state.actions.map((a) => a.mapName)] : [];
  const mapOrder = [...new Set(allMaps)].sort();

  let banner = 'Вето ещё не началось. Оба капитана должны подключиться.';
  if (state?.status === 'active') {
    banner = myTurn
      ? `Ваш ход: ${state.currentPhase === 'ban' ? 'забаньте карту' : 'выберите карту и сторону'}`
      : `Ходит ${state.currentTurn ? teamName(state.currentTurn) : '-'}: ${state.currentPhase === 'ban' ? 'бан' : 'пик'}`;
  } else if (state?.status === 'completed') banner = 'Вето завершено - карты определены';

  return (
    <>
      <PageHeader title="Вето карт" subtitle={`Матч #${mid}`}>
        <span className={`live ${live ? 'on' : ''}`}><span className="dot" />{live ? 'онлайн' : 'нет связи'}</span>
        <Link to={`/tournaments/${tid}`}><button className="ghost">← К турниру</button></Link>
      </PageHeader>

      <div className="versus">
        {([['A', match.teamAName, state?.teamA.joined], ['B', match.teamBName ?? '', state?.teamB.joined]] as const).map(([s, name, joinedFlag], i) => (
          <Fragment key={s}>
            {i === 1 && <div className="vs">VS</div>}
            <div className={`team ${state?.currentTurn === s ? 'turn' : ''}`}>
              <div className="name">{name}</div>
              <div className="muted small">{joinedFlag ? '✅ в комнате' : '⏳ не подключился'}</div>
            </div>
          </Fragment>
        ))}
      </div>

      <div className={`banner ${myTurn ? 'mine' : ''}`}>{banner}</div>

      {mySide && !joined && state?.status !== 'completed' && (
        <div className="row" style={{ marginBottom: 18 }}>
          <button disabled={busy} onClick={() => call('join')}>Подключиться к вето</button>
        </div>
      )}
      {!mySide && <p className="muted small" style={{ marginBottom: 18 }}>Вы наблюдатель: ходы делают только капитаны команд матча.</p>}

      {state && (
        <div className="two">
          <div className="card">
            <div className="card-title"><h2>Пул карт</h2><span className="muted small">шаг {Math.min(state.phaseNumber + 1, state.totalSteps)} из {state.totalSteps}</span></div>
            <div className="maps">
              {mapOrder.map((name) => {
                const act = byMap.get(name);
                const canClick = myTurn && !act && !busy;
                const cls = ['map', canClick ? 'can' : '', selected === name ? 'selected' : '', act?.actionType === 'ban' ? 'banned' : '', act?.actionType === 'pick' ? 'picked' : ''].join(' ');
                const decider = act && act.orderNumber > state.totalSteps;
                return (
                  <div key={name} className={cls} style={mapStyle(name)} onClick={() => canClick && setSelected(name)}>
                    {act && <div className="stamp">{act.actionType === 'ban' ? 'БАН' : decider ? 'DECIDER' : `ПИК · ${(act.side ?? '').toUpperCase()}`}</div>}
                    <span>{name}</span>
                  </div>
                );
              })}
            </div>
            {myTurn && selected && (
              <div className="side-pick">
                {state.currentPhase === 'ban'
                  ? <button className="danger" disabled={busy} onClick={() => call('actions', { mapName: selected })}>Забанить {selected}</button>
                  : <>
                      <span>Играть на {selected} за:</span>
                      <button className="side-ct" disabled={busy} onClick={() => call('actions', { mapName: selected, side: 'ct' })}>CT</button>
                      <button className="side-t" disabled={busy} onClick={() => call('actions', { mapName: selected, side: 't' })}>T</button>
                    </>}
              </div>
            )}
            {state.status === 'completed' && (
              <div style={{ marginTop: 20 }}>
                <h2 style={{ marginBottom: 10 }}>Карты матча</h2>
                <div className="final-maps">
                  {state.finalMaps.map((m) => <div key={m} className="map picked" style={mapStyle(m)}><span>{m}</span></div>)}
                </div>
              </div>
            )}
          </div>

          <div className="card">
            <div className="card-title"><h2>Ход вето</h2></div>
            {state.actions.length === 0 ? <Empty>Ходов пока нет</Empty> : (
              <ul className="log">
                {state.actions.map((a) => (
                  <li key={a.orderNumber} className={a.actionType}>
                    <b>{a.orderNumber}.</b>
                    <span>{a.orderNumber > state.totalSteps ? 'Decider' : teamName(a.team)}: {a.actionType === 'ban' ? 'бан' : 'пик'} <b>{a.mapName}</b>{a.actionType === 'pick' && a.orderNumber <= state.totalSteps ? ` (${(a.side ?? '').toUpperCase()})` : ''}</span>
                  </li>
                ))}
              </ul>
            )}
          </div>
        </div>
      )}
      {!state && stateLoad.error && <Empty>{stateLoad.error}</Empty>}
    </>
  );
}

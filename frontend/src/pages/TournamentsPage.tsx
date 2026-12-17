import { useState, type FormEvent } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { api } from '../api';
import { useNotify, useSession } from '../app-context';
import { Empty, formatDate, Loading, PageHeader, StatusBadge, useLoad } from '../components/ui';
import type { Tournament } from '../types';

const FILTERS: { value: string; label: string }[] = [
  { value: '', label: 'Все' }, { value: 'planned', label: 'Регистрация' },
  { value: 'active', label: 'Идут' }, { value: 'finished', label: 'Завершённые' },
];


export default function TournamentsPage() {
  const notify = useNotify();
  const { myTeam } = useSession();
  const navigate = useNavigate();
  const [status, setStatus] = useState('');
  const [creating, setCreating] = useState(false);
  const { data, error } = useLoad(() => api.get<Tournament[]>(`/tournaments${status ? `?status=${status}` : ''}`), [status]);

  const today = new Date().toISOString().slice(0, 10);
  const [f, setF] = useState({ name: '', description: '', startDate: today, minPlayersInTeam: '5', maxPlayersInTeam: '7', maxTeams: '8', additionalRules: '' });
  const set = (k: keyof typeof f) => (e: { target: { value: string } }) => setF({ ...f, [k]: e.target.value });

  async function create(e: FormEvent) {
    e.preventDefault();
    try {
      const t = await api.post<Tournament>('/tournaments', {
        ...f, minPlayersInTeam: Number(f.minPlayersInTeam), maxPlayersInTeam: Number(f.maxPlayersInTeam), maxTeams: Number(f.maxTeams),
      });
      notify.ok('Турнир создан');
      navigate(`/tournaments/${t.tournamentId}`);
    } catch (err) { notify.fail(err); }
  }

  return (
    <>
      <PageHeader title="Турниры" subtitle="Олимпийская система, каждый матч на одной карте, карту выбирают капитаны вето">
        {myTeam
          ? <span className="muted small">Игрок команды не создаёт турниры: чтобы стать организатором, выйдите из команды</span>
          : <button onClick={() => setCreating(!creating)}>{creating ? 'Скрыть форму' : '+ Создать турнир'}</button>}
      </PageHeader>

      {creating && !myTeam && (
        <form className="card form cols" style={{ marginBottom: 22 }} onSubmit={create}>
          <label className="wide">Название<input value={f.name} onChange={set('name')} required /></label>
          <label className="wide">Описание<textarea rows={2} value={f.description} onChange={set('description')} /></label>
          <label>Дата начала<input type="date" min={today} value={f.startDate} onChange={set('startDate')} required /></label>
          <label>Сколько команд<select value={f.maxTeams} onChange={set('maxTeams')}>{[2, 4, 8, 16, 32].map((n) => <option key={n} value={n}>{n}</option>)}</select></label>
          <label>Мин. игроков в команде<input type="number" min={1} value={f.minPlayersInTeam} onChange={set('minPlayersInTeam')} required /></label>
          <label>Макс. игроков в команде<input type="number" min={1} value={f.maxPlayersInTeam} onChange={set('maxPlayersInTeam')} required /></label>
          <label className="wide">Дополнительные правила<textarea rows={2} value={f.additionalRules} onChange={set('additionalRules')} /></label>
          <div className="wide"><button>Создать турнир</button></div>
        </form>
      )}

      <div className="tabs">
        {FILTERS.map((x) => (
          <button key={x.value} className={status === x.value ? 'on' : ''} onClick={() => setStatus(x.value)}>{x.label}</button>
        ))}
      </div>

      {error && <Empty>{error}</Empty>}
      {!data && !error && <Loading />}
      {data && data.length === 0 && <Empty>Турниров пока нет</Empty>}
      {data && (
        <div className="grid">
          {data.map((t) => (
            <Link key={t.tournamentId} to={`/tournaments/${t.tournamentId}`} className="card link">
              <div className="card-title"><h3>{t.name}</h3><StatusBadge status={t.status} /></div>
              <p className="muted small" style={{ minHeight: 40 }}>{t.description || 'Без описания'}</p>
              <div className="row small muted" style={{ marginTop: 12, justifyContent: 'space-between' }}>
                <span>📅 {formatDate(t.startDate)}</span><span>Организатор: {t.creatorLogin}</span>
              </div>
            </Link>
          ))}
        </div>
      )}
    </>
  );
}

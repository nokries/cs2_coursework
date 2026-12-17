import { useEffect, useState, type ReactNode } from 'react';

export function PageHeader({ title, subtitle, children }: { title: string; subtitle?: string; children?: ReactNode }) {
  return (
    <div className="page-header">
      <div>
        <h1>{title}</h1>
        {subtitle && <p className="muted">{subtitle}</p>}
      </div>
      <div className="row">{children}</div>
    </div>
  );
}

const STATUS_TEXT: Record<string, string> = {
  planned: 'Регистрация', active: 'Идёт', finished: 'Завершён',
  applied: 'Заявка', approved: 'Допущена', rejected: 'Отклонена', eliminated: 'Выбыла', champion: 'Чемпион',
  waiting: 'Ожидание', completed: 'Завершено',
};
const STATUS_KIND: Record<string, string> = {
  planned: 'blue', active: 'orange', finished: 'gray', approved: 'green', applied: 'blue',
  rejected: 'red', eliminated: 'gray', champion: 'gold', waiting: 'blue', completed: 'green',
};
export function StatusBadge({ status }: { status: string }) {
  return <span className={`badge ${STATUS_KIND[status] ?? 'gray'}`}>{STATUS_TEXT[status] ?? status}</span>;
}

export function Empty({ children }: { children: ReactNode }) {
  return <div className="empty">{children}</div>;
}

export function Loading() {
  return <div className="empty"><span className="spinner" /> Загрузка…</div>;
}

/** Загрузка данных с повторным запросом по reload(). */
export function useLoad<T>(load: () => Promise<T>, deps: unknown[]) {
  const [data, setData] = useState<T | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [tick, setTick] = useState(0);
  useEffect(() => {
    let alive = true;
    load().then((d) => { if (alive) { setData(d); setError(null); } })
      .catch((e: Error) => { if (alive) setError(e.message); });
    return () => { alive = false; };
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [...deps, tick]);
  return { data, error, reload: () => setTick((t) => t + 1) };
}

export const formatDate = (iso: string | null | undefined) =>
  iso ? new Date(iso).toLocaleDateString('ru-RU', { day: '2-digit', month: 'long', year: 'numeric' }) : '-';
export const formatDateTime = (iso: string | null | undefined) =>
  iso ? new Date(iso).toLocaleString('ru-RU', { day: '2-digit', month: '2-digit', hour: '2-digit', minute: '2-digit' }) : '-';

export function stageTitle(stage: string | null, totalRounds?: number): string {
  if (!stage) return 'Матчи';
  const m = /^round_(\d+)$/.exec(stage);
  if (m) {
    const left = totalRounds ? totalRounds - Number(m[1]) : -1;
    if (left === 0) return 'Финал';
    if (left === 1) return 'Полуфинал';
    if (left === 2) return 'Четвертьфинал';
    return `Раунд ${m[1]}`;
  }
  const names: Record<string, string> = { final: 'Финал', semifinal: 'Полуфинал', quarterfinal: 'Четвертьфинал' };
  return names[stage] ?? stage;
}

export const ROLES = ['igl', 'awper', 'entry', 'rifler', 'support', 'lurker'];

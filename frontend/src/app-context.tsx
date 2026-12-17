import { createContext, useCallback, useContext, useEffect, useState, type ReactNode } from 'react';
import { api, tokenStore } from './api';
import { useTopic, type UpdateEvent } from './live';
import type { AuthResponse, Player, PlayerListItem, TeamRequest } from './types';


export interface MyTeam { teamId: number; name: string; tag: string; captain: boolean }

interface Session {
  login: string | null;
  nickname: string | null;
  me: Player | null;
  myTeam: MyTeam | null;
  requests: TeamRequest[];
  pendingCount: number;
  signIn: (r: AuthResponse) => void;
  signOut: () => void;
  reload: () => Promise<void>;
}

const SessionContext = createContext<Session | null>(null);
export const useSession = () => {
  const ctx = useContext(SessionContext);
  if (!ctx) throw new Error('useSession вне SessionProvider');
  return ctx;
};

export function SessionProvider({ children }: { children: ReactNode }) {
  const [login, setLogin] = useState<string | null>(localStorage.getItem('cs2.login'));
  const [nickname, setNickname] = useState<string | null>(localStorage.getItem('cs2.nickname'));
  const [me, setMe] = useState<Player | null>(null);
  const [myTeam, setMyTeam] = useState<MyTeam | null>(null);
  const [requests, setRequests] = useState<TeamRequest[]>([]);

  const signOut = useCallback(() => {
    tokenStore.clear();
    localStorage.removeItem('cs2.login');
    localStorage.removeItem('cs2.nickname');
    setLogin(null); setNickname(null); setMe(null); setMyTeam(null); setRequests([]);
  }, []);

  const signIn = (r: AuthResponse) => {
    tokenStore.set(r.token);
    localStorage.setItem('cs2.login', r.login);
    localStorage.setItem('cs2.nickname', r.nickname);
    setLogin(r.login); setNickname(r.nickname);
  };

  const reload = useCallback(async () => {
    if (!tokenStore.get()) return;
    try {
      const profile = await api.get<Player>('/players/me');
      const players = await api.get<PlayerListItem[]>('/players');
      setRequests(await api.get<TeamRequest[]>('/team-requests/mine'));
      const row = players.find((p) => p.playerId === profile.playerId);
      setMe(profile);
      setMyTeam(row && row.teamId != null
        ? { teamId: row.teamId, name: row.teamName ?? '', tag: row.teamTag ?? '', captain: !!row.captain }
        : null);
    } catch {
      setMe(null); setMyTeam(null); setRequests([]);
    }
  }, []);

  useEffect(() => { if (login) void reload(); }, [login, reload]);
  // состав команд и запросы изменились у кого-то из пользователей - обновляем свои данные и счётчик
  useTopic<UpdateEvent>(login ? '/topic/updates' : null, (e) => { if (e.type === 'teams') void reload(); });
  const pendingCount = requests.filter((r) => r.status === 'pending' && r.direction === 'incoming').length;
  useEffect(() => {
    window.addEventListener('cs2-unauthorized', signOut);
    return () => window.removeEventListener('cs2-unauthorized', signOut);
  }, [signOut]);

  return (
    <SessionContext.Provider value={{ login, nickname, me, myTeam, requests, pendingCount, signIn, signOut, reload }}>
      {children}
    </SessionContext.Provider>
  );
}



interface Toast { id: number; text: string; kind: 'ok' | 'error' }
interface Notifier { ok: (text: string) => void; fail: (e: unknown) => void }
const ToastContext = createContext<Notifier | null>(null);
export const useNotify = () => {
  const ctx = useContext(ToastContext);
  if (!ctx) throw new Error('useNotify вне ToastProvider');
  return ctx;
};

export function ToastProvider({ children }: { children: ReactNode }) {
  const [toasts, setToasts] = useState<Toast[]>([]);
  const push = useCallback((text: string, kind: Toast['kind']) => {
    const id = Date.now() + Math.random();
    setToasts((t) => [...t, { id, text, kind }]);
    setTimeout(() => setToasts((t) => t.filter((x) => x.id !== id)), 4500);
  }, []);
  const notifier: Notifier = {
    ok: (text) => push(text, 'ok'),
    fail: (e) => push(e instanceof Error ? e.message : 'Что-то пошло не так', 'error'),
  };
  return (
    <ToastContext.Provider value={notifier}>
      {children}
      <div className="toasts">
        {toasts.map((t) => <div key={t.id} className={`toast ${t.kind}`}>{t.text}</div>)}
      </div>
    </ToastContext.Provider>
  );
}



interface ConfirmOptions { title: string; text?: string; confirmText?: string; danger?: boolean }
type ConfirmFn = (options: ConfirmOptions) => Promise<boolean>;
const ConfirmContext = createContext<ConfirmFn | null>(null);
export const useConfirm = () => {
  const ctx = useContext(ConfirmContext);
  if (!ctx) throw new Error('useConfirm вне ConfirmProvider');
  return ctx;
};

export function ConfirmProvider({ children }: { children: ReactNode }) {
  const [state, setState] = useState<{ options: ConfirmOptions; resolve: (v: boolean) => void } | null>(null);
  const confirm: ConfirmFn = (options) => new Promise<boolean>((resolve) => setState({ options, resolve }));
  const close = (value: boolean) => { state?.resolve(value); setState(null); };

  useEffect(() => {
    if (!state) return;
    const onKey = (e: KeyboardEvent) => { if (e.key === 'Escape') close(false); };
    window.addEventListener('keydown', onKey);
    return () => window.removeEventListener('keydown', onKey);
  });

  return (
    <ConfirmContext.Provider value={confirm}>
      {children}
      {state && (
        <div className="modal-backdrop" onClick={() => close(false)}>
          <div className="modal" role="dialog" aria-modal onClick={(e) => e.stopPropagation()}>
            <h3>{state.options.title}</h3>
            {state.options.text && <p className="muted">{state.options.text}</p>}
            <div className="row modal-actions">
              <button className="ghost" onClick={() => close(false)}>Отмена</button>
              <button className={state.options.danger ? 'danger solid' : ''} autoFocus onClick={() => close(true)}>
                {state.options.confirmText ?? 'Подтвердить'}
              </button>
            </div>
          </div>
        </div>
      )}
    </ConfirmContext.Provider>
  );
}

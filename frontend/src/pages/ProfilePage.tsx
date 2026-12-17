import { useEffect, useState, type FormEvent } from 'react';
import { api } from '../api';
import { useNotify, useSession } from '../app-context';
import StatsView from '../components/StatsView';
import { Empty, PageHeader } from '../components/ui';
import type { Player } from '../types';


export default function ProfilePage() {
  const { me, login, myTeam, reload } = useSession();
  const notify = useNotify();
  const [profile, setProfile] = useState({ nickname: '', email: '' });
  const [showPwd, setShowPwd] = useState(false);
  const [pwd, setPwd] = useState({ currentPassword: '', newPassword: '', confirmPassword: '' });

  useEffect(() => { if (me) setProfile({ nickname: me.nickname, email: me.email }); }, [me]);

  async function saveProfile(e: FormEvent) {
    e.preventDefault();
    try {
      const p = await api.put<Player>('/players/me', profile);
      localStorage.setItem('cs2.nickname', p.nickname);
      await reload();
      notify.ok('Профиль сохранён');
    } catch (err) { notify.fail(err); }
  }
  async function savePassword(e: FormEvent) {
    e.preventDefault();
    try {
      await api.put('/players/me/password', pwd);
      setPwd({ currentPassword: '', newPassword: '', confirmPassword: '' });
      setShowPwd(false);
      notify.ok('Пароль изменён');
    } catch (err) { notify.fail(err); }
  }

  const changed = !!me && (profile.nickname.trim() !== me.nickname || profile.email.trim() !== me.email);
  const pwdReady = !!pwd.currentPassword && pwd.newPassword.length >= 6 && pwd.newPassword === pwd.confirmPassword;

  if (!me) {
    return (<><PageHeader title="Профиль" subtitle={login ?? ''} /><Empty>У этой учётной записи нет игрового профиля - это аккаунт организатора.</Empty></>);
  }

  return (
    <>
      <PageHeader title="Профиль" subtitle={`${me.name} · Возраст: ${me.age} · ${myTeam ? `команда ${myTeam.name}` : 'без команды'}`} />
      <div className="two">
        <StatsView playerId={me.playerId} />
        <div className="stack">
          <form className="card form" onSubmit={saveProfile}>
            <h2>Данные</h2>
            <label>Логин<input value={me.login} disabled /></label>
            <label>Никнейм<input value={profile.nickname} onChange={(e) => setProfile({ ...profile, nickname: e.target.value })} required /></label>
            <label>Email<input type="email" value={profile.email} onChange={(e) => setProfile({ ...profile, email: e.target.value })} required /></label>
            <button disabled={!changed}>Сохранить</button>
          </form>
          {!showPwd ? (
            <div className="card row" style={{ justifyContent: 'space-between' }}>
              <div><h3>Пароль</h3><p className="muted small">Лучше менять его, если им кто-то пользовался</p></div>
              <button className="ghost" onClick={() => setShowPwd(true)}>Сменить пароль</button>
            </div>
          ) : (
            <form className="card form" onSubmit={savePassword}>
              <h2>Новый пароль</h2>
              <label>Текущий пароль<input type="password" autoComplete="current-password" value={pwd.currentPassword} onChange={(e) => setPwd({ ...pwd, currentPassword: e.target.value })} /></label>
              <label>Новый пароль (от 6 символов)<input type="password" autoComplete="new-password" value={pwd.newPassword} onChange={(e) => setPwd({ ...pwd, newPassword: e.target.value })} /></label>
              <label>Ещё раз новый пароль<input type="password" autoComplete="new-password" value={pwd.confirmPassword} onChange={(e) => setPwd({ ...pwd, confirmPassword: e.target.value })} /></label>
              {pwd.confirmPassword && pwd.newPassword !== pwd.confirmPassword && <p className="small" style={{ color: 'var(--bad)' }}>Пароли не совпадают</p>}
              <div className="row">
                <button disabled={!pwdReady}>Сохранить пароль</button>
                <button type="button" className="ghost" onClick={() => { setShowPwd(false); setPwd({ currentPassword: '', newPassword: '', confirmPassword: '' }); }}>Отмена</button>
              </div>
            </form>
          )}
        </div>
      </div>
    </>
  );
}

import { useState, type FormEvent } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { api } from '../api';
import { useNotify, useSession } from '../app-context';
import { Logo } from '../components/Logo';
import type { AuthResponse } from '../types';


export default function AuthPage({ mode }: { mode: 'login' | 'register' }) {
  const { signIn } = useSession();
  const notify = useNotify();
  const navigate = useNavigate();
  const [busy, setBusy] = useState(false);
  const [form, setForm] = useState({ login: '', password: '', email: '', nickname: '', name: '', age: '' });
  const set = (k: keyof typeof form) => (e: { target: { value: string } }) => setForm({ ...form, [k]: e.target.value });
  const isLogin = mode === 'login';

  async function submit(e: FormEvent) {
    e.preventDefault();
    setBusy(true);
    try {
      const body = isLogin
        ? { login: form.login, password: form.password }
        : { ...form, age: form.age === '' ? null : Number(form.age) };
      signIn(await api.post<AuthResponse>(isLogin ? '/auth/login' : '/auth/register', body));
      navigate('/tournaments');
    } catch (err) {
      notify.fail(err);
    } finally {
      setBusy(false);
    }
  }

  return (
    <div className="auth-wrap">
      <div className="auth-card">
        <div className="auth-hero">
          <Logo />
          <h1>CS2 <b>Arena</b></h1>
          <p className="muted">Проведение турниров по Counter-Strike 2</p>
        </div>
        <form className="card form" onSubmit={submit}>
          <h3>{isLogin ? 'Вход' : 'Создать аккаунт'}</h3>
          <label>Логин<input value={form.login} onChange={set('login')} required autoFocus /></label>
          <label>Пароль<input type="password" value={form.password} onChange={set('password')} required /></label>
          {!isLogin && (
            <>
              <label>Email<input type="email" value={form.email} onChange={set('email')} required /></label>
              <label>Никнейм<input value={form.nickname} onChange={set('nickname')} required /></label>
              <div className="form cols">
                <label>ФИО<input value={form.name} onChange={set('name')} required /></label>
                <label>Возраст<input type="number" min={1} value={form.age} onChange={set('age')} required /></label>
              </div>
            </>
          )}
          <button disabled={busy}>{isLogin ? 'Войти' : 'Зарегистрироваться'}</button>
          <p className="muted small">
            {isLogin ? <>Нет аккаунта? <Link to="/register">Регистрация</Link></> : <>Уже есть аккаунт? <Link to="/login">Войти</Link></>}
          </p>
          {isLogin && <p className="muted small">Демо-доступ: <span className="tag">ash_igl</span> / <span className="tag">111111</span> (капитан) или <span className="tag">organizer</span> / <span className="tag">111111</span></p>}
        </form>
      </div>
    </div>
  );
}

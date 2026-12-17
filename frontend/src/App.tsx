import { Link, NavLink, Navigate, Route, Routes } from 'react-router-dom';
import { useSession } from './app-context';
import { Logo } from './components/Logo';
import AuthPage from './pages/AuthPage';
import TournamentsPage from './pages/TournamentsPage';
import TournamentPage from './pages/TournamentPage';
import VetoPage from './pages/VetoPage';
import TeamPage from './pages/TeamPage';
import TeamsPage from './pages/TeamsPage';
import PlayersPage from './pages/PlayersPage';
import PlayerPage from './pages/PlayerPage';
import ProfilePage from './pages/ProfilePage';
import RequestsPage from './pages/RequestsPage';

export default function App() {
  const { login, nickname, me, pendingCount, signOut } = useSession();

  if (!login) {
    return (
      <Routes>
        <Route path="/login" element={<AuthPage mode="login" />} />
        <Route path="/register" element={<AuthPage mode="register" />} />
        <Route path="*" element={<Navigate to="/login" replace />} />
      </Routes>
    );
  }

  return (
    <>
      <header className="topbar">
        <div className="topbar-inner">
          <Link to="/tournaments" className="brand"><Logo />CS2 <b>Arena</b></Link>
          <nav className="nav">
            <NavLink to="/tournaments">Турниры</NavLink>
            <NavLink to="/teams">Команды</NavLink>
            <NavLink to="/players">Игроки</NavLink>
            {me && (
              <NavLink to="/requests">
                Приглашения и заявки{pendingCount > 0 && <span className="count-badge">{pendingCount}</span>}
              </NavLink>
            )}
          </nav>
          <Link to="/profile" className="userchip">
            <span className="avatar">{(nickname ?? login).charAt(0).toUpperCase()}</span>{nickname ?? login}
          </Link>
          <button className="ghost small" onClick={signOut}>Выход</button>
        </div>
      </header>
      <main className="container">
        <Routes>
          <Route path="/tournaments" element={<TournamentsPage />} />
          <Route path="/tournaments/:id" element={<TournamentPage />} />
          <Route path="/tournaments/:id/matches/:matchId/veto" element={<VetoPage />} />
          <Route path="/teams" element={<TeamsPage />} />
          <Route path="/teams/:id" element={<TeamPage />} />
          <Route path="/requests" element={<RequestsPage />} />
          <Route path="/players" element={<PlayersPage />} />
          <Route path="/players/:id" element={<PlayerPage />} />
          <Route path="/profile" element={<ProfilePage />} />
          <Route path="*" element={<Navigate to="/tournaments" replace />} />
        </Routes>
      </main>
    </>
  );
}

export interface AuthResponse { token: string; login: string; nickname: string }
export interface Player { playerId: number; login: string; email: string; name: string; nickname: string; age: number }
export interface PlayerListItem {
  playerId: number; login: string; nickname: string; teamId: number | null; teamName: string | null;
  teamTag: string | null; role: string | null; captain: boolean | null;
}
export interface Team {
  teamId: number; name: string; tag: string; active: boolean; captainNickname: string | null; membersCount: number;
  openSlots: number;
  full: boolean;
}
export interface TeamRequest {
  requestId: number; kind: 'invitation' | 'application'; status: 'pending' | 'accepted' | 'declined' | 'cancelled';
  direction: 'incoming' | 'outgoing';
  teamId: number; teamName: string; teamTag: string; playerId: number; playerLogin: string; playerNickname: string;
  role: string | null; message: string | null; creationTime: string; resolveTime: string | null;
}
export interface TeamRef { teamId: number; name: string }
export interface TeamCard {
  team: Team;
  tournaments: { tournamentId: number; tournamentName: string; tournamentStatus: string; registrationStatus: string }[];
  matches: { matchId: number; tournamentId: number; tournamentName: string; stage: string | null; opponentId: number | null;
    opponentName: string | null; result: 'win' | 'loss' | null; ownScore: number | null; opponentScore: number | null }[];
}
export interface Member { playerId: number; login: string; nickname: string; role: string; captain: boolean; joinTime: string }

export interface Tournament {
  tournamentId: number; name: string; description: string | null; format: string;
  status: 'planned' | 'active' | 'finished'; startDate: string; endDate: string | null; creatorLogin: string;
  maxTeams: number | null;
}
export interface Registration { registrationId: number; teamId: number; teamName: string; status: string; applicationTime: string }
export interface Match {
  matchId: number; tournamentId: number; stage: string | null; scheduleTime: string;
  teamAId: number; teamAName: string; teamBId: number | null; teamBName: string | null;
}
export interface MatchResult {
  matchResultId: number; matchId: number; winnerTeamId: number; teamAScore: number; teamBScore: number;
  durationMinutes: number; nextMatchId: number | null; championTeamId: number | null; tournamentStatus: string | null;
}

export interface VetoTeam { teamId: number; teamName: string; joined: boolean }
export interface VetoAction { orderNumber: number; actionType: 'ban' | 'pick'; team: 'A' | 'B'; mapName: string; side: string | null }
export interface VetoState {
  matchId: number; status: 'waiting' | 'active' | 'completed'; currentTurn: 'A' | 'B' | null;
  currentPhase: 'ban' | 'pick' | null; phaseNumber: number; totalSteps: number;
  teamA: VetoTeam; teamB: VetoTeam; actions: VetoAction[]; availableMaps: string[]; finalMaps: string[];
}

export interface TournamentStats {
  tournamentId: number; tournamentName: string; gamesPlayed: number; wins: number; loses: number;
  kills: number; deaths: number; assists: number;
}
export interface PlayerStats {
  playerId: number; nickname: string; gamesPlayed: number; wins: number; loses: number; winRate: number;
  kills: number; deaths: number; assists: number; kdRatio: number; tournaments: TournamentStats[];
}

export interface TeamHistoryItem {
  teamId: number; teamName: string; teamTag: string; role: string | null; captain: boolean;
  joinTime: string; leaveTime: string | null;
}
export interface PlayerCard { playerId: number; login: string; nickname: string; currentTeam: TeamHistoryItem | null; history: TeamHistoryItem[] }

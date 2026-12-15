import { api, apiBlob, type QueryParams } from './client';
import type {
  Alerts,
  ComplaintDetail,
  ComplaintInput,
  ComplaintPhoto,
  ComplaintSummary,
  ContractorWorker,
  ContractorWorkerInput,
  Asset,
  AssetInput,
  AssetLoan,
  AssetStatus,
  FireCheck,
  FireCheckResult,
  FireEquipment,
  FireEquipmentInput,
  HandoverNote,
  LoanInput,
  LostItem,
  LostItemInput,
  LostItemResolveInput,
  MaintenanceInput,
  MaintenanceRequest,
  MaintenanceStatus,
  Patrol,
  PatrolPoint,
  PatrolPointInput,
  ReturnCondition,
  PackagingFind,
  PackagingFindInput,
  Theft,
  TheftAnalysis,
  TheftInput,
  TheftStats,
  Visit,
  VisitInput,
  AuthResponse,
  Incident,
  IncidentInput,
  IncidentStats,
  IncidentStatus,
  Intervention,
  InterventionInput,
  InterventionStatus,
  Page,
  Shift,
  ShiftInput,
  ShiftStatus,
  User,
  UserCreateInput,
  UserSummary,
  UserUpdateInput,
} from './types';

export const authApi = {
  login: (username: string, password: string) =>
    api<AuthResponse>('/auth/login', { method: 'POST', body: { username, password } }),
  me: () => api<User>('/auth/me'),
};

export const incidentsApi = {
  search: (params: QueryParams) => api<Page<Incident>>('/incidents', { params }),
  stats: (days = 14) => api<IncidentStats>('/incidents/stats', { params: { days } }),
  get: (id: number) => api<Incident>(`/incidents/${id}`),
  create: (input: IncidentInput) => api<Incident>('/incidents', { method: 'POST', body: input }),
  update: (id: number, input: IncidentInput) => api<Incident>(`/incidents/${id}`, { method: 'PUT', body: input }),
  setStatus: (id: number, status: IncidentStatus) =>
    api<Incident>(`/incidents/${id}/status`, { method: 'PATCH', body: { status } }),
  remove: (id: number) => api<void>(`/incidents/${id}`, { method: 'DELETE' }),
};

export const interventionsApi = {
  search: (params: QueryParams) => api<Page<Intervention>>('/interventions', { params }),
  create: (input: InterventionInput) => api<Intervention>('/interventions', { method: 'POST', body: input }),
  setStatus: (id: number, status: InterventionStatus) =>
    api<Intervention>(`/interventions/${id}/status`, { method: 'PATCH', body: { status } }),
  remove: (id: number) => api<void>(`/interventions/${id}`, { method: 'DELETE' }),
};

export const shiftsApi = {
  search: (params: QueryParams) => api<Page<Shift>>('/shifts', { params }),
  mine: (params: QueryParams) => api<Page<Shift>>('/shifts/me', { params }),
  create: (input: ShiftInput) => api<Shift>('/shifts', { method: 'POST', body: input }),
  update: (id: number, input: ShiftInput) => api<Shift>(`/shifts/${id}`, { method: 'PUT', body: input }),
  setStatus: (id: number, status: ShiftStatus) =>
    api<Shift>(`/shifts/${id}/status`, { method: 'PATCH', body: { status } }),
  remove: (id: number) => api<void>(`/shifts/${id}`, { method: 'DELETE' }),
};

export const assetsApi = {
  search: (params: QueryParams) => api<Page<Asset>>('/assets', { params }),
  create: (input: AssetInput) => api<Asset>('/assets', { method: 'POST', body: input }),
  update: (id: number, input: AssetInput) => api<Asset>(`/assets/${id}`, { method: 'PUT', body: input }),
  setStatus: (id: number, status: AssetStatus) => api<Asset>(`/assets/${id}/status`, { method: 'PATCH', body: { status } }),
  remove: (id: number) => api<void>(`/assets/${id}`, { method: 'DELETE' }),
  lend: (id: number, input: LoanInput) => api<AssetLoan>(`/assets/${id}/loans`, { method: 'POST', body: input }),
  returnLoan: (loanId: number, condition: ReturnCondition, notes: string) =>
    api<AssetLoan>(`/asset-loans/${loanId}/return`, { method: 'POST', body: { condition, notes } }),
  loans: (params: QueryParams) => api<Page<AssetLoan>>('/asset-loans', { params }),
};

export const lostItemsApi = {
  search: (params: QueryParams) => api<Page<LostItem>>('/lost-items', { params }),
  create: (input: LostItemInput) => api<LostItem>('/lost-items', { method: 'POST', body: input }),
  update: (id: number, input: LostItemInput) => api<LostItem>(`/lost-items/${id}`, { method: 'PUT', body: input }),
  resolve: (id: number, input: LostItemResolveInput) =>
    api<LostItem>(`/lost-items/${id}/resolve`, { method: 'POST', body: input }),
  remove: (id: number) => api<void>(`/lost-items/${id}`, { method: 'DELETE' }),
};

export const visitsApi = {
  search: (params: QueryParams) => api<Page<Visit>>('/visits', { params }),
  create: (input: VisitInput) => api<Visit>('/visits', { method: 'POST', body: input }),
  update: (id: number, input: VisitInput) => api<Visit>(`/visits/${id}`, { method: 'PUT', body: input }),
  exit: (id: number, notes?: string) => api<Visit>(`/visits/${id}/exit`, { method: 'POST', body: { notes: notes ?? null } }),
  remove: (id: number) => api<void>(`/visits/${id}`, { method: 'DELETE' }),
};

export const workersApi = {
  search: (params: QueryParams) => api<Page<ContractorWorker>>('/contractor-workers', { params }),
  /** Búsqueda rápida por nombre, empresa o DNI (para registrar la entrada) */
  lookup: (q: string) => api<ContractorWorker[]>('/contractor-workers/lookup', { params: { q } }),
  companies: () => api<string[]>('/contractor-workers/companies'),
  create: (input: ContractorWorkerInput) => api<ContractorWorker>('/contractor-workers', { method: 'POST', body: input }),
  update: (id: number, input: ContractorWorkerInput) =>
    api<ContractorWorker>(`/contractor-workers/${id}`, { method: 'PUT', body: input }),
  remove: (id: number) => api<void>(`/contractor-workers/${id}`, { method: 'DELETE' }),
};

export const complaintsApi = {
  search: (params: QueryParams) => api<Page<ComplaintSummary>>('/complaint-cases', { params }),
  get: (id: number) => api<ComplaintDetail>(`/complaint-cases/${id}`),
  create: (input: ComplaintInput) => api<ComplaintDetail>('/complaint-cases', { method: 'POST', body: input }),
  update: (id: number, input: ComplaintInput) => api<ComplaintDetail>(`/complaint-cases/${id}`, { method: 'PUT', body: input }),
  remove: (id: number) => api<void>(`/complaint-cases/${id}`, { method: 'DELETE' }),
  uploadPhoto: (id: number, file: File) => {
    const form = new FormData();
    form.append('file', file);
    return api<ComplaintPhoto>(`/complaint-cases/${id}/photos`, { method: 'POST', body: form });
  },
  photo: (id: number, photoId: number) => apiBlob(`/complaint-cases/${id}/photos/${photoId}`),
  removePhoto: (id: number, photoId: number) => api<void>(`/complaint-cases/${id}/photos/${photoId}`, { method: 'DELETE' }),
};

export const maintenanceApi = {
  search: (params: QueryParams) => api<Page<MaintenanceRequest>>('/maintenance-requests', { params }),
  recipients: () => api<{ name: string; email: string | null }[]>('/maintenance-requests/recipients'),
  create: (input: MaintenanceInput) => api<MaintenanceRequest>('/maintenance-requests', { method: 'POST', body: input }),
  update: (id: number, input: MaintenanceInput) =>
    api<MaintenanceRequest>(`/maintenance-requests/${id}`, { method: 'PUT', body: input }),
  setStatus: (id: number, status: MaintenanceStatus, notes: string) =>
    api<MaintenanceRequest>(`/maintenance-requests/${id}/status`, { method: 'PATCH', body: { status, notes } }),
  remove: (id: number) => api<void>(`/maintenance-requests/${id}`, { method: 'DELETE' }),
};

export const handoverApi = {
  search: (params: QueryParams) => api<Page<HandoverNote>>('/handover-notes', { params }),
  create: (content: string, important: boolean) =>
    api<HandoverNote>('/handover-notes', { method: 'POST', body: { content, important } }),
  markRead: (id: number) => api<void>(`/handover-notes/${id}/read`, { method: 'POST' }),
  markAllRead: () => api<{ marked: number }>('/handover-notes/read-all', { method: 'POST' }),
  remove: (id: number) => api<void>(`/handover-notes/${id}`, { method: 'DELETE' }),
};

export const patrolsApi = {
  points: (onlyActive = false) => api<PatrolPoint[]>('/patrol-points', { params: { onlyActive } }),
  createPoint: (input: PatrolPointInput) => api<PatrolPoint>('/patrol-points', { method: 'POST', body: input }),
  updatePoint: (id: number, input: PatrolPointInput) => api<PatrolPoint>(`/patrol-points/${id}`, { method: 'PUT', body: input }),
  removePoint: (id: number) => api<void>(`/patrol-points/${id}`, { method: 'DELETE' }),
  search: (params: QueryParams) => api<Page<Patrol>>('/patrols', { params }),
  /** 204 (sin ronda en curso) -> null: React Query no admite undefined como dato */
  current: () => api<Patrol | undefined>('/patrols/current').then((p) => p ?? null),
  get: (id: number) => api<Patrol>(`/patrols/${id}`),
  start: () => api<Patrol>('/patrols', { method: 'POST' }),
  check: (id: number, pointId: number, ok: boolean, notes: string) =>
    api<Patrol>(`/patrols/${id}/checks`, { method: 'POST', body: { pointId, ok, notes } }),
  finish: (id: number, notes: string) => api<Patrol>(`/patrols/${id}/finish`, { method: 'POST', body: { notes } }),
  remove: (id: number) => api<void>(`/patrols/${id}`, { method: 'DELETE' }),
};

export const theftsApi = {
  search: (params: QueryParams) => api<Page<Theft>>('/thefts', { params }),
  stats: (days = 30) => api<TheftStats>('/thefts/stats', { params: { days } }),
  create: (input: TheftInput) => api<Theft>('/thefts', { method: 'POST', body: input }),
  update: (id: number, input: TheftInput) => api<Theft>(`/thefts/${id}`, { method: 'PUT', body: input }),
  remove: (id: number) => api<void>(`/thefts/${id}`, { method: 'DELETE' }),
  analysis: (days: number) => api<TheftAnalysis>('/thefts/analysis', { params: { days } }),
};

export const packagingApi = {
  search: (params: QueryParams) => api<Page<PackagingFind>>('/packaging-finds', { params }),
  create: (input: PackagingFindInput) => api<PackagingFind>('/packaging-finds', { method: 'POST', body: input }),
  update: (id: number, input: PackagingFindInput) => api<PackagingFind>(`/packaging-finds/${id}`, { method: 'PUT', body: input }),
  remove: (id: number) => api<void>(`/packaging-finds/${id}`, { method: 'DELETE' }),
};

export const fireApi = {
  search: (params: QueryParams) => api<Page<FireEquipment>>('/fire-equipment', { params }),
  create: (input: FireEquipmentInput) => api<FireEquipment>('/fire-equipment', { method: 'POST', body: input }),
  update: (id: number, input: FireEquipmentInput) => api<FireEquipment>(`/fire-equipment/${id}`, { method: 'PUT', body: input }),
  remove: (id: number) => api<void>(`/fire-equipment/${id}`, { method: 'DELETE' }),
  check: (id: number, result: FireCheckResult, notes: string) =>
    api<FireCheck>(`/fire-equipment/${id}/checks`, { method: 'POST', body: { result, notes } }),
  checks: (id: number) => api<Page<FireCheck>>(`/fire-equipment/${id}/checks`, { params: { size: 10 } }),
};

export const alertsApi = {
  get: () => api<Alerts>('/alerts'),
};

export const usersApi = {
  search: (params: QueryParams) => api<Page<User>>('/users', { params }),
  assignable: () => api<UserSummary[]>('/users/assignable'),
  create: (input: UserCreateInput) => api<User>('/users', { method: 'POST', body: input }),
  update: (id: number, input: UserUpdateInput) => api<User>(`/users/${id}`, { method: 'PUT', body: input }),
  remove: (id: number) => api<void>(`/users/${id}`, { method: 'DELETE' }),
};

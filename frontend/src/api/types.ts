// Tipos que reflejan los DTO del backend

export type Role = 'ROLE_ADMIN' | 'ROLE_SUPERVISOR' | 'ROLE_VIGILANTE';

export type IncidentStatus = 'ABIERTA' | 'EN_CURSO' | 'RESUELTA' | 'CERRADA';
export type IncidentPriority = 'BAJA' | 'MEDIA' | 'ALTA' | 'CRITICA';
export type IncidentType =
  | 'ROBO'
  | 'VANDALISMO'
  | 'INTRUSION'
  | 'EMERGENCIA_MEDICA'
  | 'INCENDIO'
  | 'ACCIDENTE_LABORAL'
  | 'DISTURBIO_CLIENTE'
  | 'FALLO_TECNICO'
  | 'OBJETO_PERDIDO'
  | 'OTRO';
export type StoreZone =
  | 'ENTRADA_PRINCIPAL'
  | 'SALIDA_EMERGENCIA'
  | 'ALMACEN'
  | 'ZONA_CARGA_DESCARGA'
  | 'CAJAS'
  | 'ATENCION_AL_CLIENTE'
  | 'PASILLO_VENTA'
  | 'PARKING'
  | 'JARDINERIA_EXTERIOR'
  | 'OFICINA_SEGURIDAD'
  | 'SALA_TECNICA'
  | 'OTRA';
export type InterventionStatus = 'ABIERTA' | 'EN_CURSO' | 'FINALIZADA' | 'CANCELADA';
export type ShiftStatus = 'PROGRAMADO' | 'EN_CURSO' | 'FINALIZADO' | 'CANCELADO';

export interface Page<T> {
  content: T[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
  first: boolean;
  last: boolean;
}

export interface AuthResponse {
  token: string;
  tokenType: string;
  expiresIn: number;
  username: string;
  role: Role;
}

export interface User {
  id: number;
  username: string;
  role: Role;
  enabled: boolean;
  createdAt: string | null;
  /** Permiso de denuncias concedido por el ADMIN */
  complaintsAccess: boolean;
  /** Puede entrar en denuncias (ADMIN o con permiso) */
  canAccessComplaints: boolean;
}

export interface UserSummary {
  id: number;
  username: string;
  role: Role;
}

export interface Incident {
  id: number;
  description: string;
  priority: IncidentPriority;
  type: IncidentType;
  zone: StoreZone;
  status: IncidentStatus;
  reportedBy: string;
  createdAt: string;
  updatedAt: string;
}

export interface IncidentStats {
  total: number;
  active: number;
  criticalActive: number;
  today: number;
  byStatus: Record<IncidentStatus, number>;
  activeByPriority: Record<IncidentPriority, number>;
  byZone: { zone: StoreZone; count: number }[];
  daily: { date: string; count: number }[];
  days: number;
}

export interface IncidentInput {
  description: string;
  priority: IncidentPriority;
  type: IncidentType;
  zone: StoreZone;
}

export interface Intervention {
  id: number;
  description: string;
  type: string;
  status: InterventionStatus;
  username: string;
  incidentId: number;
  createdAt: string;
  updatedAt: string;
}

export interface InterventionInput {
  description: string;
  type: string;
  incidentId: number;
}

export interface Shift {
  id: number;
  startTime: string;
  endTime: string;
  shiftType: string;
  zone: StoreZone;
  userId: number;
  username: string;
  status: ShiftStatus;
  createdAt: string | null;
}

export interface ShiftInput {
  startTime: string;
  endTime: string;
  shiftType: string;
  zone: StoreZone;
  userId: number;
}

// ---------------------------------------------------------------- Llaves y EPIs

export type AssetCategory = 'LLAVE' | 'ARNES' | 'LINEA_VIDA' | 'CASCO' | 'OTRO_EPI';
export type AssetGroup = 'LLAVES' | 'EPIS';
export type AssetStatus = 'DISPONIBLE' | 'PRESTADO' | 'NO_APTO' | 'BAJA';
export type ReturnCondition = 'CORRECTO' | 'DANADO';

export interface AssetLoan {
  id: number;
  assetId: number;
  assetCode: string;
  assetName: string;
  assetCategory: AssetCategory;
  holderName: string;
  holderCompany: string | null;
  holderDocument: string | null;
  reason: string | null;
  deliveredBy: string;
  deliveredAt: string;
  dueAt: string | null;
  overdue: boolean;
  returnedAt: string | null;
  receivedBy: string | null;
  returnCondition: ReturnCondition | null;
  notes: string | null;
}

export interface Asset {
  id: number;
  code: string;
  name: string;
  category: AssetCategory;
  zone: StoreZone | null;
  storageLocation: string | null;
  serialNumber: string | null;
  nextInspection: string | null;
  expiryDate: string | null;
  status: AssetStatus;
  notes: string | null;
  expired: boolean;
  inspectionOverdue: boolean;
  available: boolean;
  currentLoan: AssetLoan | null;
  createdAt: string;
  updatedAt: string;
}

export interface AssetInput {
  code: string;
  name: string;
  category: AssetCategory;
  zone: StoreZone | null;
  storageLocation: string;
  serialNumber: string;
  nextInspection: string | null;
  expiryDate: string | null;
  notes: string;
}

export interface LoanInput {
  holderName: string;
  holderCompany: string;
  holderDocument: string;
  reason: string;
  dueAt: string | null;
}

// ---------------------------------------------------------------- Objetos perdidos

export type LostItemCategory =
  | 'CARTERA_DOCUMENTACION'
  | 'LLAVES'
  | 'ELECTRONICA'
  | 'ROPA_ACCESORIOS'
  | 'JOYAS'
  | 'DINERO'
  | 'BOLSO_MOCHILA'
  | 'HERRAMIENTA'
  | 'OTRO';
export type LostItemStatus = 'EN_CUSTODIA' | 'ENTREGADO' | 'ENVIADO_AYUNTAMIENTO' | 'DESECHADO';

export interface LostItem {
  id: number;
  description: string;
  category: LostItemCategory;
  foundAt: string;
  foundZone: StoreZone;
  foundBy: string | null;
  storageLocation: string | null;
  status: LostItemStatus;
  registeredBy: string;
  daysInCustody: number;
  longInCustody: boolean;
  resolvedAt: string | null;
  resolvedBy: string | null;
  ownerName: string | null;
  ownerDocument: string | null;
  ownerPhone: string | null;
  resolutionNotes: string | null;
  createdAt: string;
}

export interface LostItemInput {
  description: string;
  category: LostItemCategory;
  foundAt: string;
  foundZone: StoreZone;
  foundBy: string;
  storageLocation: string;
}

export interface LostItemResolveInput {
  status: LostItemStatus;
  ownerName: string;
  ownerDocument: string;
  ownerPhone: string;
  notes: string;
}

// ---------------------------------------------------------------- Visitas

export type VisitorType = 'CONTRATA' | 'TRANSPORTISTA' | 'VISITA' | 'OTRO';

export interface Visit {
  id: number;
  visitorName: string;
  document: string;
  company: string | null;
  visitorType: VisitorType;
  reason: string;
  host: string | null;
  badge: string | null;
  vehiclePlate: string | null;
  enteredAt: string;
  exitedAt: string | null;
  inside: boolean;
  registeredBy: string;
  exitRegisteredBy: string | null;
  notes: string | null;
  workerId: number | null;
  /** Nadie registró la salida: la cerró el sistema al cambiar de día */
  autoClosed: boolean;
}

export interface VisitInput {
  visitorName: string;
  document: string;
  company: string;
  visitorType: VisitorType;
  reason: string;
  host: string;
  badge: string;
  vehiclePlate: string;
  notes: string;
  workerId: number | null;
}

// ---------------------------------------------------------------- Trabajadores de contratas

export interface ContractorWorker {
  id: number;
  fullName: string;
  document: string;
  company: string;
  active: boolean;
  notes: string | null;
  /** Está dentro de la tienda ahora mismo */
  inside: boolean;
  createdAt: string;
}

export interface ContractorWorkerInput {
  fullName: string;
  document: string;
  company: string;
  active: boolean;
  notes: string;
}

// ---------------------------------------------------------------- Casos de denuncias

export interface ComplaintPhoto {
  id: number;
  contentType: string;
  sizeBytes: number;
  uploadedBy: string;
  uploadedAt: string;
}

export interface ComplaintSummary {
  id: number;
  caseNumber: string;
  occurredAt: string;
  facts: string;
  amount: number;
  repeatOffender: boolean;
  suspectName: string | null;
  suspectDocument: string | null;
  registeredBy: string;
}

export interface ComplaintDetail extends ComplaintSummary {
  notes: string | null;
  createdAt: string;
  updatedAt: string;
  /** Otros casos con el mismo documento */
  previousCases: number;
  photos: ComplaintPhoto[];
}

export interface ComplaintInput {
  caseNumber: string;
  occurredAt: string;
  facts: string;
  amount: number;
  repeatOffender: boolean;
  suspectName: string | null;
  suspectDocument: string | null;
  notes: string | null;
}

// ---------------------------------------------------------------- Mantenimiento

export type MaintenanceStatus = 'PENDIENTE' | 'EN_PROCESO' | 'RESUELTO';

export interface MaintenanceRequest {
  id: number;
  subject: string;
  recipient: string;
  recipientEmail: string | null;
  body: string | null;
  zone: StoreZone | null;
  incidentId: number | null;
  incidentDescription: string | null;
  sentAt: string;
  sentBy: string;
  status: MaintenanceStatus;
  daysOpen: number;
  resolvedAt: string | null;
  responseNotes: string | null;
  updatedAt: string;
}

export interface MaintenanceInput {
  subject: string;
  recipient: string;
  recipientEmail: string | null;
  body: string;
  zone: StoreZone | null;
  incidentId: number | null;
  sentAt: string | null;
}

// ---------------------------------------------------------------- Libro de relevo

export interface HandoverNote {
  id: number;
  author: string;
  content: string;
  important: boolean;
  createdAt: string;
  mine: boolean;
  readByMe: boolean;
  readers: { username: string; readAt: string }[];
}

// ---------------------------------------------------------------- Rondas

export type PatrolStatus = 'EN_CURSO' | 'COMPLETADA' | 'INCOMPLETA';

export interface PatrolPoint {
  id: number;
  name: string;
  zone: StoreZone;
  instructions: string | null;
  position: number;
  active: boolean;
}

export interface PatrolPointInput {
  name: string;
  zone: StoreZone;
  instructions: string;
  position: number;
  active: boolean;
}

export interface Patrol {
  id: number;
  username: string;
  startedAt: string;
  finishedAt: string | null;
  status: PatrolStatus;
  notes: string | null;
  checkedPoints: number;
  anomalies: number;
  points:
    | {
        pointId: number;
        name: string;
        zone: StoreZone;
        instructions: string | null;
        checked: boolean;
        ok: boolean | null;
        checkedAt: string | null;
        notes: string | null;
      }[]
    | null;
}

// ---------------------------------------------------------------- Hurtos

export type StoreSection =
  | 'MATERIALES'
  | 'MADERA'
  | 'ELECTRICIDAD'
  | 'ILUMINACION'
  | 'HERRAMIENTAS'
  | 'FERRETERIA'
  | 'FONTANERIA'
  | 'BANO'
  | 'COCINA'
  | 'CERAMICA'
  | 'SUELOS'
  | 'PINTURA'
  | 'DECORACION'
  | 'JARDIN'
  | 'CLIMATIZACION'
  | 'ORDENACION'
  | 'OTRA';
export type SuspectSex = 'HOMBRE' | 'MUJER';
export type AgeRange = 'MENOR' | 'DE_18_A_25' | 'DE_26_A_35' | 'DE_36_A_45' | 'DE_46_A_60' | 'MAS_DE_60';
export type TheftMethod =
  | 'OCULTA_EN_ROPA'
  | 'BOLSO_MOCHILA'
  | 'ARRANCA_BLISTER'
  | 'CAMBIA_ETIQUETA'
  | 'DENTRO_DE_OTRO_PRODUCTO'
  | 'SALE_SIN_PAGAR'
  | 'CARRO_LLENO'
  | 'CAJA_AUTOCOBRO'
  | 'OTRO';

export interface TheftProfile {
  section: StoreSection | null;
  suspectSex: SuspectSex | null;
  suspectAge: AgeRange | null;
  suspectsCount: number | null;
  method: TheftMethod | null;
  repeatOffender: boolean;
}

export interface PackagingFind {
  id: number;
  foundAt: string;
  zone: StoreZone;
  location: string;
  section: StoreSection;
  product: string;
  quantity: number;
  estimatedValue: number | null;
  registeredBy: string;
  notes: string | null;
  createdAt: string;
}

export interface PackagingFindInput {
  foundAt: string;
  zone: StoreZone;
  location: string;
  section: StoreSection;
  product: string;
  quantity: number;
  estimatedValue: number | null;
  notes: string;
}

export interface TheftAnalysis {
  days: number;
  thefts: number;
  finds: number;
  bySection: { section: StoreSection; thefts: number; theftValue: number; finds: number; findItems: number; findValue: number }[];
  findsByZone: { key: StoreZone; count: number }[];
  topFindLocations: { zone: StoreZone; location: string; finds: number; items: number }[];
  bySex: { key: string | null; count: number }[];
  byAge: { key: string | null; count: number }[];
  byGroup: { key: string | null; count: number }[];
  byMethod: { key: string | null; count: number }[];
  byHour: { key: string; count: number }[];
  byWeekday: { key: string; count: number }[];
  repeatOffenders: number;
  withProfile: number;
}

export interface Theft extends TheftProfile {
  id: number;
  occurredAt: string;
  zone: StoreZone;
  products: string;
  recoveredValue: number;
  lostValue: number;
  detained: boolean;
  policeNotified: boolean;
  complaintNumber: string | null;
  suspectDescription: string | null;
  incidentId: number | null;
  registeredBy: string;
  notes: string | null;
  createdAt: string;
}

export interface TheftInput extends TheftProfile {
  occurredAt: string;
  zone: StoreZone;
  products: string;
  recoveredValue: number;
  lostValue: number;
  detained: boolean;
  policeNotified: boolean;
  complaintNumber: string;
  suspectDescription: string;
  incidentId: number | null;
  notes: string;
}

export interface TheftStats {
  days: number;
  count: number;
  detained: number;
  recoveredValue: number;
  lostValue: number;
  byZone: { zone: StoreZone; count: number; value: number }[];
}

// ---------------------------------------------------------------- Contra incendios

export type FireEquipmentType =
  | 'EXTINTOR'
  | 'BIE'
  | 'SALIDA_EMERGENCIA'
  | 'PUERTA_CORTAFUEGOS'
  | 'PULSADOR_ALARMA'
  | 'DETECTOR'
  | 'ALUMBRADO_EMERGENCIA'
  | 'OTRO';
export type FireCheckResult = 'OK' | 'DEFICIENCIA';

export interface FireCheck {
  id: number;
  equipmentId: number;
  checkedAt: string;
  checkedBy: string;
  result: FireCheckResult;
  notes: string | null;
}

export interface FireEquipment {
  id: number;
  code: string;
  type: FireEquipmentType;
  location: string;
  zone: StoreZone;
  nextReview: string | null;
  active: boolean;
  notes: string | null;
  lastCheck: FireCheck | null;
  reviewOverdue: boolean;
  checkOverdue: boolean;
  deficiency: boolean;
}

export interface FireEquipmentInput {
  code: string;
  type: FireEquipmentType;
  location: string;
  zone: StoreZone;
  nextReview: string | null;
  active: boolean;
  notes: string;
}

// ---------------------------------------------------------------- Avisos

export interface Alerts {
  keysOut: number;
  keysOverdue: number;
  episOut: number;
  episOverdue: number;
  episNotUsable: number;
  lostItemsInCustody: number;
  lostItemsLong: number;
  visitorsInside: number;
  maintenancePending: number;
  handoverUnread: number;
  handoverUnreadImportant: number;
  patrolsInProgress: number;
  lastPatrolFinishedAt: string | null;
  fireReviewOverdue: number;
  fireUnchecked: number;
  fireDeficiencies: number;
}

export interface UserCreateInput {
  username: string;
  password: string;
  roleName: Role;
  complaintsAccess: boolean;
}

export interface UserUpdateInput {
  username?: string;
  password?: string;
  roleName?: Role;
  enabled?: boolean;
  complaintsAccess?: boolean;
}

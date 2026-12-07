// Textos en castellano y reglas de negocio replicadas del backend
// (las transiciones las valida siempre el servidor; aquí solo sirven
// para mostrar únicamente los botones que tienen sentido).

import type {
  AgeRange,
  StoreSection,
  SuspectSex,
  TheftMethod,
  AssetCategory,
  AssetStatus,
  FireEquipmentType,
  LostItemCategory,
  LostItemStatus,
  MaintenanceStatus,
  PatrolStatus,
  VisitorType,
  IncidentPriority,
  IncidentStatus,
  IncidentType,
  InterventionStatus,
  Role,
  ShiftStatus,
  StoreZone,
} from '../api/types';

export const ROLE_LABEL: Record<Role, string> = {
  ROLE_ADMIN: 'Administrador',
  ROLE_SUPERVISOR: 'Supervisor',
  ROLE_VIGILANTE: 'Vigilante',
};

export const INCIDENT_STATUS_LABEL: Record<IncidentStatus, string> = {
  ABIERTA: 'Abierta',
  EN_CURSO: 'En curso',
  RESUELTA: 'Resuelta',
  CERRADA: 'Cerrada',
};

export const PRIORITY_LABEL: Record<IncidentPriority, string> = {
  BAJA: 'Baja',
  MEDIA: 'Media',
  ALTA: 'Alta',
  CRITICA: 'Crítica',
};

export const TYPE_LABEL: Record<IncidentType, string> = {
  ROBO: 'Robo',
  VANDALISMO: 'Vandalismo',
  INTRUSION: 'Intrusión',
  EMERGENCIA_MEDICA: 'Emergencia médica',
  INCENDIO: 'Incendio',
  ACCIDENTE_LABORAL: 'Accidente laboral',
  DISTURBIO_CLIENTE: 'Disturbio de cliente',
  FALLO_TECNICO: 'Fallo técnico',
  OBJETO_PERDIDO: 'Objeto perdido',
  OTRO: 'Otro',
};

export const ZONE_LABEL: Record<StoreZone, string> = {
  ENTRADA_PRINCIPAL: 'Entrada principal',
  SALIDA_EMERGENCIA: 'Salida de emergencia',
  ALMACEN: 'Almacén',
  ZONA_CARGA_DESCARGA: 'Carga y descarga',
  CAJAS: 'Cajas',
  ATENCION_AL_CLIENTE: 'Atención al cliente',
  PASILLO_VENTA: 'Pasillo de venta',
  PARKING: 'Parking',
  JARDINERIA_EXTERIOR: 'Jardinería exterior',
  OFICINA_SEGURIDAD: 'Oficina de seguridad',
  SALA_TECNICA: 'Sala técnica',
  OTRA: 'Otra',
};

export const INTERVENTION_STATUS_LABEL: Record<InterventionStatus, string> = {
  ABIERTA: 'Abierta',
  EN_CURSO: 'En curso',
  FINALIZADA: 'Finalizada',
  CANCELADA: 'Cancelada',
};

export const SHIFT_STATUS_LABEL: Record<ShiftStatus, string> = {
  PROGRAMADO: 'Programado',
  EN_CURSO: 'En curso',
  FINALIZADO: 'Finalizado',
  CANCELADO: 'Cancelado',
};

export const INTERVENTION_TYPES = ['RONDA', 'AVISO', 'DETENCION', 'ASISTENCIA', 'REVISION', 'OTRA'];
export const SHIFT_TYPES = ['MAÑANA', 'TARDE', 'NOCHE', 'PARTIDO'];

export const INCIDENT_TRANSITIONS: Record<IncidentStatus, IncidentStatus[]> = {
  ABIERTA: ['EN_CURSO', 'RESUELTA', 'CERRADA'],
  EN_CURSO: ['ABIERTA', 'RESUELTA'],
  RESUELTA: ['EN_CURSO', 'CERRADA'],
  CERRADA: ['ABIERTA'],
};

export const INTERVENTION_TRANSITIONS: Record<InterventionStatus, InterventionStatus[]> = {
  ABIERTA: ['EN_CURSO', 'FINALIZADA', 'CANCELADA'],
  EN_CURSO: ['FINALIZADA', 'CANCELADA'],
  FINALIZADA: [],
  CANCELADA: [],
};

export const SHIFT_TRANSITIONS: Record<ShiftStatus, ShiftStatus[]> = {
  PROGRAMADO: ['EN_CURSO', 'CANCELADO'],
  EN_CURSO: ['FINALIZADO'],
  FINALIZADO: [],
  CANCELADO: [],
};

/** Texto del botón para pasar a cada estado */
export const INCIDENT_ACTION_LABEL: Record<IncidentStatus, string> = {
  ABIERTA: 'Reabrir',
  EN_CURSO: 'Marcar en curso',
  RESUELTA: 'Marcar resuelta',
  CERRADA: 'Cerrar',
};

export const INTERVENTION_ACTION_LABEL: Record<InterventionStatus, string> = {
  ABIERTA: 'Reabrir',
  EN_CURSO: 'Iniciar',
  FINALIZADA: 'Finalizar',
  CANCELADA: 'Cancelar',
};

// ---------------------------------------------------------------- Módulos de control

export const ASSET_CATEGORY_LABEL: Record<AssetCategory, string> = {
  LLAVE: 'Llave',
  ARNES: 'Arnés',
  LINEA_VIDA: 'Línea de vida',
  CASCO: 'Casco',
  OTRO_EPI: 'Otro EPI',
};

export const EPI_CATEGORY_LABEL: Partial<Record<AssetCategory, string>> = {
  ARNES: 'Arnés',
  LINEA_VIDA: 'Línea de vida',
  CASCO: 'Casco',
  OTRO_EPI: 'Otro EPI',
};

export const ASSET_STATUS_LABEL: Record<AssetStatus, string> = {
  DISPONIBLE: 'Disponible',
  PRESTADO: 'Entregado',
  NO_APTO: 'No apto',
  BAJA: 'De baja',
};

export const LOST_CATEGORY_LABEL: Record<LostItemCategory, string> = {
  CARTERA_DOCUMENTACION: 'Cartera / documentación',
  LLAVES: 'Llaves',
  ELECTRONICA: 'Electrónica / móvil',
  ROPA_ACCESORIOS: 'Ropa y accesorios',
  JOYAS: 'Joyas / relojes',
  DINERO: 'Dinero',
  BOLSO_MOCHILA: 'Bolso / mochila',
  HERRAMIENTA: 'Herramienta',
  OTRO: 'Otro',
};

export const LOST_STATUS_LABEL: Record<LostItemStatus, string> = {
  EN_CUSTODIA: 'En custodia',
  ENTREGADO: 'Entregado al dueño',
  ENVIADO_AYUNTAMIENTO: 'Enviado al Ayuntamiento',
  DESECHADO: 'Desechado',
};

export const VISITOR_TYPE_LABEL: Record<VisitorType, string> = {
  CONTRATA: 'Contrata',
  TRANSPORTISTA: 'Transportista',
  VISITA: 'Visita',
  OTRO: 'Otro',
};

export const MAINTENANCE_STATUS_LABEL: Record<MaintenanceStatus, string> = {
  PENDIENTE: 'Pendiente',
  EN_PROCESO: 'En proceso',
  RESUELTO: 'Resuelto',
};

export const PATROL_STATUS_LABEL: Record<PatrolStatus, string> = {
  EN_CURSO: 'En curso',
  COMPLETADA: 'Completada',
  INCOMPLETA: 'Incompleta',
};

export const FIRE_TYPE_LABEL: Record<FireEquipmentType, string> = {
  EXTINTOR: 'Extintor',
  BIE: 'BIE (manguera)',
  SALIDA_EMERGENCIA: 'Salida de emergencia',
  PUERTA_CORTAFUEGOS: 'Puerta cortafuegos',
  PULSADOR_ALARMA: 'Pulsador de alarma',
  DETECTOR: 'Detector',
  ALUMBRADO_EMERGENCIA: 'Alumbrado de emergencia',
  OTRO: 'Otro',
};

// ---------------------------------------------------------------- Análisis de hurtos

export const SECTION_LABEL: Record<StoreSection, string> = {
  MATERIALES: 'Materiales de construcción',
  MADERA: 'Madera',
  ELECTRICIDAD: 'Electricidad',
  ILUMINACION: 'Iluminación',
  HERRAMIENTAS: 'Herramientas',
  FERRETERIA: 'Ferretería',
  FONTANERIA: 'Fontanería',
  BANO: 'Baño',
  COCINA: 'Cocina',
  CERAMICA: 'Cerámica',
  SUELOS: 'Suelos',
  PINTURA: 'Pintura',
  DECORACION: 'Decoración',
  JARDIN: 'Jardín',
  CLIMATIZACION: 'Climatización',
  ORDENACION: 'Ordenación',
  OTRA: 'Otra',
};

export const SEX_LABEL: Record<SuspectSex, string> = { HOMBRE: 'Hombre', MUJER: 'Mujer' };

export const AGE_LABEL: Record<AgeRange, string> = {
  MENOR: 'Menor de 18',
  DE_18_A_25: '18 a 25',
  DE_26_A_35: '26 a 35',
  DE_36_A_45: '36 a 45',
  DE_46_A_60: '46 a 60',
  MAS_DE_60: 'Más de 60',
};

export const GROUP_LABEL: Record<string, string> = { SOLO: 'Solo/a', PAREJA: 'En pareja', GRUPO: 'En grupo (3 o más)' };

export const METHOD_LABEL: Record<TheftMethod, string> = {
  OCULTA_EN_ROPA: 'Lo oculta en la ropa',
  BOLSO_MOCHILA: 'En bolso o mochila',
  ARRANCA_BLISTER: 'Arranca el blíster / alarma',
  CAMBIA_ETIQUETA: 'Cambia la etiqueta',
  DENTRO_DE_OTRO_PRODUCTO: 'Dentro de otro producto',
  SALE_SIN_PAGAR: 'Sale sin pagar (a la vista)',
  CARRO_LLENO: 'Carro lleno sin pagar',
  CAJA_AUTOCOBRO: 'En cajas de autocobro',
  OTRO: 'Otro',
};

export const WEEKDAY_SHORT = ['Lun', 'Mar', 'Mié', 'Jue', 'Vie', 'Sáb', 'Dom'];

export const keysOf = <T extends string>(record: Record<T, string>) => Object.keys(record) as T[];

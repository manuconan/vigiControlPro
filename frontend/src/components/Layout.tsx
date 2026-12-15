import { useEffect, useState } from 'react';
import { NavLink, Outlet, useLocation } from 'react-router-dom';
import {
  AlertTriangle,
  BookOpenText,
  CalendarClock,
  CalendarDays,
  ClipboardList,
  Contact,
  FileLock2,
  Flame,
  Footprints,
  HardHat,
  KeyRound,
  LayoutDashboard,
  LogOut,
  Menu,
  PackageSearch,
  ShieldCheck,
  ShoppingBag,
  UserCheck,
  Users,
  Wrench,
  X,
} from 'lucide-react';
import clsx from 'clsx';
import { useAuth } from '../auth/AuthContext';
import type { Alerts, Role } from '../api/types';
import { ROLE_LABEL } from '../lib/labels';
import { useAlerts } from './AlertsPanel';
import { ErrorBoundary } from './ErrorBoundary';

interface NavItem {
  to: string;
  label: string;
  icon: typeof LayoutDashboard;
  roles?: Role[];
  /** Permiso individual además del rol (denuncias: ADMIN o autorizado) */
  requires?: 'complaints';
  badge?: 'handover' | 'keys' | 'epis' | 'fire';
}

const NAV: { title?: string; items: NavItem[] }[] = [
  {
    items: [
      { to: '/', label: 'Panel', icon: LayoutDashboard },
      { to: '/relevo', label: 'Libro de relevo', icon: BookOpenText, badge: 'handover' },
    ],
  },
  {
    title: 'Incidencias',
    items: [
      { to: '/incidencias', label: 'Incidencias', icon: AlertTriangle },
      { to: '/intervenciones', label: 'Intervenciones', icon: ClipboardList },
      { to: '/hurtos', label: 'Hurtos y retenciones', icon: ShoppingBag },
      { to: '/denuncias', label: 'Casos de denuncias', icon: FileLock2, requires: 'complaints' },
      { to: '/mantenimiento', label: 'Avisos a mantenimiento', icon: Wrench },
    ],
  },
  {
    title: 'Control',
    items: [
      { to: '/llaves', label: 'Llaves', icon: KeyRound, badge: 'keys' },
      { to: '/epis', label: 'Arneses y EPIs', icon: HardHat, badge: 'epis' },
      { to: '/visitas', label: 'Contratas y visitas', icon: UserCheck },
      { to: '/trabajadores', label: 'Fichero de contratas', icon: Contact, roles: ['ROLE_ADMIN'] },
      { to: '/objetos-perdidos', label: 'Objetos perdidos', icon: PackageSearch },
      { to: '/rondas', label: 'Rondas', icon: Footprints },
      { to: '/contra-incendios', label: 'Contra incendios', icon: Flame, badge: 'fire' },
    ],
  },
  {
    title: 'Turnos y equipo',
    items: [
      { to: '/mis-turnos', label: 'Mis turnos', icon: CalendarClock },
      { to: '/turnos', label: 'Planificación de turnos', icon: CalendarDays, roles: ['ROLE_ADMIN', 'ROLE_SUPERVISOR'] },
      { to: '/usuarios', label: 'Usuarios', icon: Users, roles: ['ROLE_ADMIN'] },
    ],
  },
];

/** Número rojo junto a la opción del menú cuando hay algo que atender */
function badgeCount(kind: NavItem['badge'], a: Alerts | undefined): number {
  if (!a || !kind) return 0;
  switch (kind) {
    case 'handover':
      return a.handoverUnread;
    case 'keys':
      return a.keysOverdue;
    case 'epis':
      return a.episOverdue + a.episNotUsable;
    case 'fire':
      return a.fireDeficiencies + a.fireReviewOverdue + a.fireUnchecked;
  }
}

export function Layout() {
  const { user, logout, hasRole, canSeeComplaints } = useAuth();
  const [open, setOpen] = useState(false);
  const location = useLocation();
  const alerts = useAlerts();

  useEffect(() => setOpen(false), [location.pathname]);

  const sections = NAV.map((s) => ({ ...s, items: s.items.filter((item) => (!item.roles || hasRole(...item.roles)) && (item.requires !== 'complaints' || canSeeComplaints)) })).filter((s) => s.items.length);

  const sidebar = (
    <div className="flex h-full flex-col bg-slate-900 text-slate-300">
      <div className="flex h-16 items-center gap-2.5 px-5">
        <ShieldCheck className="h-7 w-7 text-brand-500" />
        <div className="leading-tight">
          <p className="text-sm font-semibold text-white">VigiControl Pro</p>
          <p className="text-[11px] text-slate-400">Gestión de seguridad</p>
        </div>
      </div>
      <nav className="min-h-0 flex-1 space-y-4 overflow-y-auto px-3 py-3" aria-label="Principal">
        {sections.map((section, i) => (
          <div key={section.title ?? i} className="space-y-0.5">
            {section.title && <p className="px-3 pb-1 text-[11px] font-semibold uppercase tracking-wider text-slate-500">{section.title}</p>}
            {section.items.map(({ to, label, icon: Icon, badge }) => {
              const count = badgeCount(badge, alerts.data);
              return (
                <NavLink
                  key={to}
                  to={to}
                  end={to === '/'}
                  className={({ isActive }) =>
                    clsx(
                      'flex items-center gap-3 rounded-md px-3 py-1.5 text-sm font-medium transition-colors',
                      isActive ? 'bg-slate-800 text-white' : 'hover:bg-slate-800/60 hover:text-white',
                    )
                  }
                >
                  <Icon className="h-4 w-4 shrink-0" />
                  <span className="flex-1 truncate">{label}</span>
                  {count > 0 && (
                    <span className="rounded-full bg-red-500 px-1.5 py-0.5 text-[10px] font-semibold leading-none text-white" aria-label={`${count} pendientes`}>
                      {count > 99 ? '99+' : count}
                    </span>
                  )}
                </NavLink>
              );
            })}
          </div>
        ))}
      </nav>
      <div className="border-t border-slate-800 p-4">
        <div className="flex items-center gap-3">
          <div className="flex h-9 w-9 items-center justify-center rounded-full bg-brand-600 text-sm font-semibold uppercase text-white">
            {user?.username.slice(0, 2)}
          </div>
          <div className="min-w-0 flex-1">
            <p className="truncate text-sm font-medium text-white">{user?.username}</p>
            <p className="text-xs text-slate-400">{user && ROLE_LABEL[user.role]}</p>
          </div>
          <button onClick={logout} className="rounded-md p-2 text-slate-400 hover:bg-slate-800 hover:text-white" title="Cerrar sesión" aria-label="Cerrar sesión">
            <LogOut className="h-4 w-4" />
          </button>
        </div>
      </div>
    </div>
  );

  return (
    <div className="min-h-screen bg-slate-50">
      {/* Escritorio */}
      <aside className="fixed inset-y-0 left-0 hidden w-64 lg:block">{sidebar}</aside>

      {/* Móvil */}
      {open && (
        <div className="fixed inset-0 z-40 lg:hidden">
          <div className="absolute inset-0 bg-slate-900/50" onClick={() => setOpen(false)} />
          <aside className="relative h-full w-64">
            {sidebar}
            <button onClick={() => setOpen(false)} className="absolute right-3 top-4 rounded p-1 text-slate-400 hover:text-white" aria-label="Cerrar menú">
              <X className="h-5 w-5" />
            </button>
          </aside>
        </div>
      )}

      <div className="lg:pl-64">
        <header className="sticky top-0 z-30 flex h-14 items-center gap-3 border-b border-slate-200 bg-white/90 px-4 backdrop-blur lg:hidden">
          <button onClick={() => setOpen(true)} className="rounded-md p-1.5 text-slate-600 hover:bg-slate-100" aria-label="Abrir menú">
            <Menu className="h-5 w-5" />
          </button>
          <ShieldCheck className="h-5 w-5 text-brand-600" />
          <span className="text-sm font-semibold text-slate-900">VigiControl Pro</span>
        </header>
        <main className="mx-auto max-w-7xl px-4 py-6 sm:px-6 lg:px-8 lg:py-8">
          <ErrorBoundary resetKey={location.pathname}>
            <Outlet />
          </ErrorBoundary>
        </main>
      </div>
    </div>
  );
}

import { Navigate, Route, Routes } from 'react-router-dom';
import { RequireAuth } from './auth/RequireAuth';
import { Layout } from './components/Layout';
import { LoginPage } from './pages/LoginPage';
import { DashboardPage } from './pages/DashboardPage';
import { IncidentsPage } from './pages/incidents/IncidentsPage';
import { IncidentDetailPage } from './pages/incidents/IncidentDetailPage';
import { InterventionsPage } from './pages/InterventionsPage';
import { ShiftsPage } from './pages/shifts/ShiftsPage';
import { MyShiftsPage } from './pages/shifts/MyShiftsPage';
import { UsersPage } from './pages/users/UsersPage';
import { AssetsPage } from './pages/assets/AssetsPage';
import { LostItemsPage } from './pages/LostItemsPage';
import { VisitsPage } from './pages/VisitsPage';
import { MaintenancePage } from './pages/MaintenancePage';
import { HandoverPage } from './pages/HandoverPage';
import { PatrolsPage } from './pages/PatrolsPage';
import { TheftsPage } from './pages/thefts/TheftsPage';
import { FirePage } from './pages/FirePage';
import { WorkersPage } from './pages/WorkersPage';
import { ComplaintsPage } from './pages/complaints/ComplaintsPage';
import { NotFoundPage } from './pages/NotFoundPage';

export default function App() {
  return (
    <Routes>
      <Route path="/login" element={<LoginPage />} />

      <Route element={<RequireAuth />}>
        <Route element={<Layout />}>
          <Route index element={<DashboardPage />} />
          <Route path="incidencias" element={<IncidentsPage />} />
          <Route path="incidencias/:id" element={<IncidentDetailPage />} />
          <Route path="intervenciones" element={<InterventionsPage />} />
          <Route path="mis-turnos" element={<MyShiftsPage />} />

          {/* Módulos de control (todos los roles; las acciones de gestión se limitan dentro) */}
          <Route path="relevo" element={<HandoverPage />} />
          <Route path="llaves" element={<AssetsPage key="LLAVES" group="LLAVES" />} />
          <Route path="epis" element={<AssetsPage key="EPIS" group="EPIS" />} />
          <Route path="visitas" element={<VisitsPage />} />
          <Route path="objetos-perdidos" element={<LostItemsPage />} />
          <Route path="rondas" element={<PatrolsPage />} />
          <Route path="contra-incendios" element={<FirePage />} />
          <Route path="hurtos" element={<TheftsPage />} />
          <Route path="mantenimiento" element={<MaintenancePage />} />
          {/* Acceso restringido: la página comprueba el permiso y el servidor lo vuelve a comprobar */}
          <Route path="denuncias" element={<ComplaintsPage />} />

          <Route element={<RequireAuth roles={['ROLE_ADMIN', 'ROLE_SUPERVISOR']} />}>
            <Route path="turnos" element={<ShiftsPage />} />
          </Route>
          <Route element={<RequireAuth roles={['ROLE_ADMIN']} />}>
            <Route path="usuarios" element={<UsersPage />} />
            <Route path="trabajadores" element={<WorkersPage />} />
          </Route>

          <Route path="404" element={<NotFoundPage />} />
          <Route path="*" element={<Navigate to="/404" replace />} />
        </Route>
      </Route>
    </Routes>
  );
}

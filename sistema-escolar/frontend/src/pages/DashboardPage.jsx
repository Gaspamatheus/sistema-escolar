import { useAuth } from '../hooks/useAuth';
import AdminDashboard from './admin/AdminDashboard';
import DiretoraDashboard from './diretora/DiretoraDashboard';
import ProfessorDashboard from './professor/ProfessorDashboard';

/** Painel inicial: cada perfil possui o seu próprio dashboard. */
export default function DashboardPage() {
  const { usuario } = useAuth();
  if (usuario.perfil === 'ADMIN') return <AdminDashboard />;
  if (usuario.perfil === 'DIRETORA') return <DiretoraDashboard />;
  return <ProfessorDashboard />;
}

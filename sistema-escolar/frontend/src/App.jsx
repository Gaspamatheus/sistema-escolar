import { Navigate, Route, Routes } from 'react-router-dom';
import Layout from './components/Layout';
import RotaProtegida from './components/RotaProtegida';
import { Vazio } from './components/Ui';
import LoginPage from './pages/LoginPage';
import DashboardPage from './pages/DashboardPage';
import UsuariosPage from './pages/admin/UsuariosPage';
import ProfessoresPage from './pages/ProfessoresPage';
import SetoresPage from './pages/admin/SetoresPage';
import ManuaisPage from './pages/ManuaisPage';
import AvisosPage from './pages/AvisosPage';
import AvisoDetalhePage from './pages/AvisoDetalhePage';
import SolicitacoesRelatorioPage from './pages/SolicitacoesRelatorioPage';
import SolicitacaoDetalhePage from './pages/SolicitacaoDetalhePage';
import RelatoriosPage from './pages/RelatoriosPage';
import AtestadosPage from './pages/AtestadosPage';
import FolgasPage from './pages/FolgasPage';
import DocumentosPage from './pages/DocumentosPage';
import NotificacoesPage from './pages/NotificacoesPage';
import PerfilPage from './pages/PerfilPage';
import AtividadesProfessorPage from './pages/diretora/AtividadesProfessorPage';
import { useAuth } from './hooks/useAuth';

export default function App() {
  const { usuario } = useAuth();
  return (
    <Routes>
      <Route path="/login" element={usuario ? <Navigate to="/" replace /> : <LoginPage />} />

      <Route element={<RotaProtegida />}>
        <Route element={<Layout />}>
          <Route index element={<DashboardPage />} />
          <Route path="manuais" element={<ManuaisPage />} />
          <Route path="documentos" element={<DocumentosPage />} />
          <Route path="notificacoes" element={<NotificacoesPage />} />
          <Route path="perfil" element={<PerfilPage />} />

          <Route element={<RotaProtegida perfis={['ADMIN']} />}>
            <Route path="usuarios" element={<UsuariosPage />} />
            <Route path="setores" element={<SetoresPage />} />
          </Route>

          <Route element={<RotaProtegida perfis={['ADMIN', 'DIRETORA']} />}>
            <Route path="professores" element={<ProfessoresPage />} />
          </Route>

          <Route element={<RotaProtegida perfis={['DIRETORA']} />}>
            <Route path="professores/:id" element={<AtividadesProfessorPage />} />
          </Route>

          <Route element={<RotaProtegida perfis={['DIRETORA', 'PROFESSOR']} />}>
            <Route path="avisos" element={<AvisosPage />} />
            <Route path="avisos/:id" element={<AvisoDetalhePage />} />
            <Route path="relatorios" element={<RelatoriosPage />} />
            <Route path="relatorios/solicitacoes" element={<SolicitacoesRelatorioPage />} />
            <Route path="relatorios/solicitacoes/:id" element={<SolicitacaoDetalhePage />} />
            <Route path="atestados" element={<AtestadosPage />} />
            <Route path="folgas" element={<FolgasPage />} />
          </Route>

          <Route path="*" element={<Vazio icone="alerta" titulo="Página não encontrada" texto="Verifique o endereço ou use o menu." />} />
        </Route>
      </Route>
    </Routes>
  );
}

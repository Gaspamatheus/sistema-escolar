import { Navigate, Outlet, useLocation } from 'react-router-dom';
import { useAuth } from '../hooks/useAuth';
import { Carregando, Vazio } from './Ui';

/**
 * Protege as rotas no front-end. É uma camada de usabilidade: a autorização definitiva
 * é sempre validada pelo backend em cada endpoint.
 */
export default function RotaProtegida({ perfis }) {
  const { usuario, carregando } = useAuth();
  const local = useLocation();

  if (carregando) return <Carregando texto="Verificando sessão..." />;
  if (!usuario) return <Navigate to="/login" replace state={{ de: local.pathname + local.search }} />;
  if (perfis && !perfis.includes(usuario.perfil)) {
    return <Vazio icone="alerta" titulo="Acesso não permitido" texto="Seu perfil não tem acesso a esta área." />;
  }
  return <Outlet />;
}

import { createContext, useCallback, useEffect, useMemo, useState } from 'react';
import { registrarAoExpirarSessao, tokenStorage } from '../services/api';
import { authService } from '../services/servicos';

export const AuthContext = createContext(null);

export function AuthProvider({ children }) {
  const [usuario, setUsuario] = useState(null);
  const [carregando, setCarregando] = useState(true);

  const sair = useCallback(() => {
    tokenStorage.remover();
    setUsuario(null);
  }, []);

  useEffect(() => {
    registrarAoExpirarSessao(() => setUsuario(null));
    if (!tokenStorage.obter()) {
      setCarregando(false);
      return;
    }
    authService
      .me()
      .then(setUsuario)
      .catch(() => tokenStorage.remover())
      .finally(() => setCarregando(false));
  }, []);

  const entrar = useCallback(async (login, senha) => {
    const resposta = await authService.login(login, senha);
    tokenStorage.salvar(resposta.token);
    setUsuario(resposta.usuario);
    return resposta.usuario;
  }, []);

  const valor = useMemo(
    () => ({
      usuario,
      carregando,
      autenticado: !!usuario,
      entrar,
      sair,
      temPerfil: (...perfis) => !!usuario && perfis.includes(usuario.perfil),
    }),
    [usuario, carregando, entrar, sair],
  );

  return <AuthContext.Provider value={valor}>{children}</AuthContext.Provider>;
}

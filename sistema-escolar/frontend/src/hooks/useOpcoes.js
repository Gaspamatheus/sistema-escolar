import { useEffect, useState } from 'react';
import { professorService, setorService } from '../services/servicos';

/** Carrega listas usadas em filtros e formulários (professores e setores). */
export function useOpcoes({ professores = false, setores = false, apenasAtivos = false } = {}) {
  const [listaProfessores, setListaProfessores] = useState([]);
  const [listaSetores, setListaSetores] = useState([]);

  useEffect(() => {
    if (professores) {
      professorService
        .listar(apenasAtivos ? { ativo: true } : {})
        .then(setListaProfessores)
        .catch(() => setListaProfessores([]));
    }
    if (setores) {
      setorService.listar(apenasAtivos).then(setListaSetores).catch(() => setListaSetores([]));
    }
  }, [professores, setores, apenasAtivos]);

  return { professores: listaProfessores, setores: listaSetores };
}

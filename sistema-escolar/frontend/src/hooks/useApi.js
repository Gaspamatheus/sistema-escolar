import { useCallback, useEffect, useRef, useState } from 'react';
import { mensagemErro } from '../services/api';

/**
 * Executa uma chamada à API e expõe { dados, carregando, erro, recarregar }.
 * A chamada é refeita sempre que as dependências mudam.
 */
export function useApi(funcao, dependencias = []) {
  const [dados, setDados] = useState(null);
  const [carregando, setCarregando] = useState(true);
  const [erro, setErro] = useState(null);
  const ultimaChamada = useRef(0);

  // eslint-disable-next-line react-hooks/exhaustive-deps
  const executar = useCallback(funcao, dependencias);

  const recarregar = useCallback(async () => {
    const id = ++ultimaChamada.current;
    setCarregando(true);
    setErro(null);
    try {
      const resultado = await executar();
      if (id === ultimaChamada.current) setDados(resultado);
    } catch (e) {
      if (id === ultimaChamada.current) setErro(await mensagemErro(e, 'Não foi possível carregar os dados.'));
    } finally {
      if (id === ultimaChamada.current) setCarregando(false);
    }
  }, [executar]);

  useEffect(() => {
    recarregar();
  }, [recarregar]);

  return { dados, carregando, erro, recarregar, setDados };
}

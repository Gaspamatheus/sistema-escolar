import { useCallback, useEffect, useState } from 'react';
import { notificacaoService } from '../services/servicos';

const INTERVALO_MS = 30000;

/** Contador de notificações não lidas, atualizado periodicamente. */
export function useContadorNotificacoes(ativo) {
  const [total, setTotal] = useState(0);

  const atualizar = useCallback(() => {
    if (!ativo) return;
    notificacaoService.contagem().then(setTotal).catch(() => {});
  }, [ativo]);

  useEffect(() => {
    atualizar();
    if (!ativo) return undefined;
    const t = setInterval(atualizar, INTERVALO_MS);
    const aoFocar = () => atualizar();
    window.addEventListener('focus', aoFocar);
    window.addEventListener('notificacoes:atualizar', aoFocar);
    return () => {
      clearInterval(t);
      window.removeEventListener('focus', aoFocar);
      window.removeEventListener('notificacoes:atualizar', aoFocar);
    };
  }, [ativo, atualizar]);

  return { total, atualizar };
}

/** Solicita a atualização do contador de notificações em qualquer componente. */
export function sinalizarNotificacoes() {
  window.dispatchEvent(new Event('notificacoes:atualizar'));
}

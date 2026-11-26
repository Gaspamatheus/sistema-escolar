import { createContext, useCallback, useMemo, useRef, useState } from 'react';

export const ToastContext = createContext(null);

export function ToastProvider({ children }) {
  const [toasts, setToasts] = useState([]);
  const proximoId = useRef(1);

  const remover = useCallback((id) => setToasts((t) => t.filter((x) => x.id !== id)), []);

  const mostrar = useCallback(
    (mensagem, tipo = 'info') => {
      const id = proximoId.current++;
      setToasts((t) => [...t, { id, mensagem, tipo }]);
      setTimeout(() => remover(id), tipo === 'erro' ? 6000 : 3800);
    },
    [remover],
  );

  const api = useMemo(
    () => ({
      sucesso: (m) => mostrar(m, 'sucesso'),
      erro: (m) => mostrar(m, 'erro'),
      info: (m) => mostrar(m, 'info'),
    }),
    [mostrar],
  );

  return (
    <ToastContext.Provider value={api}>
      {children}
      <div className="toasts" role="status" aria-live="polite">
        {toasts.map((t) => (
          <div key={t.id} className={`toast toast-${t.tipo}`} onClick={() => remover(t.id)}>
            {t.mensagem}
          </div>
        ))}
      </div>
    </ToastContext.Provider>
  );
}

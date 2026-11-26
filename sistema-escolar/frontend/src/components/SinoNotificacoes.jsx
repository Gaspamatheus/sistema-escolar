import { useEffect, useRef, useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import Icone from './Icone';
import { Carregando } from './Ui';
import { notificacaoService } from '../services/servicos';
import { tempoRelativo } from '../services/formatadores';
import { useContadorNotificacoes } from '../hooks/useNotificacoes';

export default function SinoNotificacoes() {
  const navegar = useNavigate();
  const { total, atualizar } = useContadorNotificacoes(true);
  const [aberto, setAberto] = useState(false);
  const [itens, setItens] = useState(null);
  const ref = useRef(null);

  useEffect(() => {
    if (!aberto) return undefined;
    setItens(null);
    notificacaoService
      .listar({ tamanho: 8 })
      .then((p) => setItens(p.content))
      .catch(() => setItens([]));
    const fora = (e) => ref.current && !ref.current.contains(e.target) && setAberto(false);
    document.addEventListener('mousedown', fora);
    return () => document.removeEventListener('mousedown', fora);
  }, [aberto]);

  const abrir = async (n) => {
    if (!n.lida) {
      await notificacaoService.marcarLida(n.id).catch(() => {});
      atualizar();
    }
    setAberto(false);
    if (n.link) navegar(n.link);
  };

  const marcarTodas = async () => {
    await notificacaoService.marcarTodas().catch(() => {});
    setItens((lista) => lista?.map((n) => ({ ...n, lida: true })));
    atualizar();
  };

  return (
    <div className="dropdown" ref={ref}>
      <button
        className="btn btn-fantasma btn-icone icone-badge"
        onClick={() => setAberto((a) => !a)}
        aria-label={`Notificações${total ? ` (${total} não lidas)` : ''}`}
      >
        <Icone nome="sino" tamanho={21} />
        {total > 0 && <span className="contador-badge">{total > 99 ? '99+' : total}</span>}
      </button>
      {aberto && (
        <div className="dropdown-painel">
          <div className="dropdown-cabecalho">
            <strong>Notificações</strong>
            {total > 0 && (
              <button className="btn btn-fantasma btn-pequeno" onClick={marcarTodas}>
                Marcar todas como lidas
              </button>
            )}
          </div>
          <div className="dropdown-lista">
            {itens === null && <Carregando />}
            {itens?.length === 0 && <div className="vazio">Nenhuma notificação.</div>}
            {itens?.map((n) => (
              <div key={n.id} className={`notificacao ${n.lida ? '' : 'nao-lida'}`} onClick={() => abrir(n)} role="button" tabIndex={0}
                onKeyDown={(e) => e.key === 'Enter' && abrir(n)}>
                <div className="notificacao-titulo">{n.titulo}</div>
                <div className="notificacao-msg">{n.mensagem}</div>
                <div className="notificacao-data">{tempoRelativo(n.criadoEm)}</div>
              </div>
            ))}
          </div>
          <div className="dropdown-rodape">
            <Link to="/notificacoes" onClick={() => setAberto(false)}>
              Ver todas as notificações
            </Link>
          </div>
        </div>
      )}
    </div>
  );
}

import { useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { Abas, CabecalhoPagina, Card, Conteudo, Vazio } from '../components/Ui';
import { useApi } from '../hooks/useApi';
import { sinalizarNotificacoes } from '../hooks/useNotificacoes';
import { notificacaoService } from '../services/servicos';
import { formatarDataHora } from '../services/formatadores';

export default function NotificacoesPage() {
  const navegar = useNavigate();
  const [apenasNaoLidas, setApenasNaoLidas] = useState(false);
  const [pagina, setPagina] = useState(0);
  const { dados, carregando, erro, recarregar } = useApi(
    () => notificacaoService.listar({ apenasNaoLidas, pagina, tamanho: 20 }),
    [apenasNaoLidas, pagina],
  );

  const abrir = async (n) => {
    if (!n.lida) {
      await notificacaoService.marcarLida(n.id).catch(() => {});
      sinalizarNotificacoes();
    }
    if (n.link) navegar(n.link);
    else recarregar();
  };

  const marcarTodas = async () => {
    await notificacaoService.marcarTodas();
    sinalizarNotificacoes();
    recarregar();
  };

  return (
    <>
      <CabecalhoPagina titulo="Notificações" descricao="Acontecimentos relacionados às suas atividades.">
        <button className="btn btn-secundario" onClick={marcarTodas}>Marcar todas como lidas</button>
      </CabecalhoPagina>
      <Card semPadding>
        <div style={{ padding: '0 20px' }}>
          <Abas
            ativa={apenasNaoLidas ? 'nao' : 'todas'}
            aoMudar={(a) => { setPagina(0); setApenasNaoLidas(a === 'nao'); }}
            abas={[{ id: 'todas', rotulo: 'Todas' }, { id: 'nao', rotulo: 'Não lidas' }]}
          />
        </div>
        <Conteudo carregando={carregando} erro={erro} aoTentarNovamente={recarregar}>
          {dados?.content.length === 0 ? <Vazio icone="sino" titulo="Nenhuma notificação" /> : (
            <>
              <div>
                {dados?.content.map((n) => (
                  <div key={n.id} className={`notificacao ${n.lida ? '' : 'nao-lida'}`} style={{ padding: '14px 20px' }}
                    role="button" tabIndex={0} onClick={() => abrir(n)} onKeyDown={(e) => e.key === 'Enter' && abrir(n)}>
                    <div className="notificacao-titulo">{n.titulo}</div>
                    <div className="notificacao-msg">{n.mensagem}</div>
                    <div className="notificacao-data">{formatarDataHora(n.criadoEm)}{n.lida && n.lidaEm ? ` · lida em ${formatarDataHora(n.lidaEm)}` : ''}</div>
                  </div>
                ))}
              </div>
              {dados && dados.totalPages > 1 && (
                <div className="paginacao">
                  <span>Página {dados.page + 1} de {dados.totalPages}</span>
                  <div style={{ display: 'flex', gap: 6 }}>
                    <button className="btn btn-secundario btn-pequeno" disabled={pagina === 0} onClick={() => setPagina((p) => p - 1)}>Anterior</button>
                    <button className="btn btn-secundario btn-pequeno" disabled={pagina + 1 >= dados.totalPages} onClick={() => setPagina((p) => p + 1)}>Próxima</button>
                  </div>
                </div>
              )}
            </>
          )}
        </Conteudo>
      </Card>
    </>
  );
}

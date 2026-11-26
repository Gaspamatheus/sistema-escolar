import { useEffect, useState } from 'react';
import { useSearchParams } from 'react-router-dom';
import Icone from '../components/Icone';
import StatusBadge from '../components/StatusBadge';
import { EnviarRelatorioModal, RelatorioDetalheModal } from '../components/ModaisColaboracao';
import { CabecalhoPagina, Campo, Card, Conteudo, Vazio } from '../components/Ui';
import { useApi } from '../hooks/useApi';
import { useAuth } from '../hooks/useAuth';
import { useOpcoes } from '../hooks/useOpcoes';
import { relatorioService, solicitacaoRelatorioService } from '../services/servicos';
import { formatarDataHora } from '../services/formatadores';

export default function RelatoriosPage() {
  const { usuario } = useAuth();
  const ehDiretora = usuario.perfil === 'DIRETORA';
  const [params, setParams] = useSearchParams();
  const [filtros, setFiltros] = useState({ professorId: '', solicitacaoId: '', inicio: '', fim: '' });
  const { dados, carregando, erro, recarregar } = useApi(
    () => relatorioService.listar(filtros),
    [filtros.professorId, filtros.solicitacaoId, filtros.inicio, filtros.fim],
  );
  const { professores } = useOpcoes({ professores: ehDiretora });
  const solicitacoes = useApi(() => (ehDiretora ? solicitacaoRelatorioService.listar() : Promise.resolve([])), [ehDiretora]);
  const [aberto, setAberto] = useState(null);
  const [enviar, setEnviar] = useState(false);

  useEffect(() => {
    const id = Number(params.get('id'));
    if (id) {
      setAberto(id);
      setParams({}, { replace: true });
    }
  }, [params, setParams]);

  const alterar = (campo) => (e) => setFiltros({ ...filtros, [campo]: e.target.value });

  return (
    <>
      <CabecalhoPagina
        titulo={ehDiretora ? 'Relatórios recebidos' : 'Meus relatórios'}
        descricao={ehDiretora ? 'Relatórios enviados pelos professores.' : 'Relatórios que você enviou à direção.'}
      >
        {!ehDiretora && <button className="btn btn-primario" onClick={() => setEnviar(true)}><Icone nome="upload" tamanho={16} /> Enviar relatório avulso</button>}
      </CabecalhoPagina>
      <Card semPadding>
        <div className="card-corpo filtros" style={{ borderBottom: '1px solid var(--cor-borda)' }}>
          {ehDiretora && (
            <>
              <Campo rotulo="Professor(a)">
                <select className="select" value={filtros.professorId} onChange={alterar('professorId')}>
                  <option value="">Todos</option>
                  {professores.map((p) => <option key={p.id} value={p.id}>{p.nome}</option>)}
                </select>
              </Campo>
              <Campo rotulo="Solicitação">
                <select className="select" value={filtros.solicitacaoId} onChange={alterar('solicitacaoId')}>
                  <option value="">Todas</option>
                  {(solicitacoes.dados || []).map((s) => <option key={s.id} value={s.id}>{s.titulo}</option>)}
                </select>
              </Campo>
            </>
          )}
          <Campo rotulo="Enviado de"><input className="input" type="date" value={filtros.inicio} onChange={alterar('inicio')} /></Campo>
          <Campo rotulo="até"><input className="input" type="date" value={filtros.fim} onChange={alterar('fim')} /></Campo>
        </div>
        <Conteudo carregando={carregando} erro={erro} aoTentarNovamente={recarregar}>
          {dados?.length === 0 ? <Vazio icone="relatorio" titulo="Nenhum relatório encontrado" /> : (
            <div className="tabela-container">
              <table className="tabela">
                <thead>
                  <tr><th>Relatório</th>{ehDiretora && <th>Professor(a)</th>}<th>Solicitação</th><th>Enviado em</th><th>Arquivos</th><th /></tr>
                </thead>
                <tbody>
                  {dados?.map((r) => (
                    <tr key={r.id}>
                      <td className="negrito">{r.titulo}</td>
                      {ehDiretora && <td>{r.professorNome}</td>}
                      <td>{r.solicitacaoTitulo || <span className="texto-fraco">Avulso</span>}</td>
                      <td>{formatarDataHora(r.enviadoEm)} {r.foraDoPrazo && <StatusBadge status="ATRASADO" texto="Fora do prazo" />}</td>
                      <td>{r.anexos.length}</td>
                      <td className="acoes"><button className="btn btn-secundario btn-pequeno" onClick={() => setAberto(r.id)}>Abrir</button></td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          )}
        </Conteudo>
      </Card>
      <RelatorioDetalheModal relatorioId={aberto} aoFechar={() => setAberto(null)} />
      <EnviarRelatorioModal aberto={enviar} solicitacao={null} aoFechar={() => setEnviar(false)} aoEnviar={recarregar} />
    </>
  );
}

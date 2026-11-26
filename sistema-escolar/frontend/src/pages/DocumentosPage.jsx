import { useState } from 'react';
import Icone from '../components/Icone';
import VisualizadorDocumento from '../components/VisualizadorDocumento';
import { podeVisualizar } from '../components/ListaAnexos';
import { CabecalhoPagina, Campo, Card, Conteudo, Vazio } from '../components/Ui';
import { useApi } from '../hooks/useApi';
import { useAuth, useToast } from '../hooks/useAuth';
import { useOpcoes } from '../hooks/useOpcoes';
import { anexoService, documentoService } from '../services/servicos';
import { mensagemErro } from '../services/api';
import { CATEGORIAS_DOCUMENTO, formatarDataHora, formatarTamanho } from '../services/formatadores';

const CATEGORIAS_POR_PERFIL = {
  ADMIN: ['MANUAL'],
  DIRETORA: ['AVISO', 'RELATORIO', 'ATESTADO', 'FOLGA', 'MANUAL'],
  PROFESSOR: ['RELATORIO', 'ATESTADO', 'FOLGA', 'AVISO', 'MANUAL'],
};

const INICIAL = { categoria: '', professorId: '', setorId: '', inicio: '', fim: '', busca: '' };

/** Pesquisa de documentos com filtros consultados no banco e respeitando as permissões do perfil. */
export default function DocumentosPage() {
  const { usuario } = useAuth();
  const toast = useToast();
  const ehDiretora = usuario.perfil === 'DIRETORA';
  const [filtros, setFiltros] = useState(INICIAL);
  const [pagina, setPagina] = useState(0);
  const { dados, carregando, erro, recarregar } = useApi(
    () => documentoService.pesquisar({ ...filtros, pagina, tamanho: 15 }),
    [filtros.categoria, filtros.professorId, filtros.setorId, filtros.inicio, filtros.fim, filtros.busca, pagina],
  );
  const { professores, setores } = useOpcoes({ professores: ehDiretora, setores: usuario.perfil !== 'PROFESSOR' });
  const [aberto, setAberto] = useState(null);

  const alterar = (campo) => (e) => {
    setPagina(0);
    setFiltros({ ...filtros, [campo]: e.target.value });
  };

  const baixar = async (d) => {
    try {
      await anexoService.baixar({ id: d.anexoId, nomeOriginal: d.nomeOriginal });
    } catch (e) {
      toast.erro(await mensagemErro(e, 'Falha ao baixar.'));
    }
  };

  return (
    <>
      <CabecalhoPagina
        titulo={usuario.perfil === 'PROFESSOR' ? 'Meus documentos' : 'Pesquisar documentos'}
        descricao="Filtre por professor, setor, período e categoria. Apenas documentos que você pode acessar são exibidos."
      />
      <Card semPadding>
        <div className="card-corpo filtros" style={{ borderBottom: '1px solid var(--cor-borda)' }}>
          <Campo rotulo="Nome do arquivo"><input className="input" value={filtros.busca} onChange={alterar('busca')} placeholder="Pesquisar..." /></Campo>
          <Campo rotulo="Categoria">
            <select className="select" value={filtros.categoria} onChange={alterar('categoria')}>
              <option value="">Todas</option>
              {CATEGORIAS_POR_PERFIL[usuario.perfil].map((c) => <option key={c} value={c}>{CATEGORIAS_DOCUMENTO[c]}</option>)}
            </select>
          </Campo>
          {ehDiretora && (
            <Campo rotulo="Professor(a)">
              <select className="select" value={filtros.professorId} onChange={alterar('professorId')}>
                <option value="">Todos</option>
                {professores.map((p) => <option key={p.id} value={p.id}>{p.nome}</option>)}
              </select>
            </Campo>
          )}
          {usuario.perfil !== 'PROFESSOR' && (
            <Campo rotulo="Setor">
              <select className="select" value={filtros.setorId} onChange={alterar('setorId')}>
                <option value="">Todos</option>
                {setores.map((s) => <option key={s.id} value={s.id}>{s.nome}</option>)}
              </select>
            </Campo>
          )}
          <Campo rotulo="Enviado de"><input className="input" type="date" value={filtros.inicio} onChange={alterar('inicio')} /></Campo>
          <Campo rotulo="até"><input className="input" type="date" value={filtros.fim} onChange={alterar('fim')} /></Campo>
          <div><button className="btn btn-secundario btn-bloco" onClick={() => { setPagina(0); setFiltros(INICIAL); }}>Limpar filtros</button></div>
        </div>
        <Conteudo carregando={carregando} erro={erro} aoTentarNovamente={recarregar}>
          {dados?.content.length === 0 ? <Vazio icone="busca" titulo="Nenhum documento encontrado" texto="Ajuste os filtros e tente novamente." /> : (
            <>
              <div className="tabela-container">
                <table className="tabela">
                  <thead><tr><th>Arquivo</th><th>Categoria</th><th>Referente a</th><th>Professor(a)</th><th>Setores</th><th>Enviado em</th><th /></tr></thead>
                  <tbody>
                    {dados?.content.map((d) => (
                      <tr key={d.anexoId}>
                        <td><div className="negrito" style={{ wordBreak: 'break-all' }}>{d.nomeOriginal}</div><div className="texto-fraco">{formatarTamanho(d.tamanhoBytes)} · por {d.enviadoPorNome}</div></td>
                        <td><span className="chip">{CATEGORIAS_DOCUMENTO[d.categoria]}</span></td>
                        <td>{d.referenciaTitulo}</td>
                        <td>{d.professorNome || '—'}</td>
                        <td><div className="chips">{d.setores.map((s) => <span key={s} className="chip">{s}</span>)}</div></td>
                        <td>{formatarDataHora(d.enviadoEm)}</td>
                        <td>
                          <div className="acoes">
                            {podeVisualizar(d) && (
                              <button className="btn btn-secundario btn-pequeno" onClick={() => setAberto({ id: d.anexoId, nomeOriginal: d.nomeOriginal, tipoMime: d.tipoMime, pdf: d.pdf })}>
                                <Icone nome="olho" tamanho={14} /> Visualizar
                              </button>
                            )}
                            <button className="btn btn-secundario btn-pequeno" onClick={() => baixar(d)}><Icone nome="baixar" tamanho={14} /> Baixar</button>
                          </div>
                        </td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
              {dados && (
                <div className="paginacao">
                  <span>{dados.totalElements} documento(s) — página {dados.page + 1} de {Math.max(1, dados.totalPages)}</span>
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
      <VisualizadorDocumento anexo={aberto} aoFechar={() => setAberto(null)} />
    </>
  );
}

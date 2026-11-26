import { useState } from 'react';
import Icone from '../../components/Icone';
import Modal, { Confirmacao } from '../../components/Modal';
import StatusBadge from '../../components/StatusBadge';
import { Alerta, CabecalhoPagina, Campo, Card, Carregando, Conteudo, SelecaoMultipla, Vazio } from '../../components/Ui';
import { useApi } from '../../hooks/useApi';
import { useToast } from '../../hooks/useAuth';
import { professorService, setorService } from '../../services/servicos';
import { mensagemErro } from '../../services/api';

export default function SetoresPage() {
  const toast = useToast();
  const { dados, carregando, erro, recarregar } = useApi(() => setorService.listar(false), []);
  const [form, setForm] = useState(null);
  const [erroForm, setErroForm] = useState(null);
  const [salvando, setSalvando] = useState(false);
  const [excluir, setExcluir] = useState(null);
  const [vinculo, setVinculo] = useState(null); // { setor, professores, selecionados }

  const salvar = async (e) => {
    e.preventDefault();
    setSalvando(true);
    setErroForm(null);
    try {
      const corpo = { nome: form.nome, descricao: form.descricao, ativo: form.ativo };
      if (form.id) await setorService.atualizar(form.id, corpo);
      else await setorService.criar(corpo);
      toast.sucesso('Setor salvo.');
      setForm(null);
      recarregar();
    } catch (err) {
      setErroForm(await mensagemErro(err));
    } finally {
      setSalvando(false);
    }
  };

  const confirmarExclusao = async () => {
    setSalvando(true);
    try {
      await setorService.excluir(excluir.id);
      toast.sucesso('Setor excluído.');
      setExcluir(null);
      recarregar();
    } catch (err) {
      toast.erro(await mensagemErro(err));
      setExcluir(null);
    } finally {
      setSalvando(false);
    }
  };

  const abrirVinculo = async (setor) => {
    setErroForm(null);
    setVinculo({ setor, professores: null, selecionados: [] });
    try {
      const [todos, doSetor] = await Promise.all([professorService.listar({}), setorService.professores(setor.id)]);
      setVinculo({ setor, professores: todos, selecionados: doSetor.map((p) => p.id) });
    } catch (err) {
      toast.erro(await mensagemErro(err));
      setVinculo(null);
    }
  };

  const salvarVinculo = async () => {
    setSalvando(true);
    try {
      await setorService.vincular(vinculo.setor.id, vinculo.selecionados);
      toast.sucesso('Vínculos atualizados.');
      setVinculo(null);
      recarregar();
    } catch (err) {
      setErroForm(await mensagemErro(err));
    } finally {
      setSalvando(false);
    }
  };

  return (
    <>
      <CabecalhoPagina titulo="Setores" descricao="Organize professores e manuais por setor.">
        <button className="btn btn-primario" onClick={() => { setErroForm(null); setForm({ nome: '', descricao: '', ativo: true }); }}>
          <Icone nome="mais" tamanho={16} /> Novo setor
        </button>
      </CabecalhoPagina>
      <Card semPadding>
        <Conteudo carregando={carregando} erro={erro} aoTentarNovamente={recarregar}>
          {dados?.length === 0 ? <Vazio titulo="Nenhum setor cadastrado" icone="setores" /> : (
            <div className="tabela-container">
              <table className="tabela">
                <thead><tr><th>Setor</th><th>Professores</th><th>Manuais</th><th>Status</th><th /></tr></thead>
                <tbody>
                  {dados?.map((s) => (
                    <tr key={s.id}>
                      <td><div className="negrito">{s.nome}</div><div className="texto-fraco">{s.descricao || ''}</div></td>
                      <td>{s.totalProfessores}</td>
                      <td>{s.totalManuais}</td>
                      <td><StatusBadge status={s.ativo ? 'ATIVO' : 'INATIVO'} /></td>
                      <td>
                        <div className="acoes">
                          <button className="btn btn-secundario btn-pequeno" onClick={() => abrirVinculo(s)}><Icone nome="usuarios" tamanho={14} /> Professores</button>
                          <button className="btn btn-secundario btn-pequeno" onClick={() => { setErroForm(null); setForm({ id: s.id, nome: s.nome, descricao: s.descricao || '', ativo: s.ativo }); }}>
                            <Icone nome="editar" tamanho={14} /> Editar
                          </button>
                          <button className="btn btn-fantasma btn-pequeno" onClick={() => setExcluir(s)}><Icone nome="lixeira" tamanho={14} /></button>
                        </div>
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          )}
        </Conteudo>
      </Card>

      <Modal aberto={!!form} titulo={form?.id ? 'Editar setor' : 'Novo setor'} aoFechar={() => setForm(null)}>
        {form && (
          <form className="form" onSubmit={salvar}>
            {erroForm && <Alerta>{erroForm}</Alerta>}
            <Campo rotulo="Nome" obrigatorio><input className="input" value={form.nome} onChange={(e) => setForm({ ...form, nome: e.target.value })} required maxLength={100} /></Campo>
            <Campo rotulo="Descrição"><input className="input" value={form.descricao} onChange={(e) => setForm({ ...form, descricao: e.target.value })} maxLength={255} /></Campo>
            <label className="checkbox"><input type="checkbox" checked={form.ativo} onChange={(e) => setForm({ ...form, ativo: e.target.checked })} /> Setor ativo</label>
            <div className="form-acoes">
              <button type="button" className="btn btn-secundario" onClick={() => setForm(null)}>Cancelar</button>
              <button className="btn btn-primario" disabled={salvando}>{salvando ? 'Salvando...' : 'Salvar'}</button>
            </div>
          </form>
        )}
      </Modal>

      <Modal
        aberto={!!vinculo}
        titulo={`Professores do setor ${vinculo?.setor.nome || ''}`}
        aoFechar={() => setVinculo(null)}
        rodape={vinculo?.professores && (
          <>
            <button className="btn btn-secundario" onClick={() => setVinculo(null)}>Cancelar</button>
            <button className="btn btn-primario" onClick={salvarVinculo} disabled={salvando}>{salvando ? 'Salvando...' : 'Salvar vínculos'}</button>
          </>
        )}
      >
        {erroForm && <Alerta>{erroForm}</Alerta>}
        {!vinculo?.professores ? <Carregando /> : (
          <SelecaoMultipla
            itens={vinculo.professores}
            selecionados={vinculo.selecionados}
            aoMudar={(ids) => setVinculo((v) => ({ ...v, selecionados: ids }))}
            rotulo={(p) => `${p.nome} (${p.matricula})${p.ativo ? '' : ' — inativo'}`}
            vazio="Nenhum professor cadastrado."
          />
        )}
      </Modal>

      <Confirmacao
        aberto={!!excluir}
        titulo="Excluir setor"
        mensagem={`Excluir o setor "${excluir?.nome}"? Setores com professores ou manuais vinculados não podem ser excluídos (desative-os).`}
        textoConfirmar="Excluir"
        perigo
        processando={salvando}
        aoConfirmar={confirmarExclusao}
        aoFechar={() => setExcluir(null)}
      />
    </>
  );
}

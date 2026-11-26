import api, { limparParametros, montarFormData } from './api';

const dados = (r) => r.data;

export const authService = {
  login: (login, senha) => api.post('/auth/login', { login, senha }).then(dados),
  me: () => api.get('/auth/me').then(dados),
  alterarSenha: (senhaAtual, novaSenha) => api.put('/auth/senha', { senhaAtual, novaSenha }),
};

export const usuarioService = {
  listar: (perfil) => api.get('/usuarios', { params: limparParametros({ perfil }) }).then(dados),
  criar: (u) => api.post('/usuarios', u).then(dados),
  atualizar: (id, u) => api.put(`/usuarios/${id}`, u).then(dados),
  alterarStatus: (id, ativo) => api.patch(`/usuarios/${id}/status`, { ativo }).then(dados),
  redefinirSenha: (id, novaSenha) => api.put(`/usuarios/${id}/senha`, { novaSenha }),
};

export const professorService = {
  listar: (filtros) => api.get('/professores', { params: limparParametros(filtros) }).then(dados),
  detalhar: (id) => api.get(`/professores/${id}`).then(dados),
  criar: (p) => api.post('/professores', p).then(dados),
  atualizar: (id, p) => api.put(`/professores/${id}`, p).then(dados),
  atividades: (id) => api.get(`/professores/${id}/atividades`).then(dados),
};

export const setorService = {
  listar: (apenasAtivos = false) => api.get('/setores', { params: { apenasAtivos } }).then(dados),
  criar: (s) => api.post('/setores', s).then(dados),
  atualizar: (id, s) => api.put(`/setores/${id}`, s).then(dados),
  excluir: (id) => api.delete(`/setores/${id}`),
  professores: (id) => api.get(`/setores/${id}/professores`).then(dados),
  vincular: (id, professorIds) => api.put(`/setores/${id}/professores`, { professorIds }).then(dados),
};

export const manualService = {
  listar: (filtros) => api.get('/manuais', { params: limparParametros(filtros) }).then(dados),
  categorias: () => api.get('/manuais/categorias').then(dados),
  criar: (m) => api.post('/manuais', montarFormData(m)).then(dados),
  atualizar: (id, m) => api.put(`/manuais/${id}`, montarFormData(m)).then(dados),
  excluir: (id) => api.delete(`/manuais/${id}`),
};

export const avisoService = {
  listar: (busca) => api.get('/avisos', { params: limparParametros({ busca }) }).then(dados),
  abrir: (id) => api.get(`/avisos/${id}`).then(dados),
  publicar: (a) => api.post('/avisos', montarFormData(a)).then(dados),
  leitura: (id) => api.get(`/avisos/${id}/leitura`).then(dados),
};

export const solicitacaoRelatorioService = {
  listar: () => api.get('/solicitacoes-relatorios').then(dados),
  detalhar: (id) => api.get(`/solicitacoes-relatorios/${id}`).then(dados),
  criar: (s) => api.post('/solicitacoes-relatorios', s).then(dados),
  atrasos: () => api.get('/solicitacoes-relatorios/atrasos').then(dados),
};

export const relatorioService = {
  listar: (filtros) => api.get('/relatorios', { params: limparParametros(filtros) }).then(dados),
  detalhar: (id) => api.get(`/relatorios/${id}`).then(dados),
  enviar: (r) => api.post('/relatorios', montarFormData(r)).then(dados),
};

export const atestadoService = {
  listar: (filtros) => api.get('/atestados', { params: limparParametros(filtros) }).then(dados),
  detalhar: (id) => api.get(`/atestados/${id}`).then(dados),
  enviar: (a) => api.post('/atestados', montarFormData(a)).then(dados),
  decidir: (id, aprovado, justificativa) => api.patch(`/atestados/${id}/decisao`, { aprovado, justificativa }).then(dados),
};

export const folgaService = {
  listar: (filtros) => api.get('/folgas', { params: limparParametros(filtros) }).then(dados),
  detalhar: (id) => api.get(`/folgas/${id}`).then(dados),
  solicitar: (f) => api.post('/folgas', montarFormData(f)).then(dados),
  decidir: (id, aprovado, justificativa) => api.patch(`/folgas/${id}/decisao`, { aprovado, justificativa }).then(dados),
};

export const documentoService = {
  pesquisar: (filtros) => api.get('/documentos', { params: limparParametros(filtros) }).then(dados),
};

export const notificacaoService = {
  listar: (params) => api.get('/notificacoes', { params: limparParametros(params) }).then(dados),
  contagem: () => api.get('/notificacoes/nao-lidas/contagem').then((r) => r.data.total),
  marcarLida: (id) => api.patch(`/notificacoes/${id}/lida`).then(dados),
  marcarTodas: () => api.patch('/notificacoes/lidas').then(dados),
};

export const dashboardService = {
  admin: () => api.get('/dashboard/admin').then(dados),
  diretora: () => api.get('/dashboard/diretora').then(dados),
  professor: () => api.get('/dashboard/professor').then(dados),
};

/** Arquivos: sempre obtidos com o token, nunca por URL pública. */
export const anexoService = {
  obterBlob: (id, download = false) =>
    api.get(`/anexos/${id}/arquivo`, { params: { download }, responseType: 'blob' }).then(dados),
  baixar: async (anexo) => {
    const blob = await anexoService.obterBlob(anexo.id, true);
    const url = URL.createObjectURL(blob);
    const a = document.createElement('a');
    a.href = url;
    a.download = anexo.nomeOriginal || 'arquivo';
    document.body.appendChild(a);
    a.click();
    a.remove();
    setTimeout(() => URL.revokeObjectURL(url), 2000);
  },
};

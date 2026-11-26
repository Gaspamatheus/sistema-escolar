import axios from 'axios';

const CHAVE_TOKEN = 'sistema-escolar:token';

export const tokenStorage = {
  obter: () => {
    try {
      return localStorage.getItem(CHAVE_TOKEN);
    } catch {
      return null;
    }
  },
  salvar: (token) => {
    try {
      localStorage.setItem(CHAVE_TOKEN, token);
    } catch {
      /* armazenamento indisponível */
    }
  },
  remover: () => {
    try {
      localStorage.removeItem(CHAVE_TOKEN);
    } catch {
      /* armazenamento indisponível */
    }
  },
};

/** Cliente HTTP da API REST. Em desenvolvimento, /api é encaminhado ao backend pelo Vite. */
const api = axios.create({
  baseURL: import.meta.env.VITE_API_URL || '/api',
  timeout: 60000,
});

api.interceptors.request.use((config) => {
  const token = tokenStorage.obter();
  if (token) {
    config.headers.Authorization = `Bearer ${token}`;
  }
  return config;
});

let aoExpirarSessao = null;
export function registrarAoExpirarSessao(fn) {
  aoExpirarSessao = fn;
}

api.interceptors.response.use(
  (resposta) => resposta,
  (erro) => {
    const url = erro.config?.url || '';
    if (erro.response?.status === 401 && !url.includes('/auth/login')) {
      tokenStorage.remover();
      if (aoExpirarSessao) aoExpirarSessao();
    }
    return Promise.reject(erro);
  },
);

/** Extrai uma mensagem amigável de um erro da API (inclusive quando a resposta é um Blob). */
export async function mensagemErro(erro, padrao = 'Não foi possível concluir a operação.') {
  const dados = erro?.response?.data;
  if (dados instanceof Blob) {
    try {
      const json = JSON.parse(await dados.text());
      return json.mensagem || padrao;
    } catch {
      return padrao;
    }
  }
  if (dados?.mensagem) return dados.mensagem;
  if (erro?.code === 'ECONNABORTED') return 'O servidor demorou para responder. Tente novamente.';
  if (!erro?.response) return 'Não foi possível conectar ao servidor.';
  return padrao;
}

/** Monta um FormData ignorando valores vazios; arrays viram campos repetidos. */
export function montarFormData(campos) {
  const fd = new FormData();
  Object.entries(campos).forEach(([chave, valor]) => {
    if (valor === undefined || valor === null || valor === '') return;
    if (Array.isArray(valor)) {
      valor.forEach((v) => fd.append(chave, v));
    } else {
      fd.append(chave, valor);
    }
  });
  return fd;
}

/** Remove parâmetros vazios antes de enviar filtros na query string. */
export function limparParametros(params) {
  return Object.fromEntries(
    Object.entries(params || {}).filter(([, v]) => v !== undefined && v !== null && v !== ''),
  );
}

export default api;

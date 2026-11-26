# Sistema Web de Gestão e Comunicação Escolar

Sistema para comunicação interna entre **direção**, **professores** e **administração**:
avisos com registro de leitura, solicitações de relatórios com controle automático de prazos,
atestados médicos e folgas com aprovação, manuais por setor, filtros de documentos,
visualização de PDF dentro do sistema e notificações internas.

```
sistema-escolar/
├── backend/    API REST — Java 17+, Spring Boot 3.5, Spring Security (JWT), Spring Data JPA/Hibernate, Maven
├── frontend/   React 18 + Vite (HTML, CSS e JavaScript)
├── database/   Script SQL completo (schema.sql)
└── iniciar-*.cmd  Scripts para rodar no Windows
```

## 1. Requisitos

| Ferramenta | Versão |
|---|---|
| MySQL Server | 8.0 ou superior, **em execução** |
| Java (JDK) | 17 ou superior |
| Node.js | 18 ou superior |

O Maven **não** precisa estar instalado: o projeto usa o Maven Wrapper (`mvnw.cmd`).

## 2. Configurar o acesso ao MySQL

Edite `backend/src/main/resources/application.yml` se o seu usuário/senha do MySQL forem diferentes:

```yaml
  datasource:
    username: ${DB_USERNAME:root}
    password: ${DB_PASSWORD:root}
```

Também é possível usar variáveis de ambiente (`DB_USERNAME`, `DB_PASSWORD`, `DB_URL`) sem alterar o arquivo.

**Não é preciso criar o banco manualmente.** Na primeira execução o backend cria o banco
`sistema_escolar` e todas as tabelas. (O script `database/schema.sql` continua disponível para criação manual.)

## 3. Rodar para teste

**Opção rápida (Windows):** dê dois cliques em `iniciar-sistema.cmd`.
Ele abre duas janelas (backend e frontend) e, após ~30 segundos, o navegador em http://localhost:5173.

**Opção manual (dois terminais):**

```powershell
cd sistema-escolar\backend
.\mvnw.cmd spring-boot:run
```

```powershell
cd sistema-escolar\frontend
npm install
npm run dev
```

Acesse **http://localhost:5173**.
A primeira execução do backend demora alguns minutos (download das dependências).

### Primeiro acesso

| Usuário | Senha |
|---|---|
| `admin` | `Admin@123` |

Esse administrador é criado automaticamente quando não existe nenhum. **Altere a senha** em *Meu perfil*.

### Roteiro sugerido de teste

1. **Administrador**: cadastre setores → professores (com login, senha e setores) → uma conta com perfil **Diretora** (em *Usuários*) → manuais vinculados a setores.
2. **Diretora** (saia e entre com a conta criada): publique um aviso, crie uma solicitação de relatório com prazo e destinatários.
3. **Professor**: abra o aviso (a leitura é registrada), envie o relatório, um atestado (PDF/JPG/PNG) e uma solicitação de folga; veja os manuais do seu setor.
4. **Diretora**: confira quem leu o aviso, o status de entrega de cada professor (entregue / pendente / atrasado), aprove ou reprove atestados e folgas com justificativa, use *Pesquisar documentos* e abra PDFs no visualizador.
5. **Professor**: veja as notificações (sino) e o resultado das análises.

> Dica: para ver o controle de prazos em ação, crie uma solicitação com prazo para daqui a poucos minutos.
> A verificação automática roda a cada 5 minutos (`PRAZOS_INTERVALO_MS`) e notifica professor e diretora;
> o status "Atrasado" nas telas é calculado na hora.

### Acessar de outros computadores da rede

O frontend já escuta na rede. Nos outros computadores, acesse `http://<IP-do-servidor>:5173`
(libere as portas 5173 no firewall do Windows). Todos os dados ficam no servidor.

## 4. Perfis e permissões

| Perfil | Pode |
|---|---|
| **Administrador** | Cadastrar/editar professores, usuários e setores; vincular professores a setores; cadastrar, editar, substituir arquivo e excluir manuais, definindo os setores que os visualizam. |
| **Diretora** | Publicar avisos (com anexos) e consultar quem leu; solicitar relatórios com prazo e destinatários; acompanhar entregues/pendentes/atrasados; analisar atestados e folgas (aprovar/reprovar com justificativa); acompanhar atividades de cada professor; pesquisar documentos. |
| **Professor** | Ler avisos; enviar relatórios; enviar atestados; solicitar folgas; consultar status e próprios documentos; ver/baixar manuais dos seus setores; receber notificações. |

Todas as regras são aplicadas **no backend** (Spring Security + verificações nos serviços); o menu do React apenas esconde o que o perfil não usa.

## 5. Segurança

- Senhas com hash **BCrypt**; autenticação por **JWT** (expira em 8 h).
- Arquivos gravados em `backend/uploads/` (fora de qualquer pasta pública). O MySQL guarda só os metadados e o caminho.
- Arquivos só são entregues por `GET /api/anexos/{id}/arquivo` com token válido e verificação de permissão — conhecer o caminho não dá acesso.
- **Atestados**: somente a diretora e o próprio professor acessam.
- Upload validado por extensão, tamanho (10 MB) e assinatura do conteúdo (ex.: um `.pdf` falso é recusado).

Para produção, defina `JWT_SECRET` (chave Base64 de 256 bits ou mais) e troque a senha do administrador.

## 6. Principais endpoints da API

| Módulo | Endpoints |
|---|---|
| Autenticação | `POST /api/auth/login`, `GET /api/auth/me`, `PUT /api/auth/senha` |
| Usuários (admin) | `GET/POST /api/usuarios`, `PUT /api/usuarios/{id}`, `PATCH /api/usuarios/{id}/status`, `PUT /api/usuarios/{id}/senha` |
| Professores | `GET/POST /api/professores`, `GET/PUT /api/professores/{id}`, `PUT /api/professores/{id}/setores`, `GET /api/professores/{id}/atividades` |
| Setores | `GET/POST /api/setores`, `PUT/DELETE /api/setores/{id}`, `GET/PUT /api/setores/{id}/professores` |
| Manuais | `GET/POST /api/manuais`, `GET/PUT/DELETE /api/manuais/{id}`, `GET /api/manuais/categorias` |
| Avisos | `GET/POST /api/avisos`, `GET /api/avisos/{id}` (registra leitura), `GET /api/avisos/{id}/leitura` |
| Relatórios | `GET/POST /api/solicitacoes-relatorios`, `GET /api/solicitacoes-relatorios/{id}`, `GET /api/solicitacoes-relatorios/atrasos`, `GET/POST /api/relatorios`, `GET /api/relatorios/{id}` |
| Atestados | `GET/POST /api/atestados`, `GET /api/atestados/{id}`, `PATCH /api/atestados/{id}/decisao` |
| Folgas | `GET/POST /api/folgas`, `GET /api/folgas/{id}`, `PATCH /api/folgas/{id}/decisao` |
| Documentos | `GET /api/documentos?categoria&professorId&setorId&inicio&fim&busca&pagina` |
| Arquivos | `GET /api/anexos/{id}/arquivo?download=true|false` |
| Notificações | `GET /api/notificacoes`, `GET /api/notificacoes/nao-lidas/contagem`, `PATCH /api/notificacoes/{id}/lida`, `PATCH /api/notificacoes/lidas` |
| Painéis | `GET /api/dashboard/admin`, `/diretora`, `/professor` |

## 7. Problemas comuns

| Sintoma | Solução |
|---|---|
| `Access denied for user 'root'` | Ajuste usuário/senha no `application.yml` (seção 2). |
| `Communications link failure` | O serviço MySQL não está rodando (Serviços do Windows → MySQL80 → Iniciar). |
| `Port 8080 was already in use` | Feche a outra janela do backend ou outro programa na porta 8080, ou defina `SERVER_PORT` e `VITE_BACKEND_URL`. |
| Tela de login mostra "Não foi possível conectar ao servidor" | O backend ainda está iniciando ou foi fechado. |

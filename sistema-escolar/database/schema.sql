-- =====================================================================
-- SISTEMA WEB DE GESTÃO E COMUNICAÇÃO ESCOLAR
-- Script de criação do banco de dados (MySQL 8.0+)
--
-- OBS.: para testes NÃO é preciso rodar este script. O backend cria o banco
-- (createDatabaseIfNotExist) e as tabelas (backend/src/main/resources/db/schema.sql)
-- automaticamente ao iniciar, usando o usuário configurado no application.yml.
--
-- Uso manual / produção (como root ou outro usuário com privilégios de criação):
--   mysql -u root -p < database/schema.sql
--
-- O script:
--   1. cria o banco "sistema_escolar";
--   2. cria o usuário de aplicação "escolar_app" (opcional; para usá-lo, defina
--      DB_USERNAME=escolar_app e DB_PASSWORD com a senha abaixo — troque-a em produção);
--   3. cria todas as tabelas, chaves e índices.
--
-- O primeiro usuário ADMINISTRADOR é criado automaticamente pelo backend
-- na primeira inicialização (ver README).
-- =====================================================================

CREATE DATABASE IF NOT EXISTS sistema_escolar
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

CREATE USER IF NOT EXISTS 'escolar_app'@'localhost' IDENTIFIED BY 'Escolar@2026';
GRANT SELECT, INSERT, UPDATE, DELETE ON sistema_escolar.* TO 'escolar_app'@'localhost';
FLUSH PRIVILEGES;

USE sistema_escolar;

-- ---------------------------------------------------------------------
-- USUÁRIOS E PERFIS
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS usuarios (
    id              BIGINT       NOT NULL AUTO_INCREMENT,
    nome            VARCHAR(150) NOT NULL,
    login           VARCHAR(60)  NOT NULL,
    email           VARCHAR(150) NULL,
    senha_hash      VARCHAR(100) NOT NULL,
    perfil          VARCHAR(20)  NOT NULL,
    ativo           TINYINT(1)   NOT NULL DEFAULT 1,
    criado_em       DATETIME(6)  NOT NULL,
    atualizado_em   DATETIME(6)  NULL,
    ultimo_acesso   DATETIME(6)  NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_usuarios_login UNIQUE (login),
    CONSTRAINT uk_usuarios_email UNIQUE (email),
    CONSTRAINT ck_usuarios_perfil CHECK (perfil IN ('ADMIN', 'PROFESSOR', 'DIRETORA')),
    INDEX idx_usuarios_perfil_ativo (perfil, ativo)
) ENGINE = InnoDB;

-- ---------------------------------------------------------------------
-- PROFESSORES
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS professores (
    id              BIGINT       NOT NULL AUTO_INCREMENT,
    usuario_id      BIGINT       NOT NULL,
    matricula       VARCHAR(30)  NOT NULL,
    telefone        VARCHAR(20)  NULL,
    disciplina      VARCHAR(100) NULL,
    data_admissao   DATE         NULL,
    criado_em       DATETIME(6)  NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_professores_usuario UNIQUE (usuario_id),
    CONSTRAINT uk_professores_matricula UNIQUE (matricula),
    CONSTRAINT fk_professores_usuario FOREIGN KEY (usuario_id) REFERENCES usuarios (id)
) ENGINE = InnoDB;

-- ---------------------------------------------------------------------
-- SETORES
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS setores (
    id              BIGINT       NOT NULL AUTO_INCREMENT,
    nome            VARCHAR(100) NOT NULL,
    descricao       VARCHAR(255) NULL,
    ativo           TINYINT(1)   NOT NULL DEFAULT 1,
    criado_em       DATETIME(6)  NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_setores_nome UNIQUE (nome)
) ENGINE = InnoDB;

CREATE TABLE IF NOT EXISTS professor_setor (
    professor_id    BIGINT       NOT NULL,
    setor_id        BIGINT       NOT NULL,
    PRIMARY KEY (professor_id, setor_id),
    CONSTRAINT fk_ps_professor FOREIGN KEY (professor_id) REFERENCES professores (id) ON DELETE CASCADE,
    CONSTRAINT fk_ps_setor FOREIGN KEY (setor_id) REFERENCES setores (id) ON DELETE CASCADE,
    INDEX idx_ps_setor (setor_id)
) ENGINE = InnoDB;

-- ---------------------------------------------------------------------
-- AVISOS E REGISTRO DE LEITURA
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS avisos (
    id              BIGINT       NOT NULL AUTO_INCREMENT,
    titulo          VARCHAR(200) NOT NULL,
    conteudo        TEXT         NOT NULL,
    autor_id        BIGINT       NOT NULL,
    publicado_em    DATETIME(6)  NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_avisos_autor FOREIGN KEY (autor_id) REFERENCES usuarios (id),
    INDEX idx_avisos_publicado_em (publicado_em)
) ENGINE = InnoDB;

CREATE TABLE IF NOT EXISTS avisos_visualizacoes (
    id              BIGINT       NOT NULL AUTO_INCREMENT,
    aviso_id        BIGINT       NOT NULL,
    professor_id    BIGINT       NOT NULL,
    visualizado_em  DATETIME(6)  NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_aviso_professor UNIQUE (aviso_id, professor_id),
    CONSTRAINT fk_av_aviso FOREIGN KEY (aviso_id) REFERENCES avisos (id) ON DELETE CASCADE,
    CONSTRAINT fk_av_professor FOREIGN KEY (professor_id) REFERENCES professores (id) ON DELETE CASCADE,
    INDEX idx_av_professor (professor_id)
) ENGINE = InnoDB;

-- ---------------------------------------------------------------------
-- SOLICITAÇÕES DE RELATÓRIOS E RELATÓRIOS
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS solicitacoes_relatorios (
    id              BIGINT       NOT NULL AUTO_INCREMENT,
    titulo          VARCHAR(200) NOT NULL,
    descricao       TEXT         NULL,
    criado_em       DATETIME(6)  NOT NULL,
    prazo           DATETIME(6)  NOT NULL,
    criado_por      BIGINT       NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_sr_criado_por FOREIGN KEY (criado_por) REFERENCES usuarios (id),
    INDEX idx_sr_prazo (prazo)
) ENGINE = InnoDB;

CREATE TABLE IF NOT EXISTS solicitacao_relatorio_professores (
    id                  BIGINT      NOT NULL AUTO_INCREMENT,
    solicitacao_id      BIGINT      NOT NULL,
    professor_id        BIGINT      NOT NULL,
    notificado_atraso   TINYINT(1)  NOT NULL DEFAULT 0,
    PRIMARY KEY (id),
    CONSTRAINT uk_srp UNIQUE (solicitacao_id, professor_id),
    CONSTRAINT fk_srp_solicitacao FOREIGN KEY (solicitacao_id) REFERENCES solicitacoes_relatorios (id) ON DELETE CASCADE,
    CONSTRAINT fk_srp_professor FOREIGN KEY (professor_id) REFERENCES professores (id),
    INDEX idx_srp_professor (professor_id)
) ENGINE = InnoDB;

CREATE TABLE IF NOT EXISTS relatorios (
    id              BIGINT       NOT NULL AUTO_INCREMENT,
    solicitacao_id  BIGINT       NULL,
    professor_id    BIGINT       NOT NULL,
    titulo          VARCHAR(200) NOT NULL,
    observacao      TEXT         NULL,
    enviado_em      DATETIME(6)  NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_relatorio_solicitacao_professor UNIQUE (solicitacao_id, professor_id),
    CONSTRAINT fk_rel_solicitacao FOREIGN KEY (solicitacao_id) REFERENCES solicitacoes_relatorios (id) ON DELETE SET NULL,
    CONSTRAINT fk_rel_professor FOREIGN KEY (professor_id) REFERENCES professores (id),
    INDEX idx_rel_professor_enviado (professor_id, enviado_em),
    INDEX idx_rel_enviado (enviado_em)
) ENGINE = InnoDB;

-- ---------------------------------------------------------------------
-- ATESTADOS MÉDICOS
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS atestados (
    id              BIGINT       NOT NULL AUTO_INCREMENT,
    professor_id    BIGINT       NOT NULL,
    data_inicio     DATE         NOT NULL,
    data_fim        DATE         NOT NULL,
    observacao      TEXT         NULL,
    status          VARCHAR(20)  NOT NULL DEFAULT 'PENDENTE',
    enviado_em      DATETIME(6)  NOT NULL,
    decidido_por    BIGINT       NULL,
    decidido_em     DATETIME(6)  NULL,
    justificativa   TEXT         NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_at_professor FOREIGN KEY (professor_id) REFERENCES professores (id),
    CONSTRAINT fk_at_decidido_por FOREIGN KEY (decidido_por) REFERENCES usuarios (id),
    CONSTRAINT ck_at_status CHECK (status IN ('PENDENTE', 'APROVADO', 'REPROVADO')),
    CONSTRAINT ck_at_periodo CHECK (data_fim >= data_inicio),
    INDEX idx_at_status (status),
    INDEX idx_at_professor_enviado (professor_id, enviado_em)
) ENGINE = InnoDB;

-- ---------------------------------------------------------------------
-- SOLICITAÇÕES DE FOLGA
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS solicitacoes_folgas (
    id              BIGINT       NOT NULL AUTO_INCREMENT,
    professor_id    BIGINT       NOT NULL,
    data_folga      DATE         NOT NULL,
    motivo          TEXT         NOT NULL,
    status          VARCHAR(20)  NOT NULL DEFAULT 'PENDENTE',
    criado_em       DATETIME(6)  NOT NULL,
    decidido_por    BIGINT       NULL,
    decidido_em     DATETIME(6)  NULL,
    justificativa   TEXT         NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_sf_professor FOREIGN KEY (professor_id) REFERENCES professores (id),
    CONSTRAINT fk_sf_decidido_por FOREIGN KEY (decidido_por) REFERENCES usuarios (id),
    CONSTRAINT ck_sf_status CHECK (status IN ('PENDENTE', 'APROVADA', 'REPROVADA')),
    INDEX idx_sf_status (status),
    INDEX idx_sf_professor_criado (professor_id, criado_em)
) ENGINE = InnoDB;

-- ---------------------------------------------------------------------
-- MANUAIS
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS manuais (
    id              BIGINT       NOT NULL AUTO_INCREMENT,
    titulo          VARCHAR(200) NOT NULL,
    descricao       TEXT         NULL,
    categoria       VARCHAR(80)  NOT NULL,
    criado_por      BIGINT       NOT NULL,
    criado_em       DATETIME(6)  NOT NULL,
    atualizado_em   DATETIME(6)  NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_man_criado_por FOREIGN KEY (criado_por) REFERENCES usuarios (id),
    INDEX idx_man_categoria (categoria)
) ENGINE = InnoDB;

CREATE TABLE IF NOT EXISTS manual_setores (
    manual_id       BIGINT NOT NULL,
    setor_id        BIGINT NOT NULL,
    PRIMARY KEY (manual_id, setor_id),
    CONSTRAINT fk_ms_manual FOREIGN KEY (manual_id) REFERENCES manuais (id) ON DELETE CASCADE,
    CONSTRAINT fk_ms_setor FOREIGN KEY (setor_id) REFERENCES setores (id) ON DELETE CASCADE,
    INDEX idx_ms_setor (setor_id)
) ENGINE = InnoDB;

-- ---------------------------------------------------------------------
-- ANEXOS (metadados; o binário fica no diretório de uploads do servidor)
-- Cada anexo pertence a exatamente um registro de origem.
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS anexos (
    id                      BIGINT       NOT NULL AUTO_INCREMENT,
    categoria               VARCHAR(20)  NOT NULL,
    nome_original           VARCHAR(255) NOT NULL,
    nome_armazenado         VARCHAR(100) NOT NULL,
    caminho_relativo        VARCHAR(255) NOT NULL,
    tipo_mime               VARCHAR(120) NOT NULL,
    tamanho_bytes           BIGINT       NOT NULL,
    enviado_por             BIGINT       NOT NULL,
    enviado_em              DATETIME(6)  NOT NULL,
    aviso_id                BIGINT       NULL,
    relatorio_id            BIGINT       NULL,
    atestado_id             BIGINT       NULL,
    solicitacao_folga_id    BIGINT       NULL,
    manual_id               BIGINT       NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_anexos_nome_armazenado UNIQUE (nome_armazenado),
    CONSTRAINT fk_anx_enviado_por FOREIGN KEY (enviado_por) REFERENCES usuarios (id),
    CONSTRAINT fk_anx_aviso FOREIGN KEY (aviso_id) REFERENCES avisos (id) ON DELETE CASCADE,
    CONSTRAINT fk_anx_relatorio FOREIGN KEY (relatorio_id) REFERENCES relatorios (id) ON DELETE CASCADE,
    CONSTRAINT fk_anx_atestado FOREIGN KEY (atestado_id) REFERENCES atestados (id) ON DELETE CASCADE,
    CONSTRAINT fk_anx_folga FOREIGN KEY (solicitacao_folga_id) REFERENCES solicitacoes_folgas (id) ON DELETE CASCADE,
    CONSTRAINT fk_anx_manual FOREIGN KEY (manual_id) REFERENCES manuais (id) ON DELETE CASCADE,
    CONSTRAINT ck_anx_categoria CHECK (categoria IN ('AVISO', 'RELATORIO', 'ATESTADO', 'FOLGA', 'MANUAL')),
    INDEX idx_anx_categoria_enviado (categoria, enviado_em),
    INDEX idx_anx_enviado_por (enviado_por)
) ENGINE = InnoDB;

-- ---------------------------------------------------------------------
-- NOTIFICAÇÕES
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS notificacoes (
    id              BIGINT       NOT NULL AUTO_INCREMENT,
    usuario_id      BIGINT       NOT NULL,
    tipo            VARCHAR(40)  NOT NULL,
    titulo          VARCHAR(200) NOT NULL,
    mensagem        VARCHAR(500) NOT NULL,
    link            VARCHAR(200) NULL,
    lida            TINYINT(1)   NOT NULL DEFAULT 0,
    criado_em       DATETIME(6)  NOT NULL,
    lida_em         DATETIME(6)  NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_not_usuario FOREIGN KEY (usuario_id) REFERENCES usuarios (id) ON DELETE CASCADE,
    INDEX idx_not_usuario_lida (usuario_id, lida, criado_em)
) ENGINE = InnoDB;


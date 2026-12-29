-- Esquema do banco do PT2VHF Repetidoras (MySQL/MariaDB do Hostinger).
-- Usuários são identificados pelo indicativo, confirmado por código enviado por e-mail. Toda mudança feita por usuário fica em `historico`.
-- O app sincroniza pedindo as repetidoras com `atualizado_em` posterior à última sincronização.

SET NAMES utf8mb4;

CREATE TABLE IF NOT EXISTS usuarios (
  indicativo     VARCHAR(12)  NOT NULL PRIMARY KEY,
  nome           VARCHAR(100) NULL,
  email          VARCHAR(150) NULL,
  email_confirmado_em DATETIME NULL,
  token_hash     CHAR(64)     NULL COMMENT 'SHA-256 do token do app; nunca o token em claro',
  papel          ENUM('usuario','moderador','admin','visitante') NOT NULL DEFAULT 'usuario'
                 COMMENT 'visitante = "Não sou radioamador": entra só com e-mail, sem aferir nem sugerir',
  bloqueado      TINYINT(1)   NOT NULL DEFAULT 0,
  criado_em      DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  ultimo_acesso  DATETIME     NULL,
  KEY ix_usuarios_email (email)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Visitante: indicativo = 'VIS-' + 8 primeiros hex do SHA-256 do e-mail em minúsculas (cabe em 12).

-- Indicativos de radioamador licenciados na Anatel (só o indicativo), carregados por scripts/anatel_indicativos.py.
-- O cadastro de radioamador só aceita indicativo que esteja aqui.
CREATE TABLE IF NOT EXISTS indicativos_anatel (
  indicativo     VARCHAR(12)  NOT NULL PRIMARY KEY,
  atualizado_em  DATE         NOT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Códigos de confirmação por e-mail: o app pede um código (indicativo + e-mail), o site envia,
-- e ao confirmar devolve um token cujo SHA-256 fica em usuarios.token_hash.
CREATE TABLE IF NOT EXISTS codigos_email (
  id             INT UNSIGNED NOT NULL AUTO_INCREMENT PRIMARY KEY,
  indicativo     VARCHAR(12)  NOT NULL,
  email          VARCHAR(150) NOT NULL,
  codigo_hash    CHAR(64)     NOT NULL COMMENT 'SHA-256 do código de 6 dígitos',
  tentativas     TINYINT UNSIGNED NOT NULL DEFAULT 0,
  expira_em      DATETIME     NOT NULL,
  usado_em       DATETIME     NULL,
  ip             VARCHAR(45)  NULL,
  criado_em      DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  KEY ix_cod_indicativo (indicativo, criado_em)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS repetidoras (
  id               INT UNSIGNED NOT NULL AUTO_INCREMENT PRIMARY KEY,
  indicativo       VARCHAR(12)  NOT NULL,
  rx_estacao       DECIMAL(9,5) NOT NULL COMMENT 'MHz; o radioamador TRANSMITE aqui',
  tx_estacao       DECIMAL(9,5) NOT NULL COMMENT 'MHz; o radioamador ESCUTA aqui',
  satelite         TINYINT(1)   NOT NULL DEFAULT 0,
  potencia_w       DECIMAL(7,1) NULL,
  altura_m         DECIMAL(7,1) NULL,
  altitude_m       DECIMAL(7,1) NULL,
  lat              DECIMAL(9,6) NOT NULL,
  lon              DECIMAL(9,6) NOT NULL,
  cidade           VARCHAR(80)  NOT NULL DEFAULT '',
  uf               CHAR(2)      NOT NULL DEFAULT '',
  modo             VARCHAR(20)  NULL COMMENT 'FM, DMR, C4FM, D-STAR...',
  tom_tx           DECIMAL(5,1) NULL COMMENT 'CTCSS que o rádio envia (Hz)',
  tom_rx           DECIMAL(5,1) NULL COMMENT 'CTCSS que a repetidora envia (Hz)',
  dcs              VARCHAR(6)   NULL,
  observacao       VARCHAR(500) NULL,
  situacao         ENUM('desconhecida','no_ar','fora_do_ar','desativada') NOT NULL DEFAULT 'desconhecida',
  verificada_em    DATETIME     NULL COMMENT 'última verificação "no ar"',
  verificada_por   VARCHAR(12)  NULL,
  criado_por       VARCHAR(12)  NULL,
  criado_em        DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  atualizado_em    DATETIME(3)  NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
  removida         TINYINT(1)   NOT NULL DEFAULT 0 COMMENT 'remoção lógica, para o app apagar na sincronização',
  licenca_validade DATE         NULL COMMENT 'validade da licença na Anatel; NULL = não achada (banco/anatel_licencas.sql)',
  licenciada_em    DATE         NULL COMMENT 'primeiro licenciamento na Anatel (repetidora nova)',
  endereco         VARCHAR(300) NULL COMMENT 'endereço pelas coordenadas (OpenStreetMap), por repetidoras-api/enderecos.php; vazio = sem resultado',
  endereco_pos     VARCHAR(30)  NULL COMMENT 'lat,lon usados na consulta do endereço',
  tipo             ENUM('repetidora','hotspot') NOT NULL DEFAULT 'repetidora' COMMENT 'hotspot = pequeno alcance (item 37)',
  rpt1             CHAR(8)      NULL COMMENT 'D-STAR: indicativo + módulo no 8º caractere, ex. "PT2AAA B" (item 35)',
  rpt2             CHAR(8)      NULL COMMENT 'D-STAR: gateway, ex. "PT2AAA G"',
  contato          VARCHAR(120) NULL COMMENT 'e-mail ou telefone do responsável: só para quem entrou no app (item 36)',
  contato_obs      VARCHAR(500) NULL COMMENT 'observação livre do responsável',
  responsavel      VARCHAR(200) NULL COMMENT 'nome do titular na Anatel ou indicativo do responsável (só com login)',
  fistel           VARCHAR(20)  NULL COMMENT 'Fistel do titular na Anatel (só leitura, só com login)',
  fora_padrao      VARCHAR(20)  NULL COMMENT 'NULL não verificada, ok, descartada ou fora/simplex/invertida/deslocamento',
  fora_padrao_motivo VARCHAR(200) NULL,
  -- Um indicativo pode ter várias estações (outras bandas, ou a mesma frequência em outra cidade).
  UNIQUE KEY uk_estacao (indicativo, tx_estacao, rx_estacao, uf, cidade),
  KEY ix_atualizado (atualizado_em),
  KEY ix_uf (uf),
  KEY ix_posicao (lat, lon),
  CONSTRAINT fk_rep_criado_por FOREIGN KEY (criado_por) REFERENCES usuarios(indicativo) ON UPDATE CASCADE,
  CONSTRAINT fk_rep_verificada_por FOREIGN KEY (verificada_por) REFERENCES usuarios(indicativo) ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Cada relato de um usuário: "ouvi/acessei, está no ar" ou "não respondeu".
CREATE TABLE IF NOT EXISTS verificacoes (
  id             INT UNSIGNED NOT NULL AUTO_INCREMENT PRIMARY KEY,
  repetidora_id  INT UNSIGNED NOT NULL,
  indicativo     VARCHAR(12)  NOT NULL,
  resultado      ENUM('no_ar','fora_do_ar') NOT NULL,
  tom_usado      DECIMAL(5,1) NULL,
  comentario     VARCHAR(300) NULL,
  lat            DECIMAL(9,6) NULL COMMENT 'posição de quem verificou (opcional)',
  lon            DECIMAL(9,6) NULL,
  criado_em      DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  KEY ix_ver_rep (repetidora_id, criado_em),
  CONSTRAINT fk_ver_rep FOREIGN KEY (repetidora_id) REFERENCES repetidoras(id) ON DELETE CASCADE,
  CONSTRAINT fk_ver_usuario FOREIGN KEY (indicativo) REFERENCES usuarios(indicativo) ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Histórico de toda inclusão e ajuste (subtom, modo, posição...), com quem fez e quando.
CREATE TABLE IF NOT EXISTS historico (
  id             INT UNSIGNED NOT NULL AUTO_INCREMENT PRIMARY KEY,
  repetidora_id  INT UNSIGNED NOT NULL,
  indicativo     VARCHAR(12)  NULL COMMENT 'NULL = carga/importação do sistema',
  acao           ENUM('inclusao','ajuste','remocao','restauracao') NOT NULL,
  campo          VARCHAR(30)  NULL,
  valor_antigo   VARCHAR(500) NULL,
  valor_novo     VARCHAR(500) NULL,
  situacao       ENUM('aplicada','pendente','rejeitada') NOT NULL DEFAULT 'aplicada',
  comentario     VARCHAR(300) NULL,
  criado_em      DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  KEY ix_hist_rep (repetidora_id, criado_em),
  KEY ix_hist_usuario (indicativo),
  CONSTRAINT fk_hist_rep FOREIGN KEY (repetidora_id) REFERENCES repetidoras(id) ON DELETE CASCADE,
  CONSTRAINT fk_hist_usuario FOREIGN KEY (indicativo) REFERENCES usuarios(indicativo) ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Moderação: um ajuste "pendente" vira "aplicada" com 2 confirmações de outros indicativos
-- ou com a aprovação de um moderador/admin.
CREATE TABLE IF NOT EXISTS confirmacoes (
  historico_id   INT UNSIGNED NOT NULL,
  indicativo     VARCHAR(12)  NOT NULL,
  concorda       TINYINT(1)   NOT NULL DEFAULT 1,
  criado_em      DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (historico_id, indicativo),
  CONSTRAINT fk_conf_hist FOREIGN KEY (historico_id) REFERENCES historico(id) ON DELETE CASCADE,
  CONSTRAINT fk_conf_usuario FOREIGN KEY (indicativo) REFERENCES usuarios(indicativo) ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Consultas de indicativo pelo app (callbook.php, item 21): limite por conta por dia
CREATE TABLE IF NOT EXISTS consultas_indicativo (
  id          INT UNSIGNED NOT NULL AUTO_INCREMENT PRIMARY KEY,
  conta       VARCHAR(12)  NOT NULL,
  consultado  VARCHAR(12)  NOT NULL,
  criado_em   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  KEY ix_cons_conta (conta, criado_em)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

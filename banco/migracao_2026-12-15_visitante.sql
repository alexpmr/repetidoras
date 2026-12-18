-- Itens 16 e 17 do backlog (Alex, 15/12): só indicativos reais e visitante "Não sou radioamador".
ALTER TABLE usuarios
  MODIFY papel ENUM('usuario','moderador','admin','visitante') NOT NULL DEFAULT 'usuario'
    COMMENT 'visitante = "Não sou radioamador": entra só com e-mail, sem aferir nem sugerir',
  ADD KEY ix_usuarios_email (email);

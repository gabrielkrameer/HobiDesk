-- Dados iniciais: setores, prioridades, categorias e um usuário de cada perfil
-- Senha padrão dos usuários iniciais (ambiente local/dev): 123456

INSERT INTO setor (nome, ativo) VALUES
    ('TI', TRUE),
    ('Administrativo', TRUE),
    ('Financeiro', TRUE),
    ('Recepção', TRUE);

INSERT INTO prioridade (nome, ordem, horas_primeira_resposta, horas_solucao, ativo) VALUES
    ('Crítica', 1, 1, 4, TRUE),
    ('Alta', 2, 2, 8, TRUE),
    ('Média', 3, 4, 24, TRUE),
    ('Baixa', 4, 8, 72, TRUE);

INSERT INTO categoria (nome, prioridade_padrao_id, ativo) VALUES
    ('Hardware', (SELECT id FROM prioridade WHERE nome = 'Média'), TRUE),
    ('Rede', (SELECT id FROM prioridade WHERE nome = 'Alta'), TRUE),
    ('Sistema SIGH', (SELECT id FROM prioridade WHERE nome = 'Crítica'), TRUE),
    ('Acesso e senha', (SELECT id FROM prioridade WHERE nome = 'Alta'), TRUE),
    ('Impressora', (SELECT id FROM prioridade WHERE nome = 'Baixa'), TRUE);

INSERT INTO usuario (nome, email, senha_hash, perfil, setor_id, ativo) VALUES
    (
        'Administrador TI',
        'admin@hobiportal.com',
        '$2a$10$0LvjIGIBxLKYLrUQ90saD.Efxvhn7wI2fEfUf6C8LwGKpbdJuDyC.',
        'ADMIN',
        (SELECT id FROM setor WHERE nome = 'TI'),
        TRUE
    ),
    (
        'Técnico Suporte',
        'tecnico@hobiportal.com',
        '$2a$10$0LvjIGIBxLKYLrUQ90saD.Efxvhn7wI2fEfUf6C8LwGKpbdJuDyC.',
        'TECNICO',
        (SELECT id FROM setor WHERE nome = 'TI'),
        TRUE
    ),
    (
        'Colaborador Solicitante',
        'solicitante@hobiportal.com',
        '$2a$10$0LvjIGIBxLKYLrUQ90saD.Efxvhn7wI2fEfUf6C8LwGKpbdJuDyC.',
        'SOLICITANTE',
        (SELECT id FROM setor WHERE nome = 'Administrativo'),
        TRUE
    );

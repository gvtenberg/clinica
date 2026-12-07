-- O data.sql é lido pelo Spring. Para que ele rode depois do Hibernate, são usados spring.sql.init.mode=always e spring.jpa.defer-datasource-initialization=true
-- O import.sql, usado neste projeto, é lido pelo Hibernate. Como os comandos ocupam várias linhas, é necessário usar spring.jpa.properties.hibernate.hbm2ddl.import_files_sql_extractor=multi-line

-- Perfis de acesso: id, nome
INSERT INTO perfil (id, nome) VALUES (1,'ADMIN'),(2,'SECRETARIO'),(3,'MEDICO'),(4,'PACIENTE');

-- id do usuário, nome de usuário, hash BCrypt da senha, ativo
INSERT INTO usuario (id, usuario, senha, ativo) VALUES
    (1, 'admin', '$2a$10$GZYZJQo4vZnSx.jBCmbjgubogV4upVP5mEMpHUa2POHig/voCBj76', true),
    (2, 'secretario', '$2a$10$tcOsRRGfdTbnuWhhF8oCsOItNazQ60k5zvurMPXaxZnPvzpW3IHTS', true),
    (3, 'ana', '$2a$10$tcOsRRGfdTbnuWhhF8oCsOItNazQ60k5zvurMPXaxZnPvzpW3IHTS', true),
    (4, 'carlos', '$2a$10$tcOsRRGfdTbnuWhhF8oCsOItNazQ60k5zvurMPXaxZnPvzpW3IHTS', true),
    (5, 'mariana', '$2a$10$tcOsRRGfdTbnuWhhF8oCsOItNazQ60k5zvurMPXaxZnPvzpW3IHTS', true),
    (6, 'joao', '$2a$10$tcOsRRGfdTbnuWhhF8oCsOItNazQ60k5zvurMPXaxZnPvzpW3IHTS', true),
    (7, 'fernanda', '$2a$10$tcOsRRGfdTbnuWhhF8oCsOItNazQ60k5zvurMPXaxZnPvzpW3IHTS', true),
    (8, 'lucas', '$2a$10$tcOsRRGfdTbnuWhhF8oCsOItNazQ60k5zvurMPXaxZnPvzpW3IHTS', true),
    (9, 'roberto', '$2a$10$tcOsRRGfdTbnuWhhF8oCsOItNazQ60k5zvurMPXaxZnPvzpW3IHTS', true),
    (10, 'juliana', '$2a$10$tcOsRRGfdTbnuWhhF8oCsOItNazQ60k5zvurMPXaxZnPvzpW3IHTS', true),
    (11, 'marcos', '$2a$10$tcOsRRGfdTbnuWhhF8oCsOItNazQ60k5zvurMPXaxZnPvzpW3IHTS', true),
    (12, 'patricia', '$2a$10$tcOsRRGfdTbnuWhhF8oCsOItNazQ60k5zvurMPXaxZnPvzpW3IHTS', true);

-- Perfis de cada usuário: id do usuário, id do perfil
INSERT INTO usuario_perfil (usuario_id, perfil_id) VALUES
    (1,1),
    (2,2),
    (3,4),
    (4,4),
    (5,4),
    (6,4),
    (7,4),
    (8,4),
    (9,3),
    (10,3),
    (11,3),
    (12,3);

-- Pacientes: id, nome, cpf, email, telefone, data de nascimento, usuário
INSERT INTO paciente (id, nome, cpf, email, telefone, data_nascimento, id_usuario) VALUES
    (1, 'Ana Beatriz Souza', '111.222.333-96', 'ana.beatriz@email.com', '(63) 99912-3456', '1990-03-15', 3),
    (2, 'Carlos Henrique Lima', '222.333.444-05', 'carlos.lima@email.com', '(63) 99876-5432', '1985-07-22', 4),
    (3, 'Mariana Oliveira Costa', '333.444.555-08', 'mariana.costa@email.com', '(63) 99123-4567', '1998-11-05', 5),
    (4, 'João Pedro Martins', '444.555.666-19', 'joao.martins@email.com', '(63) 99234-5678', '1979-01-30', 6),
    (5, 'Fernanda Alves Rocha', '555.666.777-20', 'fernanda.rocha@email.com', '(63) 99345-6789', '2001-09-12', 7),
    (6, 'Lucas Gabriel Santos', '666.777.888-30', 'lucas.santos@email.com', '(63) 99456-7890', '1993-05-27', 8);

-- Médicos: id, nome, cpf, crm, email, telefone, data de nascimento, usuário, valor da consulta, duração em minutos
INSERT INTO medico (id, nome, cpf, crm, email, telefone, data_nascimento, id_usuario, valor_consulta, duracao_consulta, especialidade) VALUES
    (7, 'Roberto Almeida', '777.888.999-41', 'CRM-TO 12345', 'roberto.almeida@clinica.com', '(63) 98888-1111', '1975-04-10', 9, 250.00, 30, 'CARDIOLOGIA'),
    (8, 'Juliana Mendes', '888.999.000-78', 'CRM-TO 23456', 'juliana.mendes@clinica.com', '(63) 98888-2222', '1982-08-19', 10, 300.00, 40, 'DERMATOLOGIA'),
    (9, 'Marcos Vinicius Ferreira', '999.000.111-12', 'CRM-TO 34567', 'marcos.ferreira@clinica.com', '(63) 98888-3333', '1970-12-03', 11, 280.00, 30, 'CARDIOLOGIA'),
    (10, 'Patrícia Ribeiro', '000.111.222-85', 'CRM-TO 45678', 'patricia.ribeiro@clinica.com', '(63) 98888-4444', '1988-06-25', 12, 220.00, 20, 'PEDIATRIA');

-- Secretários: id, nome, cpf, email, telefone, data de nascimento, usuário
INSERT INTO secretario (id, nome, cpf, email, telefone, data_nascimento, id_usuario) VALUES
    (11, 'Alex Nogueira', '529.982.247-25', 'alex.nogueira@clinica.com', '(63) 98888-5555', '1995-02-14', 2);

-- Horários da agenda: id, médico, data (relativa a hoje, ou fixa nas consultas antigas), horário, valor, duração em minutos, situação
-- O horário 5 é de ontem e serve para conferir que horários passados não aparecem na lista
-- Os horários 8 a 17 são das 10 consultas antigas. O 18 e o 19 são de hoje, para testar o Registrar chegada
-- O 20 é de hoje à meia-noite (já começou), para testar o Faltou. O 21 é de ontem, de uma falta já registrada
-- O 22 é livre e tem a mesma data e hora do horário 6 (já agendado para a Ana), para testar "Este paciente já tem um agendamento nesta data e hora"
-- Os horários 23 a 45 formam a agenda cheia de hoje (4 médicos, vários pacientes e situações) para a página inicial. O 46 a 49 são de amanhã e o 50 a 52 de ontem
-- Hoje: os realizados (23, 24, 31, 36, 41) e o FALTOU (25) são das primeiras horas do dia; os livres (29, 34, 40, 45) servem para agendar
INSERT INTO agenda (id, id_medico, data, horario, valor, duracao, situacao) VALUES
    (1, 7, DATEADD('DAY', 1, CURRENT_DATE), '08:00:00', 250.00, 30, 'DISPONIVEL'),
    (2, 7, DATEADD('DAY', 1, CURRENT_DATE), '08:30:00', 250.00, 30, 'DISPONIVEL'),
    (3, 8, DATEADD('DAY', 2, CURRENT_DATE), '14:00:00', 300.00, 40, 'DISPONIVEL'),
    (4, 9, DATEADD('DAY', 3, CURRENT_DATE), '09:00:00', 280.00, 30, 'DISPONIVEL'),
    (5, 7, DATEADD('DAY', -1, CURRENT_DATE), '10:00:00', 250.00, 30, 'DISPONIVEL'),
    (6, 7, DATEADD('DAY', 4, CURRENT_DATE), '10:00:00', 250.00, 30, 'AGENDADO'),
    (7, 8, DATEADD('DAY', 5, CURRENT_DATE), '15:00:00', 300.00, 40, 'AGENDADO'),
    (8, 7, '2026-08-25', '08:00:00', 250.00, 30, 'AGENDADO'),
    (9, 8, '2026-08-25', '09:30:00', 300.00, 40, 'AGENDADO'),
    (10, 9, '2026-08-25', '11:00:00', 280.00, 30, 'AGENDADO'),
    (11, 7, '2026-08-26', '08:30:00', 250.00, 30, 'AGENDADO'),
    (12, 10, '2026-08-26', '10:00:00', 350.00, 20, 'AGENDADO'),
    (13, 8, '2026-08-26', '14:00:00', 220.00, 40, 'AGENDADO'),
    (14, 9, '2026-08-27', '09:00:00', 300.00, 30, 'AGENDADO'),
    (15, 10, '2026-08-27', '10:30:00', 250.00, 20, 'AGENDADO'),
    (16, 7, '2026-08-28', '08:00:00', 280.00, 30, 'AGENDADO'),
    (17, 9, '2026-08-28', '15:00:00', 320.00, 30, 'AGENDADO'),
    (18, 7, CURRENT_DATE, '23:00:00', 250.00, 30, 'AGENDADO'),
    (19, 8, CURRENT_DATE, '23:00:00', 300.00, 40, 'AGENDADO'),
    (20, 7, CURRENT_DATE, '00:00:00', 250.00, 30, 'AGENDADO'),
    (21, 8, DATEADD('DAY', -1, CURRENT_DATE), '09:00:00', 300.00, 40, 'AGENDADO'),
    (22, 9, DATEADD('DAY', 4, CURRENT_DATE), '10:00:00', 280.00, 30, 'DISPONIVEL'),
    (23, 7, CURRENT_DATE, '07:00:00', 250.00, 30, 'AGENDADO'),
    (24, 7, CURRENT_DATE, '07:30:00', 250.00, 30, 'AGENDADO'),
    (25, 7, CURRENT_DATE, '08:00:00', 250.00, 30, 'AGENDADO'),
    (26, 7, CURRENT_DATE, '09:00:00', 250.00, 30, 'AGENDADO'),
    (27, 7, CURRENT_DATE, '10:00:00', 250.00, 30, 'AGENDADO'),
    (28, 7, CURRENT_DATE, '11:00:00', 250.00, 30, 'AGENDADO'),
    (29, 7, CURRENT_DATE, '14:00:00', 250.00, 30, 'DISPONIVEL'),
    (30, 7, CURRENT_DATE, '15:00:00', 250.00, 30, 'AGENDADO'),
    (31, 8, CURRENT_DATE, '07:00:00', 300.00, 40, 'AGENDADO'),
    (32, 8, CURRENT_DATE, '08:00:00', 300.00, 40, 'AGENDADO'),
    (33, 8, CURRENT_DATE, '09:20:00', 300.00, 40, 'AGENDADO'),
    (34, 8, CURRENT_DATE, '10:00:00', 300.00, 40, 'DISPONIVEL'),
    (35, 8, CURRENT_DATE, '14:00:00', 300.00, 40, 'AGENDADO'),
    (36, 9, CURRENT_DATE, '07:30:00', 280.00, 30, 'AGENDADO'),
    (37, 9, CURRENT_DATE, '08:30:00', 280.00, 30, 'AGENDADO'),
    (38, 9, CURRENT_DATE, '09:30:00', 280.00, 30, 'AGENDADO'),
    (39, 9, CURRENT_DATE, '13:30:00', 280.00, 30, 'AGENDADO'),
    (40, 9, CURRENT_DATE, '16:00:00', 280.00, 30, 'DISPONIVEL'),
    (41, 10, CURRENT_DATE, '08:00:00', 220.00, 20, 'AGENDADO'),
    (42, 10, CURRENT_DATE, '08:20:00', 220.00, 20, 'AGENDADO'),
    (43, 10, CURRENT_DATE, '09:00:00', 220.00, 20, 'AGENDADO'),
    (44, 10, CURRENT_DATE, '10:20:00', 220.00, 20, 'AGENDADO'),
    (45, 10, CURRENT_DATE, '14:00:00', 220.00, 20, 'DISPONIVEL'),
    (46, 7, DATEADD('DAY', 1, CURRENT_DATE), '09:00:00', 250.00, 30, 'AGENDADO'),
    (47, 8, DATEADD('DAY', 1, CURRENT_DATE), '09:00:00', 300.00, 40, 'AGENDADO'),
    (48, 9, DATEADD('DAY', 1, CURRENT_DATE), '10:00:00', 280.00, 30, 'AGENDADO'),
    (49, 10, DATEADD('DAY', 1, CURRENT_DATE), '09:00:00', 220.00, 20, 'AGENDADO'),
    (50, 7, DATEADD('DAY', -1, CURRENT_DATE), '14:00:00', 250.00, 30, 'AGENDADO'),
    (51, 9, DATEADD('DAY', -1, CURRENT_DATE), '09:00:00', 280.00, 30, 'AGENDADO'),
    (52, 10, DATEADD('DAY', -1, CURRENT_DATE), '15:00:00', 220.00, 20, 'AGENDADO');

-- Agendamentos: id, horário, paciente, situação, confirmado, motivo do cancelamento
-- O agendamento 3 foi cancelado e o horário 3 voltou a ficar livre, mas esse horário não pode ser excluído porque tem histórico
-- Os agendamentos 18 a 37 são de hoje (o 28 foi cancelado e o horário 34 voltou a ficar livre; o 20 é falta), o 38 a 41 de amanhã e o 42 a 44 de ontem
INSERT INTO agendamento (id, id_agenda, id_paciente, situacao, confirmado, motivo_cancelamento) VALUES
    (1, 6, 1, 'AGENDADO', false, NULL),
    (2, 7, 2, 'AGENDADO', true, NULL),
    (3, 3, 3, 'CANCELADO', false, 'Viagem de trabalho'),
    (4, 8, 1, 'REALIZADO', true, NULL),
    (5, 9, 2, 'REALIZADO', true, NULL),
    (6, 10, 3, 'REALIZADO', true, NULL),
    (7, 11, 4, 'REALIZADO', true, NULL),
    (8, 12, 5, 'REALIZADO', true, NULL),
    (9, 13, 6, 'REALIZADO', true, NULL),
    (10, 14, 1, 'REALIZADO', true, NULL),
    (11, 15, 2, 'REALIZADO', true, NULL),
    (12, 16, 3, 'REALIZADO', true, NULL),
    (13, 17, 5, 'REALIZADO', true, NULL),
    (14, 18, 3, 'AGENDADO', true, NULL),
    (15, 19, 4, 'AGENDADO', false, NULL),
    (16, 20, 1, 'AGENDADO', true, NULL),
    (17, 21, 2, 'FALTOU', false, NULL),
    (18, 23, 2, 'REALIZADO', true, NULL),
    (19, 24, 5, 'REALIZADO', true, NULL),
    (20, 25, 6, 'FALTOU', false, NULL),
    (21, 26, 1, 'AGENDADO', true, NULL),
    (22, 27, 4, 'AGENDADO', false, NULL),
    (23, 28, 3, 'AGENDADO', true, NULL),
    (24, 30, 5, 'AGENDADO', false, NULL),
    (25, 31, 1, 'REALIZADO', true, NULL),
    (26, 32, 3, 'AGENDADO', true, NULL),
    (27, 33, 6, 'AGENDADO', false, NULL),
    (28, 34, 2, 'CANCELADO', false, 'Paciente pediu para remarcar'),
    (29, 35, 4, 'AGENDADO', true, NULL),
    (30, 36, 4, 'REALIZADO', true, NULL),
    (31, 37, 2, 'AGENDADO', true, NULL),
    (32, 38, 1, 'AGENDADO', false, NULL),
    (33, 39, 6, 'AGENDADO', true, NULL),
    (34, 41, 4, 'REALIZADO', true, NULL),
    (35, 42, 5, 'AGENDADO', true, NULL),
    (36, 43, 2, 'AGENDADO', false, NULL),
    (37, 44, 3, 'AGENDADO', true, NULL),
    (38, 46, 2, 'AGENDADO', false, NULL),
    (39, 47, 5, 'AGENDADO', true, NULL),
    (40, 48, 6, 'AGENDADO', false, NULL),
    (41, 49, 1, 'AGENDADO', true, NULL),
    (42, 50, 6, 'REALIZADO', true, NULL),
    (43, 51, 3, 'REALIZADO', true, NULL),
    (44, 52, 5, 'FALTOU', false, NULL);

-- Consultas: id, agendamento, valor (copiado do horário), observação
-- As 10 consultas antigas, agora ligadas aos agendamentos 4 a 13 (paciente, médico e data vêm do agendamento)
INSERT INTO consulta (id, id_agendamento, valor, observacao) VALUES
    (1, 4, 250.00, 'Consulta de rotina'),
    (2, 5, 300.00, 'Acompanhamento clínico'),
    (3, 6, 280.00, 'Avaliação inicial'),
    (4, 7, 250.00, 'Retorno médico'),
    (5, 8, 350.00, 'Consulta especializada'),
    (6, 9, 220.00, 'Consulta de rotina'),
    (7, 10, 300.00, 'Acompanhamento clínico'),
    (8, 11, 250.00, 'Retorno médico'),
    (9, 12, 280.00, 'Avaliação de exames'),
    (10, 13, 320.00, 'Consulta especializada'),
    (11, 18, 250.00, 'Consulta de rotina'),
    (12, 19, 250.00, 'Retorno médico'),
    (13, 25, 300.00, 'Avaliação de exames'),
    (14, 30, 280.00, 'Acompanhamento clínico'),
    (15, 34, 220.00, 'Consulta de rotina'),
    (16, 42, 250.00, 'Acompanhamento clínico'),
    (17, 43, 280.00, 'Avaliação inicial');


ALTER SEQUENCE pessoa_seq RESTART WITH 12;
ALTER TABLE consulta ALTER COLUMN id RESTART WITH 18;
ALTER TABLE agenda ALTER COLUMN id RESTART WITH 53;
ALTER TABLE agendamento ALTER COLUMN id RESTART WITH 45;
ALTER TABLE perfil ALTER COLUMN id RESTART WITH 5;
ALTER TABLE usuario ALTER COLUMN id RESTART WITH 13;

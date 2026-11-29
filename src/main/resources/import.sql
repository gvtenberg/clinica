-- data.sql é lido pelo Spring. Para rodar depois do Hibernate: spring.sql.init.mode=always e spring.jpa.defer-datasource-initialization=true
-- import.sql é lido pelo Hibernate. Como os imports são multilinha, é necessário usar spring.jpa.properties.hibernate.hbm2ddl.import_files_sql_extractor=multi-line

INSERT INTO perfil (id, nome) VALUES (1,'ADMIN'),(2,'SECRETARIO'),(3,'MEDICO'),(4,'PACIENTE');

-- id do usuário, nome de usuario, hash da senha, ativo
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

-- id do usuário, id do perfil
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

-- id, nome, cpf, email, telefone, data de nascimento
INSERT INTO paciente (id, nome, cpf, email, telefone, data_nascimento, id_usuario) VALUES
    (1, 'Ana Beatriz Souza', '111.222.333-96', 'ana.beatriz@email.com', '(63) 99912-3456', '1990-03-15', 3),
    (2, 'Carlos Henrique Lima', '222.333.444-05', 'carlos.lima@email.com', '(63) 99876-5432', '1985-07-22', 4),
    (3, 'Mariana Oliveira Costa', '333.444.555-08', 'mariana.costa@email.com', '(63) 99123-4567', '1998-11-05', 5),
    (4, 'João Pedro Martins', '444.555.666-19', 'joao.martins@email.com', '(63) 99234-5678', '1979-01-30', 6),
    (5, 'Fernanda Alves Rocha', '555.666.777-20', 'fernanda.rocha@email.com', '(63) 99345-6789', '2001-09-12', 7),
    (6, 'Lucas Gabriel Santos', '666.777.888-30', 'lucas.santos@email.com', '(63) 99456-7890', '1993-05-27', 8);

-- id, nome, cpf, crm, email, telefone, data de nascimento, usuário, valor da consulta, duração em minutos
INSERT INTO medico (id, nome, cpf, crm, email, telefone, data_nascimento, id_usuario, valor_consulta, duracao_consulta) VALUES
    (7, 'Roberto Almeida', '777.888.999-41', 'CRM-TO 12345', 'roberto.almeida@clinica.com', '(63) 98888-1111', '1975-04-10', 9, 250.00, 30),
    (8, 'Juliana Mendes', '888.999.000-78', 'CRM-TO 23456', 'juliana.mendes@clinica.com', '(63) 98888-2222', '1982-08-19', 10, 300.00, 40),
    (9, 'Marcos Vinicius Ferreira', '999.000.111-12', 'CRM-TO 34567', 'marcos.ferreira@clinica.com', '(63) 98888-3333', '1970-12-03', 11, 280.00, 30),
    (10, 'Patrícia Ribeiro', '000.111.222-85', 'CRM-TO 45678', 'patricia.ribeiro@clinica.com', '(63) 98888-4444', '1988-06-25', 12, 220.00, 20);

-- id, nome, cpf, email, telefone, data de nascimento
INSERT INTO secretario (id, nome, cpf, email, telefone, data_nascimento, id_usuario) VALUES
    (11, 'Alex Nogueira', '529.982.247-25', 'alex.nogueira@clinica.com', '(63) 98888-5555', '1995-02-14', 2);

-- id, data, valor, observacao, id_paciente, id_medico
INSERT INTO consulta (id, data, valor, observacao, id_paciente, id_medico) VALUES
    (1, '2026-08-25 08:00:00', 250.00, 'Consulta de rotina', 1, 7),
    (2, '2026-08-25 09:30:00', 300.00, 'Acompanhamento clínico', 2, 8),
    (3, '2026-08-25 11:00:00', 280.00, 'Avaliação inicial', 3, 9),
    (4, '2026-08-26 08:30:00', 250.00, 'Retorno médico', 4, 7),
    (5, '2026-08-26 10:00:00', 350.00, 'Consulta especializada', 5, 10),
    (6, '2026-08-26 14:00:00', 220.00, 'Consulta de rotina', 6, 8),
    (7, '2026-08-27 09:00:00', 300.00, 'Acompanhamento clínico', 1, 9),
    (8, '2026-08-27 10:30:00', 250.00, 'Retorno médico', 2, 10),
    (9, '2026-08-28 08:00:00', 280.00, 'Avaliação de exames', 3, 7),
    (10, '2026-08-28 15:00:00', 320.00, 'Consulta especializada', 5, 9);

-- id, médico, data (relativa a hoje, ou fixa nas consultas antigas), horário, valor, duração em minutos, situação
-- O horário 5 é de ontem: serve para conferir que horários passados não aparecem na lista
-- Os horários 8 a 17 são das 10 consultas antigas; o 18 e o 19 são de hoje, para testar Registrar chegada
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
    (19, 8, CURRENT_DATE, '23:00:00', 300.00, 40, 'AGENDADO');

-- id, horário, paciente, situação, confirmado, motivo do cancelamento
-- O 3 foi cancelado no horário 3, que voltou a ficar livre: o horário 3 não pode ser excluído (tem histórico)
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
    (15, 19, 4, 'AGENDADO', false, NULL);

-- id, agendamento, valor (copiado do horário), observação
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
    (10, 13, 320.00, 'Consulta especializada');


ALTER SEQUENCE pessoa_seq RESTART WITH 12;
ALTER TABLE consulta ALTER COLUMN id RESTART WITH 11;
ALTER TABLE agenda ALTER COLUMN id RESTART WITH 20;
ALTER TABLE agendamento ALTER COLUMN id RESTART WITH 16;
ALTER TABLE perfil ALTER COLUMN id RESTART WITH 5;
ALTER TABLE usuario ALTER COLUMN id RESTART WITH 13;

-- Seed demonstrativo do município de São Paulo (IBGE 3550308).
-- CNES, endereços, coordenadas e profissionais vinculados foram conferidos nas fichas CNES.
-- Os portes de UBS são derivados dos quantitativos eSF/eSB informados no CNES,
-- aplicando os mínimos da Portaria GM/MS nº 6.185/2024; não representam um campo
-- literal de porte publicado na ficha CNES.

INSERT INTO especialidade (id, codigo, nome, ativa) VALUES
    ('20000000-0000-0000-0000-000000000001', 'CLINICA_MEDICA', 'Clínica médica', true),
    ('20000000-0000-0000-0000-000000000002', 'MEDICINA_GENERALISTA', 'Medicina generalista', true),
    ('20000000-0000-0000-0000-000000000003', 'PEDIATRIA', 'Pediatria', true),
    ('20000000-0000-0000-0000-000000000004', 'CIRURGIA_GERAL', 'Cirurgia geral', true),
    ('20000000-0000-0000-0000-000000000005', 'ORTOPEDIA_TRAUMATOLOGIA', 'Ortopedia e traumatologia', true),
    ('20000000-0000-0000-0000-000000000006', 'PSIQUIATRIA', 'Psiquiatria', true),
    ('20000000-0000-0000-0000-000000000007', 'ESTRATEGIA_SAUDE_FAMILIA', 'Estratégia de Saúde da Família', true),
    ('20000000-0000-0000-0000-000000000008', 'SAUDE_BUCAL', 'Saúde bucal', true),
    ('20000000-0000-0000-0000-000000000009', 'GINECOLOGIA_OBSTETRICIA', 'Ginecologia e obstetrícia', true)
ON CONFLICT (codigo) DO NOTHING;

INSERT INTO unidade (
    id, codigo_cnes, nome, tipo, porte, logradouro, numero, bairro, municipio,
    codigo_ibge, uf, cep, latitude, longitude, status_operacao, funciona_24h, origem_dado
) VALUES
    ('10000000-0000-0000-0000-000000000001', '2029189', 'UPA III 21 DE JUNHO', 'UPA', 'III',
     'AV JOAO PAULO I', '421', 'FREGUESIA DO O', 'SAO PAULO', '3550308', 'SP', '02738000',
     -23.473575, -46.683729, 'ABERTA', true, 'CNES'),
    ('10000000-0000-0000-0000-000000000002', '6148344', 'UPA III JARDIM PERI', 'UPA', 'III',
     'RUA AFONSO LOPES VIEIRA', '35', 'VILA DIONISIA', 'SAO PAULO', '3550308', 'SP', '02671100',
     -23.467110, -46.667430, 'ABERTA', true, 'CNES'),
    ('10000000-0000-0000-0000-000000000003', '4050215', 'UBS VILA SANTANA', 'UBS', 'III',
     'RUA VITOR JOSE DE CASTRO', '084', 'VILA SANTANA', 'SAO PAULO', '3550308', 'SP', '08240300',
     -23.525480, -46.445930, 'ABERTA', false, 'CNES'),
    ('10000000-0000-0000-0000-000000000004', '2789183', 'UBS VILA PIRITUBA', 'UBS', 'II',
     'RUA RIBEIRAO VERMELHO', '501', 'VILA PIRITUBA', 'SAO PAULO', '3550308', 'SP', '05170000',
     -23.482526, -46.749559, 'ABERTA', false, 'CNES')
ON CONFLICT (codigo_cnes) DO NOTHING;

-- Os UUIDs são compartilhados logicamente com o banco isolado do ms-auth.
-- Se já houver algum desses CNES com outro UUID, falhe explicitamente em vez de
-- criar operadores apontando para uma unidade inexistente no outro banco.
DO $$
BEGIN
    IF EXISTS (
        SELECT 1 FROM (VALUES
            ('2029189', '10000000-0000-0000-0000-000000000001'::uuid),
            ('6148344', '10000000-0000-0000-0000-000000000002'::uuid),
            ('4050215', '10000000-0000-0000-0000-000000000003'::uuid),
            ('2789183', '10000000-0000-0000-0000-000000000004'::uuid)
        ) AS esperado(codigo_cnes, id)
        JOIN unidade u ON u.codigo_cnes = esperado.codigo_cnes
        WHERE u.id <> esperado.id OR u.origem_dado <> 'CNES'
    ) THEN
        RAISE EXCEPTION 'Um CNES da demo já existe com UUID diferente. Alinhe os UUIDs da unidade antes de aplicar o seed do ms-auth.';
    END IF;
END $$;

-- UPA 21 de Junho: vínculos CNES de clínico, pediatra, cirurgião geral,
-- ortopedista/traumatologista e psiquiatra.
INSERT INTO unidade_especialidade (unidade_id, especialidade_id)
SELECT u.id, e.id
FROM unidade u
JOIN especialidade e ON e.codigo IN (
    'CLINICA_MEDICA', 'PEDIATRIA', 'CIRURGIA_GERAL',
    'ORTOPEDIA_TRAUMATOLOGIA', 'PSIQUIATRIA'
)
WHERE u.codigo_cnes = '2029189'
ON CONFLICT (unidade_id, especialidade_id) DO NOTHING;

-- UPA Jardim Peri: vínculos CNES também incluem profissionais generalistas.
INSERT INTO unidade_especialidade (unidade_id, especialidade_id)
SELECT u.id, e.id
FROM unidade u
JOIN especialidade e ON e.codigo IN (
    'CLINICA_MEDICA', 'MEDICINA_GENERALISTA', 'PEDIATRIA', 'CIRURGIA_GERAL',
    'ORTOPEDIA_TRAUMATOLOGIA', 'PSIQUIATRIA'
)
WHERE u.codigo_cnes = '6148344'
ON CONFLICT (unidade_id, especialidade_id) DO NOTHING;

-- UBS Vila Santana: vínculos CNES de ginecologia/obstetrícia, ESF, clínico e pediatria;
-- o cadastro também declara serviço de Saúde Bucal.
INSERT INTO unidade_especialidade (unidade_id, especialidade_id)
SELECT u.id, e.id
FROM unidade u
JOIN especialidade e ON e.codigo IN (
    'ESTRATEGIA_SAUDE_FAMILIA', 'CLINICA_MEDICA', 'SAUDE_BUCAL', 'PEDIATRIA', 'GINECOLOGIA_OBSTETRICIA'
)
WHERE u.codigo_cnes = '4050215'
ON CONFLICT (unidade_id, especialidade_id) DO NOTHING;

INSERT INTO unidade_especialidade (unidade_id, especialidade_id)
SELECT u.id, e.id
FROM unidade u
JOIN especialidade e ON e.codigo IN ('MEDICINA_GENERALISTA', 'ESTRATEGIA_SAUDE_FAMILIA', 'SAUDE_BUCAL')
WHERE u.codigo_cnes = '2789183'
ON CONFLICT (unidade_id, especialidade_id) DO NOTHING;

-- Horário declarado ao CNES para UBS Vila Pirituba: segunda a sexta, 06:00–19:00.
INSERT INTO unidade_horario (id, unidade_id, dia_semana, abre, fecha)
SELECT gen_random_uuid(), u.id, dia, TIME '06:00', TIME '19:00'
FROM unidade u
CROSS JOIN generate_series(1, 5) AS dia
WHERE u.codigo_cnes = '2789183'
ON CONFLICT (unidade_id, dia_semana, abre) DO NOTHING;

-- Horário declarado ao CNES para UBS Vila Santana: segunda a sexta, 07:00–19:00.
INSERT INTO unidade_horario (id, unidade_id, dia_semana, abre, fecha)
SELECT gen_random_uuid(), u.id, dia, TIME '07:00', TIME '19:00'
FROM unidade u
CROSS JOIN generate_series(1, 5) AS dia
WHERE u.codigo_cnes = '4050215'
ON CONFLICT (unidade_id, dia_semana, abre) DO NOTHING;

-- Especialidades de referência para UPAs, UBSs e prontos-socorros.
-- Servem só como filtro na consulta; não entram no cálculo de espera.
-- Para incluir uma nova, crie outra migration: esta não deve ser editada depois de aplicada.
INSERT INTO especialidade (codigo, nome) VALUES
    ('CLINICA_GERAL',           'Clínica geral'),
    ('PEDIATRIA',               'Pediatria'),
    ('ORTOPEDIA',               'Ortopedia e traumatologia'),
    ('GINECOLOGIA_OBSTETRICIA', 'Ginecologia e obstetrícia'),
    ('MEDICINA_FAMILIA',        'Medicina de família e comunidade'),
    ('ODONTOLOGIA',             'Odontologia'),
    ('SAUDE_MENTAL',            'Saúde mental'),
    ('CIRURGIA_GERAL',          'Cirurgia geral');

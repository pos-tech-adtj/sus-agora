-- A Portaria GM/MS nº 6.185/2024 passou a prever também UBS Porte V.
-- O novo porte não altera as classificações de UPA (I a III) e PS (sem porte).
ALTER TABLE unidade DROP CONSTRAINT ck_unidade_porte;

ALTER TABLE unidade
    ADD CONSTRAINT ck_unidade_porte CHECK (
        (tipo = 'UPA' AND porte IS NOT NULL AND porte IN ('I', 'II', 'III'))
        OR (tipo = 'UBS' AND porte IS NOT NULL AND porte IN ('I', 'II', 'III', 'IV', 'V'))
        OR (tipo = 'PS' AND porte IS NULL)
    );

-- Reversa de tipo_remision.sql. Las ubicaciones marcadas como DESTRUCCION regresan a 1 NORMAL.
-- Después de la reversa el sistema sigue funcionando: ReglaRemision usa NORMAL si no existe F_TipoRemision.

UPDATE tb_ubica u INNER JOIN tb_ubicasts s ON s.Id_Sts_ubica = u.Estatus
   SET u.Estatus = 1
 WHERE s.Desc_Sts = 'DESTRUCCION';

DELETE FROM tb_ubicasts WHERE Desc_Sts = 'DESTRUCCION';

ALTER TABLE tb_parametrousuario DROP COLUMN IF EXISTS F_TipoRemision;

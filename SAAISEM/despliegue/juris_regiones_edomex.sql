-- Jurisdicciones = las 20 regiones del Estado de México, ligadas a su estado y a sus municipios (01/12/2026).
-- Reversa: juris_regiones_edomex_reversa.sql. Requiere geografia_vincular.sql (llaves de tb_municipio.F_JurMunIS).
--     mysql -h <servidor> -u <usuario> -p --default-character-set=utf8mb4 sialss_mdf < juris_regiones_edomex.sql
--
-- * tb_juriis: claves R01 a R20, nombre 'REGIÓN <número romano> <CABECERA>' (como la lista oficial), F_RegJurIS = número
--   de la región y F_Estado = '15' (Estado de México). Si la clave ya existe, actualiza nombre, región y estado.
-- * tb_municipio: Luvianos (123), San José del Rincón (124) y Tonanitla (125) se dan de alta si faltan (son posteriores
--   al catálogo cargado). Cada municipio del Estado de México queda con su región en F_JurMunIS, aunque ya tuviera otra
--   jurisdicción (Lerma estaba en la 3 LERMA y pasa a R07 REGIÓN VII LERMA). Las jurisdicciones anteriores no se tocan:
--   las siguen usando las unidades (tb_uniatn) y tb_muniis.
-- * Se cruza por nombre dentro del estado 15 (sin distinguir acentos ni mayúsculas). Al final revisa que los 125
--   municipios tengan región; si no, se detiene sin confirmar.

SET NAMES utf8mb4;
START TRANSACTION;

INSERT INTO tb_juriis (F_ClaJurIS, F_DesJurIS, F_RegJurIS, F_Estado) VALUES
  ('R01', 'REGIÓN I AMECAMECA', 1, '15'),
  ('R02', 'REGIÓN II ATLACOMULCO', 2, '15'),
  ('R03', 'REGIÓN III CHIMALHUACÁN', 3, '15'),
  ('R04', 'REGIÓN IV CUAUTITLÁN IZCALLI', 4, '15'),
  ('R05', 'REGIÓN V ECATEPEC', 5, '15'),
  ('R06', 'REGIÓN VI IXTLAHUACA', 6, '15'),
  ('R07', 'REGIÓN VII LERMA', 7, '15'),
  ('R08', 'REGIÓN VIII METEPEC', 8, '15'),
  ('R09', 'REGIÓN IX NAUCALPAN', 9, '15'),
  ('R10', 'REGIÓN X NEZAHUALCÓYOTL', 10, '15'),
  ('R11', 'REGIÓN XI OTUMBA', 11, '15'),
  ('R12', 'REGIÓN XII TEJUPILCO', 12, '15'),
  ('R13', 'REGIÓN XIII TENANCINGO', 13, '15'),
  ('R14', 'REGIÓN XIV TEPOTZOTLÁN', 14, '15'),
  ('R15', 'REGIÓN XV TEXCOCO', 15, '15'),
  ('R16', 'REGIÓN XVI TLALNEPANTLA', 16, '15'),
  ('R17', 'REGIÓN XVII TOLUCA', 17, '15'),
  ('R18', 'REGIÓN XVIII TULTITLÁN', 18, '15'),
  ('R19', 'REGIÓN XIX VALLE DE BRAVO', 19, '15'),
  ('R20', 'REGIÓN XX ZUMPANGO', 20, '15')
ON DUPLICATE KEY UPDATE F_DesJurIS = VALUES(F_DesJurIS), F_RegJurIS = VALUES(F_RegJurIS), F_Estado = VALUES(F_Estado);

INSERT INTO tb_municipio (F_ClaMuni, F_DesMucipio, F_ClaEdo) SELECT '123', 'LUVIANOS', '15' FROM DUAL
  WHERE NOT EXISTS (SELECT 1 FROM tb_municipio WHERE F_ClaEdo = '15' AND (F_ClaMuni = '123' OR F_DesMucipio = 'LUVIANOS'));
INSERT INTO tb_municipio (F_ClaMuni, F_DesMucipio, F_ClaEdo) SELECT '124', 'SAN JOSÉ DEL RINCÓN', '15' FROM DUAL
  WHERE NOT EXISTS (SELECT 1 FROM tb_municipio WHERE F_ClaEdo = '15' AND (F_ClaMuni = '124' OR F_DesMucipio = 'SAN JOSÉ DEL RINCÓN'));
INSERT INTO tb_municipio (F_ClaMuni, F_DesMucipio, F_ClaEdo) SELECT '125', 'TONANITLA', '15' FROM DUAL
  WHERE NOT EXISTS (SELECT 1 FROM tb_municipio WHERE F_ClaEdo = '15' AND (F_ClaMuni = '125' OR F_DesMucipio = 'TONANITLA'));

UPDATE tb_municipio SET F_JurMunIS = 'R01' WHERE F_ClaEdo = '15' AND F_DesMucipio IN (
  'Amecameca', 'Atlautla', 'Ayapango', 'Chalco', 'Cocotitlán', 'Ecatzingo', 'Juchitepec', 'Ozumba', 'Temamatla', 'Tenango del Aire', 'Tepetlixpa', 'Tlalmanalco', 'Valle de Chalco Solidaridad');
UPDATE tb_municipio SET F_JurMunIS = 'R02' WHERE F_ClaEdo = '15' AND F_DesMucipio IN (
  'Acambay', 'Aculco', 'Atlacomulco', 'Chapa de Mota', 'El Oro', 'Jilotepec', 'Jocotitlán', 'Morelos', 'Polotitlán', 'San José del Rincón', 'Soyaniquilpan de Juárez', 'Temascalcingo', 'Timilpan', 'Villa del Carbón');
UPDATE tb_municipio SET F_JurMunIS = 'R03' WHERE F_ClaEdo = '15' AND F_DesMucipio IN (
  'Chicoloapan', 'Chimalhuacán', 'Ixtapaluca', 'La Paz');
UPDATE tb_municipio SET F_JurMunIS = 'R04' WHERE F_ClaEdo = '15' AND F_DesMucipio IN (
  'Cuautitlán Izcalli', 'Nicolás Romero', 'Atizapán de Zaragoza');
UPDATE tb_municipio SET F_JurMunIS = 'R05' WHERE F_ClaEdo = '15' AND F_DesMucipio IN (
  'Ecatepec de Morelos', 'Tecámac');
UPDATE tb_municipio SET F_JurMunIS = 'R06' WHERE F_ClaEdo = '15' AND F_DesMucipio IN (
  'Almoloya de Juárez', 'Ixtlahuaca', 'Jiquipilco', 'Otzolotepec', 'San Felipe del Progreso', 'Temoaya');
UPDATE tb_municipio SET F_JurMunIS = 'R07' WHERE F_ClaEdo = '15' AND F_DesMucipio IN (
  'Atizapán', 'Capulhuac', 'Lerma', 'Ocoyoacac', 'Texcalyacac', 'Tianguistenco', 'Xalatlaco');
UPDATE tb_municipio SET F_JurMunIS = 'R08' WHERE F_ClaEdo = '15' AND F_DesMucipio IN (
  'Chapultepec', 'Metepec', 'Mexicaltzingo', 'San Mateo Atenco');
UPDATE tb_municipio SET F_JurMunIS = 'R09' WHERE F_ClaEdo = '15' AND F_DesMucipio IN (
  'Huixquilucan', 'Isidro Fabela', 'Jilotzingo', 'Naucalpan de Juárez', 'Xonacatlán');
UPDATE tb_municipio SET F_JurMunIS = 'R10' WHERE F_ClaEdo = '15' AND F_DesMucipio IN (
  'Nezahualcóyotl');
UPDATE tb_municipio SET F_JurMunIS = 'R11' WHERE F_ClaEdo = '15' AND F_DesMucipio IN (
  'Acolman', 'Axapusco', 'Chiautla', 'Nopaltepec', 'Otumba', 'Papalotla', 'San Martín de las Pirámides', 'Temascalapa', 'Teotihuacán', 'Tepetlaoxtoc');
UPDATE tb_municipio SET F_JurMunIS = 'R12' WHERE F_ClaEdo = '15' AND F_DesMucipio IN (
  'Almoloya de Alquisiras', 'Amatepec', 'Coatepec Harinas', 'Ixtapan de la Sal', 'Luvianos', 'Sultepec', 'Tejupilco', 'Tlatlaya', 'Tonatico', 'Villa Guerrero', 'Zacualpan');
UPDATE tb_municipio SET F_JurMunIS = 'R13' WHERE F_ClaEdo = '15' AND F_DesMucipio IN (
  'Almoloya del Río', 'Calimaya', 'Joquicingo', 'Malinalco', 'Ocuilan', 'Rayón', 'San Antonio la Isla', 'Tenancingo', 'Tenango del Valle', 'Zumpahuacán');
UPDATE tb_municipio SET F_JurMunIS = 'R14' WHERE F_ClaEdo = '15' AND F_DesMucipio IN (
  'Coyotepec', 'Tepotzotlán', 'Tonanitla', 'Teoloyucan', 'Jaltenco', 'Melchor Ocampo', 'Nextlalpan');
UPDATE tb_municipio SET F_JurMunIS = 'R15' WHERE F_ClaEdo = '15' AND F_DesMucipio IN (
  'Atenco', 'Chiconcuac', 'Texcoco', 'Tezoyuca');
UPDATE tb_municipio SET F_JurMunIS = 'R16' WHERE F_ClaEdo = '15' AND F_DesMucipio IN (
  'Tlalnepantla de Baz');
UPDATE tb_municipio SET F_JurMunIS = 'R17' WHERE F_ClaEdo = '15' AND F_DesMucipio IN (
  'Toluca', 'Zinacantepec');
UPDATE tb_municipio SET F_JurMunIS = 'R18' WHERE F_ClaEdo = '15' AND F_DesMucipio IN (
  'Coacalco de Berriozábal', 'Cuautitlán', 'Tultepec', 'Tultitlán');
UPDATE tb_municipio SET F_JurMunIS = 'R19' WHERE F_ClaEdo = '15' AND F_DesMucipio IN (
  'Amanalco', 'Donato Guerra', 'Ixtapan del Oro', 'Otzoloapan', 'San Simón de Guerrero', 'Santo Tomás', 'Temascaltepec', 'Texcaltitlán', 'Valle de Bravo', 'Villa de Allende', 'Villa Victoria', 'Zacazonapan');
UPDATE tb_municipio SET F_JurMunIS = 'R20' WHERE F_ClaEdo = '15' AND F_DesMucipio IN (
  'Apaxco', 'Hueypoxtla', 'Huehuetoca', 'Tequixquiac', 'Zumpango');

DELIMITER $$
BEGIN NOT ATOMIC
  DECLARE ligados INT DEFAULT 0;
  SELECT COUNT(*) INTO ligados FROM tb_municipio WHERE F_ClaEdo = '15' AND F_JurMunIS LIKE 'R__';
  IF ligados <> 125 THEN
    ROLLBACK;
    SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'No quedaron los 125 municipios del Estado de México con su región: no se guardó nada';
  END IF;
  COMMIT;
  SELECT 'Regiones del Estado de México dadas de alta en tb_juriis y ligadas a sus municipios' AS resultado,
         (SELECT COUNT(*) FROM tb_juriis WHERE F_ClaJurIS LIKE 'R__') AS regiones, ligados AS municipios;
END $$
DELIMITER ;

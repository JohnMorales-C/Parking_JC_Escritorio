-- Parqueadero JC: definición reproducible de las 54 rutinas compartidas por Java y PHP.
-- 2026-10-06. No modifica tablas ni registros al instalar.
-- Entrada y salida son operaciones transaccionales; no envolver sus CALL en otra transacción.
USE parqueadero_jc;
DELIMITER $$
DROP PROCEDURE IF EXISTS sp_listar_clientes $$
CREATE PROCEDURE sp_listar_clientes()
BEGIN
    SELECT * FROM cliente ORDER BY nombre, id_cliente;
END $$
DROP PROCEDURE IF EXISTS sp_insertar_cliente $$
CREATE PROCEDURE sp_insertar_cliente(IN p_nombre VARCHAR(80), IN p_documento VARCHAR(20), IN p_telefono VARCHAR(20), IN p_correo VARCHAR(80))
BEGIN
    IF CHAR_LENGTH(TRIM(COALESCE(p_nombre,'')))=0 OR CHAR_LENGTH(TRIM(COALESCE(p_documento,'')))=0 THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='Nombre y documento son obligatorios';
    END IF;
    INSERT INTO cliente(nombre,documento,telefono,correo) VALUES(TRIM(p_nombre),TRIM(p_documento),TRIM(p_telefono),TRIM(p_correo));
END $$
DROP PROCEDURE IF EXISTS sp_actualizar_cliente $$
CREATE PROCEDURE sp_actualizar_cliente(IN p_id INT, IN p_nombre VARCHAR(80), IN p_documento VARCHAR(20), IN p_telefono VARCHAR(20), IN p_correo VARCHAR(80))
BEGIN
    IF NOT EXISTS(SELECT 1 FROM cliente WHERE id_cliente=p_id) THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='El cliente ya no existe';
    END IF;
    IF CHAR_LENGTH(TRIM(COALESCE(p_nombre,'')))=0 OR CHAR_LENGTH(TRIM(COALESCE(p_documento,'')))=0 THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='Nombre y documento son obligatorios';
    END IF;
    UPDATE cliente SET nombre=TRIM(p_nombre),documento=TRIM(p_documento),telefono=TRIM(p_telefono),correo=TRIM(p_correo) WHERE id_cliente=p_id;
END $$
DROP PROCEDURE IF EXISTS sp_eliminar_cliente $$
CREATE PROCEDURE sp_eliminar_cliente(IN p_id INT)
BEGIN
    DELETE FROM cliente WHERE id_cliente=p_id;
    IF ROW_COUNT()=0 THEN SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='El cliente ya no existe'; END IF;
END $$
DROP PROCEDURE IF EXISTS sp_listar_vehiculos $$
CREATE PROCEDURE sp_listar_vehiculos()
BEGIN
    SELECT v.id_vehiculo,v.placa,v.id_cliente,v.id_tipo,v.id_marca,v.id_color,v.id_estado,
           c.nombre AS cliente,t.nombre AS tipo,m.nombre AS marca,co.nombre AS color,e.nombre AS estado
    FROM vehiculo v
    LEFT JOIN cliente c ON c.id_cliente=v.id_cliente
    LEFT JOIN tipo_vehiculo t ON t.id_tipo=v.id_tipo
    LEFT JOIN marca m ON m.id_marca=v.id_marca
    LEFT JOIN color co ON co.id_color=v.id_color
    LEFT JOIN estado_vehiculo e ON e.id_estado=v.id_estado
    ORDER BY v.placa;
END $$
DROP PROCEDURE IF EXISTS sp_insertar_vehiculo $$
CREATE PROCEDURE `sp_insertar_vehiculo`(IN p_placa VARCHAR(10),IN p_id_cliente INT,IN p_id_tipo INT,IN p_id_marca INT,IN p_id_color INT,IN p_id_estado INT)
BEGIN
 DECLARE v_estado INT DEFAULT NULL;
 SELECT id_estado INTO v_estado FROM estado_vehiculo WHERE LOWER(TRIM(nombre))='activo' LIMIT 1;
 IF v_estado IS NULL THEN SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='Falta el estado Activo en el catalogo'; END IF;
IF CHAR_LENGTH(TRIM(COALESCE(p_placa,'')))=0 THEN SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='La placa es obligatoria'; END IF;
    IF p_id_cliente IS NULL OR p_id_tipo IS NULL OR p_id_marca IS NULL OR p_id_color IS NULL OR v_estado IS NULL THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='Selecciona todos los datos del vehiculo';
    END IF;
    INSERT INTO vehiculo(placa,id_cliente,id_tipo,id_marca,id_color,id_estado)
    VALUES(UPPER(TRIM(p_placa)),p_id_cliente,p_id_tipo,p_id_marca,p_id_color,v_estado);
END $$
DROP PROCEDURE IF EXISTS sp_registrar_ingreso $$
CREATE PROCEDURE sp_registrar_ingreso(IN p_id_vehiculo INT,IN p_id_espacio INT,IN p_id_usuario INT,IN p_fecha DATETIME)
BEGIN
    DECLARE v_vehiculo INT DEFAULT NULL;
    DECLARE v_estado VARCHAR(20) DEFAULT NULL;
    DECLARE v_id_tipo INT DEFAULT NULL;
    DECLARE v_tipo_vehiculo VARCHAR(50) DEFAULT NULL;
    DECLARE v_tipo_espacio VARCHAR(50) DEFAULT NULL;
    DECLARE EXIT HANDLER FOR SQLEXCEPTION BEGIN ROLLBACK; RESIGNAL; END;
    START TRANSACTION;
    SELECT id_vehiculo,id_tipo INTO v_vehiculo,v_id_tipo FROM vehiculo WHERE id_vehiculo=p_id_vehiculo FOR UPDATE;
    IF v_vehiculo IS NULL THEN SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='El vehiculo ya no existe'; END IF;
    SELECT nombre INTO v_tipo_vehiculo FROM tipo_vehiculo WHERE id_tipo=v_id_tipo FOR SHARE;
    SELECT estado,tipo INTO v_estado,v_tipo_espacio FROM espacio WHERE id_espacio=p_id_espacio FOR UPDATE;
    IF v_estado IS NULL OR LOWER(TRIM(v_estado)) NOT IN ('libre','disponible') THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='El espacio ya no esta disponible';
    END IF;
    IF v_tipo_vehiculo IS NULL OR v_tipo_espacio IS NULL OR TRIM(v_tipo_vehiculo)='' OR
       LOWER(TRIM(v_tipo_vehiculo))<>LOWER(TRIM(v_tipo_espacio)) THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='El espacio no corresponde al tipo de vehiculo. Actualiza las opciones';
    END IF;
    IF EXISTS(SELECT 1 FROM ingreso WHERE (id_espacio=p_id_espacio OR id_vehiculo=p_id_vehiculo) AND fecha_salida IS NULL) THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='El vehiculo o el espacio ya tiene un ingreso activo';
    END IF;
    IF p_fecha IS NULL OR p_fecha>NOW() THEN SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='Fecha de entrada invalida'; END IF;
    IF NOT EXISTS(SELECT 1 FROM usuario u JOIN rol r ON r.id_rol=u.id_rol WHERE u.id_usuario=p_id_usuario
        AND r.nombre IN ('Administrador','Operador') AND u.contrasena LIKE 'PBKDF2$600000$%') THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='El responsable no tiene acceso habilitado';
    END IF;
    INSERT INTO ingreso(id_vehiculo,id_espacio,id_usuario,fecha_entrada) VALUES(p_id_vehiculo,p_id_espacio,p_id_usuario,p_fecha);
    UPDATE espacio SET estado='Ocupado' WHERE id_espacio=p_id_espacio;
    COMMIT;
END $$
DROP PROCEDURE IF EXISTS sp_registrar_salida $$
-- El tercer parámetro ahora es la identidad interna de la tarifa; el total se calcula aquí.
CREATE PROCEDURE `sp_registrar_salida`(IN p_id_ingreso INT,IN p_fecha_salida DATETIME,IN p_id_tarifa INT,IN p_id_metodo INT)
BEGIN CALL sp_registrar_salida_cotizada(p_id_ingreso,p_fecha_salida,p_id_tarifa,p_id_metodo,NULL); END $$
DROP PROCEDURE IF EXISTS sp_insertar_tarifa $$
CREATE PROCEDURE `sp_insertar_tarifa`(IN p_codigo VARCHAR(20),IN p_anio INT,IN p_id_tipo INT,IN p_tipo_cobro VARCHAR(10),IN p_horas_base INT,IN p_valor_base DECIMAL(10,2),IN p_valor_adicional DECIMAL(10,2),IN p_estado VARCHAR(20),IN p_descripcion VARCHAR(150))
BEGIN
 DECLARE v_tipo INT DEFAULT NULL;
 DECLARE EXIT HANDLER FOR SQLEXCEPTION BEGIN ROLLBACK; RESIGNAL; END;
 START TRANSACTION;
 -- Toda tarifa nueva se activa; el parametro se conserva por compatibilidad.
 SET p_estado='VIGENTE';
 SET p_horas_base=1,p_valor_adicional=IF(p_tipo_cobro='HORA',0,p_valor_adicional);
 IF CHAR_LENGTH(TRIM(COALESCE(p_codigo,'')))=0 OR p_anio IS NULL OR p_anio<2020 OR p_anio>2050
  OR p_horas_base IS NULL OR p_horas_base<1 OR p_horas_base>24
  OR p_valor_base IS NULL OR p_valor_base<0 OR p_valor_adicional IS NULL OR p_valor_adicional<0
  OR p_tipo_cobro IS NULL OR p_tipo_cobro NOT IN ('HORA','DIA','MES') OR p_estado IS NULL OR p_estado NOT IN ('VIGENTE','CADUCADA') THEN
  SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='Revisa los valores de la tarifa';
 END IF;
 SELECT id_tipo INTO v_tipo FROM tipo_vehiculo WHERE id_tipo=p_id_tipo FOR UPDATE;
 IF v_tipo IS NULL THEN SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='Selecciona un tipo de vehiculo existente'; END IF;
 IF p_estado='VIGENTE' THEN
  UPDATE tarifa SET estado='CADUCADA' WHERE id_tipo=p_id_tipo AND tipo_cobro=p_tipo_cobro AND estado='VIGENTE';
 END IF;
 INSERT INTO tarifa(codigo_tarifa,anio,id_tipo,tipo_cobro,horas_base,valor_base,valor_hora_adicional,estado,descripcion)
 VALUES(p_codigo,p_anio,p_id_tipo,p_tipo_cobro,p_horas_base,p_valor_base,p_valor_adicional,p_estado,p_descripcion);
 COMMIT;
END $$
DELIMITER ;

-- 2026-10-12: acceso de todos los módulos mediante procedimientos almacenados.
DELIMITER $$
DROP PROCEDURE IF EXISTS sp_listar_espacios $$
CREATE PROCEDURE sp_listar_espacios()
BEGIN
    SELECT e.*, EXISTS(SELECT 1 FROM ingreso i WHERE i.id_espacio=e.id_espacio AND i.fecha_salida IS NULL) AS ocupado
    FROM espacio e ORDER BY numero;
END $$

DROP PROCEDURE IF EXISTS sp_insertar_espacio $$
CREATE PROCEDURE sp_insertar_espacio(IN p_numero INT, IN p_tipo VARCHAR(50))
BEGIN
    IF p_numero IS NULL OR p_numero<1 THEN SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='El numero del espacio debe ser mayor que cero'; END IF;
    IF p_tipo IS NULL OR NOT EXISTS(SELECT 1 FROM tipo_vehiculo WHERE nombre=p_tipo) THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='Selecciona un tipo de vehiculo existente';
    END IF;
    INSERT INTO espacio(numero,tipo,estado) VALUES(p_numero,p_tipo,'Libre');
END $$

DROP PROCEDURE IF EXISTS sp_actualizar_espacio $$
CREATE PROCEDURE sp_actualizar_espacio(IN p_id INT, IN p_numero INT, IN p_tipo VARCHAR(50))
BEGIN
    DECLARE v_id INT DEFAULT NULL;
    DECLARE v_estado VARCHAR(20);
    DECLARE EXIT HANDLER FOR SQLEXCEPTION BEGIN ROLLBACK; RESIGNAL; END;
    START TRANSACTION;
    SELECT id_espacio,LOWER(TRIM(COALESCE(estado,''))) INTO v_id,v_estado FROM espacio WHERE id_espacio=p_id FOR UPDATE;
    IF v_id IS NULL THEN SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='El espacio ya no existe. Actualiza el listado'; END IF;
    IF v_estado='ocupado' OR EXISTS(SELECT 1 FROM ingreso WHERE id_espacio=p_id AND fecha_salida IS NULL) THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='El espacio esta ocupado. Registra primero la salida del vehiculo';
    END IF;
    IF v_estado NOT IN ('libre','disponible','mantenimiento') THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='Estado del espacio no reconocido';
    END IF;
    IF v_estado='mantenimiento' THEN SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='Habilita el espacio antes de cambiar su numero o tipo'; END IF;
    IF p_numero IS NULL OR p_numero<1 THEN SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='El numero del espacio debe ser mayor que cero'; END IF;
    IF p_tipo IS NULL OR NOT EXISTS(SELECT 1 FROM tipo_vehiculo WHERE nombre=p_tipo) THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='Selecciona un tipo de vehiculo existente';
    END IF;
    UPDATE espacio SET numero=p_numero,tipo=p_tipo WHERE id_espacio=p_id;
    COMMIT;
END $$

DROP PROCEDURE IF EXISTS sp_cambiar_estado_espacio $$
CREATE PROCEDURE sp_cambiar_estado_espacio(IN p_id INT, IN p_estado VARCHAR(20))
BEGIN
    DECLARE v_id INT DEFAULT NULL;
    DECLARE v_estado VARCHAR(20);
    DECLARE EXIT HANDLER FOR SQLEXCEPTION BEGIN ROLLBACK; RESIGNAL; END;
    START TRANSACTION;
    SELECT id_espacio,LOWER(TRIM(COALESCE(estado,''))) INTO v_id,v_estado FROM espacio WHERE id_espacio=p_id FOR UPDATE;
    IF v_id IS NULL THEN SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='El espacio ya no existe. Actualiza el listado'; END IF;
    IF v_estado='ocupado' OR EXISTS(SELECT 1 FROM ingreso WHERE id_espacio=p_id AND fecha_salida IS NULL) THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='El espacio esta ocupado. Registra primero la salida del vehiculo';
    END IF;
    IF v_estado NOT IN ('libre','disponible','mantenimiento') THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='Estado del espacio no reconocido';
    END IF;
    IF p_estado IS NULL OR p_estado NOT IN ('Libre','Mantenimiento') THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='Solo se permite habilitar o poner en mantenimiento';
    END IF;
    UPDATE espacio SET estado=IF(p_estado='Libre','Libre','Mantenimiento') WHERE id_espacio=p_id;
    COMMIT;
END $$

DROP PROCEDURE IF EXISTS sp_eliminar_espacio $$
CREATE PROCEDURE sp_eliminar_espacio(IN p_id INT)
BEGIN
    DECLARE v_id INT DEFAULT NULL;
    DECLARE v_estado VARCHAR(20);
    DECLARE EXIT HANDLER FOR SQLEXCEPTION BEGIN ROLLBACK; RESIGNAL; END;
    START TRANSACTION;
    SELECT id_espacio,LOWER(TRIM(COALESCE(estado,''))) INTO v_id,v_estado FROM espacio WHERE id_espacio=p_id FOR UPDATE;
    IF v_id IS NULL THEN SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='El espacio ya no existe. Actualiza el listado'; END IF;
    IF v_estado='ocupado' OR EXISTS(SELECT 1 FROM ingreso WHERE id_espacio=p_id AND fecha_salida IS NULL) THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='El espacio esta ocupado. Registra primero la salida del vehiculo';
    END IF;
    IF v_estado NOT IN ('libre','disponible','mantenimiento') THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='Estado del espacio no reconocido';
    END IF;
    IF EXISTS(SELECT 1 FROM ingreso WHERE id_espacio=p_id) THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='El espacio tiene movimientos asociados. Puedes ponerlo en mantenimiento, pero no eliminarlo';
    END IF;
    DELETE FROM espacio WHERE id_espacio=p_id;
    COMMIT;
END $$

DROP PROCEDURE IF EXISTS sp_actualizar_vehiculo $$
CREATE PROCEDURE sp_actualizar_vehiculo(IN p_placa VARCHAR(10),IN p_id_cliente INT,IN p_id_tipo INT,IN p_id_marca INT,IN p_id_color INT,IN p_id_estado INT,IN p_id INT)
BEGIN
    DECLARE v_id INT DEFAULT NULL;
    DECLARE EXIT HANDLER FOR SQLEXCEPTION BEGIN ROLLBACK; RESIGNAL; END;
    START TRANSACTION;
    SELECT id_vehiculo INTO v_id FROM vehiculo WHERE id_vehiculo=p_id FOR UPDATE;
    IF v_id IS NULL THEN SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='El vehiculo ya no existe'; END IF;
    IF CHAR_LENGTH(TRIM(COALESCE(p_placa,'')))=0 THEN SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='La placa es obligatoria'; END IF;
    IF p_id_cliente IS NULL OR p_id_tipo IS NULL OR p_id_marca IS NULL OR p_id_color IS NULL OR p_id_estado IS NULL THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='Selecciona todos los datos del vehiculo';
    END IF;
    UPDATE vehiculo SET placa=UPPER(TRIM(p_placa)),id_cliente=p_id_cliente,id_tipo=p_id_tipo,id_marca=p_id_marca,id_color=p_id_color,id_estado=p_id_estado WHERE id_vehiculo=p_id;
    COMMIT;
END $$

DROP PROCEDURE IF EXISTS sp_eliminar_vehiculo $$
CREATE PROCEDURE sp_eliminar_vehiculo(IN p_id INT)
BEGIN
    DELETE FROM vehiculo WHERE id_vehiculo=p_id;
    IF ROW_COUNT()=0 THEN SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='El vehiculo ya no existe'; END IF;
END $$

DROP PROCEDURE IF EXISTS sp_listar_ingresos $$
CREATE PROCEDURE `sp_listar_ingresos`()
BEGIN SELECT i.*,COALESCE(c.metodo_pago,m.nombre) AS metodo_pago,c.regla_calculo AS historico_regla,c.codigo_tarifa AS historico_codigo,c.anio_tarifa AS historico_anio,c.tipo_cobro AS historico_tipo,c.horas_base AS historico_horas_base,c.valor_base AS historico_valor_base,c.valor_hora_adicional AS historico_adicional,c.minutos AS historico_minutos,c.usuario_salida AS historico_usuario,c.placa AS historico_placa,c.tipo_vehiculo AS historico_vehiculo FROM ingreso i LEFT JOIN metodo_pago m ON m.id_metodo=i.id_metodo LEFT JOIN cobro c ON c.id_ingreso=i.id_ingreso ORDER BY i.fecha_entrada DESC,i.id_ingreso DESC; END $$

DROP PROCEDURE IF EXISTS sp_obtener_ingreso $$
CREATE PROCEDURE `sp_obtener_ingreso`(IN p_id INT)
BEGIN SELECT i.*,COALESCE(c.metodo_pago,m.nombre) AS metodo_pago,c.regla_calculo AS historico_regla,c.codigo_tarifa AS historico_codigo,c.anio_tarifa AS historico_anio,c.tipo_cobro AS historico_tipo,c.horas_base AS historico_horas_base,c.valor_base AS historico_valor_base,c.valor_hora_adicional AS historico_adicional,c.minutos AS historico_minutos,c.usuario_salida AS historico_usuario,c.placa AS historico_placa,c.tipo_vehiculo AS historico_vehiculo FROM ingreso i LEFT JOIN metodo_pago m ON m.id_metodo=i.id_metodo LEFT JOIN cobro c ON c.id_ingreso=i.id_ingreso WHERE i.id_ingreso=p_id; END $$

DROP PROCEDURE IF EXISTS sp_obtener_ingreso_activo $$
CREATE PROCEDURE `sp_obtener_ingreso_activo`(IN p_id_vehiculo INT)
BEGIN SELECT i.*,COALESCE(c.metodo_pago,m.nombre) AS metodo_pago,c.regla_calculo AS historico_regla,c.codigo_tarifa AS historico_codigo,c.anio_tarifa AS historico_anio,c.tipo_cobro AS historico_tipo,c.horas_base AS historico_horas_base,c.valor_base AS historico_valor_base,c.valor_hora_adicional AS historico_adicional,c.minutos AS historico_minutos,c.usuario_salida AS historico_usuario,c.placa AS historico_placa,c.tipo_vehiculo AS historico_vehiculo FROM ingreso i LEFT JOIN metodo_pago m ON m.id_metodo=i.id_metodo LEFT JOIN cobro c ON c.id_ingreso=i.id_ingreso WHERE i.id_vehiculo=p_id_vehiculo AND i.fecha_salida IS NULL ORDER BY i.id_ingreso DESC LIMIT 1; END $$

DROP PROCEDURE IF EXISTS sp_listar_tarifas_salida $$
CREATE PROCEDURE `sp_listar_tarifas_salida`(IN p_id_ingreso INT)
BEGIN
 SELECT t.* FROM tarifa t JOIN vehiculo v ON v.id_tipo=t.id_tipo JOIN ingreso i ON i.id_vehiculo=v.id_vehiculo
 WHERE i.id_ingreso=p_id_ingreso AND i.fecha_salida IS NULL AND t.estado='VIGENTE' ORDER BY FIELD(t.tipo_cobro,'HORA','DIA','MES');
END $$

DROP PROCEDURE IF EXISTS sp_listar_tarifas $$
CREATE PROCEDURE `sp_listar_tarifas`()
BEGIN SELECT t.*,EXISTS(SELECT 1 FROM ingreso i WHERE i.id_tarifa=t.id_tarifa) AS utilizada FROM tarifa t ORDER BY t.anio DESC,t.codigo_tarifa; END $$

DROP PROCEDURE IF EXISTS sp_obtener_tarifa_vigente $$
CREATE PROCEDURE `sp_obtener_tarifa_vigente`(IN p_id_tipo INT,IN p_tipo_cobro VARCHAR(10))
BEGIN SELECT * FROM tarifa WHERE id_tipo=p_id_tipo AND tipo_cobro=p_tipo_cobro AND estado='VIGENTE'; END $$

DROP PROCEDURE IF EXISTS sp_existe_codigo_tarifa $$
CREATE PROCEDURE sp_existe_codigo_tarifa(IN p_codigo VARCHAR(20))
BEGIN
    SELECT 1 FROM tarifa WHERE codigo_tarifa=p_codigo;
END $$

DROP PROCEDURE IF EXISTS sp_listar_placas_ingreso $$
CREATE PROCEDURE sp_listar_placas_ingreso()
BEGIN
    SELECT id_vehiculo,placa FROM vehiculo ORDER BY placa;
END $$

DROP PROCEDURE IF EXISTS sp_listar_espacios_disponibles $$
CREATE PROCEDURE sp_listar_espacios_disponibles()
BEGIN
    SELECT e.id_espacio,CONCAT('Espacio ',e.numero) AS etiqueta FROM espacio e
    WHERE LOWER(TRIM(e.estado)) IN ('libre','disponible')
    AND NOT EXISTS(SELECT 1 FROM ingreso i WHERE i.id_espacio=e.id_espacio AND i.fecha_salida IS NULL)
    ORDER BY e.numero;
END $$

DROP PROCEDURE IF EXISTS sp_listar_responsables $$
-- 2026-10-18: espacios disponibles compatibles con la placa seleccionada.
DROP PROCEDURE IF EXISTS sp_listar_espacios_vehiculo $$
CREATE PROCEDURE sp_listar_espacios_vehiculo(IN p_id_vehiculo INT)
BEGIN
    SELECT e.id_espacio,CONCAT('Espacio ',e.numero,' — ',TRIM(t.nombre)) AS etiqueta
    FROM vehiculo v JOIN tipo_vehiculo t ON t.id_tipo=v.id_tipo
    JOIN espacio e ON LOWER(TRIM(e.tipo))=LOWER(TRIM(t.nombre))
    WHERE v.id_vehiculo=p_id_vehiculo AND TRIM(t.nombre)<>''
    AND LOWER(TRIM(e.estado)) IN ('libre','disponible')
    AND NOT EXISTS(SELECT 1 FROM ingreso i WHERE i.id_espacio=e.id_espacio AND i.fecha_salida IS NULL)
    ORDER BY e.numero;
END $$

CREATE PROCEDURE sp_listar_responsables()
BEGIN
    SELECT u.id_usuario,CASE WHEN (SELECT COUNT(*) FROM usuario otro WHERE otro.nombre=u.nombre)>1
        THEN CONCAT(u.nombre,' (',u.usuario,')') ELSE u.nombre END AS etiqueta
    FROM usuario u ORDER BY u.nombre,u.usuario;
END $$

DROP PROCEDURE IF EXISTS sp_listar_tipos_vehiculo $$
CREATE PROCEDURE sp_listar_tipos_vehiculo()
BEGIN
    SELECT * FROM tipo_vehiculo ORDER BY nombre;
END $$

DROP PROCEDURE IF EXISTS sp_listar_marcas $$
CREATE PROCEDURE sp_listar_marcas()
BEGIN
    SELECT * FROM marca ORDER BY nombre;
END $$

DROP PROCEDURE IF EXISTS sp_listar_colores $$
CREATE PROCEDURE sp_listar_colores()
BEGIN
    SELECT * FROM color ORDER BY nombre;
END $$

DROP PROCEDURE IF EXISTS sp_listar_estados_vehiculo $$
CREATE PROCEDURE sp_listar_estados_vehiculo()
BEGIN
    SELECT * FROM estado_vehiculo ORDER BY nombre;
END $$

DELIMITER ;


-- 2026-10-18: acceso, usuarios y roles. No cambia tablas ni datos al instalar.
DELIMITER $$
DROP PROCEDURE IF EXISTS sp_estado_acceso $$
CREATE PROCEDURE sp_estado_acceso()
BEGIN
    SELECT NOT EXISTS(SELECT 1 FROM usuario u JOIN rol r ON r.id_rol=u.id_rol
        WHERE r.nombre='Administrador' AND u.contrasena LIKE 'PBKDF2$600000$%') AS requiere_configuracion;
END $$

DROP PROCEDURE IF EXISTS sp_login_usuario $$
CREATE PROCEDURE sp_login_usuario(IN p_usuario VARCHAR(50))
BEGIN
    SELECT u.id_usuario,u.nombre,u.usuario,u.id_rol,COALESCE(r.nombre,'Sin acceso') AS rol,
        u.contrasena LIKE 'PBKDF2$600000$%' AS clave_configurada,u.contrasena
    FROM usuario u LEFT JOIN rol r ON r.id_rol=u.id_rol WHERE u.usuario=p_usuario;
END $$

DROP PROCEDURE IF EXISTS sp_exigir_administrador $$
CREATE PROCEDURE sp_exigir_administrador(IN p_actor INT)
BEGIN
    IF NOT EXISTS(SELECT 1 FROM usuario u JOIN rol r ON r.id_rol=u.id_rol
        WHERE u.id_usuario=p_actor AND r.nombre='Administrador' AND u.contrasena LIKE 'PBKDF2$600000$%') THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='Esta accion requiere el rol Administrador';
    END IF;
END $$

DROP PROCEDURE IF EXISTS sp_configurar_administrador $$
CREATE PROCEDURE sp_configurar_administrador(IN p_nombre VARCHAR(80),IN p_usuario VARCHAR(50),IN p_hash VARCHAR(255))
BEGIN
    DECLARE v_lock INT DEFAULT 0;
    DECLARE v_rol INT;
    DECLARE EXIT HANDLER FOR SQLEXCEPTION
    BEGIN
        ROLLBACK;
        IF v_lock=1 THEN DO RELEASE_LOCK(CONCAT(DATABASE(),'.acceso')); END IF;
        RESIGNAL;
    END;
    SELECT GET_LOCK(CONCAT(DATABASE(),'.acceso'),10) INTO v_lock;
    IF COALESCE(v_lock,0)<>1 THEN SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='Configuracion en curso. Intenta nuevamente'; END IF;
    START TRANSACTION;
    IF EXISTS(SELECT 1 FROM usuario u JOIN rol r ON r.id_rol=u.id_rol
        WHERE r.nombre='Administrador' AND u.contrasena LIKE 'PBKDF2$600000$%') THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='El administrador inicial ya esta configurado. Inicia sesion';
    END IF;
    IF CHAR_LENGTH(TRIM(COALESCE(p_nombre,'')))=0 OR CHAR_LENGTH(TRIM(COALESCE(p_usuario,'')))=0
       OR p_hash IS NULL OR NOT REGEXP_LIKE(p_hash,'^PBKDF2[$]600000[$][A-Za-z0-9+/]{22}==[$][A-Za-z0-9+/]{43}=$','c') THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='Revisa nombre, usuario y clave protegida';
    END IF;
    INSERT INTO rol(nombre,descripcion) SELECT 'Administrador','Acceso completo y gestion de usuarios'
        WHERE NOT EXISTS(SELECT 1 FROM rol WHERE nombre='Administrador');
    INSERT INTO rol(nombre,descripcion) SELECT 'Operador','Clientes, vehiculos, entradas y salidas'
        WHERE NOT EXISTS(SELECT 1 FROM rol WHERE nombre='Operador');
    SELECT id_rol INTO v_rol FROM rol WHERE nombre='Administrador';
    INSERT INTO usuario(nombre,usuario,contrasena,id_rol) VALUES(TRIM(p_nombre),TRIM(p_usuario),p_hash,v_rol);
    COMMIT;
    DO RELEASE_LOCK(CONCAT(DATABASE(),'.acceso'));
END $$

DROP PROCEDURE IF EXISTS sp_listar_usuarios $$
CREATE PROCEDURE sp_listar_usuarios(IN p_actor INT)
BEGIN
    CALL sp_exigir_administrador(p_actor);
    SELECT u.id_usuario,u.nombre,u.usuario,u.id_rol,COALESCE(r.nombre,'Sin acceso') AS rol,
        u.contrasena LIKE 'PBKDF2$600000$%' AS clave_configurada
    FROM usuario u LEFT JOIN rol r ON r.id_rol=u.id_rol ORDER BY u.nombre,u.usuario;
END $$

DROP PROCEDURE IF EXISTS sp_listar_roles_acceso $$
CREATE PROCEDURE sp_listar_roles_acceso(IN p_actor INT)
BEGIN
    CALL sp_exigir_administrador(p_actor);
    SELECT id_rol,nombre FROM rol WHERE nombre IN ('Administrador','Operador') ORDER BY nombre;
END $$

DROP PROCEDURE IF EXISTS sp_guardar_usuario $$
CREATE PROCEDURE sp_guardar_usuario(IN p_actor INT,IN p_id INT,IN p_nombre VARCHAR(80),IN p_usuario VARCHAR(50),IN p_rol INT,IN p_hash VARCHAR(255))
BEGIN
    DECLARE v_rol_admin INT DEFAULT NULL;
    DECLARE v_id INT DEFAULT NULL;
    DECLARE v_rol_anterior INT;
    DECLARE v_hash VARCHAR(255);
    DECLARE EXIT HANDLER FOR SQLEXCEPTION BEGIN ROLLBACK; RESIGNAL; END;
    START TRANSACTION;
    -- Serializa cambios de cuentas para proteger al ultimo administrador.
    SELECT id_rol INTO v_rol_admin FROM rol WHERE nombre='Administrador' FOR UPDATE;
    CALL sp_exigir_administrador(p_actor);
    IF p_id IS NULL OR p_id<0 OR CHAR_LENGTH(TRIM(COALESCE(p_nombre,'')))=0
       OR CHAR_LENGTH(TRIM(COALESCE(p_usuario,'')))=0 OR p_rol IS NULL OR p_rol<0 THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='Revisa los datos del usuario';
    END IF;
    IF p_rol<>0 AND NOT EXISTS(SELECT 1 FROM rol WHERE id_rol=p_rol AND nombre IN ('Administrador','Operador')) THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='Selecciona un rol de acceso valido';
    END IF;
    IF p_hash IS NOT NULL AND NOT REGEXP_LIKE(p_hash,'^PBKDF2[$]600000[$][A-Za-z0-9+/]{22}==[$][A-Za-z0-9+/]{43}=$','c') THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='La clave debe estar protegida con el formato de la aplicacion';
    END IF;
    IF p_id=0 THEN
        IF p_hash IS NULL THEN SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='La cuenta nueva necesita una clave'; END IF;
        INSERT INTO usuario(nombre,usuario,contrasena,id_rol) VALUES(TRIM(p_nombre),TRIM(p_usuario),p_hash,NULLIF(p_rol,0));
    ELSE
        SELECT id_usuario,id_rol,contrasena INTO v_id,v_rol_anterior,v_hash FROM usuario WHERE id_usuario=p_id FOR UPDATE;
        IF v_id IS NULL THEN SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='El usuario ya no existe'; END IF;
        IF p_rol<>0 AND COALESCE(p_hash,v_hash) NOT LIKE 'PBKDF2$600000$%' THEN
            SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='Configura una nueva clave para habilitar esta cuenta';
        END IF;
        IF v_rol_anterior=v_rol_admin AND v_hash LIKE 'PBKDF2$600000$%' AND p_rol<>v_rol_admin
           AND NOT EXISTS(SELECT 1 FROM usuario WHERE id_usuario<>p_id AND id_rol=v_rol_admin AND contrasena LIKE 'PBKDF2$600000$%') THEN
            SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='Debe permanecer al menos un administrador con acceso';
        END IF;
        UPDATE usuario SET nombre=TRIM(p_nombre),usuario=TRIM(p_usuario),id_rol=NULLIF(p_rol,0),
            contrasena=COALESCE(p_hash,contrasena) WHERE id_usuario=p_id;
    END IF;
    COMMIT;
END $$

DROP PROCEDURE IF EXISTS sp_cambiar_clave $$
CREATE PROCEDURE sp_cambiar_clave(IN p_id INT,IN p_anterior VARCHAR(255),IN p_nueva VARCHAR(255))
BEGIN
    IF p_nueva IS NULL OR NOT REGEXP_LIKE(p_nueva,'^PBKDF2[$]600000[$][A-Za-z0-9+/]{22}==[$][A-Za-z0-9+/]{43}=$','c') THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='Formato de clave no valido';
    END IF;
    UPDATE usuario u JOIN rol r ON r.id_rol=u.id_rol SET u.contrasena=p_nueva
    WHERE u.id_usuario=p_id AND BINARY u.contrasena=BINARY p_anterior AND r.nombre IN ('Administrador','Operador');
    IF ROW_COUNT()<>1 THEN SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='La cuenta cambio. Vuelve a iniciar sesion'; END IF;
END $$
DELIMITER ;


-- 2026-10-18: catalogo de metodos de pago y su administracion.
DELIMITER $$
DROP PROCEDURE IF EXISTS sp_listar_metodos_activos $$
CREATE PROCEDURE sp_listar_metodos_activos()
BEGIN
    SELECT id_metodo,nombre,descripcion,activo FROM metodo_pago WHERE activo=1 ORDER BY nombre;
END $$
DROP PROCEDURE IF EXISTS sp_listar_metodos_pago $$
CREATE PROCEDURE sp_listar_metodos_pago(IN p_actor INT)
BEGIN
    CALL sp_exigir_administrador(p_actor);
    SELECT id_metodo,nombre,descripcion,activo FROM metodo_pago ORDER BY nombre;
END $$
DROP PROCEDURE IF EXISTS sp_guardar_metodo_pago $$
CREATE PROCEDURE sp_guardar_metodo_pago(IN p_actor INT,IN p_id INT,IN p_nombre VARCHAR(50),IN p_descripcion VARCHAR(150),IN p_activo TINYINT)
BEGIN
    DECLARE v_id INT DEFAULT NULL;
    DECLARE EXIT HANDLER FOR SQLEXCEPTION BEGIN ROLLBACK; RESIGNAL; END;
    START TRANSACTION;
    CALL sp_exigir_administrador(p_actor);
    IF p_id IS NULL OR p_id<0 OR CHAR_LENGTH(TRIM(COALESCE(p_nombre,'')))=0 OR p_activo IS NULL OR p_activo NOT IN (0,1) THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='Revisa nombre y estado del metodo de pago';
    END IF;
    IF p_id=0 THEN
        INSERT INTO metodo_pago(nombre,descripcion,activo) VALUES(TRIM(p_nombre),TRIM(p_descripcion),p_activo);
    ELSE
        SELECT id_metodo INTO v_id FROM metodo_pago WHERE id_metodo=p_id FOR UPDATE;
        IF v_id IS NULL THEN SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='El metodo de pago ya no existe'; END IF;
        UPDATE metodo_pago SET nombre=TRIM(p_nombre),descripcion=TRIM(p_descripcion),activo=p_activo WHERE id_metodo=p_id;
    END IF;
    COMMIT;
END $$
DELIMITER ;


-- 2026-10-18: registro y consulta de incidentes sobre las tablas existentes.
DELIMITER $$
DROP PROCEDURE IF EXISTS sp_listar_movimientos_incidente $$
CREATE PROCEDURE sp_listar_movimientos_incidente()
BEGIN
    SELECT i.id_ingreso,CONCAT(v.placa,' · Entrada ',ELT(DAYOFWEEK(i.fecha_entrada),'domingo','lunes','martes','miércoles','jueves','viernes','sábado'),', ',DATE_FORMAT(i.fecha_entrada,'%d/%m/%Y %H:%i:%s'),
        ' · Espacio ',e.numero,' · ',IF(i.fecha_salida IS NULL,'En parqueadero','Salida registrada')) AS etiqueta
    FROM ingreso i JOIN vehiculo v ON v.id_vehiculo=i.id_vehiculo JOIN espacio e ON e.id_espacio=i.id_espacio
    ORDER BY i.fecha_entrada DESC,i.id_ingreso DESC;
END $$
DROP PROCEDURE IF EXISTS sp_listar_incidentes $$
CREATE PROCEDURE sp_listar_incidentes(IN p_id_ingreso INT)
BEGIN
    SELECT n.id_incidente,n.id_ingreso,n.tipo,n.descripcion,n.fecha,v.placa,i.fecha_entrada
    FROM incidente n JOIN ingreso i ON i.id_ingreso=n.id_ingreso JOIN vehiculo v ON v.id_vehiculo=i.id_vehiculo
    WHERE p_id_ingreso IS NULL OR n.id_ingreso=p_id_ingreso
    ORDER BY n.fecha DESC,n.id_incidente DESC;
END $$
DROP PROCEDURE IF EXISTS sp_insertar_incidente $$
CREATE PROCEDURE sp_insertar_incidente(IN p_id_ingreso INT,IN p_tipo VARCHAR(100),IN p_descripcion TEXT)
BEGIN
    IF p_id_ingreso IS NULL OR p_id_ingreso<1 OR CHAR_LENGTH(TRIM(COALESCE(p_tipo,'')))=0
        OR CHAR_LENGTH(TRIM(COALESCE(p_descripcion,'')))=0 OR CHAR_LENGTH(p_descripcion)>5000 THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='Selecciona un movimiento y completa tipo y descripcion (maximo 5000 caracteres)';
    END IF;
    INSERT INTO incidente(id_ingreso,tipo,descripcion,fecha)
    SELECT id_ingreso,TRIM(p_tipo),TRIM(p_descripcion),CURRENT_TIMESTAMP FROM ingreso WHERE id_ingreso=p_id_ingreso;
    IF ROW_COUNT()<>1 THEN SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='El movimiento ya no existe. Actualiza las opciones'; END IF;
END $$
DELIMITER ;

-- Ampliacion compartida Java/PHP del 12 de noviembre de 2026
-- Unificacion Java y PHP: solo agrega los dos procedimientos faltantes.
-- Aplicar una sola vez. No modifica tablas ni registros.
USE parqueadero_jc;
DELIMITER $$
DROP PROCEDURE IF EXISTS sp_actualizar_tarifa $$
CREATE PROCEDURE `sp_actualizar_tarifa`(IN p_id INT,IN p_anio INT,IN p_tipo INT,IN p_cobro VARCHAR(10),IN p_horas INT,IN p_base DECIMAL(10,2),IN p_extra DECIMAL(10,2),IN p_estado VARCHAR(20),IN p_descripcion VARCHAR(150))
BEGIN
 DECLARE v_id INT DEFAULT NULL; DECLARE v_inicial INT DEFAULT NULL; DECLARE v_lock INT DEFAULT NULL;
 DECLARE v_anio INT; DECLARE v_tipo INT; DECLARE v_cobro VARCHAR(10); DECLARE v_horas INT;
 DECLARE v_base DECIMAL(10,2); DECLARE v_extra DECIMAL(10,2); DECLARE v_descripcion VARCHAR(150);
 DECLARE EXIT HANDLER FOR SQLEXCEPTION BEGIN ROLLBACK; RESIGNAL; END;
 START TRANSACTION;
 SET p_horas=1,p_extra=IF(p_cobro='HORA',0,p_extra);
 IF p_anio IS NULL OR p_anio<2020 OR p_anio>2050 OR p_tipo IS NULL OR p_cobro IS NULL OR p_cobro NOT IN ('HORA','DIA','MES') OR p_horas IS NULL OR p_horas<1 OR p_horas>24 OR p_base IS NULL OR p_base<0 OR p_extra IS NULL OR p_extra<0 OR p_estado IS NULL OR p_estado NOT IN ('VIGENTE','CADUCADA') THEN
  SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='Revisa los valores de la tarifa';
 END IF;
 SELECT id_tipo INTO v_inicial FROM tarifa WHERE id_tarifa=p_id;
 IF v_inicial IS NULL THEN SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='La tarifa ya no existe'; END IF;
 SELECT id_tipo INTO v_lock FROM tipo_vehiculo WHERE id_tipo=LEAST(v_inicial,p_tipo) FOR UPDATE;
 SET v_lock=NULL;
 SELECT id_tipo INTO v_lock FROM tipo_vehiculo WHERE id_tipo=GREATEST(v_inicial,p_tipo) FOR UPDATE;
 IF v_lock IS NULL OR NOT EXISTS(SELECT 1 FROM tipo_vehiculo WHERE id_tipo=p_tipo) THEN SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='Selecciona un tipo de vehiculo existente'; END IF;
 SELECT id_tarifa,anio,id_tipo,tipo_cobro,horas_base,valor_base,valor_hora_adicional,descripcion
 INTO v_id,v_anio,v_tipo,v_cobro,v_horas,v_base,v_extra,v_descripcion FROM tarifa WHERE id_tarifa=p_id FOR UPDATE;
 IF v_id IS NULL OR v_tipo<>v_inicial THEN SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='La tarifa cambio. Actualiza el formulario'; END IF;
 IF EXISTS(SELECT 1 FROM ingreso WHERE id_tarifa=p_id) AND
  (NOT(v_anio<=>p_anio) OR NOT(v_tipo<=>p_tipo) OR NOT(v_cobro<=>p_cobro)) THEN
  SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='La tarifa tiene cobros asociados; no se puede cambiar su ano, tipo o modalidad';
 END IF;
 IF EXISTS(SELECT 1 FROM ingreso i LEFT JOIN cobro c ON c.id_ingreso=i.id_ingreso
  WHERE i.id_tarifa=p_id AND i.fecha_salida IS NOT NULL AND c.id_cobro IS NULL)
  AND (NOT(v_horas<=>p_horas) OR NOT(v_base<=>p_base) OR NOT(v_extra<=>p_extra)) THEN
  SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='No se puede cambiar el precio: hay cobros sin historico';
 END IF;
 IF p_estado='VIGENTE' THEN UPDATE tarifa SET estado='CADUCADA' WHERE id_tipo=p_tipo AND tipo_cobro=p_cobro AND estado='VIGENTE' AND id_tarifa<>p_id; END IF;
 UPDATE tarifa SET anio=p_anio,id_tipo=p_tipo,tipo_cobro=p_cobro,horas_base=p_horas,valor_base=p_base,valor_hora_adicional=p_extra,estado=p_estado,descripcion=p_descripcion WHERE id_tarifa=p_id;
 COMMIT;
END $$
DROP PROCEDURE IF EXISTS sp_eliminar_tarifa $$
CREATE PROCEDURE `sp_eliminar_tarifa`(IN p_id INT)
BEGIN
 DECLARE v_id INT DEFAULT NULL;
 DECLARE EXIT HANDLER FOR SQLEXCEPTION BEGIN ROLLBACK; RESIGNAL; END;
 START TRANSACTION;
 SELECT id_tarifa INTO v_id FROM tarifa WHERE id_tarifa=p_id FOR UPDATE;
 IF v_id IS NULL THEN SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='La tarifa ya no existe'; END IF;
 IF EXISTS(SELECT 1 FROM ingreso WHERE id_tarifa=p_id) THEN SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='No se puede eliminar una tarifa con cobros asociados'; END IF;
 DELETE FROM tarifa WHERE id_tarifa=p_id;
 COMMIT;
END
$$
DELIMITER ;


-- Catalogos personalizados al guardar vehiculos, compartido por Java y PHP.
-- No modifica tablas ni sustituye los procedimientos anteriores.
USE parqueadero_jc;
DELIMITER $$
DROP PROCEDURE IF EXISTS sp_guardar_vehiculo_catalogos $$
CREATE PROCEDURE `sp_guardar_vehiculo_catalogos`(
 IN p_id INT, IN p_placa VARCHAR(255), IN p_cliente INT, IN p_tipo INT,
 IN p_marca INT, IN p_color INT, IN p_estado INT,
 IN p_otra_marca VARCHAR(255), IN p_otro_color VARCHAR(255))
BEGIN
 DECLARE v_estado INT DEFAULT NULL;
DECLARE v_id INT DEFAULT NULL;
 DECLARE v_marca INT DEFAULT NULL;
 DECLARE v_color INT DEFAULT NULL;
 DECLARE v_nombre_marca VARCHAR(50) DEFAULT NULL;
 DECLARE v_nombre_color VARCHAR(50) DEFAULT NULL;
 DECLARE v_texto VARCHAR(255);
 DECLARE EXIT HANDLER FOR SQLEXCEPTION BEGIN ROLLBACK; RESIGNAL; END;
 START TRANSACTION;
 IF p_id IS NULL OR p_id<0 OR CHAR_LENGTH(TRIM(COALESCE(p_placa,''))) NOT BETWEEN 1 AND 10 THEN
  SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='Revisa la placa y el vehiculo';
 END IF;
 SET v_estado=p_estado;
 IF p_id=0 THEN
 SELECT id_estado INTO v_estado FROM estado_vehiculo WHERE LOWER(TRIM(nombre))='activo' LIMIT 1;
 IF v_estado IS NULL THEN SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='Falta el estado Activo en el catalogo'; END IF;
 END IF;
 IF p_id>0 THEN
  SELECT id_vehiculo INTO v_id FROM vehiculo WHERE id_vehiculo=p_id FOR UPDATE;
  IF v_id IS NULL THEN SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='El vehiculo ya no existe'; END IF;
 END IF;
 SELECT id_marca,nombre INTO v_marca,v_nombre_marca FROM marca WHERE id_marca=p_marca;
 SELECT id_color,nombre INTO v_color,v_nombre_color FROM color WHERE id_color=p_color;
 IF v_marca IS NULL OR v_color IS NULL OR p_cliente IS NULL OR p_tipo IS NULL OR v_estado IS NULL
  OR NOT EXISTS(SELECT 1 FROM cliente WHERE id_cliente=p_cliente)
  OR NOT EXISTS(SELECT 1 FROM tipo_vehiculo WHERE id_tipo=p_tipo)
  OR NOT EXISTS(SELECT 1 FROM estado_vehiculo WHERE id_estado=v_estado) THEN
  SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='Selecciona todos los datos del vehiculo';
 END IF;
 IF LOWER(TRIM(v_nombre_marca)) IN ('otra','otro') THEN
  SET v_texto=TRIM(REGEXP_REPLACE(COALESCE(p_otra_marca,''),'[[:space:]]+',' '));
  IF CHAR_LENGTH(v_texto) NOT BETWEEN 1 AND 50 OR LOWER(v_texto) IN ('otra','otro') THEN
   SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='Especifica una marca de 1 a 50 caracteres';
  END IF;
  INSERT INTO marca(nombre) VALUES(v_texto) ON DUPLICATE KEY UPDATE id_marca=LAST_INSERT_ID(id_marca);
  SELECT id_marca INTO v_marca FROM marca WHERE nombre=v_texto;
 END IF;
 IF LOWER(TRIM(v_nombre_color)) IN ('otra','otro') THEN
  SET v_texto=TRIM(REGEXP_REPLACE(COALESCE(p_otro_color,''),'[[:space:]]+',' '));
  IF CHAR_LENGTH(v_texto) NOT BETWEEN 1 AND 50 OR LOWER(v_texto) IN ('otra','otro') THEN
   SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='Especifica un color de 1 a 50 caracteres';
  END IF;
  INSERT INTO color(nombre) VALUES(v_texto) ON DUPLICATE KEY UPDATE id_color=LAST_INSERT_ID(id_color);
  SELECT id_color INTO v_color FROM color WHERE nombre=v_texto;
 END IF;
 IF p_id=0 THEN
  INSERT INTO vehiculo(placa,id_cliente,id_tipo,id_marca,id_color,id_estado)
   VALUES(UPPER(TRIM(p_placa)),p_cliente,p_tipo,v_marca,v_color,v_estado);
 ELSE
  UPDATE vehiculo SET placa=UPPER(TRIM(p_placa)),id_cliente=p_cliente,id_tipo=p_tipo,
   id_marca=v_marca,id_color=v_color,id_estado=v_estado WHERE id_vehiculo=p_id;
 END IF;
 COMMIT;
END $$
DELIMITER ;


-- Auditoria: instalar primero docs/sql/auditoria-20261115.sql para crear tabla y triggers.
USE parqueadero_jc;
DELIMITER $$
DROP PROCEDURE IF EXISTS sp_contexto_auditoria $$
CREATE PROCEDURE `sp_contexto_auditoria`(IN p_actor INT,IN p_firma CHAR(64),IN p_origen VARCHAR(20))
BEGIN
 SET @auditoria_id=NULL,@auditoria_usuario=NULL,@auditoria_nombre=NULL,@auditoria_rol=NULL;
 SET @auditoria_origen=CASE WHEN p_origen IN ('JAVA','WEB') THEN p_origen ELSE 'SQL' END;
 IF p_actor IS NOT NULL AND p_origen IN ('JAVA','WEB') THEN
  SELECT u.id_usuario,u.usuario,u.nombre,r.nombre INTO @auditoria_id,@auditoria_usuario,@auditoria_nombre,@auditoria_rol
  FROM usuario u JOIN rol r ON r.id_rol=u.id_rol
  WHERE u.id_usuario=p_actor AND r.nombre IN ('Administrador','Operador')
   AND u.contrasena LIKE 'PBKDF2$600000$%' AND SHA2(u.contrasena,256)=p_firma;
 END IF;
END $$
DROP PROCEDURE IF EXISTS sp_registrar_auditoria $$
CREATE PROCEDURE `sp_registrar_auditoria`(IN p_tabla VARCHAR(50),IN p_id BIGINT,IN p_accion VARCHAR(20),IN p_antes JSON,IN p_despues JSON,IN p_inicial INT)
BEGIN
 DECLARE v_actor INT;
 DECLARE v_usuario VARCHAR(50);
 DECLARE v_nombre VARCHAR(80);
 DECLARE v_origen VARCHAR(20);
 DECLARE v_rol VARCHAR(50);
 SET v_rol=@auditoria_rol;
 SET v_actor=@auditoria_id,v_usuario=@auditoria_usuario,v_nombre=@auditoria_nombre;
 SET v_origen=COALESCE(@auditoria_origen,'SQL');
 IF v_actor IS NULL AND v_origen IN ('JAVA','WEB') THEN
  IF p_tabla='usuario' AND p_accion='CREAR' AND p_inicial IS NOT NULL
   AND (SELECT COUNT(*) FROM usuario)=1
   AND EXISTS(SELECT 1 FROM usuario u JOIN rol r ON r.id_rol=u.id_rol WHERE u.id_usuario=p_inicial AND r.nombre='Administrador') THEN
   SELECT u.id_usuario,u.usuario,u.nombre,r.nombre INTO v_actor,v_usuario,v_nombre,v_rol FROM usuario u JOIN rol r ON r.id_rol=u.id_rol WHERE u.id_usuario=p_inicial;
  ELSEIF p_tabla='rol' AND (SELECT COUNT(*) FROM usuario)=0 THEN
   SET v_origen='CONFIGURACION';
  ELSE
   SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='Sesion no valida para guardar cambios. Inicia sesion nuevamente';
  END IF;
 END IF;
 INSERT INTO auditoria(id_usuario,usuario,nombre_usuario,rol_usuario,origen,usuario_mysql,conexion_mysql,accion,tabla,id_registro,antes,despues)
 VALUES(v_actor,COALESCE(v_usuario,'SQL'),COALESCE(v_nombre,'Mantenimiento de base de datos'),COALESCE(v_rol,'Mantenimiento SQL'),v_origen,USER(),CONNECTION_ID(),p_accion,p_tabla,p_id,p_antes,p_despues);
END $$
DROP PROCEDURE IF EXISTS sp_listar_auditoria $$
CREATE PROCEDURE `sp_listar_auditoria`(IN p_actor INT,IN p_tabla VARCHAR(50))
BEGIN
 CALL sp_exigir_administrador(p_actor);
 SELECT id_auditoria,fecha,id_usuario,usuario,nombre_usuario,rol_usuario,origen,accion,tabla,id_registro,antes,despues
 FROM auditoria WHERE p_tabla IS NULL OR p_tabla='' OR tabla=p_tabla
 ORDER BY id_auditoria DESC LIMIT 300;
END $$
DELIMITER ;

-- Cobros historicos: tabla, indice y triggers en docs/sql/tarifas-cobros-historicos-20261115.sql
DELIMITER $$
DROP PROCEDURE IF EXISTS sp_registrar_salida_cotizada $$
CREATE PROCEDURE `sp_registrar_salida_cotizada`(IN p_id_ingreso INT,IN p_fecha_salida DATETIME,IN p_id_tarifa INT,IN p_id_metodo INT,IN p_total_esperado DECIMAL(10,2))
BEGIN
 DECLARE v_metodo_activo TINYINT DEFAULT NULL; DECLARE v_metodo VARCHAR(50);
 DECLARE v_vehiculo INT DEFAULT NULL; DECLARE v_tipo INT DEFAULT NULL; DECLARE v_tipo_nombre VARCHAR(50); DECLARE v_placa VARCHAR(10);
 DECLARE v_espacio INT DEFAULT NULL; DECLARE v_entrada DATETIME; DECLARE v_salida DATETIME;
 DECLARE v_tipo_tarifa INT DEFAULT NULL; DECLARE v_codigo VARCHAR(20); DECLARE v_anio INT;
 DECLARE v_cobro VARCHAR(10); DECLARE v_estado VARCHAR(20); DECLARE v_horas_base INT;
 DECLARE v_base DECIMAL(10,2); DECLARE v_adicional DECIMAL(10,2); DECLARE v_minutos BIGINT; DECLARE v_horas DECIMAL(10,2); DECLARE v_total DECIMAL(20,2);
 DECLARE EXIT HANDLER FOR SQLEXCEPTION BEGIN ROLLBACK; RESIGNAL; END;
 START TRANSACTION;
 SELECT id_vehiculo INTO v_vehiculo FROM ingreso WHERE id_ingreso=p_id_ingreso;
 IF v_vehiculo IS NULL THEN SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='El movimiento ya no existe'; END IF;
 SELECT id_tipo,placa INTO v_tipo,v_placa FROM vehiculo WHERE id_vehiculo=v_vehiculo FOR UPDATE;
 SELECT nombre INTO v_tipo_nombre FROM tipo_vehiculo WHERE id_tipo=v_tipo FOR UPDATE;
 SELECT id_espacio,fecha_entrada,fecha_salida INTO v_espacio,v_entrada,v_salida FROM ingreso WHERE id_ingreso=p_id_ingreso FOR UPDATE;
 IF v_salida IS NOT NULL THEN SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='Este movimiento ya tiene salida'; END IF;
 IF p_fecha_salida IS NULL OR p_fecha_salida<v_entrada THEN SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='La salida no puede ser anterior a la entrada'; END IF;
 SELECT id_tipo,codigo_tarifa,anio,tipo_cobro,estado,horas_base,valor_base,valor_hora_adicional
 INTO v_tipo_tarifa,v_codigo,v_anio,v_cobro,v_estado,v_horas_base,v_base,v_adicional FROM tarifa WHERE id_tarifa=p_id_tarifa FOR UPDATE;
 IF v_tipo_tarifa IS NULL OR v_tipo IS NULL OR v_tipo_tarifa<>v_tipo OR v_estado<>'VIGENTE' THEN SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='Selecciona una tarifa vigente del tipo de vehiculo'; END IF;
 IF v_base<0 OR v_adicional<0 OR v_horas_base IS NULL OR v_horas_base<1 THEN SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='La tarifa contiene valores invalidos'; END IF;
 SELECT activo,nombre INTO v_metodo_activo,v_metodo FROM metodo_pago WHERE id_metodo=p_id_metodo FOR SHARE;
 IF v_metodo_activo IS NULL OR v_metodo_activo<>1 THEN SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='El metodo de pago no esta activo. Actualiza las opciones y selecciona otro'; END IF;
 SET v_minutos=TIMESTAMPDIFF(MINUTE,v_entrada,p_fecha_salida);
 SET v_horas=ROUND(v_minutos/60.0,2);
 SET v_total=ROUND(CASE v_cobro WHEN 'HORA' THEN v_base*v_minutos/60 WHEN 'DIA' THEN v_base+GREATEST(0,v_minutos-1440)*v_adicional/60 ELSE v_base+GREATEST(0,v_minutos-43200)*v_adicional/60 END,2);
 IF v_total>99999999.99 THEN SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='El cobro supera el importe permitido'; END IF;
 IF p_total_esperado IS NOT NULL AND p_total_esperado<>v_total THEN SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='La tarifa cambio. Calcula nuevamente el cobro'; END IF;
 INSERT INTO cobro(regla_calculo,id_ingreso,fecha_salida,id_tarifa,codigo_tarifa,anio_tarifa,id_tipo,tipo_vehiculo,placa,tipo_cobro,horas_base,valor_base,valor_hora_adicional,minutos,tiempo_horas,total,id_metodo,metodo_pago,id_usuario_salida,usuario_salida)
 VALUES(CASE v_cobro WHEN 'HORA' THEN 'POR_HORA' WHEN 'DIA' THEN 'DIA24_EXTRA' ELSE 'MES30_EXTRA' END,p_id_ingreso,p_fecha_salida,p_id_tarifa,v_codigo,v_anio,v_tipo,v_tipo_nombre,v_placa,v_cobro,v_horas_base,v_base,v_adicional,v_minutos,v_horas,v_total,p_id_metodo,v_metodo,@auditoria_id,COALESCE(@auditoria_usuario,'SQL'));
 UPDATE ingreso SET fecha_salida=p_fecha_salida,tiempo_horas=v_horas,total=v_total,id_tarifa=p_id_tarifa,id_metodo=p_id_metodo WHERE id_ingreso=p_id_ingreso;
 UPDATE espacio SET estado='Libre' WHERE id_espacio=v_espacio AND LOWER(TRIM(estado))='ocupado' AND NOT EXISTS(SELECT 1 FROM ingreso WHERE id_espacio=v_espacio AND fecha_salida IS NULL);
 COMMIT;
END $$
DELIMITER ;

DELIMITER $$
DROP PROCEDURE IF EXISTS sp_responsable_registro $$
CREATE PROCEDURE sp_responsable_registro(IN p_actor INT,IN p_tabla VARCHAR(50),IN p_id BIGINT)
BEGIN
 DECLARE v_rol VARCHAR(50);
 IF p_actor IS NULL OR @auditoria_id IS NULL OR p_actor<>@auditoria_id THEN
  SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='Inicia sesion para consultar el responsable';
 END IF;
 SELECT r.nombre INTO v_rol FROM usuario u JOIN rol r ON r.id_rol=u.id_rol WHERE u.id_usuario=p_actor;
 IF p_tabla NOT IN ('cliente','vehiculo','ingreso','incidente','cobro','usuario','espacio','tarifa','metodo_pago','rol','marca','color','tipo_vehiculo','estado_vehiculo')
  OR v_rol IS NULL OR v_rol NOT IN ('Administrador','Operador')
  OR (v_rol='Operador' AND p_tabla NOT IN ('cliente','vehiculo','ingreso','incidente','cobro')) THEN
  SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='No tienes permiso para consultar este registro';
 END IF;
 SELECT CASE WHEN accion='CREAR' THEN 'Creacion' ELSE 'Ultima operacion' END AS momento,
 fecha,usuario,nombre_usuario,rol_usuario,origen,accion
 FROM auditoria
 WHERE tabla=p_tabla AND id_registro=p_id AND
 (id_auditoria=(SELECT MIN(a.id_auditoria) FROM auditoria a WHERE a.tabla=p_tabla AND a.id_registro=p_id AND a.accion='CREAR')
 OR id_auditoria=(SELECT MAX(a.id_auditoria) FROM auditoria a WHERE a.tabla=p_tabla AND a.id_registro=p_id))
 ORDER BY id_auditoria;
END $$
DELIMITER ;

-- Solo agrega una consulta; no modifica tablas ni datos.

DELIMITER $$
DROP PROCEDURE IF EXISTS sp_version_datos $$
CREATE PROCEDURE sp_version_datos(IN p_actor INT)
BEGIN
 IF p_actor IS NULL OR @auditoria_id IS NULL OR p_actor<>@auditoria_id THEN
  SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='Inicia sesion para consultar cambios';
 END IF;
 -- COUNT y SUM detectan tambien transacciones que confirman fuera del orden de IDs.
 SELECT SHA2(CONCAT(COUNT(*),':',COALESCE(MAX(id_auditoria),0),':',COALESCE(SUM(id_auditoria),0)),256) AS version
 FROM auditoria;
END $$
DELIMITER ;

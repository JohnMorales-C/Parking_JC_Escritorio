# Parking JC ? Aplicaci?n de escritorio

Sistema de gesti?n de parqueadero desarrollado por **John Steban Morales Ceron** y **Carlos Alberto Obando Torrente**, **grupo 513**.

La aplicaci?n administra clientes, veh?culos, espacios, tarifas, ingresos, salidas, cobros, incidentes y cuentas del personal. Comparte la base MySQL `parqueadero_jc` con la aplicaci?n web. Este repositorio corresponde al escritorio.

## Tecnolog?as y requisitos

| Tecnolog?a | Uso |
| --- | --- |
| JDK 21 o compatible | Compilaci?n configurada para Java 21. |
| Maven | Dependencias y compilaci?n. |
| Swing y FlatLaf 3.7.2 | Interfaz gr?fica. |
| JDBC y MySQL Connector/J 9.7.0 | Conexi?n y persistencia. |
| MySQL | Tablas, procedimientos, transacciones y triggers de auditor?a. |

Las versiones se declaran en `demo/pom.xml`. Se necesita un entorno gr?fico y acceso a la base preparada del proyecto. Apache y PHP no son necesarios para ejecutar el escritorio.

## Estructura y organizaci?n MVC

```text
Parking_JC/
??? README.md
??? .gitignore
??? iniciar.ps1
??? demo/
    ??? pom.xml
    ??? STORED_PROCEDURES.sql
    ??? src/
        ??? main/
        ?   ??? java/com/example/
        ?   ?   ??? config/
        ?   ?   ??? controller/
        ?   ?   ??? dao/
        ?   ?   ??? model/
        ?   ?   ??? security/
        ?   ?   ??? service/
        ?   ?   ??? view/
        ?   ??? resources/
        ??? test/java/
```

| Paquete | Responsabilidad |
| --- | --- |
| `model` | Entidades y objetos de informaci?n. |
| `view` | Ventanas, formularios, tablas y di?logos Swing. |
| `controller` | Coordinaci?n de acciones en los m?dulos que tienen controlador. |
| `service` | Validaciones y reglas de negocio. |
| `dao` | Consultas y llamadas a procedimientos mediante JDBC. |
| `security` | Sesi?n, permisos y protecci?n de contrase?as. |
| `config` | Apertura de conexiones MySQL. |

El proyecto utiliza responsabilidades de MVC junto con servicios y DAO. Algunos m?dulos auxiliares invocan servicios o DAO desde sus vistas sin tener un controlador independiente. La base complementa las validaciones mediante restricciones, procedimientos y triggers.

## Instalaci?n y ejecuci?n

1. Instalar el JDK y Maven. Comprobar `java -version` y `mvn -version`.
2. Preparar MySQL con la base `parqueadero_jc` y el script completo suministrado para el proyecto. Si se utiliza la misma base de la web, conservar su estructura y sus datos.
3. Desde la ra?z del repositorio, copiar la plantilla de configuraci?n en PowerShell:

   ```powershell
   Copy-Item demo/src/main/java/com/example/config/ConexionDB.java.example demo/src/main/java/com/example/config/ConexionDB.java
   ```

4. Editar `URL`, `USER` y `PASSWORD` en el archivo local reci?n creado. La plantilla utiliza `127.0.0.1`, puerto `3306` y base `parqueadero_jc`; los valores de usuario y contrase?a deben reemplazarse por los del equipo.
5. Ejecutar desde la ra?z:

   ```powershell
   .\iniciar.ps1
   ```

El script compila las fuentes principales y de pruebas, utiliza las dependencias Maven y abre `com.example.view.Main`. Tambi?n se puede abrir `demo/pom.xml` en un IDE compatible y ejecutar esa clase con sus dependencias.

Para compilar sin abrir ventanas:

```powershell
mvn -f demo/pom.xml test-compile
```

`ConexionDB.java` contiene la conexi?n local y se excluye del repositorio. Se publica ?nicamente `ConexionDB.java.example`, sin credenciales reales. No reemplazar la plantilla por la configuraci?n privada al subir el proyecto.

`demo/STORED_PROCEDURES.sql` contiene procedimientos utilizados por la aplicaci?n y las herramientas de pruebas. **No sustituye el script completo de instalaci?n de MySQL**: una instalaci?n nueva necesita tambi?n tablas, relaciones y triggers. Este repositorio de c?digo no incluye datos reales ni respaldos de usuarios.

## M?dulos y permisos

| Funci?n | Operador | Administrador |
| --- | --- | --- |
| Clientes y veh?culos | Gestionar seg?n las restricciones del sistema | Disponible |
| Ingresos, salidas y cobros | Disponible | Disponible |
| Registro y consulta de incidentes | Disponible | Disponible |
| Gesti?n de espacios y mantenimiento | Sin gesti?n administrativa | Disponible |
| Gesti?n de tarifas | Sin modificaci?n administrativa | Disponible |
| M?todos de pago | Seleccionar los activos al cobrar | Administrar |
| Gesti?n de usuarios y roles | Sin gesti?n administrativa | Disponible |
| Consulta de auditor?a | Sin consulta administrativa | Disponible |
| Cambio de contrase?a propia | Disponible | Disponible |

El inicio de sesi?n determina los permisos. La configuraci?n inicial permite crear el primer administrador cuando no existe uno habilitado. El rol sin acceso impide utilizar la aplicaci?n y permite conservar referencias hist?ricas de la cuenta.

Las contrase?as se protegen con PBKDF2-HMAC-SHA256 y sal aleatoria. Las credenciales de MySQL son distintas de las cuentas de acceso a Parking JC.

## Orden de uso

1. Iniciar sesi?n o completar la configuraci?n inicial cuando corresponda.
2. Preparar los cat?logos necesarios en MySQL y registrar espacios, tarifas vigentes y m?todos de pago activos. Los cat?logos sin pantalla administrativa se preparan mediante SQL.
3. Registrar al cliente con documento ?nico.
4. Registrar el veh?culo con placa ?nica y seleccionar al propietario. La b?squeda por nombre o documento facilita encontrar al cliente.
5. Registrar el ingreso seleccionando la placa y un espacio compatible disponible. La elecci?n final del espacio es manual; el responsable se obtiene de la sesi?n.
6. Registrar incidentes asociados a la visita cuando se presenten.
7. Abrir la salida, revisar el c?lculo, seleccionar un m?todo de pago activo y confirmar. La operaci?n registra el cobro y libera el espacio.

## Tarifas e historial

- **HORA:** precio uniforme por hora, proporcional a los minutos completos transcurridos.
- **D?A:** valor base para 24 horas y precio por hora adicional despu?s de ese per?odo.
- **MES:** valor base para 30 d?as y precio por hora adicional despu?s de ese per?odo.

Los importes se redondean a dos decimales. El c?digo de tarifa se genera autom?ticamente. Solo se mantiene una tarifa vigente por tipo de veh?culo y modalidad; al activar otra del mismo grupo, la anterior caduca. Puede caducarse manualmente. El cambio de a?o por s? solo no desactiva una tarifa vigente.

Los cobros conservan los valores hist?ricos utilizados al confirmar la salida. Modificar una tarifa posteriormente no recalcula los servicios ya finalizados.

## Integridad, auditor?a y datos compartidos

Las validaciones y restricciones controlan campos obligatorios, documentos y placas duplicadas, disponibilidad e ingresos simult?neos. Las relaciones y el historial limitan las eliminaciones. Los incidentes y las auditor?as conservan la trazabilidad operativa.

La auditor?a identifica al responsable de las operaciones. Los detalles incorporan la informaci?n de responsables cuando existe trazabilidad registrada. Este funcionamiento requiere los procedimientos y triggers correspondientes en MySQL.

Los listados comprueban peri?dicamente cambios compartidos con la web. Para consultar los mismos registros, ambas aplicaciones deben conectarse a la misma base y disponer de conexi?n.

## Pruebas y alcance

`demo/src/test/java/` conserva comprobaciones de reglas, acceso a datos y pantallas. Parte de ellas son programas con ejecuci?n expl?cita e integraci?n MySQL: compilar con `test-compile` no significa ejecutarlas todas autom?ticamente. Las pruebas de integraci?n deben utilizar una base aislada con datos ficticios.

La aplicaci?n dispone de consultas operativas e historial. La generaci?n de reportes de pagos por rango de fechas permanece fuera de la implementaci?n verificada.

## Contenido excluido

Se excluyen credenciales, archivos compilados, registros, respaldos, documentos internos, capturas, entregas, temporales y configuraciones del equipo. El ?nico documento Markdown previsto para publicaci?n es este README. Las fuentes de pruebas se conservan como parte del c?digo.

`.gitignore` controla archivos nuevos; los que Git ya segu?a deben retirarse de su ?ndice antes de publicar. Los archivos locales permanecen en el equipo.

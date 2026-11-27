# Parking JC - Aplicación de escritorio

Sistema de gestión de parqueadero desarrollado por **John Steban Morales Ceron** y **Carlos Alberto Obando Torrente**, **grupo 513**.

La aplicación administra clientes, vehículos, espacios, tarifas, ingresos, salidas, cobros, incidentes y cuentas del personal. Comparte la base MySQL `parqueadero_jc` con la aplicación web. Este repositorio corresponde al escritorio.

## Tecnologías y requisitos

| Tecnología | Uso |
| --- | --- |
| JDK 21 o compatible | Compilación configurada para Java 21. |
| Maven | Dependencias y compilación. |
| Swing y FlatLaf 3.7.2 | Interfaz gráfica. |
| JDBC y MySQL Connector/J 9.7.0 | Conexión y persistencia. |
| MySQL | Tablas, procedimientos, transacciones y triggers de auditoría. |

Las versiones se declaran en `demo/pom.xml`. Se necesita un entorno gráfico y acceso a la base preparada del proyecto. Apache y PHP no son necesarios para ejecutar el escritorio.

## Estructura y organización MVC

```text
Parking_JC/
|-- README.md
|-- .gitignore
|-- iniciar.ps1
`-- demo/
    |-- pom.xml
    |-- STORED_PROCEDURES.sql
    `-- src/
        |-- main/
        |   |-- java/com/example/
        |   |   |-- config/
        |   |   |-- controller/
        |   |   |-- dao/
        |   |   |-- model/
        |   |   |-- security/
        |   |   |-- service/
        |   |   `-- view/
        |   `-- resources/
        `-- test/java/
```

| Paquete | Responsabilidad |
| --- | --- |
| `model` | Entidades y objetos de información. |
| `view` | Ventanas, formularios, tablas y diálogos Swing. |
| `controller` | Coordinación de acciones en los módulos que tienen controlador. |
| `service` | Validaciones y reglas de negocio. |
| `dao` | Consultas y llamadas a procedimientos mediante JDBC. |
| `security` | Sesión, permisos y protección de contraseñas. |
| `config` | Apertura de conexiones MySQL. |

El proyecto utiliza responsabilidades de MVC junto con servicios y DAO. Algunos módulos auxiliares invocan servicios o DAO desde sus vistas sin tener un controlador independiente. La base complementa las validaciones mediante restricciones, procedimientos y triggers.

## Instalación y ejecución

1. Instalar el JDK y Maven. Comprobar `java -version` y `mvn -version`.
2. Preparar MySQL con la base `parqueadero_jc` y el script completo suministrado para el proyecto. Si se utiliza la misma base de la web, conservar su estructura y sus datos.
3. Desde la raíz del repositorio, copiar la plantilla de configuración en PowerShell:

   ```powershell
   Copy-Item demo/src/main/java/com/example/config/ConexionDB.java.example demo/src/main/java/com/example/config/ConexionDB.java
   ```

4. Editar `URL`, `USER` y `PASSWORD` en el archivo local recién creado. La plantilla utiliza `127.0.0.1`, puerto `3306` y base `parqueadero_jc`; los valores de usuario y contraseña deben reemplazarse por los del equipo.
5. Ejecutar desde la raíz:

   ```powershell
   .\iniciar.ps1
   ```

El script compila las fuentes principales y de pruebas, utiliza las dependencias Maven y abre `com.example.view.Main`. También se puede abrir `demo/pom.xml` en un IDE compatible y ejecutar esa clase con sus dependencias.

Para compilar sin abrir ventanas:

```powershell
mvn -f demo/pom.xml test-compile
```

`ConexionDB.java` contiene la conexión local y se excluye del repositorio. Se publica únicamente `ConexionDB.java.example`, sin credenciales reales. No reemplazar la plantilla por la configuración privada al subir el proyecto.

`demo/STORED_PROCEDURES.sql` contiene procedimientos utilizados por la aplicación y las herramientas de pruebas. **No sustituye el script completo de instalación de MySQL**: una instalación nueva necesita también tablas, relaciones y triggers. Este repositorio de código no incluye datos reales ni respaldos de usuarios.

## Módulos y permisos

| Función | Operador | Administrador |
| --- | --- | --- |
| Clientes y vehículos | Gestionar según las restricciones del sistema | Disponible |
| Ingresos, salidas y cobros | Disponible | Disponible |
| Registro y consulta de incidentes | Disponible | Disponible |
| Gestión de espacios y mantenimiento | Sin gestión administrativa | Disponible |
| Gestión de tarifas | Sin modificación administrativa | Disponible |
| Métodos de pago | Seleccionar los activos al cobrar | Administrar |
| Gestión de usuarios y roles | Sin gestión administrativa | Disponible |
| Consulta de auditoría | Sin consulta administrativa | Disponible |
| Cambio de contraseña propia | Disponible | Disponible |

El inicio de sesión determina los permisos. La configuración inicial permite crear el primer administrador cuando no existe uno habilitado. El rol sin acceso impide utilizar la aplicación y permite conservar referencias históricas de la cuenta.

Las contraseñas se protegen con PBKDF2-HMAC-SHA256 y sal aleatoria. Las credenciales de MySQL son distintas de las cuentas de acceso a Parking JC.

## Orden de uso

1. Iniciar sesión o completar la configuración inicial cuando corresponda.
2. Preparar los catálogos necesarios en MySQL y registrar espacios, tarifas vigentes y métodos de pago activos. Los catálogos sin pantalla administrativa se preparan mediante SQL.
3. Registrar al cliente con documento único.
4. Registrar el vehículo con placa única y seleccionar al propietario. La búsqueda por nombre o documento facilita encontrar al cliente.
5. Registrar el ingreso seleccionando la placa y un espacio compatible disponible. La elección final del espacio es manual; el responsable se obtiene de la sesión.
6. Registrar incidentes asociados a la visita cuando se presenten.
7. Abrir la salida, revisar el cálculo, seleccionar un método de pago activo y confirmar. La operación registra el cobro y libera el espacio.

## Tarifas e historial

- **HORA:** precio uniforme por hora, proporcional a los minutos completos transcurridos.
- **DÍA:** valor base para 24 horas y precio por hora adicional después de ese período.
- **MES:** valor base para 30 días y precio por hora adicional después de ese período.

Los importes se redondean a dos decimales. El código de tarifa se genera automáticamente. Solo se mantiene una tarifa vigente por tipo de vehículo y modalidad; al activar otra del mismo grupo, la anterior caduca. Puede caducarse manualmente. El cambio de año por sí solo no desactiva una tarifa vigente.

Los cobros conservan los valores históricos utilizados al confirmar la salida. Modificar una tarifa posteriormente no recalcula los servicios ya finalizados.

## Integridad, auditoría y datos compartidos

Las validaciones y restricciones controlan campos obligatorios, documentos y placas duplicadas, disponibilidad e ingresos simultáneos. Las relaciones y el historial limitan las eliminaciones. Los incidentes y las auditorías conservan la trazabilidad operativa.

La auditoría identifica al responsable de las operaciones. Los detalles incorporan la información de responsables cuando existe trazabilidad registrada. Este funcionamiento requiere los procedimientos y triggers correspondientes en MySQL.

Los listados comprueban periódicamente cambios compartidos con la web. Para consultar los mismos registros, ambas aplicaciones deben conectarse a la misma base y disponer de conexión.

## Pruebas y alcance

`demo/src/test/java/` conserva comprobaciones de reglas, acceso a datos y pantallas. Parte de ellas son programas con ejecución explícita e integración MySQL: compilar con `test-compile` no significa ejecutarlas todas automáticamente. Las pruebas de integración deben utilizar una base aislada con datos ficticios.

La aplicación dispone de consultas operativas e historial. La generación de reportes de pagos por rango de fechas permanece fuera de la implementación verificada.

## Contenido excluido

Se excluyen credenciales, archivos compilados, registros, respaldos, documentos internos, capturas, entregas, temporales y configuraciones del equipo. El único documento Markdown previsto para publicación es este README. Las fuentes de pruebas se conservan como parte del código.

`.gitignore` controla archivos nuevos; los que Git ya seguía deben retirarse de su índice antes de publicar. Los archivos locales permanecen en el equipo.

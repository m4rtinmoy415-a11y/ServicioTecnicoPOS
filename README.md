# ServicioTecnicoPOS

Aplicación de escritorio Java 21 con JavaFX, FXML y Oracle Cloud. Permite registrar clientes y órdenes, realizar diagnóstico, gestionar repuestos, actualizar la aplicación del equipo y cerrar por entrega o baja.

## Ejecutar

1. Abre `pom.xml` como proyecto Maven en IntelliJ y selecciona un JDK 21.
2. Conserva la configuración local de ejecución de `org.ServicioTecnicoPOS.Main`. Debe incluir estas variables:

   | Variable | Valor |
   |---|---|
   | `ORACLE_USER` | Usuario de Oracle, actualmente `ADMIN` |
   | `ORACLE_PASSWORD` | Contraseña configurada localmente; no incorporarla al código |
   | `ORACLE_SERVICE` | `pydmibgwk6n8b6tt_low` |
   | `ORACLE_WALLET` | Ruta de la carpeta descomprimida del Wallet |

   En este equipo el Wallet está en `/Users/martinmoya/Documents/Wallet_PYDMIBGWK6N8B6TT`. Debe contener `tnsnames.ora` y `cwallet.sso`. IntelliJ expande `$USER_HOME$` en su configuración; en una terminal usa la ruta absoluta. No agregues comillas literales al valor de la variable ni al `DIRECTORY` de la conexión.
3. Recarga Maven y ejecuta `Main`. También puedes ejecutar, con las mismas variables exportadas en la terminal:

   ```sh
   mvn compile
   mvn javafx:run
   ```

   Si `mvn` no está instalado en el PATH, este equipo tiene Maven incluido en IntelliJ:

   ```sh
   "/Applications/IntelliJ IDEA.app/Contents/plugins/maven-plugin/lib/maven3/bin/mvn" javafx:run
   ```

Las variables del botón Run de IntelliJ no se transfieren automáticamente a su terminal ni al ejecutor Maven. Configúralas también allí si usas esas opciones. Se utiliza JavaFX 21.0.6 y el plugin oficial `javafx-maven-plugin` 0.0.8, siguiendo la [configuración de OpenJFX para Maven](https://openjfx.io/openjfx-docs/).

La aplicación no crea tablas ni inserta datos iniciales al arrancar. Utiliza las seis tablas existentes de `src/main/resources/sql/servicio_tecnico_pos.sql`. **No vuelvas a ejecutar ese script sobre la base ya creada.** El catálogo se consulta desde Oracle y sus precios no se editan en la interfaz.

## Uso

- **Registrar orden:** selecciona un cliente o registra uno nuevo; el cliente nuevo y su orden se guardan en una sola transacción. Códigos `CLI-0001` y `POS-0001`, con cuatro dígitos.
- **Editar datos:** conserva código, tipo, cliente, fecha y presupuesto aplicado. Permite corregir mano de obra y datos del subtipo; la serie se puede corregir antes de iniciar el diagnóstico.
- **Ver / gestionar:** inicia diagnóstico, guarda las pruebas y finalízalas para pasar a resolución. Cada acción guarda en Oracle y actualiza la tabla.
- **Hardware:** registra reparabilidad; agrega o quita repuestos en resolución. Solo se permite uno por tipo. Se compara exclusivamente el costo de repuestos con el límite contractual; la igualdad se admite. Un presupuesto excedido se puede guardar para gestionar la baja.
- **Entrega:** requiere actualización de aplicación (CLIENTE o DESARROLLO) y funcionamiento comprobado. Las órdenes de actualización también requieren instalación CORRECTA. Hardware debe ser reparable y no exceder el presupuesto.
- **Baja de hardware:** requiere irreparabilidad o presupuesto excedido, motivo correspondiente y fecha de aviso al cliente.
- Los estados avanzan `RECIBIDA → EN_DIAGNOSTICO → EN_RESOLUCION → CERRADA`. Una orden cerrada queda disponible para consulta y protegida contra edición y eliminación, tanto en la interfaz como en el DAO.

## SceneBuilder y estructura

Abre directamente cualquiera de estos archivos con **File → Open** en SceneBuilder:

- `src/main/resources/org/ServicioTecnicoPOS/vistas/principal.fxml`
- `src/main/resources/org/ServicioTecnicoPOS/vistas/orden-formulario.fxml`
- `src/main/resources/org/ServicioTecnicoPOS/vistas/orden-detalle.fxml`

`estilos.css` está en la misma carpeta. Los diseños utilizan controles estándar y declaran sus `fx:controller`, `fx:id` y eventos. SceneBuilder permite editar el diseño; las operaciones de Oracle se ejecutan desde la aplicación.

El paquete principal contiene los modelos, `Cotizable` y la herencia de órdenes. `interfaz` contiene la aplicación y los controladores. En `persistencia`, las interfaces `ClienteDAO`, `RepuestoDAO` y `OrdenServicioDAO` definen los contratos; `OracleClienteDAO`, `OracleRepuestoDAO` y `OracleOrdenServicioDAO` los implementan con JDBC. `ServicioTecnicoRepository` centraliza las operaciones y es el único acceso a persistencia utilizado por los controladores:

```text
Vista FXML -> Controlador -> ServicioTecnicoRepository -> interfaz DAO -> implementación Oracle -> ConexionOracle
```

El registro de un cliente nuevo junto con su orden conserva una única transacción en `OracleOrdenServicioDAO`. Las implementaciones mantienen las consultas parametrizadas, los bloqueos y las validaciones de estado existentes. Los importes usan `BigDecimal`, y los estados y tipos son Strings validados. `Tareas` ejecuta JDBC fuera del hilo de JavaFX; los controles muestran el progreso y evitan repetir escrituras mientras hay una operación en curso.

## Documentación y entrega

- MER lógico normalizado y correspondencia con las seis tablas existentes: [PDF](output/pdf/MER_ServicioTecnicoPOS.pdf) y [fuente editable con explicación de normalización](docs/MER_ServicioTecnicoPOS.md).
- Script Oracle: `src/main/resources/sql/servicio_tecnico_pos.sql`. Es documentación para crear una base nueva; no ejecutarlo sobre la base existente.
- El ZIP de entrega incluye el proyecto actualizado, la carpeta oculta `.git` con el historial existente y el Wallet comprimido. No incluye `target/`, dependencias descargadas ni la configuración privada de IntelliJ.
- En otro equipo, descomprime el Wallet y configura las cuatro variables Oracle indicadas arriba con una ruta local. El ZIP no configura automáticamente esas variables ni incorpora la contraseña del usuario de Oracle.
- Adjunta en AVA también la URL del repositorio e invita al docente como colaborador. Los cambios de esta reorganización se entregan como archivos locales sin commit; el historial Git se conserva sin alteraciones.

## Verificación de la reorganización DAO/Repository

- `mvn clean verify` con Java 21: `BUILD SUCCESS`.
- Oracle real a través del Repository: consulta de clientes, catálogo, órdenes y búsqueda individual con recuperación del subtipo, estado e importe.
- Apertura de JavaFX y carga de los tres FXML; tabla principal con las órdenes existentes, buscador y ordenación numérica ascendente y descendente. Formato monetario y limpieza de celdas vacías conservados.
- Las seis tablas conservaron exactamente sus huellas de datos antes y después de la comprobación. Esta revisión no ejecutó inserciones, actualizaciones ni eliminaciones.
- Las consultas y transacciones de los tres DAO se compararon con la versión anterior y se conservaron. No se añadieron dependencias ni clases de prueba al proyecto.

## Verificaciones funcionales anteriores

- Compilación y empaquetado con `mvn verify` y Java 21: `BUILD SUCCESS`.
- Carga de los tres FXML con `FXMLLoader`: controladores, campos inyectados y eventos de todos los botones. Comprobación de controles habilitados según estado y bloqueo de órdenes cerradas.
- Apertura de los tres diseños en SceneBuilder instalado en este equipo.
- Arranque gráfico mediante Maven, lectura de `POS-0001` y búsqueda en tiempo real por orden/cliente. Recorrido gráfico con una orden temporal: registro, diagnóstico, resolución, actualización, instalación, comprobación, reinicio, edición conservando código y seguimiento, entrega con confirmación y controles bloqueados tras el cierre.
- Validaciones del modelo: códigos, importes, diagnóstico, transiciones, un repuesto por tipo incluso con códigos diferentes, límite exacto/excedido, actualización obligatoria, instalación y cierre.
- Oracle real: registro, consulta, modificación y eliminación de ambos subtipos; recuperación de repuestos y textos NULL; entrega de actualización y hardware; bajas por presupuesto e irreparabilidad con aviso; rollback de cliente y orden ante un duplicado y de una edición con precio ajeno al catálogo.
- Comprobación del estado real almacenado: se permite guardar el cierre y se rechazan posteriores actualizaciones y eliminaciones, incluso desde un objeto desactualizado.
- Recuperación en otro proceso Java: conservación de fecha histórica, presupuesto aplicado aunque cambie el límite del cliente, actualización, instalación, funcionamiento y cierre.

Las comprobaciones se ejecutaron con herramientas temporales fuera del proyecto; no se incorporaron clases de prueba o demostración. Se preservaron los registros existentes y se retiraron los datos temporales. La conexión requiere acceso a Oracle Cloud y las variables de entorno locales; no existe almacenamiento alternativo en archivos.

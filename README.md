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

El paquete principal contiene los modelos, `Cotizable` y la herencia de órdenes. `persistencia` contiene la conexión y los DAO; `interfaz` contiene la aplicación y los controladores. Los importes usan `BigDecimal`, y los estados y tipos son Strings validados. `Tareas` ejecuta JDBC fuera del hilo de JavaFX; los controles muestran el progreso y evitan repetir escrituras mientras hay una operación en curso.

## Verificación realizada

- Compilación y empaquetado con `mvn verify` y Java 21: `BUILD SUCCESS`.
- Carga de los tres FXML con `FXMLLoader`: controladores, campos inyectados y eventos de todos los botones. Comprobación de controles habilitados según estado y bloqueo de órdenes cerradas.
- Apertura de los tres diseños en SceneBuilder instalado en este equipo.
- Arranque gráfico mediante Maven, lectura de `POS-0001` y búsqueda en tiempo real por orden/cliente. Recorrido gráfico con una orden temporal: registro, diagnóstico, resolución, actualización, instalación, comprobación, reinicio, edición conservando código y seguimiento, entrega con confirmación y controles bloqueados tras el cierre.
- Validaciones del modelo: códigos, importes, diagnóstico, transiciones, un repuesto por tipo incluso con códigos diferentes, límite exacto/excedido, actualización obligatoria, instalación y cierre.
- Oracle real: registro, consulta, modificación y eliminación de ambos subtipos; recuperación de repuestos y textos NULL; entrega de actualización y hardware; bajas por presupuesto e irreparabilidad con aviso; rollback de cliente y orden ante un duplicado y de una edición con precio ajeno al catálogo.
- Comprobación del estado real almacenado: se permite guardar el cierre y se rechazan posteriores actualizaciones y eliminaciones, incluso desde un objeto desactualizado.
- Recuperación en otro proceso Java: conservación de fecha histórica, presupuesto aplicado aunque cambie el límite del cliente, actualización, instalación, funcionamiento y cierre.

Las comprobaciones se ejecutaron con herramientas temporales fuera del proyecto; no se incorporaron clases de prueba o demostración. Se preservaron los registros existentes y se retiraron los datos temporales. La conexión requiere acceso a Oracle Cloud y las variables de entorno locales; no existe almacenamiento alternativo en archivos.

# MER de ServicioTecnicoPOS

Modelo lógico en tercera forma normal (3FN), con correspondencia al esquema Oracle existente. No requiere ejecutar cambios de esquema ni modificar datos. El diagrama imprimible está en `output/pdf/MER_ServicioTecnicoPOS.pdf`.

## Modelo lógico

```mermaid
erDiagram
    POS_CLIENTE ||--o{ POS_ORDEN_SERVICIO : solicita
    POS_ORDEN_SERVICIO ||--o| POS_ORDEN_ACTUALIZACION : especializa
    POS_ORDEN_SERVICIO ||--o| POS_ORDEN_HARDWARE : especializa
    POS_ORDEN_HARDWARE ||--o{ POS_ORDEN_REPUESTO : utiliza
    POS_REPUESTO ||--o{ POS_ORDEN_REPUESTO : pertenece

    POS_CLIENTE {
        VARCHAR2_8 CODIGO PK
        VARCHAR2_80 NOMBRE
        NUMBER LIMITE_REPUESTOS
    }
    POS_REPUESTO {
        VARCHAR2_40 CODIGO PK
        VARCHAR2_80 NOMBRE
        VARCHAR2_12 TIPO
        NUMBER COSTO_UNITARIO
    }
    POS_ORDEN_SERVICIO {
        VARCHAR2_8 CODIGO PK
        VARCHAR2_13 TIPO_ORDEN
        DATE FECHA_INGRESO
        VARCHAR2_8 CODIGO_CLIENTE FK
        VARCHAR2_40 SERIE_EQUIPO
        NUMBER LIMITE_REPUESTOS_APLICADO
        NUMBER MANO_OBRA_ESTIMADA
        VARCHAR2_14 ESTADO
        VARCHAR2_250 DIAGNOSTICO
        VARCHAR2_80 NOMBRE_APLICACION
        VARCHAR2_30 VERSION_INSTALADA
        VARCHAR2_10 PROCEDENCIA_APLICACION
        NUMBER_1 FUNCIONAMIENTO_COMPROBADO
        VARCHAR2_9 RESULTADO_CIERRE
        VARCHAR2_20 MOTIVO_BAJA
        DATE FECHA_AVISO_CLIENTE
    }
    POS_ORDEN_ACTUALIZACION {
        VARCHAR2_8 CODIGO_ORDEN PK,FK
        VARCHAR2_30 VERSION_PREVIA
        VARCHAR2_20 RESULTADO_PRUEBA_INSTALACION
    }
    POS_ORDEN_HARDWARE {
        VARCHAR2_8 CODIGO_ORDEN PK,FK
        VARCHAR2_12 FALLA_DETECTADA
        VARCHAR2_11 REPARABILIDAD
    }
    POS_ORDEN_REPUESTO {
        VARCHAR2_8 CODIGO_ORDEN PK,FK
        VARCHAR2_40 CODIGO_REPUESTO PK,FK
    }
```

Cada orden pertenece a un cliente y a exactamente uno de los dos subtipos, según `TIPO_ORDEN`. La aplicación inserta la fila general y el subtipo en una misma transacción. Las dos relaciones opcionales 1:0..1 representan, en conjunto, una especialización total y exclusiva; las claves foráneas por sí solas no obligan a que exista un subtipo.

## Normalización

- **1FN:** atributos atómicos; los repuestos no se guardan como una lista en la orden. Cada asociación se representa en una fila de `POS_ORDEN_REPUESTO`.
- **2FN:** en las entidades con clave simple, los atributos dependen del código completo. La asociación lógica tiene clave compuesta `(CODIGO_ORDEN, CODIGO_REPUESTO)` y no guarda atributos propios adicionales.
- **3FN:** nombre y límite actual del cliente quedan en `POS_CLIENTE`; nombre, tipo y precio del repuesto quedan en `POS_REPUESTO`. Los datos de cada subtipo se separan de la orden general. El modelo lógico de la asociación no repite el tipo que ya determina `CODIGO_REPUESTO`.
- `LIMITE_REPUESTOS_APLICADO` es el presupuesto histórico de esa orden, no una copia que deba seguir el límite actual del cliente. Cambiar este último no modifica órdenes previas.
- El costo total se calcula con mano de obra y repuestos; no se almacena como un atributo redundante.

## Correspondencia con el SQL existente

El MER distingue el modelo lógico normalizado de las columnas técnicas de validación que ya existen en Oracle. Se conserva íntegramente el script `src/main/resources/sql/servicio_tecnico_pos.sql`.

| Tabla | Implementación física existente |
|---|---|
| `POS_ORDEN_SERVICIO` | PK `CODIGO`; FK `CODIGO_CLIENTE -> POS_CLIENTE.CODIGO`; UNIQUE `(CODIGO, TIPO_ORDEN)` para validar los subtipos. |
| `POS_ORDEN_ACTUALIZACION` | Añade `TIPO_ORDEN VARCHAR2(13 CHAR)`, constante `ACTUALIZACION` mediante DEFAULT y CHECK. PK `CODIGO_ORDEN`; FK `(CODIGO_ORDEN, TIPO_ORDEN) -> POS_ORDEN_SERVICIO(CODIGO, TIPO_ORDEN)`, con borrado en cascada. |
| `POS_ORDEN_HARDWARE` | Añade `TIPO_ORDEN VARCHAR2(13 CHAR)`, constante `HARDWARE` mediante DEFAULT y CHECK. PK `CODIGO_ORDEN`; FK compuesta equivalente, con borrado en cascada. |
| `POS_REPUESTO` | PK `CODIGO`; UNIQUE `(CODIGO, TIPO)` como destino de la FK compuesta del detalle. |
| `POS_ORDEN_REPUESTO` | Añade `TIPO_REPUESTO VARCHAR2(12 CHAR)`. PK física `(CODIGO_ORDEN, TIPO_REPUESTO)`, que impide dos repuestos del mismo tipo en una orden. FK `CODIGO_ORDEN -> POS_ORDEN_HARDWARE.CODIGO_ORDEN`, con cascada; FK `(CODIGO_REPUESTO, TIPO_REPUESTO) -> POS_REPUESTO(CODIGO, TIPO)`. |

La combinación lógica `(CODIGO_ORDEN, CODIGO_REPUESTO)` también es única en el esquema físico: un código de repuesto determina su tipo y la PK impide repetir ese tipo en la misma orden. La columna técnica `TIPO_REPUESTO` permite imponer esa regla y comprobar que el tipo coincide con el catálogo. El modelo lógico evita presentar esa repetición como un atributo independiente del vínculo.

## Reglas y dominios principales

- Cliente: código `CLI-0000`, nombre obligatorio y límite entre 0 y 1000.
- Orden: código `POS-0000`, mano de obra entre 0 y 500; estados `RECIBIDA`, `EN_DIAGNOSTICO`, `EN_RESOLUCION`, `CERRADA`.
- Repuesto: tipo `CONECTOR_USB`, `PANTALLA`, `IMPRESORA` o `CARCASA`; costo mayor que 0 y hasta 60.
- Cierre: `PENDIENTE`, `ENTREGADO` o `BAJA`; los CHECK validan datos obligatorios según el resultado.
- R1 se valida en el modelo, la interfaz y el DAO: una orden cerrada no admite edición ni eliminación.
- Eliminar una orden abierta elimina sus detalles por cascada, conservando el cliente y el catálogo.

Las cardinalidades, tipos, claves y restricciones se contrastaron con el script entregado. No se ejecutó dicho script sobre Oracle.

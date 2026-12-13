CREATE TABLE POS_CLIENTE (
                             CODIGO VARCHAR2(8 CHAR),
                             NOMBRE VARCHAR2(80 CHAR) NOT NULL,
                             LIMITE_REPUESTOS NUMBER NOT NULL,

                             CONSTRAINT PK_POS_CLIENTE
                                 PRIMARY KEY (CODIGO),

                             CONSTRAINT CK_POS_CLIENTE_CODIGO
                                 CHECK (REGEXP_LIKE(CODIGO, '^CLI-[0-9]{4}$', 'c')),

                             CONSTRAINT CK_POS_CLIENTE_NOMBRE
                                 CHECK (TRIM(NOMBRE) IS NOT NULL),

                             CONSTRAINT CK_POS_CLIENTE_LIMITE
                                 CHECK (LIMITE_REPUESTOS BETWEEN 0 AND 1000)
);


CREATE TABLE POS_REPUESTO (
                              CODIGO VARCHAR2(40 CHAR),
                              NOMBRE VARCHAR2(80 CHAR) NOT NULL,
                              TIPO VARCHAR2(12 CHAR) NOT NULL,
                              COSTO_UNITARIO NUMBER NOT NULL,

                              CONSTRAINT PK_POS_REPUESTO
                                  PRIMARY KEY (CODIGO),

                              CONSTRAINT UQ_POS_REPUESTO_COD_TIPO
                                  UNIQUE (CODIGO, TIPO),

                              CONSTRAINT CK_POS_REPUESTO_CODIGO
                                  CHECK (TRIM(CODIGO) IS NOT NULL),

                              CONSTRAINT CK_POS_REPUESTO_NOMBRE
                                  CHECK (TRIM(NOMBRE) IS NOT NULL),

                              CONSTRAINT CK_POS_REPUESTO_TIPO
                                  CHECK (TIPO IN (
                                                  'CONECTOR_USB',
                                                  'PANTALLA',
                                                  'IMPRESORA',
                                                  'CARCASA'
                                      )),

                              CONSTRAINT CK_POS_REPUESTO_COSTO
                                  CHECK (COSTO_UNITARIO > 0 AND COSTO_UNITARIO <= 60)
);


CREATE TABLE POS_ORDEN_SERVICIO (
                                    CODIGO VARCHAR2(8 CHAR),
                                    TIPO_ORDEN VARCHAR2(13 CHAR) NOT NULL,
                                    FECHA_INGRESO DATE NOT NULL,
                                    CODIGO_CLIENTE VARCHAR2(8 CHAR) NOT NULL,
                                    SERIE_EQUIPO VARCHAR2(40 CHAR) NOT NULL,
                                    LIMITE_REPUESTOS_APLICADO NUMBER NOT NULL,
                                    MANO_OBRA_ESTIMADA NUMBER NOT NULL,
                                    ESTADO VARCHAR2(14 CHAR) DEFAULT 'RECIBIDA' NOT NULL,
                                    DIAGNOSTICO VARCHAR2(250 CHAR),

                                    NOMBRE_APLICACION VARCHAR2(80 CHAR),
                                    VERSION_INSTALADA VARCHAR2(30 CHAR),
                                    PROCEDENCIA_APLICACION VARCHAR2(10 CHAR),
                                    FUNCIONAMIENTO_COMPROBADO NUMBER(1) DEFAULT 0 NOT NULL,

                                    RESULTADO_CIERRE VARCHAR2(9 CHAR) DEFAULT 'PENDIENTE' NOT NULL,
                                    MOTIVO_BAJA VARCHAR2(20 CHAR),
                                    FECHA_AVISO_CLIENTE DATE,

                                    CONSTRAINT PK_POS_ORDEN_SERVICIO
                                        PRIMARY KEY (CODIGO),

                                    CONSTRAINT FK_POS_ORDEN_CLIENTE
                                        FOREIGN KEY (CODIGO_CLIENTE)
                                            REFERENCES POS_CLIENTE (CODIGO),

                                    CONSTRAINT UQ_POS_ORDEN_COD_TIPO
                                        UNIQUE (CODIGO, TIPO_ORDEN),

                                    CONSTRAINT CK_POS_ORDEN_CODIGO
                                        CHECK (REGEXP_LIKE(CODIGO, '^POS-[0-9]{4}$', 'c')),

                                    CONSTRAINT CK_POS_ORDEN_TIPO
                                        CHECK (TIPO_ORDEN IN ('ACTUALIZACION', 'HARDWARE')),

                                    CONSTRAINT CK_POS_ORDEN_SERIE
                                        CHECK (TRIM(SERIE_EQUIPO) IS NOT NULL),

                                    CONSTRAINT CK_POS_ORDEN_LIMITE
                                        CHECK (LIMITE_REPUESTOS_APLICADO BETWEEN 0 AND 1000),

                                    CONSTRAINT CK_POS_ORDEN_MANO_OBRA
                                        CHECK (MANO_OBRA_ESTIMADA BETWEEN 0 AND 500),

                                    CONSTRAINT CK_POS_ORDEN_ESTADO
                                        CHECK (ESTADO IN (
                                                          'RECIBIDA',
                                                          'EN_DIAGNOSTICO',
                                                          'EN_RESOLUCION',
                                                          'CERRADA'
                                            )),

                                    CONSTRAINT CK_POS_ORDEN_DIAGNOSTICO
                                        CHECK (
                                            ESTADO IN ('RECIBIDA', 'EN_DIAGNOSTICO')
                                                OR TRIM(DIAGNOSTICO) IS NOT NULL
                                            ),

                                    CONSTRAINT CK_POS_ORDEN_PROCEDENCIA
                                        CHECK (PROCEDENCIA_APLICACION IN ('CLIENTE', 'DESARROLLO')),

                                    CONSTRAINT CK_POS_ORDEN_FUNCIONAMIENTO
                                        CHECK (FUNCIONAMIENTO_COMPROBADO IN (0, 1)),

                                    CONSTRAINT CK_POS_ORDEN_MOTIVO
                                        CHECK (MOTIVO_BAJA IN (
                                                               'IRREPARABLE',
                                                               'PRESUPUESTO_EXCEDIDO'
                                            )),

                                    CONSTRAINT CK_POS_ORDEN_CIERRE
                                        CHECK (
                                            (
                                                ESTADO <> 'CERRADA'
                                                    AND RESULTADO_CIERRE = 'PENDIENTE'
                                                )
                                                OR (
                                                ESTADO = 'CERRADA'
                                                    AND RESULTADO_CIERRE = 'ENTREGADO'
                                                    AND TRIM(NOMBRE_APLICACION) IS NOT NULL
                                                    AND TRIM(VERSION_INSTALADA) IS NOT NULL
                                                    AND PROCEDENCIA_APLICACION IS NOT NULL
                                                    AND FUNCIONAMIENTO_COMPROBADO = 1
                                                )
                                                OR (
                                                ESTADO = 'CERRADA'
                                                    AND RESULTADO_CIERRE = 'BAJA'
                                                    AND MOTIVO_BAJA IS NOT NULL
                                                    AND FECHA_AVISO_CLIENTE IS NOT NULL
                                                )
                                            )
);


CREATE TABLE POS_ORDEN_ACTUALIZACION (
                                         CODIGO_ORDEN VARCHAR2(8 CHAR),
                                         TIPO_ORDEN VARCHAR2(13 CHAR)
        DEFAULT 'ACTUALIZACION' NOT NULL,
                                         VERSION_PREVIA VARCHAR2(30 CHAR) NOT NULL,
                                         RESULTADO_PRUEBA_INSTALACION VARCHAR2(20 CHAR)
        DEFAULT 'PENDIENTE' NOT NULL,

                                         CONSTRAINT PK_POS_ORDEN_ACTUALIZACION
                                             PRIMARY KEY (CODIGO_ORDEN),

                                         CONSTRAINT FK_POS_ACTUALIZACION_ORDEN
                                             FOREIGN KEY (CODIGO_ORDEN, TIPO_ORDEN)
                                                 REFERENCES POS_ORDEN_SERVICIO (CODIGO, TIPO_ORDEN)
                                                 ON DELETE CASCADE,

                                         CONSTRAINT CK_POS_ACTUALIZACION_TIPO
                                             CHECK (TIPO_ORDEN = 'ACTUALIZACION'),

                                         CONSTRAINT CK_POS_ACTUALIZACION_VERSION
                                             CHECK (TRIM(VERSION_PREVIA) IS NOT NULL),

                                         CONSTRAINT CK_POS_ACTUALIZACION_PRUEBA
                                             CHECK (RESULTADO_PRUEBA_INSTALACION IN (
                                                                                     'PENDIENTE',
                                                                                     'CORRECTA',
                                                                                     'REQUIERE_REINTENTO'
                                                 ))
);


CREATE TABLE POS_ORDEN_HARDWARE (
                                    CODIGO_ORDEN VARCHAR2(8 CHAR),
                                    TIPO_ORDEN VARCHAR2(13 CHAR)
        DEFAULT 'HARDWARE' NOT NULL,
                                    FALLA_DETECTADA VARCHAR2(12 CHAR) NOT NULL,
                                    REPARABILIDAD VARCHAR2(11 CHAR)
        DEFAULT 'PENDIENTE' NOT NULL,

                                    CONSTRAINT PK_POS_ORDEN_HARDWARE
                                        PRIMARY KEY (CODIGO_ORDEN),

                                    CONSTRAINT FK_POS_HARDWARE_ORDEN
                                        FOREIGN KEY (CODIGO_ORDEN, TIPO_ORDEN)
                                            REFERENCES POS_ORDEN_SERVICIO (CODIGO, TIPO_ORDEN)
                                            ON DELETE CASCADE,

                                    CONSTRAINT CK_POS_HARDWARE_TIPO
                                        CHECK (TIPO_ORDEN = 'HARDWARE'),

                                    CONSTRAINT CK_POS_HARDWARE_FALLA
                                        CHECK (FALLA_DETECTADA IN (
                                                                   'CARCASA',
                                                                   'PANTALLA',
                                                                   'CONECTOR_USB',
                                                                   'IMPRESORA',
                                                                   'OTRA'
                                            )),

                                    CONSTRAINT CK_POS_HARDWARE_REPARABILIDAD
                                        CHECK (REPARABILIDAD IN (
                                                                 'PENDIENTE',
                                                                 'REPARABLE',
                                                                 'IRREPARABLE'
                                            ))
);


CREATE TABLE POS_ORDEN_REPUESTO (
                                    CODIGO_ORDEN VARCHAR2(8 CHAR),
                                    CODIGO_REPUESTO VARCHAR2(40 CHAR) NOT NULL,
                                    TIPO_REPUESTO VARCHAR2(12 CHAR),

                                    CONSTRAINT PK_POS_ORDEN_REPUESTO
                                        PRIMARY KEY (CODIGO_ORDEN, TIPO_REPUESTO),

                                    CONSTRAINT FK_POS_ORDREP_HARDWARE
                                        FOREIGN KEY (CODIGO_ORDEN)
                                            REFERENCES POS_ORDEN_HARDWARE (CODIGO_ORDEN)
                                            ON DELETE CASCADE,

                                    CONSTRAINT FK_POS_ORDREP_REPUESTO
                                        FOREIGN KEY (CODIGO_REPUESTO, TIPO_REPUESTO)
                                            REFERENCES POS_REPUESTO (CODIGO, TIPO)
);
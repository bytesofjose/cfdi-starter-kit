CREATE TABLE folios (
    uuid VARCHAR(36) PRIMARY KEY,
    rfc_emisor VARCHAR(13) NOT NULL,
    rfc_receptor VARCHAR(13) NOT NULL,
    total NUMERIC(19, 2) NOT NULL,
    estado VARCHAR(32) NOT NULL,
    xml_content TEXT NOT NULL,
    creado_en TIMESTAMP WITH TIME ZONE NOT NULL,
    motivo_cancelacion VARCHAR(8),
    motivo_rechazo VARCHAR(8)
);

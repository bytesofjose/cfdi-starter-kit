package fyi.bytesofjose.cfdi.stamp;

import java.math.BigDecimal;
import java.math.RoundingMode;

public class CfdiXmlBuilder {

    public String build(CfdiRequest request, Rfc emisorRfc, Rfc receptorRfc) {
        String total = request.total().setScale(2, RoundingMode.UNNECESSARY).toPlainString();
        return "<cfdi:Comprobante xmlns:cfdi=\"http://www.sat.gob.mx/cfd/4\" Version=\"4.0\""
                + " FechaEmision=\"" + request.fechaEmision()
                + "\" Moneda=\"MXN\" TipoDeComprobante=\"I\""
                + " SubTotal=\"" + total + "\" Total=\"" + total + "\">"
                + "<cfdi:Emisor Rfc=\"" + emisorRfc.value() + "\"/>"
                + "<cfdi:Receptor Rfc=\"" + receptorRfc.value() + "\"/>"
                + "<cfdi:Conceptos>"
                + "<cfdi:Concepto ClaveProdServ=\"01010101\" Cantidad=\"1\""
                + " ClaveUnidad=\"H87\" Descripcion=\"" + escape(request.concepto()) + "\""
                + " ValorUnitario=\"" + total + "\" Importe=\"" + total + "\"/>"
                + "</cfdi:Conceptos></cfdi:Comprobante>";
    }

    private String escape(String value) {
        return value.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("'", "&apos;");
    }
}

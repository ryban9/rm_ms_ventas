package ec.rmdetalles.ventas.service;

import ec.rmdetalles.ventas.api.VentaResponse;
import ec.rmdetalles.ventas.config.NegocioContext;
import org.apache.pdfbox.pdmodel.*;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
public class VentaPdfService {
    private final VentaService ventas;
    private final JdbcTemplate jdbc;
    public VentaPdfService(VentaService ventas,JdbcTemplate jdbc){this.ventas=ventas;this.jdbc=jdbc;}

    @Transactional(readOnly=true)
    public byte[] generar(UUID id) throws IOException {
        VentaResponse venta=ventas.obtener(id); // Valida negocio e identificador antes de generar.
        UUID negocio=NegocioContext.getRequired();
        String nombre=jdbc.queryForObject("SELECT nombre FROM rm_detalles.negocios WHERE id=?",String.class,negocio);
        String cliente="Sin cliente asociado";
        if(venta.clienteId()!=null){
            var nombres=jdbc.queryForList("SELECT nombres FROM rm_detalles.clientes WHERE id=? AND negocio_id=?",String.class,venta.clienteId(),negocio);
            cliente=nombres.isEmpty()?venta.clienteId().toString():nombres.getFirst();
        }
        try(PDDocument documento=new PDDocument();ByteArrayOutputStream salida=new ByteArrayOutputStream()){
            documento.getDocumentInformation().setTitle("Comprobante interno de venta "+id);
            documento.getDocumentInformation().setAuthor(nombre);
            try(Escritor pdf=new Escritor(documento,nombre,id.toString(),venta.anulada())){
                if(venta.anulada()){
                    pdf.linea("ANULADA - NO SUMAR COMO VENTA VIGENTE",true,12);
                    pdf.linea("Motivo: "+venta.motivoAnulacion(),false,10);
                    if(venta.anuladaEn()!=null)pdf.linea("Anulada el: "+venta.anuladaEn().atZoneSameInstant(ZoneId.of("America/Guayaquil")).format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm")),false,10);
                }
                if(venta.ventaOrigenId()!=null)pdf.linea("Correccion de la venta: "+venta.ventaOrigenId(),true,10);
                pdf.linea("Fecha: "+venta.fechaVenta().atZoneSameInstant(ZoneId.of("America/Guayaquil")).format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm"))+" (Ecuador)",false,10);
                pdf.linea("Cliente: "+cliente,true,11);
                if(venta.clienteId()!=null)pdf.linea("Referencia del cliente: "+venta.clienteId(),false,9);
                if(venta.pedidoId()!=null)pdf.linea("Pedido: "+venta.pedidoId(),false,9);
                pdf.linea("Metodo de pago: "+(venta.metodoPago()==null?"Sin especificar":venta.metodoPago()),false,10);
                pdf.espacio(16);pdf.cabeceraTabla();
                for(var detalle:venta.detalles())pdf.detalle(detalle.descripcion(),detalle.cantidad(),detalle.precioUnitario(),detalle.totalLinea());
                pdf.espacio(16);
                pdf.importe("Subtotal de detalles (precios ingresados)",venta.subtotal(),false);
                pdf.importe("Descuento promocional",venta.descuentoPromocional(),false);
                pdf.importe("Descuento manual",venta.descuentoManual(),false);
                pdf.importe(venta.envioGratis()?"Entrega a domicilio - GRATIS":"Costo de entrega",venta.costoEnvio(),false);
                for(var promocion:venta.promociones())pdf.linea("Promocion aplicada: "+promocion.titulo()+". Ahorro USD "+promocion.monto().toPlainString(),false,9);
                if("DOMICILIO".equals(venta.tipoEntrega())){
                    pdf.linea("Entrega: "+venta.ciudadEntrega(),false,10);
                    pdf.linea("Direccion: "+venta.direccionEntrega(),false,10);
                }
                if(venta.aplicaIva()){
                    pdf.importe("Base sin IVA, despues del descuento",venta.baseImponible(),false);
                    pdf.importe("IVA incluido ("+venta.tarifaIva().stripTrailingZeros().toPlainString()+" %)",venta.importeIva(),false);
                }else pdf.linea("IVA no desglosado en este comprobante interno.",false,10);
                pdf.importe("TOTAL USD",venta.total(),true);
                if(venta.observaciones()!=null&&!venta.observaciones().isBlank()){
                    pdf.espacio(18);pdf.linea("Observaciones",true,11);pdf.linea(venta.observaciones(),false,10);
                }
                pdf.espacio(18);
                pdf.linea("Comprobante interno. Sin validez tributaria. No es factura ni RIDE autorizado por el SRI.",true,9);
            }
            documento.save(salida);return salida.toByteArray();
        }
    }

    private static class Escritor implements AutoCloseable {
        private final PDDocument documento;
        private final String nombre,id;
        private final boolean anulada;
        private final PDFont normal=new PDType1Font(Standard14Fonts.FontName.HELVETICA);
        private final PDFont negrita=new PDType1Font(Standard14Fonts.FontName.HELVETICA_BOLD);
        private PDPageContentStream contenido;
        private float y;
        private int pagina;
        Escritor(PDDocument documento,String nombre,String id,boolean anulada)throws IOException{this.documento=documento;this.nombre=nombre;this.id=id;this.anulada=anulada;nuevaPagina();}
        private void nuevaPagina()throws IOException{
            if(contenido!=null)contenido.close();
            PDPage hoja=new PDPage(PDRectangle.A4);documento.addPage(hoja);pagina++;
            contenido=new PDPageContentStream(documento,hoja);
            contenido.setNonStrokingColor(new Color(155,57,99));contenido.addRect(0,hoja.getMediaBox().getHeight()-14,hoja.getMediaBox().getWidth(),14);contenido.fill();
            float cabecera=792;
            for(String linea:envolver(nombre,499,16,negrita)){escribir(linea,48,cabecera,true,16);cabecera-=20;}
            escribir(anulada?"COMPROBANTE INTERNO - VENTA ANULADA":"COMPROBANTE INTERNO DE VENTA",48,cabecera-5,true,11);
            escribir("Venta: "+id,48,cabecera-25,false,9);
            escribir("SIN VALIDEZ TRIBUTARIA - NO ES FACTURA SRI",48,30,true,8);
            escribir("Pagina "+pagina,490,30,false,8);y=cabecera-53;
        }
        private String texto(String valor){
            StringBuilder resultado=new StringBuilder();
            (valor==null?"":valor).codePoints().forEach(cp->{
                String letra=new String(Character.toChars(cp));
                if(cp=='\n'){resultado.append('\n');return;}
                if(Character.isISOControl(cp)){resultado.append(' ');return;}
                try{normal.encode(letra);resultado.append(letra);}catch(Exception ex){resultado.append('?');}
            });return resultado.toString();
        }
        private List<String> envolver(String valor,float ancho,float tamano,PDFont fuente)throws IOException{
            List<String> lineas=new ArrayList<>();
            for(String parrafo:texto(valor).split("\n",-1)){
                StringBuilder linea=new StringBuilder();
                for(int i=0;i<parrafo.length();i++){
                    char letra=parrafo.charAt(i);
                    if(linea.length()>0&&fuente.getStringWidth(linea.toString()+letra)/1000*tamano>ancho){lineas.add(linea.toString());linea.setLength(0);}
                    linea.append(letra);
                }lineas.add(linea.toString());
            }return lineas;
        }
        private void escribir(String valor,float x,float altura,boolean bold,float size)throws IOException{
            contenido.setNonStrokingColor(new Color(73,49,61));contenido.beginText();contenido.setFont(bold?negrita:normal,size);contenido.newLineAtOffset(x,altura);contenido.showText(texto(valor));contenido.endText();
        }
        private void asegurar(float altura)throws IOException{if(y-altura<65)nuevaPagina();}
        void espacio(float altura)throws IOException{asegurar(altura);y-=altura;}
        void linea(String valor,boolean bold,float size)throws IOException{
            for(String linea:envolver(valor,499,size,bold?negrita:normal)){asegurar(size+6);escribir(linea,48,y,bold,size);y-=size+6;}
        }
        void cabeceraTabla()throws IOException{
            asegurar(28);escribir("Detalle",48,y,true,10);escribir("Cant.",340,y,true,10);escribir("P. unitario",395,y,true,10);escribir("Importe",490,y,true,10);y-=23;
        }
        void detalle(String descripcion,int cantidad,BigDecimal precio,BigDecimal total)throws IOException{
            var lineas=envolver(descripcion,276,10,normal);
            boolean primera=true;
            for(String linea:lineas){
                if(y-18<65){nuevaPagina();cabeceraTabla();}
                escribir(linea,48,y,false,10);
                if(primera){escribir(String.valueOf(cantidad),340,y,false,10);derecha(precio,475,y,false,9);derecha(total,547,y,false,9);primera=false;}
                y-=16;
            }y-=9;
        }
        private void derecha(BigDecimal importe,float x,float altura,boolean bold,float size)throws IOException{
            String valor=importe.setScale(2).toPlainString();PDFont fuente=bold?negrita:normal;
            escribir(valor,x-fuente.getStringWidth(valor)/1000*size,altura,bold,size);
        }
        void importe(String titulo,BigDecimal importe,boolean total)throws IOException{
            asegurar(24);escribir(titulo,48,y,total,total?12:10);derecha(importe,547,y,total,total?14:11);y-=total?28:22;
        }
        public void close()throws IOException{if(contenido!=null)contenido.close();}
    }
}

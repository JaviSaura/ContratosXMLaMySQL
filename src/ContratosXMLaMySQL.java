import java.io.File;
import java.sql.*;
import javax.xml.parsers.*;
import javax.xml.transform.*;
import javax.xml.transform.dom.DOMSource;
import javax.xml.transform.stream.StreamResult;
import org.w3c.dom.*;

public class ContratosXMLaMySQL {

    // Datos de conexión a MySQL
    private static final String URL = "jdbc:mysql://localhost:3306/contratos?useSSL=false&serverTimezone=UTC";
    private static final String USER = "root";
    private static final String PASSWORD = "Developro@88";

    public static void main(String[] args) {
        try {

            // Conexión a la base de datos
            Connection conn = DriverManager.getConnection(URL, USER, PASSWORD);

            // Lectura del XML de entrada
            File xmlEntrada = new File("C:/Users/dinos/Downloads/contratos.xml");
            DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
            DocumentBuilder builder = factory.newDocumentBuilder();
            Document doc = builder.parse(xmlEntrada);
            doc.getDocumentElement().normalize();

            NodeList contratos = doc.getElementsByTagName("contrato");

            // Preparar inserción en MySQL
            String sql = "INSERT INTO contratos_menores (organo, objeto, adjudicatario, importe, fecha, tipo_contrato) VALUES (?, ?, ?, ?, ?, ?)";
            PreparedStatement ps = conn.prepareStatement(sql);

            // Crear documento XML de salida
            Document docSalida = builder.newDocument();
            Element rootSalida = docSalida.createElement("contratos");
            docSalida.appendChild(rootSalida);

            for (int i = 0; i < contratos.getLength(); i++) {
                Element contrato = (Element) contratos.item(i);

                String organo = getTagValue(contrato, "organoContratacion");
                String objeto = getTagValue(contrato, "objetoContrato");
                String adjudicatario = getTagValue(contrato, "adjudicatario");
                String importeStr = getTagValue(contrato, "importe");
                String fecha = getTagValue(contrato, "fechaAdjudicacion");
                String tipoContrato = getTagValue(contrato, "tipoContrato");

                double importe = 0.0;
                if (importeStr != null && !importeStr.isEmpty()) {
                    try {
                        // Limpiar la cadena: quitar símbolo de euro y espacios
                        String limpio = importeStr.replace(",", ".").replace("€", "").trim();
                        importe = Double.parseDouble(limpio);
                    } catch (NumberFormatException e) {
                        importe = 0.0; // valor por defecto si no se puede convertir
                        System.out.println("Importe no válido: " + importeStr + " en contrato " + (i+1));
                    }
                }

                // Insertar en MySQL
                ps.setString(1, organo);
                ps.setString(2, objeto);
                ps.setString(3, adjudicatario);
                ps.setDouble(4, importe);
                ps.setString(5, fecha);
                ps.setString(6, tipoContrato);
                ps.executeUpdate();

                // Crear contrato para XML de salida (SIN tipoContrato)
                Element contratoSalida = docSalida.createElement("contrato");
                crearElemento(docSalida, contratoSalida, "organoContratacion", organo);
                crearElemento(docSalida, contratoSalida, "objetoContrato", objeto);
                crearElemento(docSalida, contratoSalida, "adjudicatario", adjudicatario);
                crearElemento(docSalida, contratoSalida, "importe", String.valueOf(importe));
                crearElemento(docSalida, contratoSalida, "fechaAdjudicacion", fecha);

                rootSalida.appendChild(contratoSalida);
            }


            // Guardar XML de salida
            Transformer transformer = TransformerFactory.newInstance().newTransformer();
            transformer.setOutputProperty(OutputKeys.INDENT, "yes");
            transformer.transform(new DOMSource(docSalida), new StreamResult(new File("contratos_sin_tipo.xml")));

            ps.close();
            conn.close();

            System.out.println("Proceso finalizado correctamente.");
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    // Metodo para obtener texto de una etiqueta
    private static String getTagValue(Element parent, String tag) {
        NodeList nl = parent.getElementsByTagName(tag);
        if (nl.getLength() > 0 && nl.item(0) != null) {
            return nl.item(0).getTextContent();
        }
        return null;
    }

    // Metodo para crear elementos XML
    private static void crearElemento(Document doc, Element parent, String nombre, String valor) {
        if (valor != null) {
            Element e = doc.createElement(nombre);
            e.setTextContent(valor);
            parent.appendChild(e);
        }
    }
}

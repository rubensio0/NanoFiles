package es.um.redes.nanoFiles.tcp.message;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.List;

import es.um.redes.nanoFiles.util.FileInfo;

public class PeerMessageTest {
	public static void main(String[] args) {
	    try {
	        // 1. CREAMOS el mensaje (un objeto Java)
	        // Queremos pedir un fichero cuyo hash empieza por "abcd"
	        PeerMessage msgOut = new PeerMessage(PeerMessageOps.OP_DOWNLOAD_REQ, "abcd");

	        // 2. ESCRIBIMOS el mensaje a un fichero (Serialización)
	        // Esto simula enviar el mensaje por el socket
	        System.out.println("Escribiendo mensaje de tipo DOWNLOAD_REQ...");
	        FileOutputStream fos = new FileOutputStream("mensaje_test.bin");
	        DataOutputStream dos = new DataOutputStream(fos);
	        msgOut.writeMessageToOutputStream(dos);
	        dos.close();

	        // 3. LEEMOS el mensaje desde el fichero (Deserialización)
	        // Esto simula recibir el mensaje en el otro extremo
	        System.out.println("Leyendo mensaje desde el fichero...");
	        FileInputStream fis = new FileInputStream("mensaje_test.bin");
	        DataInputStream dis = new DataInputStream(fis);
	        PeerMessage msgIn = PeerMessage.readMessageFromInputStream(dis);
	        dis.close();

	        // 4. VERIFICAMOS
	        if (msgIn.getOpcode() == PeerMessageOps.OP_DOWNLOAD_REQ) {
	            System.out.println("¡Opcode correcto!");
	            // IMPORTANTE: Tienes que tener el método getHash() en PeerMessage
	            if ("abcd".equals(msgIn.getHashSubstring())) {
	                System.out.println("¡CONTENIDO CORRECTO! El hash coincide.");
	            }
	        }
	    } catch (Exception e) {
	        e.printStackTrace();
	    }
	 // --- PROBANDO LA LISTA DE FICHEROS ---
	    System.out.println("\n--- Test 2: OP_FILE_LIST ---");

	    try {
	        // 1. Creamos la lista con el constructor de 4 parámetros que descubrimos antes
	        List<FileInfo> listaEnvio = new java.util.ArrayList<>();
	        listaEnvio.add(new FileInfo("hash111", "foto.jpg", 1024L, "path/foto.jpg"));
	        listaEnvio.add(new FileInfo("hash222", "apuntes.pdf", 50000L, "path/apuntes.pdf"));

	        // 2. Creamos el mensaje
	        PeerMessage msgOutList = new PeerMessage(PeerMessageOps.OP_FILE_LIST, listaEnvio);

	        // 3. Escribimos al fichero (dentro de try para evitar errores de IOException)
	        FileOutputStream fos = new FileOutputStream("test_list.bin");
	        DataOutputStream dos = new DataOutputStream(fos);
	        msgOutList.writeMessageToOutputStream(dos);
	        dos.close();
	        System.out.println("Mensaje de lista escrito en fichero.");

	        // 4. Leemos del fichero
	        FileInputStream fis = new FileInputStream("test_list.bin");
	        DataInputStream dis = new DataInputStream(fis);
	        PeerMessage msgInList = PeerMessage.readMessageFromInputStream(dis);
	        dis.close();

	        // 5. Verificamos los datos recuperados
	        if (msgInList.getOpcode() == PeerMessageOps.OP_FILE_LIST) {
	            List<FileInfo> listaRecibida = msgInList.getFileList();
	            if (listaRecibida != null && listaRecibida.size() == 2) {
	                System.out.println("¡ÉXITO! Lista recuperada con " + listaRecibida.size() + " ficheros.");
	                System.out.println("Fichero 1: " + listaRecibida.get(0).fileName + " (Hash: " + listaRecibida.get(0).fileHash + ")");
	                System.out.println("Fichero 2: " + listaRecibida.get(1).fileName + " (Hash: " + listaRecibida.get(1).fileHash + ")");
	            } else {
	                System.err.println("ERROR: La lista está vacía o es nula.");
	            }
	        }

	    } catch (IOException e) {
	        System.err.println("Error de entrada/salida: " + e.getMessage());
	        e.printStackTrace();
	    }
	}
}

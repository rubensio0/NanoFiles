package es.um.redes.nanoFiles.udp.client;

import java.io.IOException;
import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.SocketException;
import java.net.SocketTimeoutException;
import java.util.Map;
import java.util.Arrays;
import java.util.LinkedHashMap;
import es.um.redes.nanoFiles.tcp.client.NFConnector;

import es.um.redes.nanoFiles.application.NanoFiles;
import es.um.redes.nanoFiles.udp.message.DirMessage;
import es.um.redes.nanoFiles.udp.message.DirMessageOps;
import es.um.redes.nanoFiles.util.FileInfo;

/**
 * Cliente con métodos de consulta y actualización específicos del directorio
 */
public class DirectoryConnector {
	/**
	 * Puerto en el que atienden los servidores de directorio
	 */
	private static final int DIRECTORY_PORT = 6868;
	/**
	 * Tiempo máximo en milisegundos que se esperará a recibir una respuesta por el
	 * socket antes de que se deba lanzar una excepción SocketTimeoutException para
	 * recuperar el control
	 */
	private static final int TIMEOUT = 1000;
	/**
	 * Número de intentos máximos para obtener del directorio una respuesta a una
	 * solicitud enviada. Cada vez que expira el timeout sin recibir respuesta se
	 * cuenta como un intento.
	 */
	private static final int MAX_NUMBER_OF_ATTEMPTS = 5;

	/**
	 * Socket UDP usado para la comunicación con el directorio
	 */
	private DatagramSocket socket;
	/**
	 * Dirección de socket del directorio (IP:puertoUDP)
	 */
	private InetSocketAddress directoryAddress;
	/**
	 * Nombre/IP del host donde se ejecuta el directorio
	 */
	private String directoryHostname;





	public static class DownloadedFile {
		public final String filename;
		public final long filesize;
		public final byte[] data;
		public final String filehash;

		public DownloadedFile(String filename, long fsize, byte[] data, String filehash) {
			this.filename = filename;
			this.filesize = fsize;
			this.data = data;
			this.filehash = filehash;
		}
	}

	public DirectoryConnector(String hostname) throws IOException {
		// Guardamos el string con el nombre/IP del host
		directoryHostname = hostname;
		
		InetAddress serverIP = InetAddress.getByName(hostname);
		directoryAddress = new InetSocketAddress(serverIP, DIRECTORY_PORT);

		socket = new DatagramSocket();
	}

	/**
	 * Método para enviar y recibir datagramas al/del directorio
	 * 
	 * @param requestData los datos a enviar al directorio (mensaje de solicitud)
	 * @return los datos recibidos del directorio (mensaje de respuesta)
	 */
	private byte[] sendAndReceiveDatagrams(byte[] requestData) {
		// Accedemos a la constante a través de la clase DirMessage
		byte[] responseData = new byte[DirMessage.PACKET_MAX_SIZE];
		byte[] response = null;

		try {
			// Establecemos el tiempo de espera máximo para la recepción
			socket.setSoTimeout(TIMEOUT);
			
			// Creamos el paquete de envío con la dirección del servidor de directorio
			DatagramPacket packetToSend = new DatagramPacket(requestData, requestData.length, 
					this.directoryAddress);
			
			// Creamos el paquete para recibir la respuesta
			DatagramPacket packetToReceive = new DatagramPacket(responseData, responseData.length);

			int attempts = 0;
			boolean received = false;

			// Bucle de reintentos
			while (attempts < MAX_NUMBER_OF_ATTEMPTS && !received) {
				try {
					// Enviamos el datagrama
					socket.send(packetToSend);
					System.out.println("* Sent datagram to directory (attempt " + (attempts + 1) + ")");

					// Intentamos recibir la respuesta
					socket.receive(packetToReceive);
					
					// Si llegamos aquí, hemos recibido algo
					received = true;
					// Ajustamos el array al tamaño real de los datos recibidos
					response = Arrays.copyOfRange(packetToReceive.getData(), 0, packetToReceive.getLength());
					
				} catch (SocketTimeoutException e) {
					// Captura del timeout: si expira, incrementamos intentos y reintentamos
					attempts++;
					System.err.println("* Timeout expired. Retrying... (" + attempts + "/" + MAX_NUMBER_OF_ATTEMPTS + ")");
				}
			}

			if (!received) {
				System.err.println("* Error: Maximum number of attempts reached. Directory is unreachable.");
			}

		} catch (IOException e) {
			System.err.println("* Socket I/O error: " + e.getMessage());
		}

		return response;
	}

	/**
	 * Método para probar la comunicación con el directorio mediante el envío y
	 * recepción de mensajes sin formatear ("en crudo")
	 * 
	 * @return verdadero si se ha enviado un datagrama y recibido una respuesta
	 */
	public boolean testSendAndReceive() {
		boolean success = false;

		byte[] mensaje = "ping".getBytes();
		byte[] respuesta = sendAndReceiveDatagrams(mensaje);
		if(respuesta!=null) {
			String receivedMessage = new String(respuesta, 0, respuesta.length);
			System.out.println("Receiving..."+receivedMessage);
			if (receivedMessage.startsWith("pingok"))
				success = true;
		}
		return success;
	}

	public String getDirectoryHostname() {
		return directoryHostname;
	}

	/**
	 * Método para "hacer ping" al directorio, comprobar que está operativo y que
	 * usa un protocolo compatible. Este método no usa mensajes bien formados.
	 * 
	 * @return Verdadero si
	 */
	public boolean pingDirectoryRaw() {
		boolean success = false;
		/*
		 * Basándose en el código de
		 * "testSendAndReceive", contactamos con el directorio, enviándole nuestro
		 * PROTOCOL_ID (ver clase NanoFiles). Se usan mensajes "en crudo" (sin un
		 * formato bien definido) para la comunicación.
		 * 
		 * PASOS: 1.Creamos el mensaje a enviar (String "ping&protocolId"). 2.Creamos un
		 * datagrama con los bytes en que se codifica la cadena : 3.Enviamos datagrama y
		 * recibir una respuesta (sendAndReceiveDatagrams). : 4. Comprobamos si la cadena
		 * recibida en el datagrama de respuesta es "welcome", imprimimos si éxito o
		 * fracaso. 5.Devolvemos éxito/fracaso de la operación.
		 */
		
		
	    // 1. Construir el mensaje String
	    String messageString = "ping&" + NanoFiles.PROTOCOL_ID;

	    // 2. Convertir el String a un array de bytes
	    // Es importante usar getBytes() para que el socket pueda enviarlo
	    byte[] messageBytes = messageString.getBytes();

	    // 3. Enviar los bytes y recibir la respuesta (que también vendrá en bytes)
	    byte[] responseBytes = sendAndReceiveDatagrams(messageBytes);

	    // 4. Analizar la respuesta si no es nula
	    if (responseBytes != null) {
	        // Convertimos los bytes recibidos de vuelta a String para comparar
	        String responseString = new String(responseBytes).trim();

	        if (responseString.equals("welcome")) {
	            System.out.println("* Ping exitoso: Bienvenido al directorio.");
	            success = true;
	        } else {
	            System.err.println("* Error: El directorio respondió: " + responseString);
	        }
	    } else {
	        System.err.println("* Error: No se recibió respuesta del directorio (Timeout).");
	    }

	    return success;
	}

	/**
	 * Método para "hacer ping" al directorio, comprobar que está operativo y que es
	 * compatible.
	 * 
	 * @return Verdadero si el directorio está operativo y es compatible
	 */
	public boolean pingDirectory() {
		boolean success = false;
		/*
		 * Hacer ping al directorio 1.Crear el mensaje a
		 * enviar (objeto DirMessage) con atributos adecuados (operation, etc.) 
		 * 2.Convertir el objeto DirMessage a enviar a un string (método toString)
		 * 3.Crear un datagrama con los bytes en que se codifica la cadena : 4.Enviar
		 * datagrama y recibir una respuesta (sendAndReceiveDatagrams). : 5.Convertir
		 * respuesta recibida en un objeto DirMessage (método DirMessage.fromString)
		 * 6.Extraer datos del objeto DirMessage y procesarlos 7.Devolver éxito/fracaso
		 * de la operación
		 */

		DirMessage msgPing = new DirMessage(DirMessageOps.OPERATION_PING);
		msgPing.setProtocolID(NanoFiles.PROTOCOL_ID);
		
		String msgPingStr = msgPing.toString();
		byte[] requestData = msgPingStr.getBytes();
		byte[] response = sendAndReceiveDatagrams(requestData);
		if(response != null) {
			String receiveData = new String(response, 0, response.length);
			DirMessage receivedMsg = DirMessage.fromString(receiveData);
			if (receivedMsg != null && DirMessageOps.OPERATION_PING_OK.equals(receivedMsg.getOperation())) {
	            success = true;
	            System.out.println("* Ping successful: Protocol compatible.");
	        } else {
	            System.err.println("* Ping failed: Incompatible protocol or invalid response.");
	        }
		}

		return success;
	}

	/**
	 * Método para dar de alta como servidor de ficheros en el puerto indicado.
	 * 
	 * @param serverPort El puerto TCP en el que este peer sirve ficheros a otros
	 * @return Verdadero si el directorio tiene registrado a este peer como servidor
	 *         y acepta la lista de ficheros, falso en caso contrario.
	 */
	public boolean registerFileServer(int serverPort) {
		boolean success = false;

		// 
		// 1. Creamos el mensaje de registro con Nick y Puerto
	    DirMessage msg = new DirMessage(DirMessageOps.OPERATION_SERVE, NanoFiles.peerNickname, serverPort);
	    
	    // 2. IMPORTANTE: Le pasamos nuestra lista de ficheros local (la que lee de la carpeta nf-shared)
	    msg.setFileList(NanoFiles.db.getFiles());
	    
	    // 3. Enviamos
	    byte[] response = sendAndReceiveDatagrams(msg.toString().getBytes());
	    
	    if (response != null) {
	        DirMessage resMsg = DirMessage.fromString(new String(response));
	        if (resMsg != null && resMsg.getOperation().equals(DirMessageOps.OPERATION_SERVE_OK)) {
	            return true;
	        }
	    }
	    return false;
	}

	/**
	 * Método para obtener la lista de ficheros alojados en el directorio. Para cada
	 * fichero se debe obtener un objeto FileInfo con nombre, tamaño y hash.
	 * 
	 * @return Los ficheros disponibles en el directorio, o null si el directorio no
	 *         pudo satisfacer nuestra solicitud
	 */
	public FileInfo[] getFileList() {
		DirMessage msg = new DirMessage(DirMessageOps.OPERATION_DIR_FILES);
	    byte[] responseBytes = sendAndReceiveDatagrams(msg.toString().getBytes());
	    
	    if (responseBytes != null) {
	        DirMessage resMsg = DirMessage.fromString(new String(responseBytes));
	        // Verificamos que el mensaje y la lista no sean null
	        if (resMsg != null && resMsg.getFileList() != null) {
	            return resMsg.getFileList();
	        }
	    }
	    // Si algo falla, devolvemos un array vacío en lugar de null para no romper printToSysout
	    return new FileInfo[0];
	}

	public Map<String, InetSocketAddress> getPeerList() {
		Map<String, InetSocketAddress> peers = new LinkedHashMap<String, InetSocketAddress>();
		DirMessage msg = new DirMessage(DirMessageOps.OPERATION_PEER_LIST);
	    byte[] response = sendAndReceiveDatagrams(msg.toString().getBytes());
	    
	    if (response != null) {
	        DirMessage responseMsg = DirMessage.fromString(new String(response));
	        // Aquí deberás extraer el mapa de peers del mensaje 
	        if (responseMsg != null && responseMsg.getPeerList() != null) {
	            peers.putAll(responseMsg.getPeerList());
	        }
	    }


		return peers;
	}

	public Map<String, InetSocketAddress[]> searchFilesByHash(String hashSubstring) {
		 Map<String, InetSocketAddress[]> results = new LinkedHashMap<>();
		    Map<String, InetSocketAddress> peers = this.getPeerList();

		    for (Map.Entry<String, InetSocketAddress> entry : peers.entrySet()) {
		        try {
		            NFConnector connector = new NFConnector(entry.getValue());
		            FileInfo[] files = connector.getAndPrintFileList();
		            connector.close();
		            if (files != null && FileInfo.lookupHashSubstring(files, hashSubstring).length > 0) {
		                results.put(entry.getKey(), new InetSocketAddress[]{ entry.getValue() });
		            }
		        } catch (IOException e) {
		            System.err.println("* Could not reach peer " + entry.getKey());
		        }
		    }
		    return results;
	}


	public DownloadedFile downloadFileFromDirectory(String hashSubstring) {
		
		
		DirMessage msg = new DirMessage(DirMessageOps.OPERATION_DOWNLOAD);
        msg.setHash(hashSubstring); // Requiere setHash en DirMessage
        
        byte[] response = sendAndReceiveDatagrams(msg.toString().getBytes());
        if (response != null) {
            DirMessage resMsg = DirMessage.fromString(new String(response));
            if (resMsg != null && resMsg.getOperation().equals(DirMessageOps.OPERATION_DOWNLOAD_OK)) {
                return new DownloadedFile(resMsg.getFilename(), resMsg.getFilesize(), resMsg.getData(), resMsg.getHash());
            }
        }
        return null;
	}

	/**
	 * Método para darse de baja como servidor de ficheros.
	 * 
	 * @return Verdadero si el directorio tiene registrado a este peer como servidor
	 *         y ha dado de baja sus ficheros.
	 */
	public boolean unregisterFileServer() {
		

		DirMessage msg = new DirMessage(DirMessageOps.OPERATION_UNSERVE);
        msg.setNickname(NanoFiles.peerNickname);
        
        byte[] response = sendAndReceiveDatagrams(msg.toString().getBytes());
        if (response != null) {
            DirMessage resMsg = DirMessage.fromString(new String(response));
            return (resMsg != null && resMsg.getOperation().equals(DirMessageOps.OPERATION_UNSERVE_OK));
        }
        return false;


		
	}

	    
	  



}


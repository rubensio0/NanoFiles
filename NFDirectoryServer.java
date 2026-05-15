package es.um.redes.nanoFiles.udp.server;

import java.io.File;
import java.io.IOException;
import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.InetSocketAddress;
import java.net.SocketException;
import java.util.LinkedHashMap;

import es.um.redes.nanoFiles.application.NanoFiles;
import es.um.redes.nanoFiles.udp.message.DirMessage;
import es.um.redes.nanoFiles.udp.message.DirMessageOps;
import es.um.redes.nanoFiles.util.FileInfo;
import es.um.redes.nanoFiles.util.NickGenerator;

public class NFDirectoryServer {
	/**
	 * Número de puerto UDP en el que escucha el directorio
	 */
	public static final int DIRECTORY_PORT = 6868;
	private static final int MAX_MSG_SIZE_BYTES = DirMessage.PACKET_MAX_SIZE;

	/**
	 * Socket de comunicación UDP con el cliente UDP (DirectoryConnector)
	 */
	private DatagramSocket socket = null;
	/*
	 * Añadimos aquí como atributos las estructuras de datos que sean necesarias
	 * para mantener en el directorio cualquier información necesaria para la
	 * funcionalidad del sistema nanoFilesP2P: ficheros alojados, servidores
	 * registrados, etc.
	 */
	/**
	 * Lista de ficheros alojados en el directorio.
	 */
	private FileInfo[] directoryFiles;
	/**
	 * Lista de servidores registrados (IP, puerto TCP).
	 */
	private LinkedHashMap<String, InetSocketAddress> registeredPeers;
	
	private String directoryFilesPath;

	/**
	 * Probabilidad de descartar un mensaje recibido en el directorio (para simular
	 * enlace no confiable y testear el código de retransmisión)
	 */
	private double messageDiscardProbability;

	public NFDirectoryServer(double corruptionProbability, String directoryFilesPath) throws SocketException {
		/*
		 * Guardar la probabilidad de pérdida de datagramas (simular enlace no
		 * confiable)
		 */
		messageDiscardProbability = corruptionProbability;
		/*
		 * Cargar los ficheros del directorio compartido.
		 */
		File dir = new File(directoryFilesPath);
		if (!dir.exists()) {
			dir.mkdirs();
		}
		
		directoryFiles = FileInfo.loadFilesFromFolder(directoryFilesPath);
		this.directoryFilesPath = directoryFilesPath;
		System.out.println("* Directory loaded " + directoryFiles.length + " files from " + directoryFilesPath);
		/*
		 * Inicializar el atributo socket: Crear un socket
		 * UDP ligado al puerto especificado por el argumento directoryPort en la
		 * máquina local,
		 */
		/*
		 * Inicializar atributos que mantienen el estado del
		 * servidor de directorio: peers registrados, etc.)
		 */
		socket = new DatagramSocket(DIRECTORY_PORT);
		registeredPeers = new LinkedHashMap<String, InetSocketAddress>();



		if (NanoFiles.testModeUDP) {
			if (socket == null) {
				System.err.println("[testMode] NFDirectoryServer: code not yet fully functional.\n"
						+ "Check that all TODOs in its constructor and 'run' methods have been correctly addressed!");
				System.exit(-1);
			}
		}
	}

	public DatagramPacket receiveDatagram() throws IOException {
		DatagramPacket datagramReceivedFromClient = null;
	    boolean datagramReceived = false;
	    
	    // Crear un búfer para recibir datagramas
	    byte[] recvBuf = new byte[MAX_MSG_SIZE_BYTES];
	    
	    while (!datagramReceived) {
	        //  Crear un datagrama asociado al búfer
	        datagramReceivedFromClient = new DatagramPacket(recvBuf, recvBuf.length);
	        
	        // Recibimos a través del socket un datagrama
	        socket.receive(datagramReceivedFromClient);

	        // Si el socket está bien configurado, receive no devolverá null, 
	        // pero lanzará IOException si hay problemas.
	        if (datagramReceivedFromClient.getAddress() == null) {
	            System.err.println("[testMode] NFDirectoryServer.receiveDatagram: code not yet fully functional.");
	            System.exit(-1);
	        } else {
	            // Simulación de canal no confiable
	            double rand = Math.random();
	            if (rand < messageDiscardProbability) {
	                System.err.println(
	                        "Directory ignored datagram from " + datagramReceivedFromClient.getSocketAddress());
	            } else {
	                datagramReceived = true;
	            }
	        }
	    }
	    return datagramReceivedFromClient;
	}

	public void runTest() throws IOException {

		System.out.println("[testMode] Directory starting...");

		System.out.println("[testMode] Attempting to receive 'ping' message...");
		DatagramPacket rcvDatagram = receiveDatagram();
		sendResponseTestMode(rcvDatagram);

		System.out.println("[testMode] Attempting to receive 'ping&PROTOCOL_ID' message...");
		rcvDatagram = receiveDatagram();
		sendResponseTestMode(rcvDatagram);
	}

	private void sendResponseTestMode(DatagramPacket pkt) throws IOException {
		/*
		 *  Construir un String partir de los datos recibidos
		 * en el datagrama pkt. A continuación, imprimir por pantalla dicha cadena a
		 * modo de depuración.
		 */
		String messageFromClient = new String(pkt.getData(), 0, pkt.getLength());
		System.out.println("Data received: " + messageFromClient);

		/*
		 * Después, usar la cadena para comprobar que su
		 * valor es "ping"; en ese caso, enviar como respuesta un datagrama con la
		 * cadena "pingok". Si el mensaje recibido no es "ping", se informa del error y
		 * se envía "invalid" como respuesta.
		 */
		
		byte[] response = null;
		
		if (messageFromClient.equals("ping")) {
			response = "pingok".getBytes();
			System.out.println("* [TestMode] Ping básico recibido, respondiendo: " + response);
			
		} else {
			if (messageFromClient.startsWith("ping&")) {
				String protocolId = messageFromClient.substring(5);
				if (protocolId.equals(NanoFiles.PROTOCOL_ID)) {
					response = "welcome".getBytes();
					System.out.println("* [TestMode] Protocolo correcto (" + protocolId + "), respondiendo: " + response);
				} else {
					response = "invalid".getBytes();
					System.out.println("* [TestMode] Protocolo incorrecto (" + protocolId + "), respondiendo: " + response);
				}
			}
			
			
		}
		
		InetSocketAddress clientAddr = (InetSocketAddress) pkt.getSocketAddress();
		DatagramPacket packetToClient = new DatagramPacket(response, response.length, clientAddr);
		socket.send(packetToClient);

		



	}

	public void run() throws IOException {

		System.out.println("Directory starting...");
	    try {
	        while (true) {
	            // 1. Recibimos el paquete
	            DatagramPacket packet = receiveDatagram();
	            
	            // 2. Convertimos a String y limpiamos espacios
	            String msg = new String(packet.getData(), 0, packet.getLength()).trim();
	            System.out.println("Mensaje recibido: " + msg);

	            // 3. Lógica del Ping (Filtro)
	            
	            sendResponse(packet); // Delegamos toda la lógica a la función que usa DirMessage
	        }
	    } catch (IOException e) {
	        System.err.println("Error: " + e.getMessage());
	    }
	}

	private void sendResponse(DatagramPacket pkt) throws IOException {
		/*
		 * Construir String partir de los datos recibidos
		 * en el datagrama pkt. A continuación, imprimir por pantalla dicha cadena a
		 * modo de depuración. Después, usar la cadena para construir un objeto
		 * DirMessage que contenga en sus atributos los valores del mensaje. A partir de
		 * este objeto, se podrá obtener los valores de los campos del mensaje mediante
		 * métodos "getter" para procesar el mensaje y consultar/modificar el estado del
		 * servidor.
		 */
		/*
		 * Una vez construido un objeto DirMessage con el contenido del datagrama
		 * recibido, obtener el tipo de operación solicitada por el mensaje y actuar en
		 * consecuencia, enviando uno u otro tipo de mensaje en respuesta.
		 */
		/*
		 *  Construir un objeto DirMessage (msgToSend) con
		 * la respuesta a enviar al cliente, en función del tipo de mensaje recibido,
		 * leyendo/modificando según sea necesario el "estado" guardado en el servidor
		 * de directorio (atributos files, etc.). Los atributos del objeto DirMessage
		 * contendrán los valores adecuados para los diferentes campos del mensaje a
		 * enviar como respuesta (operation, etc.)
		 */
			/*
			 *  Comprobamos si el protocolId del mensaje del
			 * cliente coincide con el nuestro.
			 */
			/*
			 *  Construimos un mensaje de respuesta que indique
			 * el éxito/fracaso del ping (compatible, incompatible), y lo devolvemos como
			 * resultado del método.
			 */
			/*
			 * Imprimimos por pantalla el resultado de
			 * procesar la petición recibida (éxito o fracaso) con los datos relevantes, a
			 * modo de depuración en el servidor
			 */
		/*
		 * Convertir a String el objeto DirMessage
		 * (msgToSend) con el mensaje de respuesta a enviar, extraer los bytes en que se
		 * codifica el string y finalmente enviarlos en un datagrama
		 */


		// 1. Convertimos el datagrama en un objeto mensaje
		String requestStr = new String(pkt.getData(), 0, pkt.getLength());
	    DirMessage request = DirMessage.fromString(requestStr);

	    if (request == null) return;

	    DirMessage response = null;
	    String op = request.getOperation();

	    switch (op) {

	        case DirMessageOps.OPERATION_PING:
	            // Comprobar compatibilidad de protocolo
	            if (NanoFiles.PROTOCOL_ID.equals(request.getProtocolId())) {
	                response = new DirMessage(DirMessageOps.OPERATION_PING_OK);
	                System.out.println("* Ping OK from compatible client");
	            } else {
	                response = new DirMessage(DirMessageOps.OPERATION_INVALID);
	                System.out.println("* Ping rejected: incompatible protocol");
	            }
	            break;

	        case DirMessageOps.OPERATION_SERVE:
	            // Registrar el peer: guardamos nick -> (IP, puerto TCP)
	        	String nick = request.getNickname();
	            int port = request.getPort();
	            InetSocketAddress peerAddr = new InetSocketAddress(pkt.getAddress(), port);
	            registeredPeers.put(nick, peerAddr);
	            response = new DirMessage(DirMessageOps.OPERATION_SERVE_OK);
	            System.out.println("* Peer registered: " + nick + " @ " + peerAddr);
	            break;

	        case DirMessageOps.OPERATION_PEER_LIST:
	            // Serializar el mapa registeredPeers y enviarlo
	            response = new DirMessage(DirMessageOps.OPERATION_PEER_LIST_OK);
	            response.setPeerList(registeredPeers);
	            System.out.println("* Sending peer list (" + registeredPeers.size() + " peers)");
	            break;

	        case DirMessageOps.OPERATION_DIR_FILES:
	            response = new DirMessage(DirMessageOps.OPERATION_DIR_FILES_OK);
	            response.setFileList(directoryFiles);
	            System.out.println("* Sending file list (" + directoryFiles.length + " files)");
	            break;

	        case DirMessageOps.OPERATION_UNSERVE:
	            String nickToRemove = request.getNickname();
	            registeredPeers.remove(nickToRemove);
	            response = new DirMessage(DirMessageOps.OPERATION_UNSERVE_OK);
	            System.out.println("* Peer unregistered: " + nickToRemove);
	            break;

	        case DirMessageOps.OPERATION_DOWNLOAD:
	            // El cliente pide descargar un fichero del directorio por subcadena de hash
	            String hashSub = request.getHash();
	            FileInfo[] matches = FileInfo.lookupHashSubstring(directoryFiles, hashSub);
	            if (matches != null && matches.length > 0) {
	                FileInfo found = matches[0];
	                try {
	                	java.nio.file.Path filePath = java.nio.file.Paths.get(directoryFilesPath, found.fileName);
	                	byte[] fileBytes = java.nio.file.Files.readAllBytes(filePath.toAbsolutePath());
	                    response = new DirMessage(DirMessageOps.OPERATION_DOWNLOAD_OK);
	                    response.setFilename(found.fileName);
	                    response.setFilesize(found.fileSize);
	                    response.setHash(found.fileHash);
	                    response.setData(fileBytes);
	                    System.out.println("* Sending file: " + found.fileName + " (" + fileBytes.length + " bytes)");
	                } catch (Exception e) {
	                    response = new DirMessage(DirMessageOps.OPERATION_INVALID);
	                    System.err.println("* Error reading file: " + e.getClass().getName() + ": " + e.getMessage());
	                    e.printStackTrace();
	                }
	            } else {
	                response = new DirMessage(DirMessageOps.OPERATION_INVALID);
	                System.out.println("* File not found for hash: " + hashSub);
	            }
	            break;

	        default:
	            response = new DirMessage(DirMessageOps.OPERATION_INVALID);
	            System.out.println("* Unknown operation: " + op);
	    }

	    // Envío único de la respuesta al final
	    if (response != null) {
	        byte[] responseData = response.toString().getBytes();
	        DatagramPacket responsePacket = new DatagramPacket(
	            responseData, responseData.length, pkt.getAddress(), pkt.getPort());
	        socket.send(responsePacket);
	    }
	
	

	


	}
}


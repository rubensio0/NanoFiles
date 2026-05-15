package es.um.redes.nanoFiles.logic;

import java.net.InetSocketAddress;
import java.nio.file.Files;
import java.util.Map;
import java.io.IOException;
import es.um.redes.nanoFiles.tcp.client.NFConnector;
import es.um.redes.nanoFiles.application.NanoFiles;



import es.um.redes.nanoFiles.tcp.server.NFServer;
import es.um.redes.nanoFiles.util.FileInfo;

public class NFControllerLogicP2P {
	// Servidor TCP local para compartir ficheros con otros peers
	private NFServer fileServer = null;
	// Hilo donde se ejecuta el servidor para no bloquear el shell
	private Thread serverThread = null;


	protected NFControllerLogicP2P() {
	}

	/**
	 * Método para ejecutar un servidor de ficheros en segundo plano. Debe arrancar
	 * el servidor en un nuevo hilo creado a tal efecto.
	 * 
	 * @return Verdadero si se ha arrancado en un nuevo hilo con el servidor de
	 *         ficheros, y está a la escucha en un puerto, falso en caso contrario.
	 * 
	 */
	protected boolean startFileServer() {
		boolean serverRunning = false;
		/*
		 * Comprobar que no existe ya un objeto NFServer previamente creado, en cuyo
		 * caso el servidor ya está en marcha.
		 */
		if (fileServer != null) {
			System.err.println("File server is already running");
		} else {
			/*
			 * (Boletín Servidor TCP concurrente) Arrancar servidor en segundo plano
			 * creando un nuevo hilo, comprobar que el servidor está escuchando en un puerto
			 * válido (>0), imprimir mensaje informando sobre el puerto de escucha, y
			 * devolver verdadero. Las excepciones que puedan lanzarse deben ser capturadas
			 * y tratadas en este método. Si se produce una excepción de entrada/salida
			 * (error del que no es posible recuperarse), se debe informar sin abortar el
			 * programa
			 * 
			 */
			try {
				// Instanciamos el servidor TCP
				fileServer = new NFServer();
				
				/*
				 * Arrancamos el servidor en un nuevo hilo (Thread).
				 * Esto permite que el método retorne inmediatamente y el usuario 
				 * pueda seguir usando el Shell mientras el servidor acepta conexiones.
				 */
				serverThread = new Thread(fileServer);
				serverThread.start();

				// Esperamos un momento para asegurar que el socket se ha abierto
				Thread.sleep(100); 

				if (fileServer.getPort() > 0) {
					System.out.println("* File server is listening on TCP port " + fileServer.getPort());
					serverRunning = true;
				}
			} catch (IOException e) {
				System.err.println("* Error starting NFServer: " + e.getMessage());
				fileServer = null;
			} catch (InterruptedException e) {
				e.printStackTrace();
			}




		}
		return serverRunning;

	}

	protected void testTCPServer() {
		assert (NanoFiles.testModeTCP);
		/*
		 * Comprobar que no existe ya un objeto NFServer previamente creado, en cuyo
		 * caso el servidor ya está en marcha.
		 */
		assert (fileServer == null);
		try {

			fileServer = new NFServer(NFServer.PORT);
			/*
			 * (Boletín SocketsTCP) Inicialmente, se creará un NFServer y se ejecutará su
			 * método "test" (servidor minimalista en primer plano, que sólo puede atender a
			 * un cliente conectado). Posteriormente, se desactivará "testModeTCP" para
			 * implementar un servidor en segundo plano, que se ejecute en un hilo
			 * secundario para permitir que este hilo (principal) siga procesando comandos
			 * introducidos mediante el shell.
			 */
			fileServer.test();
			
		} catch (IOException e1) {
			e1.printStackTrace();
			System.err.println("Cannot start the file server");
			fileServer = null;
		}
	}

	public void testTCPClient() {
	    
	    try {
	        // Según el flujo de TCPClient.class, el cliente debe intentar conectar a localhost
	        // usando el puerto definido para el servidor de ficheros.
	        String serverName = "localhost";
	        int port = NFServer.PORT; 

	        System.out.println("[testTCPClient] Attempting to reach server located in " + serverName + ":" + port);
	        
	        // Aquí se instanciaría la lógica similar a la de TCPClient.java para probar la conexión
	        // Ejemplo: Socket socket = new Socket(serverName, port);
	        
	    } catch (Exception e) {
	        System.err.println("[testTCPClient] Error during TCP client test: " + e.getMessage());
	    }
	}

	/**
	 * Método para listar los ficheros de un peer concreto vía TCP e imprimirlos por
	 * pantalla.
	 * 
	 * @param La dirección del peer cuyos ficheros se quiere listar
	 * @return Verdadero si se ha obtenido exitosamente el listado de fichero del
	 *         peer
	 */
	protected boolean listPeerFiles(InetSocketAddress peerAddr) {
	    boolean success = false;
	    try {
	        NFConnector connector = new NFConnector(peerAddr);
	        FileInfo[] files = connector.getAndPrintFileList();
	        if (files != null) {
	            System.out.println("* Files available at peer " + peerAddr + ":");
	            FileInfo.printToSysout(files);
	            success = true;
	        }
	        connector.close();
	    } catch (IOException e) {
	        System.err.println("* Error connecting to peer " + peerAddr + ": " + e.getMessage());
	    }
	    return success;
	}

	/**
	 * Descarga un fichero identificado por subcadena de hash desde uno o varios
	 * peers. Si se pasa "*" como nickname, usa el directorio para localizar los
	 * peers que tienen el hash.
	 */
	protected boolean downloadFromPeers(NFControllerLogicDir dirLogic, String targetPeerNickname,
	        String targetHashSubstring) {
		Map<String, InetSocketAddress> peers = dirLogic.fetchPeerList();

	    InetSocketAddress[] addrList;

	    if ("*".equals(targetPeerNickname)) {
	        // Consultar a cada peer si tiene el fichero
	        java.util.List<InetSocketAddress> withFile = new java.util.ArrayList<>();
	        for (InetSocketAddress addr : peers.values()) {
	            try {
	                NFConnector c = new NFConnector(addr);
	                FileInfo[] files = c.getAndPrintFileList();
	                c.close();
	                if (FileInfo.lookupHashSubstring(files, targetHashSubstring).length > 0) {
	                    withFile.add(addr);
	                }
	            } catch (IOException e) {
	                // peer no disponible, lo ignoramos
	            }
	        }
	        if (withFile.isEmpty()) {
	            System.err.println("* No peers have the requested file.");
	            return false;
	        }
	        addrList = withFile.toArray(new InetSocketAddress[0]);
	    } else {
	        InetSocketAddress addr = peers.get(targetPeerNickname);
	        if (addr == null) {
	            System.err.println("* Peer " + targetPeerNickname + " not found.");
	            return false;
	        }
	        addrList = new InetSocketAddress[]{ addr };
	    }

	    return downloadFileFromServers(addrList, targetHashSubstring);
	}

	/**
	 * Método para descargar un fichero del peer servidor de ficheros
	 * 
	 * @param serverAddressList   La lista de direcciones de los servidores a los
	 *                            que se conectará
	 * @param targetHashSubstring Subcadena del hash del fichero a descargar
	 */
	protected boolean downloadFileFromServers(InetSocketAddress[] serverAddressList, String targetHashSubstring) {
        

        // Conectores TCP solo a los servidores que confirmen el hash
        // pedido, obtener nombre remoto, reservar nombre local sin colisiones, alternar
        // descarga de chunks y verificar hash final. Cerrar los sockets al terminar.
        
		if (serverAddressList == null || serverAddressList.length == 0) {
	        System.err.println("* Cannot start download - No list of server addresses provided");
	        return false;
	    }

	    // 1. Conectar a todos los peers y obtener nombre y tamaño del fichero
	    NFConnector[] connectors = new NFConnector[serverAddressList.length];
	    String remoteFileName = null;
	    long fileSize = -1;

	    for (int i = 0; i < serverAddressList.length; i++) {
	        try {
	            connectors[i] = new NFConnector(serverAddressList[i]);
	            FileInfo[] files = connectors[i].getAndPrintFileList();
	            FileInfo[] matches = FileInfo.lookupHashSubstring(files, targetHashSubstring);
	            if (matches != null && matches.length > 0 && remoteFileName == null) {
	                remoteFileName = matches[0].fileName;
	                fileSize = matches[0].fileSize;
	            }
	            System.out.println("*> Connected to " + serverAddressList[i]);
	        } catch (IOException e) {
	            System.err.println("*> Could not connect to " + serverAddressList[i]);
	            connectors[i] = null;
	        }
	    }

	    if (remoteFileName == null) {
	        System.err.println("* File not found in any peer.");
	        return false;
	    }

	    // 2. Descargar alternando chunks entre peers
	    try {
	        byte[] fullFile = new byte[(int) fileSize];
	        int chunkSize = 65536; // 64KB por chunk
	        long offset = 0;
	        int peerIdx = 0;

	        while (offset < fileSize) {
	            // Buscar siguiente peer disponible
	            NFConnector conn = null;
	            int tried = 0;
	            while (tried < connectors.length) {
	                int idx = peerIdx % connectors.length;
	                peerIdx++;
	                tried++;
	                if (connectors[idx] != null) {
	                    conn = connectors[idx];
	                    break;
	                }
	            }
	            if (conn == null) {
	                System.err.println("* All peers failed during download.");
	                return false;
	            }

	            int toRead = (int) Math.min(chunkSize, fileSize - offset);
	            byte[] chunk = conn.downloadChunk(targetHashSubstring, offset, toRead);

	            if (chunk == null || chunk.length == 0) {
	                System.err.println("*> Peer failed, skipping.");
	                connectors[(peerIdx - 1) % connectors.length] = null;
	                peerIdx--; // reintentamos el mismo offset con otro peer
	                continue;
	            }

	            System.arraycopy(chunk, 0, fullFile, (int) offset, chunk.length);
	            offset += chunk.length;
	            System.out.println("*> Progress: " + offset + "/" + fileSize + " bytes");
	        }

	        // 3. Guardar fichero
	        java.nio.file.Path dest = es.um.redes.nanoFiles.util.FileNameUtil
	                .chooseAvailableName(remoteFileName);
	        java.nio.file.Files.write(dest, fullFile);
	        System.out.println("*> File saved to " + toDisplayPath(dest));

	        // 4. Cerrar conexiones
	        for (NFConnector c : connectors) {
	            if (c != null) try { c.close(); } catch (IOException ignored) {}
	        }
	        return true;

	    } catch (IOException e) {
	        System.err.println("* Error during download: " + e.getMessage());
	        return false;
	    }
    }

	private String toDisplayPath(java.nio.file.Path path) {
		java.nio.file.Path abs = path.toAbsolutePath().normalize();
		java.nio.file.Path cwd = java.nio.file.Paths.get("").toAbsolutePath().normalize();
		if (abs.startsWith(cwd)) {
			return cwd.relativize(abs).toString();
		}
		return path.toString();
	}

	/**
	 * Método para obtener el puerto de escucha de nuestro servidor de ficheros
	 * 
	 * @return El puerto en el que escucha el servidor, o 0 en caso de error.
	 */
	protected int getServerPort() {
		
		/*
		 * Devolver el puerto de escucha de nuestro servidor de ficheros
		 */

		return (fileServer != null) ? fileServer.getPort() : 0;

		
	}

	/**
	 * Método para detener nuestro servidor de ficheros en segundo plano
	 * 
	 */
	protected void stopFileServer() {
		/*
		 * Enviar señal para detener nuestro servidor de ficheros en segundo plano
		 */
		if (fileServer != null) {
			System.out.println("* Stopping file server...");
			fileServer.stopServer(); 
			fileServer = null;
			serverThread = null;
		}



	}

	protected boolean serving() {
		

		return fileServer != null && fileServer.isAlive();

		

	}

}

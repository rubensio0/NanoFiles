package es.um.redes.nanoFiles.tcp.server;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.EOFException;
import java.io.IOException;
import java.net.Socket;
import java.util.Arrays;
import java.util.List;

import es.um.redes.nanoFiles.application.NanoFiles;
import es.um.redes.nanoFiles.tcp.message.PeerMessage;
import es.um.redes.nanoFiles.tcp.message.PeerMessageOps;
import es.um.redes.nanoFiles.util.FileInfo;

public class NFServerThread extends Thread {
	/*
	 * Esta clase modela los hilos que son creados desde NFServer y cada uno
	 * de los cuales simplemente se encarga de invocar a
	 * NFServer.serveFilesToClient con el socket retornado por el método accept
	 * (un socket distinto para "conversar" con un cliente)
	 */
	
	private Socket socket;

	public NFServerThread(Socket socket) {
		this.socket = socket;
	}
	
	@Override
	public void run() {
	    try {
	        // 1. Crear los canales de datos
	        DataInputStream dis = new DataInputStream(socket.getInputStream());
	        DataOutputStream dos = new DataOutputStream(socket.getOutputStream());
	        
	        

	        // 2. Bucle para atender al cliente hasta que se desconecte
	        while (true) {
	            // 3. Leemos la petición del otro Peer
	            PeerMessage request = PeerMessage.readMessageFromInputStream(dis);
	            
	            if (request == null) {
					break; // Si no hay mensaje o el socket se cierra, salimos del bucle
				}
				
				System.out.println("[ServerThread] Operation received: " + PeerMessageOps.opcodeToOperation(request.getOpcode()));
				
	            switch (request.getOpcode()) {
	                case PeerMessageOps.OP_QUERY_FILES:
	                    // El cliente nos pide nuestra lista de ficheros
	                    // Necesitarás obtener la lista de tu base de datos local
	                	List<FileInfo> myFiles = Arrays.asList(NanoFiles.db.getFiles());
	                    
	                    // Enviamos la respuesta
	                	PeerMessage response = new PeerMessage(PeerMessageOps.OP_FILE_LIST, myFiles);
	                	response.writeMessageToOutputStream(dos);
	                	dos.flush();   
	                	break;
	                
	                case PeerMessageOps.OP_DOWNLOAD_REQ:
	                	// 1. Obtenemos el hash que el cliente está buscando
	                    String targetHash = request.getHashSubstring();
	                    System.out.println("[ServerThread] Client requested file with hash: " + targetHash);
	                    
	                    // 2. Buscamos el fichero en nuestra base de datos local (nf-shared)
	                    // Usamos el método lookupHashSubstring que ya viene en FileInfo.java
	                    FileInfo[] localFiles = NanoFiles.db.getFiles();
	                    FileInfo[] matches = FileInfo.lookupHashSubstring(localFiles, targetHash);

	                    if (matches.length > 0) {
	                        FileInfo fileToServe = matches[0]; // Cogemos el primero que coincida
	                        try {
	                            // 3. Leemos los bytes del fichero desde el disco
	                            // Nota: Para ficheros muy grandes se hace por trozos, 
	                            // pero para el boletín 7 empezamos leyendo todo el contenido:
	                            byte[] fileBytes = java.nio.file.Files.readAllBytes(java.nio.file.Paths.get(fileToServe.filePath));
	                            
	                            // 4. Creamos el mensaje de respuesta con los datos
	                            PeerMessage responseData = new PeerMessage(PeerMessageOps.OP_FILE_DATA);
	                            responseData.setFileData(fileBytes);          
	                            responseData.writeMessageToOutputStream(dos);
	                            dos.flush();                                   
	                            System.out.println("[ServerThread] Sent " + fileBytes.length + " bytes of " + fileToServe.fileName);
	                        } catch (IOException e) {
	                            System.err.println("[ServerThread] Error reading file: " + e.getMessage());
	                            new PeerMessage(PeerMessageOps.OP_ERROR).writeMessageToOutputStream(dos);
	                        }
	                    } else {
	                        // 5. Si no lo encontramos, enviamos un mensaje de error
	                        System.err.println("[ServerThread] File not found for hash: " + targetHash);
	                        PeerMessage errorMsg = new PeerMessage(PeerMessageOps.OP_ERROR);
	                        errorMsg.writeMessageToOutputStream(dos);
	                    }
	                    break;
	                // MEJORAS peerdl *
	                case PeerMessageOps.OP_DOWNLOAD_CHUNK_REQ:
	                    String chunkHash = request.getHashSubstring();
	                    long offset = request.getFileOffset();
	                    int size = request.getChunkSize();

	                    FileInfo[] allFiles = NanoFiles.db.getFiles();
	                    FileInfo[] chunkMatches = FileInfo.lookupHashSubstring(allFiles, chunkHash);

	                    if (chunkMatches.length > 0) {
	                        try {
	                            java.io.RandomAccessFile raf = new java.io.RandomAccessFile(chunkMatches[0].filePath, "r");
	                            raf.seek(offset);
	                            int toRead = (int) Math.min(size, raf.length() - offset);
	                            byte[] chunk = new byte[toRead];
	                            raf.readFully(chunk);
	                            raf.close();

	                            PeerMessage chunkResponse = new PeerMessage(PeerMessageOps.OP_CHUNK_DATA);
	                            chunkResponse.setFileOffset(offset);
	                            chunkResponse.setFileData(chunk);
	                            chunkResponse.writeMessageToOutputStream(dos);
	                            dos.flush();
	                            System.out.println("[ServerThread] Sent chunk: offset=" + offset + " size=" + toRead);
	                        } catch (IOException e) {
	                            System.err.println("[ServerThread] Error reading chunk: " + e.getMessage());
	                            new PeerMessage(PeerMessageOps.OP_ERROR).writeMessageToOutputStream(dos);
	                        }
	                    } else {
	                        new PeerMessage(PeerMessageOps.OP_ERROR).writeMessageToOutputStream(dos);
	                    }
	                    break;
	                default:
						System.err.println("[ServerThread] Unknown opcode: " + request.getOpcode());
						break; 
	            }
	        }
	    } catch (EOFException e) {
			// Conexión cerrada por el cliente de forma ordenada
			System.out.println("[ServerThread] Client disconnected (EOF).");
		} catch (IOException e) {
			System.err.println("[ServerThread] I/O error: " + e.getMessage());
		} finally {
			// Aseguramos que el socket se cierra al terminar el hilo
			try {
				if (socket != null && !socket.isClosed()) {
					socket.close();
				}
			} catch (IOException e) {
				e.printStackTrace();
			}
		
		}
	}



}

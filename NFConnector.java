package es.um.redes.nanoFiles.tcp.client;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.io.RandomAccessFile;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.net.UnknownHostException;

import es.um.redes.nanoFiles.tcp.message.PeerMessage;
import es.um.redes.nanoFiles.tcp.message.PeerMessageOps;
import es.um.redes.nanoFiles.util.FileInfo;

//Esta clase proporciona la funcionalidad necesaria para intercambiar mensajes entre el cliente y el servidor
public class NFConnector {
	private Socket socket;
	private InetSocketAddress serverAddr;
	
	private DataInputStream dis;
	private DataOutputStream dos;



	public NFConnector(InetSocketAddress fserverAddr) throws UnknownHostException, IOException {
		serverAddr = fserverAddr;
		/*
		 *  Se crea el socket a partir de la dirección del
		 * servidor (IP, puerto). La creación exitosa del socket significa que la
		 * conexión TCP ha sido establecida.
		 */
		/*
		 * Se crean los DataInputStream/DataOutputStream a
		 * partir de los streams de entrada/salida del socket creado. Se usarán para
		 * enviar (dos) y recibir (dis) datos del servidor.
		 */
		
		this.serverAddr = fserverAddr;
	    // Creamos el socket y conectamos al servidor
	    this.socket = new Socket();
	    this.socket.connect(serverAddr, 5000); // 5 segundos de timeout
	    
	    // Inicializamos los flujos para mensajes binarios 
	    this.dis = new DataInputStream(socket.getInputStream());
	    this.dos = new DataOutputStream(socket.getOutputStream());


	}

	public void test() {
		/*
		 * Enviar entero cualquiera a través del socket y
		 * después recibir otro entero, comprobando que se trata del mismo valor.
		 */
		
		try {
			
			int magicNumber = 42;
			System.out.println("[TCP Test] Sending: " + magicNumber);
			dos.writeInt(magicNumber);
			
			int response = dis.readInt();
			System.out.println("[TCP Test] Received: " + response);
			
			if (response == magicNumber) {
				System.out.println("[TCP Test] Success: Connection and Streams are working.");
			}
		} catch (IOException e) {
			System.err.println("[TCP Test] Error: " + e.getMessage());
		}
	}
	public void close() throws IOException {
        if (dis != null) dis.close();
        if (dos != null) dos.close();
        if (socket != null) socket.close();
    }


	/**
	 * Solicita la lista de ficheros al peer remoto vía TCP
	 */
	public FileInfo[] getAndPrintFileList() throws IOException {
        // 1. Enviamos petición de lista de ficheros 
        // Usamos OP_QUERY_FILES
		PeerMessage request = new PeerMessage(PeerMessageOps.OP_QUERY_FILES);
		request.writeMessageToOutputStream(dos);
		dos.flush();   

        // 2. Leemos respuesta
        PeerMessage response = PeerMessage.readMessageFromInputStream(dis);
        
        // Usamos OP_FILE_LIST
        if (response != null && response.getOpcode() == PeerMessageOps.OP_FILE_LIST) {
            java.util.List<FileInfo> list = response.getFileList();
            if (list != null) {
                // Convertimos la List<FileInfo> a FileInfo[]
                return list.toArray(new FileInfo[0]);
            }
        }
        return new FileInfo[0];
    }
	
	public byte[] downloadFile(String hash) throws IOException {
	    // 1. Creamos el mensaje de petición (OP_DOWNLOAD_REQ)
	    PeerMessage request = new PeerMessage(PeerMessageOps.OP_DOWNLOAD_REQ, hash);
	    
	    // 2. Lo enviamos por el flujo de salida
	    request.writeMessageToOutputStream(dos);
	    dos.flush();   
	    
	    // 3. Esperamos la respuesta del servidor
	    PeerMessage response = PeerMessage.readMessageFromInputStream(dis);
	    
	    // 4. Si el servidor nos manda los datos, los devolvemos
	    if (response != null && response.getOpcode() == PeerMessageOps.OP_FILE_DATA) {
	        return response.getFileData(); 
	    } else {
	        System.err.println("[Connector] Download failed or file not found.");
	        return null;
	    }
	}
	// MEJORAS peerdl *
	public byte[] downloadChunk(String hash, long offset, int size) throws IOException {
	    PeerMessage request = new PeerMessage(PeerMessageOps.OP_DOWNLOAD_CHUNK_REQ, hash, offset, size);
	    request.writeMessageToOutputStream(dos);
	    dos.flush();

	    PeerMessage response = PeerMessage.readMessageFromInputStream(dis);
	    if (response != null && response.getOpcode() == PeerMessageOps.OP_CHUNK_DATA) {
	        return response.getFileData();
	    }
	    return null;
	}

	public InetSocketAddress getServerAddr() {
		return serverAddr;
	}

}

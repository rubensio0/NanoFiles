package es.um.redes.nanoFiles.udp.message;

import java.net.InetSocketAddress;
import java.util.Map;
import java.util.TreeMap;

import es.um.redes.nanoFiles.application.NanoFiles;
import es.um.redes.nanoFiles.util.FileInfo;

/**
 * Clase que modela los mensajes del protocolo de comunicación entre pares para
 * implementar el explorador de ficheros remoto (servidor de ficheros). Estos
 * mensajes son intercambiados entre las clases DirectoryServer y
 * DirectoryConnector, y se codifican como texto en formato "campo:valor".
 * 
 * @author rtitos
 *
 */
public class DirMessage {
	public static final int PACKET_MAX_SIZE = 65507; // 65535 - 8 (UDP header) - 20 (IP header)

	private static final char DELIMITER = ':'; // Define el delimitador
	private static final char END_LINE = '\n'; // Define el carácter de fin de línea

	/**
	 * Nombre del campo que define el tipo de mensaje (primera línea)
	 */
	private static final String FIELDNAME_OPERATION = "operation";
	private static final String FIELDNAME_PROTOCOL = "protocol";
	private static final String FIELDNAME_NICKNAME = "nickname";
    private static final String FIELDNAME_PORT = "port";
    private static final String FIELDNAME_FILELIST = "filelist";
    private static final String FIELDNAME_PEERLIST = "peerlist";
    private static final String FIELDNAME_HASH = "hash";
    private static final String FIELDNAME_FILENAME = "filename";
    private static final String FIELDNAME_FILESIZE = "filesize";
    private static final String FIELD_DATA = "data";
	/*
	 * Definir de manera simbólica los nombres de
	 * todos los campos que pueden aparecer en los mensajes de este protocolo
	 * (formato campo:valor)
	 */
    
    
    private String nickname;
    private int port;
    private FileInfo[] fileList;
    private Map<String, InetSocketAddress> peerList; // Necesario para getPeerList()
    private String hash;
    private String filename;
    private long filesize;
    private byte[] data;


	/**
	 * Tipo del mensaje, de entre los tipos definidos en PeerMessageOps.
	 */
	private String operation = DirMessageOps.OPERATION_INVALID;
	/**
	 * Identificador de protocolo usado, para comprobar compatibilidad del directorio.
	 */
	private String protocolId;
	/*
	 *Crear un atributo correspondiente a cada uno de
	 * los campos de los diferentes mensajes de este protocolo.
	 */




	public DirMessage(String op) {
		operation = op;
	}

	/*
	 * Crear diferentes constructores adecuados para
	 * construir mensajes de diferentes tipos con sus correspondientes argumentos
	 * (campos del mensaje)
	 */

	public DirMessage(String op, String nickname, int port) {
		operation = op;
		this.nickname = nickname;
		this.port = port;
	}


	public String getOperation() {
		return operation;
	}

	/*
	 * Crear métodos getter y setter para obtener los
	 * valores de los atributos de un mensaje. Se aconseja incluir código que
	 * compruebe que no se modifica/obtiene el valor de un campo (atributo) que no
	 * esté definido para el tipo de mensaje dado por "operation".
	 */
	// --- Getters y Setters ---
    
    public void setProtocolID(String protocolIdent) { this.protocolId = protocolIdent; }
    public String getProtocolId() { return protocolId; }
    
    public void setNickname(String nickname) { this.nickname = nickname; }
    public int getPort() { return port; }
    public FileInfo[] getFileList() { return fileList; }
    public void setFileList(FileInfo[] files) { this.fileList = files; }
    public Map<String, InetSocketAddress> getPeerList() { return peerList; }
    public String getHash() { return hash; }
    public void setHash(String hash) { this.hash = hash; }
    public String getFilename() { return filename; }
    public long getFilesize() { return filesize; }
    public byte[] getData() { return data; }
    public String getNickname() { return nickname; }
    public void setFilename(String filename) { this.filename = filename; }
    public void setFilesize(long filesize) { this.filesize = filesize; }
    public void setData(byte[] data) { this.data = data; }


	/**
	 * Método que convierte un mensaje codificado como una cadena de caracteres, a
	 * un objeto de la clase PeerMessage, en el cual los atributos correspondientes
	 * han sido establecidos con el valor de los campos del mensaje.
	 * 
	 * @param message El mensaje recibido por el socket, como cadena de caracteres
	 * @return Un objeto PeerMessage que modela el mensaje recibido (tipo, valores,
	 *         etc.)
	 */
	public static DirMessage fromString(String message) {
		/*
		 * Usar un bucle para parsear el mensaje línea a
		 * línea, extrayendo para cada línea el nombre del campo y el valor, usando el
		 * delimitador DELIMITER, y guardarlo en variables locales.
		 */
		
		

		
		String[] lines = message.split(END_LINE + "");
		// Variables locales para guardar los datos en el parseo
		DirMessage m = null;
		java.util.List<FileInfo> filesFound = new java.util.ArrayList<>();
		Map<String, InetSocketAddress> peersFound = new TreeMap<>();
	    boolean readingFiles = false;
	    boolean readingPeers = false;

	    for (String line : lines) {
	        if (line.trim().isEmpty()) continue;
	        
	        // Si ya estamos en modo lectura de ficheros, cada línea es un FileInfo
	        if (readingFiles && line.contains(";")) {
                String[] parts = line.split(";");
                if (parts.length >= 3) {
                    filesFound.add(new FileInfo(parts[0], parts[2], Long.parseLong(parts[1]), null));
                }
                continue;
            }
            if (readingPeers && line.contains(";")) {
                String[] parts = line.split(";");
                if (parts.length >= 3) {
                    peersFound.put(parts[0], new InetSocketAddress(parts[1], Integer.parseInt(parts[2])));
                }
                continue;
            }

	        int idx = line.indexOf(DELIMITER);
	        if (idx == -1) continue;

	        String fieldName = line.substring(0, idx).toLowerCase().trim();
	        String value = line.substring(idx + 1).trim();

	        switch (fieldName) {
	            case FIELDNAME_OPERATION:
	                m = new DirMessage(value);
	                break;
	            case FIELDNAME_PROTOCOL:
	                if (m != null) m.protocolId = value;
	                break;
	            case FIELDNAME_NICKNAME:
	                if (m != null) m.nickname = value;
	                break;
	            case FIELDNAME_PORT:
	                if (m != null) m.port = Integer.parseInt(value);
	                break;
	            case FIELDNAME_HASH:
                    if (m != null) m.hash = value;
                    break;
                case FIELDNAME_FILENAME:
                    if (m != null) m.filename = value;
                    break;
                case FIELDNAME_FILESIZE:
                    if (m != null) m.filesize = Long.parseLong(value);
                    break;
                case FIELD_DATA:
                    if (m != null) m.data = java.util.Base64.getDecoder().decode(value);
                    break;
                
                case FIELDNAME_FILELIST:
                    readingFiles = true;   
                    readingPeers = false;
                    break;
                case FIELDNAME_PEERLIST:
                    readingPeers = true;   
                    readingFiles = false;
                    break;
	        }
	    }
	    
	 
	    if (m != null && !peersFound.isEmpty()) {
	        m.peerList = peersFound;
	    }
	    if (m != null && !filesFound.isEmpty()) {
	        m.fileList = filesFound.toArray(new FileInfo[0]);
	    }
	    return m;
	}

	/**
	 * Método que devuelve una cadena de caracteres con la codificación del mensaje
	 * según el formato campo:valor, a partir del tipo y los valores almacenados en
	 * los atributos.
	 * 
	 * @return La cadena de caracteres con el mensaje a enviar por el socket.
	 */
	public String toString() {
		
		
	    
		StringBuffer sb = new StringBuffer();
		//sb.append(FIELDNAME_OPERATION + DELIMITER + operation + END_LINE); // Construimos el campo
		sb.append(FIELDNAME_OPERATION).append(DELIMITER).append(operation).append(END_LINE);
		/*
		 * En función de la operación del mensaje, crear
		 * una cadena la operación y concatenar el resto de campos necesarios usando los
		 * valores de los atributos del objeto.
		 */
			    
	    // Campo obligatorio: operación
	   
	    
		// Campos comunes
	    if (protocolId != null) sb.append(FIELDNAME_PROTOCOL).append(DELIMITER).append(protocolId).append(END_LINE);
	    if (nickname != null) sb.append(FIELDNAME_NICKNAME).append(DELIMITER).append(nickname).append(END_LINE);
	    if (port > 0) sb.append(FIELDNAME_PORT).append(DELIMITER).append(port).append(END_LINE);

	    // Serialización de la lista de ficheros
	    if (fileList != null && fileList.length > 0) {
	        sb.append(FIELDNAME_FILELIST).append(DELIMITER).append(END_LINE);
	        for (FileInfo file : fileList) {
	            // Formato: hash:size:name
	            sb.append(file.fileHash).append(";")
	              .append(file.fileSize).append(";")
	              .append(file.fileName).append(END_LINE);
	        }
	    }
	 // Serialización de la lista de peers
	    if (peerList != null && !peerList.isEmpty()) {
	        sb.append(FIELDNAME_PEERLIST).append(DELIMITER).append(END_LINE);
	        for (Map.Entry<String, InetSocketAddress> entry : peerList.entrySet()) {
	            sb.append(entry.getKey()).append(";")
	              .append(entry.getValue().getAddress().getHostAddress()).append(";")
	              .append(entry.getValue().getPort()).append(END_LINE);
	        }
	    }

	    // Campos para download_ok
	    if (hash != null) sb.append(FIELDNAME_HASH).append(DELIMITER).append(hash).append(END_LINE);
	    if (filename != null) sb.append(FIELDNAME_FILENAME).append(DELIMITER).append(filename).append(END_LINE);
	    if (filesize > 0) sb.append(FIELDNAME_FILESIZE).append(DELIMITER).append(filesize).append(END_LINE);
	    if (data != null) {
	        String encoded = java.util.Base64.getEncoder().encodeToString(data);
	        sb.append(FIELD_DATA).append(DELIMITER).append(encoded).append(END_LINE);
	    }

		sb.append(END_LINE); // Marcamos el final del mensaje
		return sb.toString();
	}

	
	public void setPeerList(Map<String, InetSocketAddress> peers) {
	    this.peerList = peers;
	}

}

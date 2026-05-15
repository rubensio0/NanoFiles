package es.um.redes.nanoFiles.udp.message;

public class DirMessageOps {

	/*
	 * Añadimos aquí todas las constantes que definen
	 * los diferentes tipos de mensajes del protocolo de comunicación con el
	 * directorio (valores posibles del campo "operation").
	 */
	public static final String OPERATION_INVALID = "invalid_operation";
	public static final String OPERATION_PING = "ping";
	public static final String OPERATION_PING_OK = "pingOk";
	public static final String OPERATION_PING_BAD = "pingBad";
	// definimos las operaciones del protocolo de directorio
	public static final String OPERATION_SERVE = "serve";
	public static final String OPERATION_SERVE_OK = "serveOk";
	public static final String OPERATION_UNSERVE = "unserve";
	public static final String OPERATION_UNSERVE_OK = "unserve_ok";
   
    
    
    public static final String OPERATION_DIR_FILES = "get_dir_files";
	public static final String OPERATION_DIR_FILES_OK = "dir_files_ok";
	public static final String OPERATION_PEER_LIST = "get_peers";
	public static final String OPERATION_PEER_LIST_OK = "peers_ok";
	
	public static final String OPERATION_DOWNLOAD = "download";
	public static final String OPERATION_DOWNLOAD_OK = "download_ok";
	
	public static final String FIELD_OPERATION = "operation";
	public static final String FIELD_PROTOCOL = "protocol";
	public static final String FIELD_NICKNAME = "nickname";
	public static final String FIELD_PORT = "port";
	public static final String FIELD_FILELIST = "filelist";
	public static final String FIELD_PEERLIST = "peerlist";
	public static final String FIELD_HASH = "hash";
	public static final String FIELD_FILE_NAME = "filename";
	public static final String FIELD_FILE_SIZE = "filesize";
	public static final String FIELD_DATA = "data";
	

	public static final String DELIMITER = ":";



}

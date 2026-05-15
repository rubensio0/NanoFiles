package es.um.redes.nanoFiles.tcp.message;

import java.util.Map;
import java.util.TreeMap;

public class PeerMessageOps {

	public static final byte OPCODE_INVALID_CODE = 0;

	/*
	 * Añadimos aquí todas las constantes que definen
	 * los diferentes tipos de mensajes del protocolo de comunicación con un par
	 * servidor de ficheros (valores posibles del campo "operation").
	 */

	public static final byte OP_QUERY_FILES = 1; // el cliente pregunta al servidor, ¿Que tienes?
	public static final byte OP_FILE_LIST = 2; // el servidor responde con la lista de lo que tiene
	public static final byte OP_DOWNLOAD_REQ = 3; // el cliente pide un fichero
	public static final byte OP_FILE_DATA = 4; // el servidor envia los bytes del fichero pedido
	public static final byte OP_ERROR = 5; // en caso de error por fichero no encontrado u otros errores
	
	// MEJORAS peerdl *
	public static final byte OP_DOWNLOAD_CHUNK_REQ = 6; // cliente pide un fragmento
	public static final byte OP_CHUNK_DATA = 7;          // servidor responde con el fragmento


	/*
	 * Definimos constantes con nuevos opcodes de
	 * mensajes definidos anteriormente, añadirlos al array "valid_opcodes" y añadimos
	 * su representación textual a "valid_operations_str" EN EL MISMO ORDEN.
	 */
	private static final Byte[] _valid_opcodes = { OPCODE_INVALID_CODE,OP_QUERY_FILES,
			OP_FILE_LIST,
			OP_DOWNLOAD_REQ,
			OP_FILE_DATA,
			OP_ERROR,
			//MEJORAS peerdl *
			OP_DOWNLOAD_CHUNK_REQ,
			OP_CHUNK_DATA



	};
	private static final String[] _valid_operations_str = { "INVALID_OPCODE","QUERY_FILES",
			"FILE_LIST",
			"DOWNLOAD_REQ",
			"FILE_DATA",
			"ERROR",
			// MEJORAS peerdl *
		    "DOWNLOAD_CHUNK_REQ", 
		    "CHUNK_DATA" 



	};

	private static Map<String, Byte> _operation_to_opcode;
	private static Map<Byte, String> _opcode_to_operation;

	static {
		_operation_to_opcode = new TreeMap<>();
		_opcode_to_operation = new TreeMap<>();
		for (int i = 0; i < _valid_operations_str.length; ++i) {
			_operation_to_opcode.put(_valid_operations_str[i].toLowerCase(), _valid_opcodes[i]);
			_opcode_to_operation.put(_valid_opcodes[i], _valid_operations_str[i]);
		}
	}

	/**
	 * Transforma una cadena en el opcode correspondiente
	 */
	protected static byte operationToOpcode(String opStr) {
		return _operation_to_opcode.getOrDefault(opStr.toLowerCase(), OPCODE_INVALID_CODE);
	}

	/**
	 * Transforma un opcode en la cadena correspondiente
	 */
	public static String opcodeToOperation(byte opcode) {
		return _opcode_to_operation.getOrDefault(opcode, null);
	}
}

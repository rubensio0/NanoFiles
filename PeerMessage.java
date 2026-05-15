package es.um.redes.nanoFiles.tcp.message;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.util.List;

import es.um.redes.nanoFiles.util.FileInfo;

public class PeerMessage {




	private byte opcode;

	/*
	 * Atributos u otros constructores
	 * específicos para crear mensajes con otros campos
	 * 
	 */
	// Atributos para la lista de ficheros (OP_FILE_LIST)
	private List<FileInfo> fileList;
	// Atributos para descargar trozos (OP_DOWNLOAD_REQ / OP_FILE_DATA)
	private String hashSubstring; // Para identificar el fichero 
	private long fileOffset;      // Desplazamiento en bytes
	private int chunkSize;        // Tamaño del trozo solicitado 
	private byte[] fileData;      // Los bytes reales del fichero 

	

	

	/*
	 *  Métodos getter y setter para obtener
	 * los valores de los atributos de un mensaje y constructores.
	 */
	// Constructores
		public PeerMessage() {
			opcode = PeerMessageOps.OPCODE_INVALID_CODE;
		}

		public PeerMessage(byte op) {
			opcode = op;
		}

		public PeerMessage(byte op, String hash) {
			this.opcode = op;
			this.hashSubstring = hash;
		}

		public PeerMessage(byte op, List<FileInfo> list) {
			this.opcode = op;
			this.fileList = list;
		}
		//MEJORAS peerdl *
		public PeerMessage(byte op, String hash, long offset, int size) {
		    this.opcode = op;
		    this.hashSubstring = hash;
		    this.fileOffset = offset;
		    this.chunkSize = size;
		}

		// Getters y Setters
		public byte getOpcode() { return opcode; }
		public void setOpcode(byte opcode) { this.opcode = opcode; }
		public List<FileInfo> getFileList() { return fileList; }
		public void setFileList(List<FileInfo> fileList) { this.fileList = fileList; }
		public String getHashSubstring() { return hashSubstring; }
		public void setHashSubstring(String hashSubstring) { this.hashSubstring = hashSubstring; }
		public long getFileOffset() { return fileOffset; }
		public void setFileOffset(long fileOffset) { this.fileOffset = fileOffset; }
		public int getChunkSize() { return chunkSize; }
		public void setChunkSize(int chunkSize) { this.chunkSize = chunkSize; }
		public byte[] getFileData() { return fileData; }
		public void setFileData(byte[] fileData) { this.fileData = fileData; }


	/**
	 * Método de clase para parsear los campos de un mensaje y construir el objeto
	 * DirMessage que contiene los datos del mensaje recibido
	 * 
	 * @param data El array de bytes recibido
	 * @return Un objeto de esta clase cuyos atributos contienen los datos del
	 *         mensaje recibido.
	 * @throws IOException
	 */
	public static PeerMessage readMessageFromInputStream(DataInputStream dis) throws IOException {
		/*
		 * En función del tipo de mensaje, leer del
		 * socket a través del "dis" el resto de campos para ir extrayendo con los
		 * valores y establecer los atributos del un objeto DirMessage que contendrá
		 * toda la información del mensaje, y que será devuelto como resultado.
		 */
		
		byte opcode = dis.readByte();
		PeerMessage message = new PeerMessage(opcode);
		switch (opcode) {
		case PeerMessageOps.OP_QUERY_FILES:
			break;
		case PeerMessageOps.OP_FILE_LIST:
			int numFiles = dis.readInt(); // Leemos cuántos vienen
		    List<FileInfo> lista = new java.util.ArrayList<>();
		    
		    for (int i = 0; i < numFiles; i++) {
		        // 1. Leer Hash (TLV)
		        short hLen = dis.readShort();
		        byte[] hBytes = new byte[hLen];
		        dis.readFully(hBytes);
		        String hash = new String(hBytes);
		        
		        // 2. Leer Tamaño (8 bytes)
		        long size = dis.readLong();
		        
		        // 3. Leer Nombre (TLV)
		        short nLen = dis.readShort();
		        byte[] nBytes = new byte[nLen];
		        dis.readFully(nBytes);
		        String name = new String(nBytes);
		        
		        // Creamos el FileInfo con los 4 parámetros (el path lo ponemos vacío "")
		        lista.add(new FileInfo(hash, name, size, ""));
		    }
		    
		    message.setFileList(lista);
			break;
		case PeerMessageOps.OP_DOWNLOAD_REQ:
			short hashLen = dis.readShort();
			byte[] hashBytes = new byte[hashLen];
			dis.readFully(hashBytes);
			message.setHashSubstring(new String(hashBytes));
			break;
		case PeerMessageOps.OP_FILE_DATA:
			long offset = dis.readLong();
			int dataLen = dis.readInt();
			byte[] fileContent = new byte[dataLen];
			dis.readFully(fileContent);
			message.setFileData(fileContent);
			break;
		case PeerMessageOps.OP_ERROR:
			break;
		// MEJORAS peerdl *
		case PeerMessageOps.OP_DOWNLOAD_CHUNK_REQ:
		    short hashLen2 = dis.readShort();
		    byte[] hashBytes2 = new byte[hashLen2];
		    dis.readFully(hashBytes2);
		    message.setHashSubstring(new String(hashBytes2));
		    message.setFileOffset(dis.readLong());
		    message.setChunkSize(dis.readInt());
		    break;

		case PeerMessageOps.OP_CHUNK_DATA:
		    message.setFileOffset(dis.readLong());
		    int chunkLen = dis.readInt();
		    byte[] chunkBytes = new byte[chunkLen];
		    dis.readFully(chunkBytes);
		    message.setFileData(chunkBytes);
		    break;



		default:
			System.err.println("PeerMessage.readMessageFromInputStream doesn't know how to parse this message opcode: "
					+ PeerMessageOps.opcodeToOperation(opcode));
			System.exit(-1);
		}
		return message;
	}

	public void writeMessageToOutputStream(DataOutputStream dos) throws IOException {
		/*
		 * Escribimos los bytes en los que se codifica el
		 * mensaje en el socket a través del "dos", teniendo en cuenta opcode del
		 * mensaje del que se trata y los campos relevantes en cada caso.
		 */
		
		

		dos.writeByte(opcode);
		switch (opcode) {
		case PeerMessageOps.OP_QUERY_FILES:
			break;
		case PeerMessageOps.OP_FILE_LIST:
			if (fileList != null) {
                dos.writeInt(fileList.size());
                for (FileInfo file : fileList) {
                    // Hash (TLV): Longitud (2 bytes) + Valor 
                    byte[] hashBytes = file.fileHash.getBytes();
                    dos.writeShort(hashBytes.length);
                    dos.write(hashBytes);
                    
                    // Tamaño del fichero (8 bytes) 
                    dos.writeLong(file.fileSize);
                    
                    // Nombre (TLV): Longitud (2 bytes) + Valor 
                    byte[] nameBytes = file.fileName.getBytes();
                    dos.writeShort(nameBytes.length);
                    dos.write(nameBytes);
                }
            } else {
                dos.writeInt(0);
            }
            break;
		case PeerMessageOps.OP_DOWNLOAD_REQ:
            // Formato TLV: Subcadena del hash para identificar el fichero 
            if (hashSubstring != null) {
                byte[] hashSubBytes = hashSubstring.getBytes();
                dos.writeShort(hashSubBytes.length); 
                dos.write(hashSubBytes);
            }
            break;

        case PeerMessageOps.OP_FILE_DATA:
            // Formato Operaciones: Datos del fragmento 
            dos.writeLong(fileOffset); // 8 bytes 
            // Enviamos el tamaño real de los bytes que van en fileData
            if (fileData != null) {
                dos.writeInt(fileData.length); 
                dos.write(fileData); // Los n bytes del valor 
            } else {
                dos.writeInt(0);
            }
            break;

        case PeerMessageOps.OP_ERROR:
            // Formato Control: Informa de error (ej: FileNotFound)
            break;
        // MEJORAS peerdl *
        case PeerMessageOps.OP_DOWNLOAD_CHUNK_REQ:
            byte[] hashSubBytes2 = hashSubstring.getBytes();
            dos.writeShort(hashSubBytes2.length);
            dos.write(hashSubBytes2);
            dos.writeLong(fileOffset);
            dos.writeInt(chunkSize);
            break;

        case PeerMessageOps.OP_CHUNK_DATA:
            dos.writeLong(fileOffset);
            if (fileData != null) {
                dos.writeInt(fileData.length);
                dos.write(fileData);
            } else {
                dos.writeInt(0);
            }
            break;
		
			
		default:
			System.err.println("PeerMessage.writeMessageToOutputStream found unexpected message opcode " + opcode + "("
					+ PeerMessageOps.opcodeToOperation(opcode) + ")");
		}
		
	}




}

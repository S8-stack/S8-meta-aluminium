package com.s8.meta.env.agent.client;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.nio.file.FileVisitResult;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.SimpleFileVisitor;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.ArrayList;
import java.util.List;

import com.s8.meta.env.agent.BufferUtilities;
import com.s8.meta.env.agent.server.LoadFiles;

/**
 * 
 */
public class SendFiles extends Task {

	public final Path rootPath;

	private boolean isTraversed = false;
	
	private int nFiles;

	private int bytecount;
	
	private List<File> files;
	
	
	

	public SendFiles(Path rootPath) {
		super();
		this.rootPath = rootPath;
	}


	private static class File {

		public final byte[] pathname;

		public final byte[] data;

		public File(String pathname, byte[] data) {
			super();
			this.pathname = pathname.getBytes(StandardCharsets.UTF_8);
			this.data = data;
		}
		
		public int getByteCount() {
			return 1 + 4 + pathname.length + 4 + data.length;
		}

		public void send(ByteBuffer buffer) {
			buffer.put((byte) 0x64);
			BufferUtilities.writeBytes(pathname, buffer);
			BufferUtilities.writeBytes(data, buffer);
		}

	}


	@Override
	public int onHeadSending(ByteBuffer buffer) throws IOException {
		traverse();
		buffer.put(LoadFiles.CODE);
		buffer.putInt(2, bytecount);
		return bytecount;
	}
	


	@Override
	public void onBodySending(ByteBuffer buffer) throws IOException {
		buffer.putInt(nFiles);
		for(File file : files) { file.send(buffer); }
	}


	@Override
	public int onHeadReceived(ByteBuffer buffer) {
		// TODO Auto-generated method stub
		return 0;
	}

	@Override
	public void onBodyReceived(ByteBuffer buffer) throws IOException {
		// TODO Auto-generated method stub

	}

	
	private void traverse() throws IOException {

		if(!isTraversed) {
			List<File> files = new ArrayList<SendFiles.File>();
			
			bytecount = 4;

			Files.walkFileTree(rootPath, new SimpleFileVisitor<Path>() {

				@Override
				public FileVisitResult preVisitDirectory(Path dir, BasicFileAttributes attrs) {
					System.out.println("Visiting directory: " + dir.toAbsolutePath());
					return FileVisitResult.CONTINUE;
				}

				@Override
				public FileVisitResult visitFile(Path path, BasicFileAttributes attrs) throws IOException {
					System.out.println("Now visiting file: " + path.getFileName() + " (" + attrs.size() + " bytes)");
					File file = new File(path.toAbsolutePath().toString(), Files.readAllBytes(path));
					bytecount += file.getByteCount();
					files.add(file);
					return FileVisitResult.CONTINUE;
				}

				@Override
				public FileVisitResult visitFileFailed(Path file, IOException exc) {
					System.err.println("Failed to access: " + file + " → " + exc.getMessage());
					return FileVisitResult.CONTINUE;   // Continue even if one file fails
				}

				@Override
				public FileVisitResult postVisitDirectory(Path dir, IOException exc) {
					if (exc != null) {
						System.err.println("Error accessing directory: " + dir);
					}
					return FileVisitResult.CONTINUE;
				}
			});	

			nFiles = files.size();
			System.out.println("\n Traversal completed!");
		}
		

	}


}

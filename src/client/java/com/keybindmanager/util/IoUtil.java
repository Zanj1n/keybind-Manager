package com.keybindmanager.util;

import java.io.IOException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

/**
 * Cross-platform file replace (temp then move); Windows often rejects {@link StandardCopyOption#ATOMIC_MOVE}.
 */
public final class IoUtil {
	private IoUtil() {}

	public static void moveReplacing(Path tmp, Path dest) throws IOException {
		try {
			Files.move(tmp, dest, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
		} catch (AtomicMoveNotSupportedException e) {
			Files.move(tmp, dest, StandardCopyOption.REPLACE_EXISTING);
		}
	}
}

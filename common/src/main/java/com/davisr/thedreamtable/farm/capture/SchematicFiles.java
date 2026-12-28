package com.davisr.thedreamtable.farm.capture;

import com.davisr.thedreamtable.TheDreamTableMod;

import java.io.IOException;
import java.nio.file.DirectoryStream;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/** Renames and deletes files inside the mod's own structures folder, never touching symlinks or paths outside it. */
public final class SchematicFiles {
	private static final Set<String> EXTENSIONS = Set.of(".nbt", ".schem", ".litematic");

	private SchematicFiles() {
	}

	public enum Outcome {
		OK,
		NOT_FOUND,
		BAD_NAME,
		EXISTS,
		FAILED
	}

	public record Result(Outcome outcome, String fileName) {
	}

	/** Deletes a schematic inside {@code ownFolder}. Refuses symlinks and any path outside {@code ownFolder}. */
	public static Result delete(Path ownFolder, Path file) {
		Path resolved = confined(ownFolder, file);
		if (resolved == null) {
			return new Result(Outcome.NOT_FOUND, "");
		}
		try {
			if (!Files.deleteIfExists(resolved)) {
				return new Result(Outcome.NOT_FOUND, "");
			}
			return new Result(Outcome.OK, resolved.getFileName().toString());
		} catch (IOException | RuntimeException failure) {
			TheDreamTableMod.LOGGER.warn("Could not delete schematic {}", resolved, failure);
			return new Result(Outcome.FAILED, "");
		}
	}

	/** Renames a schematic in place (keeping its subfolder and extension) after checking collisions across all folders. */
	public static Result rename(Path ownFolder, List<Path> otherFolders, Path file, String typedName) {
		Path resolved = confined(ownFolder, file);
		if (resolved == null) {
			return new Result(Outcome.NOT_FOUND, "");
		}
		String sanitized = CaptureName.sanitize(typedName);
		if (sanitized == null) {
			return new Result(Outcome.BAD_NAME, "");
		}
		String currentName = resolved.getFileName().toString();
		String extension = extensionOf(currentName);
		if (extension == null) {
			return new Result(Outcome.NOT_FOUND, "");
		}
		Path parent = resolved.getParent();
		Path target = parent.resolve(sanitized + extension).normalize();
		if (!parent.equals(target.getParent())) {
			return new Result(Outcome.BAD_NAME, "");
		}
		if (resolved.equals(target)) {
			return new Result(Outcome.OK, target.getFileName().toString());
		}
		Path ownRoot = ownFolder.toAbsolutePath().normalize();
		Path relativeDir = ownRoot.relativize(parent);
		if (taken(parent, sanitized, resolved)) {
			return new Result(Outcome.EXISTS, "");
		}
		for (Path other : otherFolders) {
			Path otherDir = relativeDir.toString().isEmpty() ? other.toAbsolutePath().normalize()
					: other.toAbsolutePath().normalize().resolve(relativeDir).normalize();
			if (!otherDir.equals(parent) && taken(otherDir, sanitized, null)) {
				return new Result(Outcome.EXISTS, "");
			}
		}
		try {
			Files.move(resolved, target);
			return new Result(Outcome.OK, target.getFileName().toString());
		} catch (FileAlreadyExistsException exists) {
			return new Result(Outcome.EXISTS, "");
		} catch (IOException | RuntimeException failure) {
			TheDreamTableMod.LOGGER.warn("Could not rename schematic {} to {}", resolved, target, failure);
			return new Result(Outcome.FAILED, "");
		}
	}

	private static Path confined(Path ownFolder, Path file) {
		if (ownFolder == null || file == null) {
			return null;
		}
		Path root = ownFolder.toAbsolutePath().normalize();
		if (!Files.isDirectory(root, LinkOption.NOFOLLOW_LINKS)) {
			return null;
		}
		Path normalized = file.toAbsolutePath().normalize();
		if (!normalized.startsWith(root) || normalized.equals(root)) {
			return null;
		}
		if (!Files.isRegularFile(normalized, LinkOption.NOFOLLOW_LINKS)) {
			return null;
		}
		// Reject any symlinked parent folder between root and the file.
		for (Path current = normalized.getParent(); current != null && !current.equals(root); current = current.getParent()) {
			if (Files.isSymbolicLink(current)) {
				return null;
			}
		}
		return normalized;
	}

	private static String extensionOf(String fileName) {
		String lower = fileName.toLowerCase(Locale.ROOT);
		for (String extension : EXTENSIONS) {
			if (lower.endsWith(extension)) {
				return fileName.substring(fileName.length() - extension.length());
			}
		}
		return null;
	}

	private static boolean taken(Path folder, String name, Path self) {
		if (!Files.isDirectory(folder, LinkOption.NOFOLLOW_LINKS)) {
			return false;
		}
		String wanted = name.toLowerCase(Locale.ROOT);
		try (DirectoryStream<Path> entries = Files.newDirectoryStream(folder)) {
			for (Path entry : entries) {
				if (self != null && entry.toAbsolutePath().normalize().equals(self)) {
					continue;
				}
				String file = entry.getFileName().toString().toLowerCase(Locale.ROOT);
				for (String extension : EXTENSIONS) {
					if (file.equals(wanted + extension)) {
						return true;
					}
				}
			}
		} catch (IOException unreadable) {
			return false;
		}
		return false;
	}
}

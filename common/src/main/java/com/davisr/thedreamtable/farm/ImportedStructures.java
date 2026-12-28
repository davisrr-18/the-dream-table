package com.davisr.thedreamtable.farm;

import com.davisr.thedreamtable.TheDreamTableMod;
import com.davisr.thedreamtable.farm.FarmOptions.FarmOption;
import com.davisr.thedreamtable.farm.schematic.SchematicReader;
import com.davisr.thedreamtable.platform.Platform;
import net.minecraft.item.Item;
import net.minecraft.item.Items;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.FileVisitOption;
import java.nio.file.FileVisitResult;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.SimpleFileVisitor;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Finds the player's schematic files and lists them under My Schematics, with what to know about each: warnings for the
 * farms, and the reason for files that can't be used, which are listed too so players see why. A file is parsed again
 * only when its modification time or size changes; otherwise the result is reused, since the list is refreshed on every
 * menu click.
 */
public final class ImportedStructures {
	public static final String ID_PREFIX = "nbt:";
	/** Subfolder depth inside each schematic directory (1 = root only, 4 = up to three nested folders). */
	public static final int MAX_FOLDER_DEPTH = 4;
	private static final Map<Path, Parsed> CACHE = new HashMap<>();

	private ImportedStructures() {
	}

	/**
	 * The imported farms by id, their menu entries in relative path order, their warnings by id, the files that can't be
	 * used, a version per id that changes whenever its file does, and the paths of files stored in the mod's own folder
	 * (which operators/hosts may rename or delete).
	 */
	public record Imports(Map<String, FarmTemplate> templates, List<FarmOption> options, Map<String, List<ImportNote>> notes, List<Rejected> rejected,
			Map<String, Long> versions, Map<String, Path> ownFiles) {
		static final Imports EMPTY = new Imports(Map.of(), List.of(), Map.of(), List.of(), Map.of(), Map.of());

		public Imports(Map<String, FarmTemplate> templates, List<FarmOption> options, Map<String, List<ImportNote>> notes, List<Rejected> rejected,
				Map<String, Long> versions) {
			this(templates, options, notes, rejected, versions, Map.of());
		}

		public int loaded() {
			return templates.size();
		}

		public int warningCount() {
			return notes.values().stream().mapToInt(List::size).sum();
		}

		/**
		 * Whether a client shown {@code other}'s list would see nothing new here: the same farms and file versions, warnings,
		 * manageable files and unusable files. Compares the listing only, never the farms' blocks.
		 */
		public boolean sameListing(Imports other) {
			return options.equals(other.options) && versions.equals(other.versions) && notes.equals(other.notes) && rejected.equals(other.rejected)
					&& ownFiles.keySet().equals(other.ownFiles.keySet());
		}
	}

	/** A file that can't be used, by its name without the extension, and why. */
	public record Rejected(String name, ImportNote reason) {
	}

	private record Found(Path path, String relative, boolean own) {
	}

	private record Parsed(long modified, long size, SchematicReader.Result result) {
		long version() {
			return 31 * modified + size;
		}
	}

	public static FarmTemplate read(String id, InputStream stream) throws IOException {
		return SchematicReader.read(id, stream);
	}

	/** A relative file path found in more than one folder is loaded once, from the first folder. */
	public static synchronized Imports reload(Path worldRoot) {
		Path game = Platform.paths().gameDir();
		return reload(folders(game, worldRoot), ownFolder(game));
	}

	/** Scans the given folders in precedence order (up to {@link #MAX_FOLDER_DEPTH} deep, skipping symlinks and hidden folders). */
	public static synchronized Imports reload(List<Path> roots, Path ownFolder) {
		Map<String, FarmTemplate> templates = new LinkedHashMap<>();
		List<FarmOption> options = new ArrayList<>();
		Map<String, List<ImportNote>> notes = new HashMap<>();
		List<Rejected> rejected = new ArrayList<>();
		Map<String, Long> versions = new HashMap<>();
		Map<String, Path> ownFiles = new HashMap<>();
		List<Found> files = new ArrayList<>();
		Set<String> seen = new HashSet<>();
		Path ownRoot = ownFolder == null ? null : ownFolder.toAbsolutePath().normalize();
		for (Path folder : roots) {
			if (!Files.isDirectory(folder, LinkOption.NOFOLLOW_LINKS)) {
				continue;
			}
			Path root = folder.toAbsolutePath().normalize();
			boolean isOwn = ownRoot != null && ownRoot.equals(root);
			try {
				Files.walkFileTree(root, EnumSet.noneOf(FileVisitOption.class), MAX_FOLDER_DEPTH, new SimpleFileVisitor<>() {
					@Override
					public FileVisitResult preVisitDirectory(Path dir, BasicFileAttributes attrs) {
						if (!dir.equals(root) && (dir.getFileName().toString().startsWith(".") || Files.isSymbolicLink(dir))) {
							return FileVisitResult.SKIP_SUBTREE;
						}
						return FileVisitResult.CONTINUE;
					}

					@Override
					public FileVisitResult visitFile(Path path, BasicFileAttributes attrs) {
						if (Files.isRegularFile(path, LinkOption.NOFOLLOW_LINKS) && !path.getFileName().toString().startsWith(".") && isStructureFile(path)) {
							String relative = relativeKey(root, path);
							if (seen.add(relative.toLowerCase(Locale.ROOT))) {
								files.add(new Found(path, relative, isOwn));
							}
						}
						return FileVisitResult.CONTINUE;
					}

					@Override
					public FileVisitResult visitFileFailed(Path path, IOException exception) {
						TheDreamTableMod.LOGGER.warn("Could not read schematic entry {}", path, exception);
						return FileVisitResult.CONTINUE;
					}
				});
			} catch (IOException exception) {
				TheDreamTableMod.LOGGER.warn("Could not list schematics in {}", folder, exception);
			}
		}
		files.sort(Comparator.comparing(found -> found.relative().toLowerCase(Locale.ROOT)));
		Set<Path> activePaths = new HashSet<>();
		for (Found found : files) {
			activePaths.add(found.path());
		}
		CACHE.keySet().retainAll(activePaths);
		for (Found found : files) {
			load(found, templates, options, notes, rejected, versions, ownFiles);
		}
		return new Imports(Map.copyOf(templates), List.copyOf(options), Map.copyOf(notes), List.copyOf(rejected), Map.copyOf(versions),
				Map.copyOf(ownFiles));
	}

	private static String relativeKey(Path root, Path file) {
		Path relative = root.relativize(file);
		StringBuilder out = new StringBuilder();
		for (Path part : relative) {
			if (!out.isEmpty()) {
				out.append('/');
			}
			out.append(part);
		}
		return out.toString();
	}

	/** The folders in precedence order: a file name found in an earlier folder hides the same name in a later one. */
	public static List<Path> folders(Path game, Path worldRoot) {
		List<Path> folders = new ArrayList<>();
		folders.add(game.resolve("schematics"));
		folders.add(game.resolve("config").resolve("worldedit").resolve("schematics"));
		folders.add(game.resolve("config").resolve("litematica"));
		if (worldRoot != null) {
			folders.add(worldRoot.resolve("schematics"));
		}
		folders.add(ownFolder(game));
		return folders;
	}

	/** The mod's own structures folder, the one My Schematics' Open Folder button opens. */
	public static Path ownFolder(Path game) {
		return game.resolve("config").resolve("the_dream_table").resolve("structures");
	}

	private static void load(Found found, Map<String, FarmTemplate> templates, List<FarmOption> options, Map<String, List<ImportNote>> notes,
			List<Rejected> rejected, Map<String, Long> versions, Map<String, Path> ownFiles) {
		String relative = found.relative();
		int dot = relative.lastIndexOf('.');
		String display = dot > relative.lastIndexOf('/') ? relative.substring(0, dot) : relative;
		String id = uniqueId(display, templates);
		Parsed parsed = parsed(found.path(), id, relative);
		if (parsed == null) {
			return;
		}
		SchematicReader.Result result = parsed.result();
		FarmTemplate template = result.template();
		if (template == null) {
			rejected.add(new Rejected(display, result.notes().isEmpty() ? ImportNote.of(ImportNote.Kind.UNREADABLE) : result.notes().get(0)));
			return;
		}
		if (!result.notes().isEmpty()) {
			notes.put(id, result.notes());
		}
		if (!template.id().equals(id)) {
			template = new FarmTemplate(id, template.steps(), template.materials(), template.center());
		}
		templates.put(id, template);
		versions.put(id, parsed.version());
		if (found.own()) {
			ownFiles.put(id, found.path());
		}
		options.add(new FarmOption(id, icon(template), "farm.the_dream_table.imported", display));
	}

	/** The result for a file, reusing the last parse while the file is unchanged. Files that can't be used are remembered too. */
	private static Parsed parsed(Path path, String id, String fileName) {
		long modified;
		long size;
		try {
			modified = Files.getLastModifiedTime(path).toMillis();
			size = Files.size(path);
		} catch (IOException exception) {
			TheDreamTableMod.LOGGER.warn("Could not read {}", fileName, exception);
			return null;
		}
		Parsed cached = CACHE.get(path);
		if (cached != null && cached.modified() == modified && cached.size() == size) {
			return cached;
		}
		SchematicReader.Result result = SchematicReader.read(id, path);
		if (result.template() != null) {
			TheDreamTableMod.LOGGER.info("Imported structure {} as {}", fileName, id);
		} else {
			TheDreamTableMod.LOGGER.warn("Skipped structure {}: {}", fileName, result.notes().isEmpty() ? "unreadable" : result.notes().get(0).kind());
		}
		Parsed parsed = new Parsed(modified, size, result);
		CACHE.put(path, parsed);
		return parsed;
	}

	private static boolean isStructureFile(Path path) {
		String name = path.getFileName().toString().toLowerCase(Locale.ROOT);
		return name.endsWith(".nbt") || name.endsWith(".schem") || name.endsWith(".litematic");
	}

	/** The menu icon is the material the structure uses most. */
	private static Item icon(FarmTemplate template) {
		Map<Item, Integer> counts = new HashMap<>();
		for (MaterialSpec spec : template.materials()) {
			counts.merge(spec.item(), spec.count(), Integer::sum);
		}
		return counts.entrySet().stream()
				.max(Map.Entry.comparingByValue())
				.map(Map.Entry::getKey)
				.orElse(Items.STRUCTURE_BLOCK);
	}

	private static String uniqueId(String display, Map<String, FarmTemplate> templates) {
		String base = ID_PREFIX + display.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", "_").replaceAll("^_|_$", "");
		if (base.equals(ID_PREFIX)) {
			base = "nbt:structure";
		}
		String id = base;
		int suffix = 2;
		while (templates.containsKey(id) || FarmTemplates.isBuiltIn(id)) {
			id = base + "_" + suffix++;
		}
		return id;
	}
}

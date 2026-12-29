package com.davisr.thedreamtable.command;

import com.davisr.thedreamtable.DreamTableConfig;
import com.davisr.thedreamtable.farm.FarmAreas;
import com.davisr.thedreamtable.farm.FarmLoader;
import com.davisr.thedreamtable.farm.FarmPreferences;
import com.davisr.thedreamtable.farm.FarmProtection;
import com.davisr.thedreamtable.farm.FarmTemplates;
import com.davisr.thedreamtable.farm.ImportedStructures;
import com.davisr.thedreamtable.network.CoopStatePayload;
import com.davisr.thedreamtable.network.TableNoticePayload;
import com.davisr.thedreamtable.platform.Platform;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import net.minecraft.command.CommandSource;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * The server commands: {@code /dreamtable reload} and {@code /dreamtable status} for operators (permission level 2),
 * and {@code /dreamtable trust list|add|remove} for every player to manage co-op teammates.
 */
public final class DreamTableCommands {
	//? if <1.21.11 {
	/** The vanilla operator level, like {@code FarmProtection.OPERATOR_LEVEL}. */
	static final int OPERATOR_LEVEL = 2;

	//?} else {
	//?}
	private DreamTableCommands() {
	}

	public static void register() {
		Platform.serverEvents().onCommandRegistration(DreamTableCommands::install);
	}

	static void install(CommandDispatcher<ServerCommandSource> dispatcher) {
		dispatcher.register(CommandManager.literal("dreamtable")
				.then(CommandManager.literal("reload")
						//? if <1.21.11 {
						.requires(source -> source.hasPermissionLevel(OPERATOR_LEVEL))
						//?} else {
						/*.requires(CommandManager.requirePermissionLevel(CommandManager.GAMEMASTERS_CHECK))
						*///?}
						.executes(DreamTableCommands::reload))
				.then(CommandManager.literal("status")
						//? if <1.21.11 {
						.requires(source -> source.hasPermissionLevel(OPERATOR_LEVEL))
						//?} else {
						/*.requires(CommandManager.requirePermissionLevel(CommandManager.GAMEMASTERS_CHECK))
						*///?}
						.executes(DreamTableCommands::status))
				.then(CommandManager.literal("trust")
						.requires(source -> source.getEntity() instanceof ServerPlayerEntity)
						.executes(DreamTableCommands::trustList)
						.then(CommandManager.literal("list").executes(DreamTableCommands::trustList))
						.then(CommandManager.literal("add")
								.then(CommandManager.argument("player", StringArgumentType.word())
										.suggests((context, builder) -> suggestOnline(context.getSource(), builder))
										.executes(DreamTableCommands::trustAdd)))
						.then(CommandManager.literal("remove")
								.then(CommandManager.argument("player", StringArgumentType.word())
										.suggests((context, builder) -> suggestTrusted(context.getSource(), builder))
										.executes(DreamTableCommands::trustRemove)))));
	}

	/**
	 * The configuration is read at once and the schematic folders on a worker thread; the counts follow when the read is
	 * done, so the server never waits for big files. Farms already built are not touched.
	 */
	private static int reload(CommandContext<ServerCommandSource> context) {
		ServerCommandSource source = context.getSource();
		MinecraftServer server = source.getServer();
		// The configuration is cheap and synchronous, so it is read even when a schematic read is already running.
		DreamTableConfig.load();
		FarmLoader.requestRenewal();
		boolean started = FarmTemplates.reloadImportsAsync(server,
				imports -> source.sendFeedback(() -> reloaded(imports), false),
				failure -> source.sendError(Text.translatable("gui.the_dream_table.command_reload_failed")));
		if (!started) {
			source.sendError(Text.translatable("gui.the_dream_table.command_reload_busy"));
			return 0;
		}
		source.sendFeedback(() -> Text.translatable("gui.the_dream_table.command_reload_started"), false);
		return 1;
	}

	static Text reloaded(ImportedStructures.Imports imports) {
		return Text.translatable("gui.the_dream_table.command_reload_done", imports.loaded(), imports.rejected().size(), imports.warningCount());
	}

	private static int status(CommandContext<ServerCommandSource> context) {
		ServerCommandSource source = context.getSource();
		MinecraftServer server = source.getServer();
		FarmAreas.Stats total = new FarmAreas.Stats(0, 0, 0, 0, 0, 0);
		for (ServerWorld world : server.getWorlds()) {
			total = total.plus(FarmAreas.of(world).stats());
		}
		ImportedStructures.Imports imports = FarmTemplates.importsSnapshot();
		for (Text line : statusLines(total, FarmLoader.of(server).status(), imports)) {
			source.sendFeedback(() -> line, false);
		}
		return 1;
	}

	static List<Text> statusLines(FarmAreas.Stats areas, FarmLoader.Status loader, ImportedStructures.Imports imports) {
		return List.of(
				Text.translatable("gui.the_dream_table.command_status_header"),
				Text.translatable("gui.the_dream_table.command_status_farms", areas.finished()),
				Text.translatable("gui.the_dream_table.command_status_active", areas.builds(), areas.repairs(), areas.takeDowns()),
				Text.translatable("gui.the_dream_table.command_status_areas", areas.areas()),
				Text.translatable("gui.the_dream_table.command_status_loaded", loader.keptFarms(), loader.keptChunks(), loader.picked()),
				Text.translatable("gui.the_dream_table.command_status_unreadable", areas.unreadable()),
				Text.translatable("gui.the_dream_table.command_status_schematics", imports.loaded(), imports.rejected().size(), imports.warningCount()));
	}

	private static java.util.concurrent.CompletableFuture<com.mojang.brigadier.suggestion.Suggestions> suggestOnline(
			ServerCommandSource source, com.mojang.brigadier.suggestion.SuggestionsBuilder builder) {
		if (!(source.getEntity() instanceof ServerPlayerEntity self)) {
			return builder.buildFuture();
		}
		Set<UUID> already = FarmPreferences.of(source.getServer()).trustedBy(self.getUuid());
		List<String> names = new ArrayList<>();
		for (ServerPlayerEntity other : source.getServer().getPlayerManager().getPlayerList()) {
			if (!other.getUuid().equals(self.getUuid()) && !already.contains(other.getUuid())) {
				names.add(other.getName().getString());
			}
		}
		return CommandSource.suggestMatching(names, builder);
	}

	private static java.util.concurrent.CompletableFuture<com.mojang.brigadier.suggestion.Suggestions> suggestTrusted(
			ServerCommandSource source, com.mojang.brigadier.suggestion.SuggestionsBuilder builder) {
		if (!(source.getEntity() instanceof ServerPlayerEntity self)) {
			return builder.buildFuture();
		}
		MinecraftServer server = source.getServer();
		List<String> names = new ArrayList<>();
		for (UUID id : FarmPreferences.of(server).trustedBy(self.getUuid())) {
			names.add(FarmProtection.playerDisplayName(server, id));
		}
		return CommandSource.suggestMatching(names, builder);
	}

	private static int trustList(CommandContext<ServerCommandSource> context) {
		ServerCommandSource source = context.getSource();
		if (!(source.getEntity() instanceof ServerPlayerEntity self)) {
			return 0;
		}
		if (!DreamTableConfig.trustedPlayersEnabled()) {
			source.sendError(Text.translatable("gui.the_dream_table.coop_off_server"));
			return 0;
		}
		MinecraftServer server = source.getServer();
		FarmPreferences preferences = FarmPreferences.of(server);
		List<String> trusted = preferences.trustedBy(self.getUuid()).stream()
				.map(id -> FarmProtection.playerDisplayName(server, id))
				.sorted(String.CASE_INSENSITIVE_ORDER)
				.toList();
		List<String> trusting = preferences.ownersTrusting(self.getUuid()).stream()
				.map(id -> FarmProtection.playerDisplayName(server, id))
				.sorted(String.CASE_INSENSITIVE_ORDER)
				.toList();
		source.sendFeedback(() -> trusted.isEmpty()
				? Text.translatable("gui.the_dream_table.command_trust_none")
				: Text.translatable("gui.the_dream_table.command_trust_list", String.join(", ", trusted)), false);
		if (!trusting.isEmpty()) {
			source.sendFeedback(() -> Text.translatable("gui.the_dream_table.command_trusting_list", String.join(", ", trusting)), false);
		}
		return 1;
	}

	private static int trustAdd(CommandContext<ServerCommandSource> context) {
		ServerCommandSource source = context.getSource();
		if (!(source.getEntity() instanceof ServerPlayerEntity self)) {
			return 0;
		}
		if (!DreamTableConfig.trustedPlayersEnabled()) {
			source.sendError(Text.translatable("gui.the_dream_table.coop_off_server"));
			return 0;
		}
		String input = StringArgumentType.getString(context, "player");
		MinecraftServer server = source.getServer();
		ServerPlayerEntity target = server.getPlayerManager().getPlayer(input);
		if (target == null) {
			source.sendError(Text.translatable("gui.the_dream_table.command_trust_not_online", input));
			return 0;
		}
		FarmPreferences.TrustResult result = FarmPreferences.of(server).trust(self.getUuid(), target.getUuid());
		return switch (result) {
			case ADDED -> {
				source.sendFeedback(() -> Text.translatable("gui.the_dream_table.coop_trusted", target.getName()), false);
				TableNoticePayload.info(target, Text.translatable("gui.the_dream_table.coop_trusted_by", self.getName()));
				CoopStatePayload.notifyTrustChanged(server, self.getUuid(), target.getUuid());
				yield 1;
			}
			case ALREADY_TRUSTED -> {
				source.sendError(Text.translatable("gui.the_dream_table.coop_already_trusted", target.getName()));
				yield 0;
			}
			case SELF -> {
				source.sendError(Text.translatable("gui.the_dream_table.coop_trust_self"));
				yield 0;
			}
			case LIMIT_REACHED -> {
				source.sendError(Text.translatable("gui.the_dream_table.coop_trust_limit", FarmPreferences.MAX_TRUSTED_PER_PLAYER));
				yield 0;
			}
		};
	}

	private static int trustRemove(CommandContext<ServerCommandSource> context) {
		ServerCommandSource source = context.getSource();
		if (!(source.getEntity() instanceof ServerPlayerEntity self)) {
			return 0;
		}
		if (!DreamTableConfig.trustedPlayersEnabled()) {
			source.sendError(Text.translatable("gui.the_dream_table.coop_off_server"));
			return 0;
		}
		String input = StringArgumentType.getString(context, "player");
		MinecraftServer server = source.getServer();
		FarmPreferences preferences = FarmPreferences.of(server);
		UUID targetId = resolveTrustedTarget(server, preferences, self.getUuid(), input);
		if (targetId == null || !preferences.untrust(self.getUuid(), targetId)) {
			source.sendError(Text.translatable("gui.the_dream_table.coop_not_trusted", input));
			return 0;
		}
		Text targetName = Text.literal(FarmProtection.playerDisplayName(server, targetId));
		source.sendFeedback(() -> Text.translatable("gui.the_dream_table.coop_untrusted", targetName), false);
		ServerPlayerEntity other = server.getPlayerManager().getPlayer(targetId);
		if (other != null) {
			TableNoticePayload.problem(other, Text.translatable("gui.the_dream_table.coop_untrusted_by", self.getName()));
		}
		CoopStatePayload.notifyTrustChanged(server, self.getUuid(), targetId);
		return 1;
	}

	private static UUID resolveTrustedTarget(MinecraftServer server, FarmPreferences preferences, UUID ownerUuid, String input) {
		ServerPlayerEntity online = server.getPlayerManager().getPlayer(input);
		if (online != null && preferences.isTrusted(ownerUuid, online.getUuid())) {
			return online.getUuid();
		}
		for (UUID id : preferences.trustedBy(ownerUuid)) {
			if (FarmProtection.playerDisplayName(server, id).equalsIgnoreCase(input) || id.toString().equalsIgnoreCase(input)) {
				return id;
			}
		}
		return null;
	}
}

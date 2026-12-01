package com.davisr.thedreamtable.screen.page;

import com.davisr.thedreamtable.block.entity.BuildIssue;
import com.davisr.thedreamtable.block.entity.SessionQueue;
import com.davisr.thedreamtable.client.DreamTableHologram;
import com.davisr.thedreamtable.client.DreamTableKeys;
import com.davisr.thedreamtable.farm.BuildPace;
import com.davisr.thedreamtable.farm.FarmInfo;
import com.davisr.thedreamtable.farm.FarmOptions;
import com.davisr.thedreamtable.farm.FarmOptions.Category;
import com.davisr.thedreamtable.farm.FarmOptions.FarmOption;
import com.davisr.thedreamtable.farm.FarmTemplates;
import com.davisr.thedreamtable.farm.ImportNote;
import com.davisr.thedreamtable.network.PlaceFarmPayload;
import com.davisr.thedreamtable.network.QueueFarmPayload;
import com.davisr.thedreamtable.platform.Platform;
import com.davisr.thedreamtable.screen.DreamTableScreenHandler;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.text.MutableText;
import net.minecraft.text.OrderedText;
import net.minecraft.text.Text;
import net.minecraft.util.Util;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static com.davisr.thedreamtable.screen.ui.Theme.*;

public final class WorkPage implements TablePage {
	/** Only for a farm with help text; without it the rows below move up one. */
	static final int INFO = 0;
	static final int MATERIALS = 1;
	static final int REQUIREMENTS = 2;
	static final int BUILD = 3;
	static final int QUEUE = 4;
	static final int DISCARD = 5;
	/** Back, last. */
	static final int MENU = 6;
	/** How many queued farms the status line names before "+n". */
	private static final int NAMED_QUEUED = 2;
	/** From this much, the spot already holds this farm, likely one finished before finished farms were protected. */
	private static final int EXISTING_FARM_PERCENT = 50;
	private static final int LINE_HEIGHT = 10;
	/** Room for why a build stopped and what to do about it. Kept even when the status is short, so buttons don't jump. */
	private static final int STATUS_LINES = 4;
	/** A farm with several warnings may need more, up to this. */
	private static final int MAX_STATUS_LINES = 9;

	private final PageContext ui;
	/** The farm whose Discard waits for its confirming click, and when it started waiting; null when none does. */
	private String armedFarm;
	private long armedAt;
	/** Height of the status block as last measured by {@link #measureStatus}, which each draw and height query refreshes. */
	private int statusHeight = STATUS_LINES * LINE_HEIGHT;
	/** Whether the farm {@link #infoFarm} has help text, remembered because the rows ask for it many times per frame. */
	private String infoFarm;
	private boolean hasInfo;

	public WorkPage(PageContext ui) {
		this.ui = ui;
	}

	@Override
	public void draw(DrawContext context, int mouseX, int mouseY) {
		DreamTableScreenHandler handler = ui.handler();
		FarmOption option = FarmOptions.byId(ui.farm()).orElse(null);
		ItemStack icon = option == null ? new ItemStack(Items.STRUCTURE_BLOCK) : option.icon().getDefaultStack();
		Text name = option == null ? Text.literal(ui.farm()) : option.title();
		ui.cardAt("farm", context, icon, name, flowX(), ui.view().cardY(0), ui.view().flowWidth(), mouseX, mouseY, true, true);
		drawStatus(context);
		ui.painter().progress(context, flowX(), barY(), ui.view().flowWidth(), handler.getBuildIndex(), handler.getTotal());

		if (showsInfo()) {
			ui.buttonAt("info", context, Text.translatable("gui.the_dream_table.info_button"), flowX(), rowY(INFO), mouseX, mouseY, true, false);
		}
		ui.buttonAt("materials", context, Text.translatable("gui.the_dream_table.materials"), flowX(), rowY(MATERIALS), mouseX, mouseY, true, false);
		ui.buttonAt("requirements", context, Text.translatable("gui.the_dream_table.requirements"), flowX(), rowY(REQUIREMENTS), mouseX, mouseY, true, false);
		ui.buttonAt("build", context, buildLabel(), flowX(), rowY(BUILD), mouseX, mouseY, ProjectState.canBuild(handler), true);
		// Planning is only for an idle session: the hologram shows one farm, so a build in progress leaves no spot to aim.
		ui.buttonAt("queue", context, Text.translatable("gui.the_dream_table.queue"), flowX(), rowY(QUEUE), mouseX, mouseY, canQueue(), false);
		ui.destructiveButtonAt("discard", context, Text.translatable(confirming() ? "gui.the_dream_table.confirm_discard" : "gui.the_dream_table.discard"),
				flowX(), rowY(DISCARD), mouseX, mouseY, true);
		ui.buttonAt("back", context, Text.translatable("gui.the_dream_table.back"), flowX(), rowY(MENU), mouseX, mouseY, true, false);
	}

	@Override
	public boolean click(double mouseX, double mouseY) {
		if (ui.buttonHit(mouseX, mouseY, flowX(), rowY(MENU))) {
			leave();
			return true;
		}
		if (ui.buttonHit(mouseX, mouseY, flowX(), rowY(REQUIREMENTS))) {
			ui.go(DreamTableScreenHandler.PAGE_REQUIREMENTS, DreamTableScreenHandler.BUTTON_REQUIREMENTS);
			return true;
		}
		if (ui.buttonHit(mouseX, mouseY, flowX(), rowY(MATERIALS))) {
			ui.go(DreamTableScreenHandler.PAGE_MATERIALS, DreamTableScreenHandler.BUTTON_MATERIALS);
			return true;
		}
		if (showsInfo() && ui.buttonHit(mouseX, mouseY, flowX(), rowY(INFO))) {
			ui.go(DreamTableScreenHandler.PAGE_FARM_INFO, DreamTableScreenHandler.BUTTON_FARM_INFO);
			return true;
		}
		if (ui.buttonHit(mouseX, mouseY, flowX(), rowY(BUILD))) {
			build();
			return true;
		}
		if (ui.buttonHit(mouseX, mouseY, flowX(), rowY(QUEUE))) {
			queue();
			return true;
		}
		if (ui.buttonHit(mouseX, mouseY, flowX(), rowY(DISCARD))) {
			discard();
			return true;
		}
		return false;
	}

	/** Back from a project goes to its category, or to My Schematics for an imported one. */
	public void leave() {
		armedFarm = null;
		Optional<Category> category = Category.of(FarmTemplates.baseId(ui.farm()));
		if (category.isPresent()) {
			int index = category.get().ordinal();
			ui.go(DreamTableScreenHandler.PAGE_CATEGORY + index, DreamTableScreenHandler.BUTTON_CATEGORY + index);
		} else {
			ui.go(DreamTableScreenHandler.PAGE_SCHEMES, DreamTableScreenHandler.BUTTON_SCHEMES);
		}
	}

	/** One click of Discard. */
	public void discard() {
		if (!confirming()) {
			requestDiscard();
		} else if (FarmPage.confirms(Util.getMeasuringTimeMs() - armedAt)) {
			discardNow();
		}
	}

	/** Discarding a started build takes it apart, so the same button asks for a second click within five seconds. */
	private void requestDiscard() {
		boolean started = ui.handler().getBuildIndex() > 0 && ui.handler().getPhase() != ProjectState.DONE;
		if (started) {
			armedFarm = ui.farm();
			armedAt = Util.getMeasuringTimeMs();
			ui.actions().click();
			ui.hint("gui.the_dream_table.discard_warning");
			return;
		}
		discardNow();
	}

	private void discardNow() {
		armedFarm = null;
		ui.handler().preview("", DreamTableScreenHandler.PAGE_SELECT);
		DreamTableHologram.clear();
		ui.actions().press(DreamTableScreenHandler.BUTTON_DISCARD);
	}

	public boolean confirming() {
		return ui.farm().equals(armedFarm) && FarmPage.armed(Util.getMeasuringTimeMs() - armedAt);
	}

	@Override
	public int contentHeight() {
		measureStatus(new ArrayList<>());
		return rowY(MENU) - ui.view().cardY(0) + PAD + BUTTON_HEIGHT + 8;
	}

	@Override
	public Text subtitle() {
		if (ui.handler().getPhase() == ProjectState.IDLE && DreamTableHologram.placingOff()) {
			return Text.translatable("gui.the_dream_table.placing_paused", DreamTableKeys.PLACING.getBoundKeyLocalizedText());
		}
		return ui.handler().getPhase() == ProjectState.IDLE
				? Text.translatable("gui.the_dream_table.aim", DreamTableKeys.ROTATE.getBoundKeyLocalizedText(), DreamTableKeys.MIRROR.getBoundKeyLocalizedText(), DreamTableKeys.PLACING.getBoundKeyLocalizedText())
				: Text.translatable("gui.the_dream_table.project");
	}

	public void build() {
		if (!ProjectState.canBuild(ui.handler())) {
			return;
		}
		if (ui.handler().getPhase() == ProjectState.BUILDING) {
			ui.actions().press(DreamTableScreenHandler.BUTTON_PAUSE);
			return;
		}
		if (ui.handler().getPhase() == ProjectState.IDLE && !DreamTableHologram.hasPlacement()) {
			ui.actions().click();
			ui.actions().close();
			ui.message("gui.the_dream_table.place_then_build");
			return;
		}
		Platform.clientNetwork().send(new PlaceFarmPayload(ui.handler().getTablePos(), DreamTableHologram.anchorForBuild(), DreamTableHologram.previewFacing(), DreamTableHologram.previewMirrored()));
		ui.actions().click();
	}

	public boolean canQueue() {
		return ui.handler().getPhase() == ProjectState.IDLE && ProjectState.canBuild(ui.handler());
	}

	/** Lines the farm up at the aimed spot; the server checks the spot and the queue's limit and says why when it refuses. */
	public void queue() {
		if (!canQueue()) {
			return;
		}
		if (!DreamTableHologram.hasPlacement()) {
			ui.actions().click();
			ui.actions().close();
			ui.message("gui.the_dream_table.place_then_queue");
			return;
		}
		Platform.clientNetwork().send(new QueueFarmPayload(ui.handler().getTablePos(), DreamTableHologram.anchorForBuild(), DreamTableHologram.previewFacing(), DreamTableHologram.previewMirrored()));
		ui.actions().click();
	}

	/** "Next: A, B (+n)" while farms wait behind this one. */
	private void addQueueLine(List<Line> lines) {
		List<String> queued = ui.handler().getQueuedFarms();
		if (queued.isEmpty()) {
			return;
		}
		MutableText names = Text.empty();
		for (int index = 0; index < Math.min(NAMED_QUEUED, queued.size()); index++) {
			names.append(index == 0 ? Text.empty() : Text.literal(", ")).append(SessionQueue.name(queued.get(index)));
		}
		int more = queued.size() - NAMED_QUEUED;
		lines.add(new Line(more > 0 ? Text.translatable("gui.the_dream_table.queue_next_more", names, more) : Text.translatable("gui.the_dream_table.queue_next", names), HINT));
	}

	public Text buildLabel() {
		return switch (ui.handler().getPhase()) {
			case ProjectState.BUILDING -> Text.translatable("gui.the_dream_table.pause");
			case ProjectState.BLOCKED -> Text.translatable("gui.the_dream_table.retry");
			case ProjectState.DONE -> Text.translatable("gui.the_dream_table.done_short");
			case ProjectState.WAITING -> Text.translatable("gui.the_dream_table.continue");
			case ProjectState.PAUSED -> Text.translatable("gui.the_dream_table.resume");
			default -> Text.translatable("gui.the_dream_table.build");
		};
	}

	/**
	 * The status, or, when the build stopped or waits for a reason, what happened in dark text and what to do in grey,
	 * wrapped. Before an imported farm is started, its warnings come first, so nothing is found out halfway through.
	 */
	private void drawStatus(DrawContext context) {
		List<Integer> colors = new ArrayList<>();
		List<OrderedText> lines = measureStatus(colors);
		for (int line = 0; line < Math.min(MAX_STATUS_LINES, lines.size()); line++) {
			ui.painter().draw(context, lines.get(line), flowX(), statusY() + line * LINE_HEIGHT, colors.get(line));
		}
	}

	/** One paragraph of the status block and its color. */
	public record Line(Text text, int color) {
	}

	/** The status block: warnings before the start, the status or why it stopped, then the queue. */
	public List<Line> statusTexts() {
		BuildIssue issue = currentIssue();
		List<Line> lines = new ArrayList<>();
		if (issue == null) {
			if (ui.handler().getPhase() == ProjectState.IDLE) {
				for (ImportNote note : FarmTemplates.notes(ui.farm())) {
					lines.add(new Line(note.text(), NAME));
				}
			}
			lines.add(new Line(status(), HINT));
		} else {
			lines.add(new Line(issue.what(), NAME));
			lines.add(new Line(issue.fix(), HINT));
		}
		addQueueLine(lines);
		return lines;
	}

	/** Wraps the status once and remembers its height, so the rows below it don't wrap it again on every query. */
	private List<OrderedText> measureStatus(List<Integer> colors) {
		List<OrderedText> lines = new ArrayList<>();
		for (Line line : statusTexts()) {
			addLines(lines, colors, line.text(), line.color());
		}
		statusHeight = Math.max(STATUS_LINES, Math.min(MAX_STATUS_LINES, lines.size())) * LINE_HEIGHT;
		return lines;
	}

	private void addLines(List<OrderedText> lines, List<Integer> colors, Text text, int color) {
		for (OrderedText line : ui.painter().wrap(text, ui.view().flowWidth())) {
			lines.add(line);
			colors.add(color);
		}
	}

	/** The issue matters while the build is stopped, or while it waits on a slow chunk; an old one from a finished step doesn't. */
	private BuildIssue currentIssue() {
		int phase = ui.handler().getPhase();
		return phase == ProjectState.BLOCKED || phase == ProjectState.WAITING || phase == ProjectState.BUILDING ? ui.handler().getIssue() : null;
	}

	private Text status() {
		DreamTableScreenHandler handler = ui.handler();
		return switch (handler.getPhase()) {
			case ProjectState.BUILDING -> withTimeLeft(Text.translatable("gui.the_dream_table.building", handler.getBuildIndex(), handler.getTotal()));
			case ProjectState.BLOCKED -> Text.translatable("gui.the_dream_table.blocked");
			case ProjectState.DONE -> Text.translatable("gui.the_dream_table.done");
			case ProjectState.WAITING -> Text.translatable("gui.the_dream_table.paused");
			case ProjectState.PAUSED -> withTimeLeft(Text.translatable("gui.the_dream_table.paused_build", handler.getBuildIndex(), handler.getTotal()));
			default -> idleStatus();
		};
	}

	/** Adds the estimate at the actual rate, like "~4 min". Blocks already in place are skipped, so it can finish sooner. */
	private Text withTimeLeft(Text status) {
		DreamTableScreenHandler handler = ui.handler();
		int seconds = BuildPace.secondsLeftAt(handler.getBlocksPerSecond(), handler.getTotal(), handler.getBuildIndex());
		return Text.translatable("gui.the_dream_table.with_eta", status, TimeText.of(seconds));
	}

	private Text idleStatus() {
		if (!DreamTableHologram.hasPlacement()) {
			return Text.translatable("gui.the_dream_table.place_first");
		}
		String problem = DreamTableHologram.placementProblem();
		if (!problem.isEmpty()) {
			return Text.translatable(problem);
		}
		if (lowMobFarm()) {
			return Text.translatable("gui.the_dream_table.mob_low");
		}
		int existing = DreamTableHologram.existingPercent();
		if (existing >= EXISTING_FARM_PERCENT) {
			return Text.translatable("gui.the_dream_table.existing_farm", existing);
		}
		if (ui.actions().creative()) {
			return Text.translatable("gui.the_dream_table.creative");
		}
		return ProjectState.hasAllMaterials(ui.handler())
				? Text.translatable("gui.the_dream_table.ready")
				: Text.translatable("gui.the_dream_table.partial");
	}

	/** Mob farms below sea level fill with bats and glow squids and compete with caves for spawns. */
	private boolean lowMobFarm() {
		MinecraftClient client = MinecraftClient.getInstance();
		boolean mobs = FarmOptions.Category.of(ui.farm()).filter(category -> category == FarmOptions.Category.MOBS).isPresent();
		return mobs && client.world != null && DreamTableHologram.anchorForBuild().getY() < client.world.getSeaLevel();
	}

	private int statusY() {
		return ui.view().cardY(0) + CARD_HEIGHT + 8;
	}

	private int flowX() {
		return ui.view().flowX();
	}

	private int barY() {
		return statusY() + statusHeight + 4;
	}

	private int rowY(int row) {
		int slot = row > INFO && !showsInfo() ? row - 1 : row;
		return barY() + 16 + slot * (BUTTON_HEIGHT + BUTTON_GAP);
	}

	public boolean showsInfo() {
		String farm = ui.farm();
		if (!farm.equals(infoFarm)) {
			infoFarm = farm;
			hasInfo = FarmInfo.hasInfo(farm);
		}
		return hasInfo;
	}

}

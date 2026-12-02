package com.davisr.thedreamtable.screen.page;

import com.davisr.thedreamtable.block.entity.SessionQueue;
import com.davisr.thedreamtable.client.FarmFaces;
import com.davisr.thedreamtable.client.FarmModel;
import com.davisr.thedreamtable.farm.FarmOptions;
import com.davisr.thedreamtable.farm.FarmOptions.Category;
import com.davisr.thedreamtable.farm.FarmOptions.FarmOption;
import com.davisr.thedreamtable.farm.FarmTemplate;
import com.davisr.thedreamtable.farm.FarmTemplates;
import com.davisr.thedreamtable.screen.DreamTableScreenHandler;
import com.davisr.thedreamtable.screen.ui.HomeArt;
import com.davisr.thedreamtable.screen.ui.MenuIcons;
import com.davisr.thedreamtable.screen.ui.Painter;
import com.davisr.thedreamtable.screen.ui.layout.HomeLayout;
import com.davisr.thedreamtable.screen.ui.layout.UiRect;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.DiffuseLighting;
import net.minecraft.text.OrderedText;
import net.minecraft.text.Text;
import net.minecraft.util.Util;
import net.minecraft.util.math.RotationAxis;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.function.UnaryOperator;

import static com.davisr.thedreamtable.screen.ui.Theme.*;

/** The farm work page of the home window, beside its side menu: action list on the left, status, turning 3D model and build button on the right. */
final class HomeWork {
	private static final String KEY = "gui.the_dream_table.";
	private static final int LINE_HEIGHT = 10;
	private static final int MAX_DESCRIPTION_LINES = 5;
	private static final float DEFAULT_TILT = 25.0F;
	private static final float MIN_TILT = 0.0F;
	private static final float MAX_TILT = 80.0F;
	private static final float MIN_ZOOM = 1.0F;
	private static final float MAX_ZOOM = 8.0F;
	private static final float ZOOM_STEP = 1.25F;
	private static final float TURN_DEGREES_PER_SECOND = 20.0F;
	private static final float MODEL_Z = 150.0F;

	private final PageContext ui;
	private final WorkPage work;
	private final HomeFarms.Parts parts;
	private String viewFarm;
	private UiRect lastWell;
	private boolean userMoved;
	private float yaw;
	private float tilt = DEFAULT_TILT;
	private float zoom = MIN_ZOOM;
	private float panX;
	private float panY;
	private int dragButton = -1;

	HomeWork(PageContext ui, WorkPage work, HomeFarms.Parts parts) {
		this.ui = ui;
		this.work = work;
		this.parts = parts;
	}

	void draw(DrawContext context, HomeLayout home) {
		if (!Objects.equals(viewFarm, ui.farm())) {
			resetView();
			viewFarm = ui.farm();
		}
		Painter painter = ui.painter();
		UiRect back = home.farmsBack();
		boolean overBack = parts.add("work_back_top", back, Text.translatable(KEY + "back"), Text.empty(), false, true, this::back);
		painter.buttonFrame(context, back.x(), back.y(), back.width(), back.height(), overBack, true, false);
		painter.iconAtOwnSize(context, MenuIcons.BACK, back.x() + (back.width() - 16) / 2, back.y() + (back.height() - 16) / 2, 16);
		ui.regionRing(context, "work_back_top", back);

		FarmOption option = FarmOptions.byId(ui.farm()).orElse(null);
		Text title = option != null ? option.title() : SessionQueue.name(ui.farm());
		HomeArt.title(painter, context, title, back.right() + home.pad(), back.y() + (back.height() - 8) / 2,
				home.workRight().right() - back.right() - home.pad());

		if (work.showsInfo()) {
			listButton(context, home, 0, "work_info", Text.translatable(KEY + "info_button"), true,
					() -> ui.go(DreamTableScreenHandler.PAGE_FARM_INFO, DreamTableScreenHandler.BUTTON_FARM_INFO));
		}
		listButton(context, home, 1, "work_materials", Text.translatable(KEY + "materials"), true,
				() -> ui.go(DreamTableScreenHandler.PAGE_MATERIALS, DreamTableScreenHandler.BUTTON_MATERIALS));
		listButton(context, home, 2, "work_requirements", Text.translatable(KEY + "requirements"), true,
				() -> ui.go(DreamTableScreenHandler.PAGE_REQUIREMENTS, DreamTableScreenHandler.BUTTON_REQUIREMENTS));
		listButton(context, home, 3, "work_queue", Text.translatable(KEY + "queue"), work.canQueue(), work::queue);
		discardButton(context, home.workButton(4));

		drawRight(context, home, option);
	}

	private void drawRight(DrawContext context, HomeLayout home, FarmOption option) {
		Painter painter = ui.painter();
		UiRect right = home.workRight();
		List<Integer> colors = new ArrayList<>();
		List<OrderedText> lines = work.statusLines(colors, right.width(), NAME);
		if (option != null) {
			List<OrderedText> description = painter.text().wrapLines(
					Text.translatable("farm.the_dream_table." + option.id() + ".description"), right.width());
			for (int index = 0; index < Math.min(MAX_DESCRIPTION_LINES, description.size()); index++) {
				lines.add(description.get(index));
				colors.add(HINT);
			}
		}
		DreamTableScreenHandler handler = ui.handler();
		int total = handler.getTotal();
		boolean started = total > 0 && handler.getPhase() != ProjectState.IDLE;
		int reserveForBar = started ? 10 : 0;
		int maxLines = Math.max(1, (home.workBuild().y() - home.pad() * 2 - 80 - reserveForBar - right.y()) / LINE_HEIGHT);
		int y = right.y();
		for (int index = 0; index < Math.min(maxLines, lines.size()); index++) {
			context.drawText(painter.text(), lines.get(index), right.x(), y, colors.get(index), false);
			y += LINE_HEIGHT;
		}
		if (started) {
			int barY = y + 2;
			HomeArt.bar(painter, context, right.x(), barY, right.width(), handler.getBuildIndex(), total);
			y = barY + 8;
		}

		UiRect well = home.workPicture(y);
		lastWell = well;
		HomeArt.well(painter, context, well);
		drawModel(context, well);
		Text modelHint = Text.translatable(KEY + "home.model_hint");
		int hintX = well.x() + (well.width() - painter.text().getWidth(modelHint)) / 2;
		painter.fitted(context, modelHint, Math.max(well.x() + 4, hintX), well.bottom() - 11, well.width() - 8, HINT, false);

		UiRect buildBounds = home.workBuild();
		boolean canBuild = ProjectState.canBuild(handler);
		Text buildLabel = work.buildLabel();
		boolean overBuild = parts.add("work_build", buildBounds, buildLabel, Text.empty(), false, canBuild, work::build);
		int buildColor = painter.buttonFrame(context, buildBounds.x(), buildBounds.y(), buildBounds.width(), buildBounds.height(), overBuild, canBuild, true);
		painter.fitted(context, buildLabel, buildBounds.x() + 8, buildBounds.y() + (buildBounds.height() - 8) / 2, buildBounds.width() - 16, buildColor, true);
		ui.regionRing(context, "work_build", buildBounds);
	}

	private void drawModel(DrawContext context, UiRect well) {
		FarmTemplate template = ui.template();
		if (template == null || template.steps().isEmpty() || well.height() < 16) {
			return;
		}
		List<FarmFaces.Part> modelParts = FarmFaces.outside(template, "", UnaryOperator.identity());
		FarmModel.Bounds bounds = FarmModel.bounds(template);
		int margin = Math.max(6, Math.min(well.width(), well.height()) / 12);
		float effectiveHeight = bounds.height() * 0.91F + bounds.diagonal() * 0.43F;
		float scale = Math.min((well.width() - margin * 2) / Math.max(bounds.diagonal(), 1.0F),
				(well.height() - margin * 2) / Math.max(effectiveHeight, 1.0F)) * zoom;
		float angle = currentYaw();
		float clampedPanX = clampPanX(well, panX);
		float clampedPanY = clampPanY(well, panY);

		context.enableScissor(well.x() + 1, well.y() + 1, well.right() - 1, well.bottom() - 1);
		context.draw();
		DiffuseLighting.enableGuiDepthLighting();
		var matrices = context.getMatrices();
		matrices.push();
		matrices.translate(well.x() + well.width() / 2.0F + clampedPanX, well.y() + well.height() / 2.0F + clampedPanY, MODEL_Z);
		// Flip both Y and Z so positive Y points up while keeping front-face winding intact.
		matrices.scale(scale, -scale, -scale);
		matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(tilt));
		matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(angle));
		matrices.translate(-bounds.centerX(), -bounds.centerY(), -bounds.centerZ());
		FarmModel.drawParts(MinecraftClient.getInstance().getBlockRenderManager(), modelParts, matrices, context.getVertexConsumers());
		context.draw();
		matrices.pop();
		DiffuseLighting.enableGuiDepthLighting();
		context.disableScissor();
	}

	void resetView() {
		userMoved = false;
		yaw = 0.0F;
		tilt = DEFAULT_TILT;
		zoom = MIN_ZOOM;
		panX = 0.0F;
		panY = 0.0F;
		dragButton = -1;
	}

	boolean click(double mouseX, double mouseY, int button) {
		if ((button == 0 || button == 1) && inWell(mouseX, mouseY)) {
			dragButton = button;
			return true;
		}
		return false;
	}

	boolean drag(double mouseX, double mouseY, int button, double deltaX, double deltaY) {
		if (dragButton != button || (dragButton != 0 && dragButton != 1)) {
			return false;
		}
		freezeAutoTurn();
		if (dragButton == 0) {
			yaw = (yaw + (float) deltaX) % 360.0F;
			tilt = Math.clamp(tilt + (float) deltaY, MIN_TILT, MAX_TILT);
		} else {
			panX = clampPanX(lastWell, panX + (float) deltaX);
			panY = clampPanY(lastWell, panY + (float) deltaY);
		}
		return true;
	}

	boolean release(double mouseX, double mouseY, int button) {
		if (dragButton == button && dragButton != -1) {
			dragButton = -1;
			return true;
		}
		return false;
	}

	boolean scroll(double mouseX, double mouseY, double amount) {
		if (!inWell(mouseX, mouseY)) {
			return false;
		}
		freezeAutoTurn();
		zoom = Math.clamp(zoom * (float) Math.pow(ZOOM_STEP, amount), MIN_ZOOM, MAX_ZOOM);
		return true;
	}

	private boolean inWell(double mouseX, double mouseY) {
		return lastWell != null && mouseX >= lastWell.x() && mouseX < lastWell.right()
				&& mouseY >= lastWell.y() && mouseY < lastWell.bottom();
	}

	private void freezeAutoTurn() {
		if (!userMoved) {
			yaw = currentYaw();
			userMoved = true;
		}
	}

	private float currentYaw() {
		return userMoved ? yaw : (Util.getMeasuringTimeMs() / 1000.0F * TURN_DEGREES_PER_SECOND) % 360.0F;
	}

	private static float clampPanX(UiRect well, float value) {
		if (well == null) {
			return 0.0F;
		}
		float limit = Math.max(0.0F, well.width() / 2.0F - 1.0F);
		return Math.clamp(value, -limit, limit);
	}

	private static float clampPanY(UiRect well, float value) {
		if (well == null) {
			return 0.0F;
		}
		float limit = Math.max(0.0F, well.height() / 2.0F - 1.0F);
		return Math.clamp(value, -limit, limit);
	}

	private void listButton(DrawContext context, HomeLayout home, int index, String key, Text label, boolean enabled, Runnable action) {
		Painter painter = ui.painter();
		UiRect bounds = home.workButton(index);
		boolean hovered = parts.add(key, bounds, label, Text.empty(), false, enabled, action);
		int color = painter.buttonFrame(context, bounds.x(), bounds.y(), bounds.width(), bounds.height(), hovered, enabled, false);
		painter.fitted(context, label, bounds.x() + 8, bounds.y() + (bounds.height() - 8) / 2, bounds.width() - 16, color, false);
		ui.regionRing(context, key, bounds);
	}

	private void discardButton(DrawContext context, UiRect bounds) {
		Painter painter = ui.painter();
		Text label = Text.translatable(KEY + (work.confirming() ? "confirm_discard" : "discard"));
		boolean hovered = parts.add("work_discard", bounds, label, Text.empty(), false, true, work::discard);
		int color = painter.destructiveFrame(context, bounds.x(), bounds.y(), bounds.width(), bounds.height(), hovered, true);
		painter.fitted(context, label, bounds.x() + 8, bounds.y() + (bounds.height() - 8) / 2, bounds.width() - 16, color, false);
		ui.regionRing(context, "work_discard", bounds);
	}

	private void back() {
		work.clearArmed();
		Optional<Category> category = Category.of(FarmTemplates.baseId(ui.farm()));
		if (category.isPresent()) {
			if (category.get() == Category.SMELTERS) {
				int index = category.get().ordinal();
				ui.go(DreamTableScreenHandler.PAGE_CATEGORY + index, DreamTableScreenHandler.BUTTON_CATEGORY + index);
			} else {
				ui.go(DreamTableScreenHandler.PAGE_FARMS, DreamTableScreenHandler.BUTTON_FARMS_OPEN);
			}
		} else {
			ui.go(DreamTableScreenHandler.PAGE_SCHEMES, DreamTableScreenHandler.BUTTON_SCHEMES);
		}
	}
}

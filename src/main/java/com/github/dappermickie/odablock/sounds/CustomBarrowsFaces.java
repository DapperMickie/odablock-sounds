package com.github.dappermickie.odablock.sounds;

import com.github.dappermickie.odablock.OdablockConfig;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ThreadLocalRandom;
import javax.imageio.ImageIO;
import javax.inject.Inject;
import javax.inject.Singleton;
import lombok.extern.slf4j.Slf4j;
import net.runelite.api.Client;
import net.runelite.api.GameState;
import net.runelite.api.Point;
import net.runelite.api.events.GameStateChanged;
import net.runelite.api.widgets.Widget;
import net.runelite.client.RuneLite;
import net.runelite.client.eventbus.Subscribe;

// Based on code/ideas from the VancedBarrows plugin
// (https://github.com/codyduong/VancedBarrows)
@Singleton
@Slf4j
public class CustomBarrowsFaces implements SoundAction {
	private static final int IMAGE_SIZE_RESIZABLE = 256;
	private static final int IMAGE_SIZE_FIXED = 192;
	private static final float ALPHA_PEAK_RESIZABLE = 0.65f;
	private static final float ALPHA_FADE_RESIZABLE = 0.325f;
	private static final float ALPHA_PEAK_FIXED = 0.5f;
	private static final float ALPHA_FADE_FIXED = 0.25f;

	@Inject
	private Client client;

	@Inject
	private OdablockConfig config;

	@Inject
	private CustomBarrowsFacesOverlay overlay;

	private volatile List<BufferedImage> randomFaceImages = Collections.emptyList();
	private volatile BufferedImage dharokFaceImage;
	private Widget hiddenFaceWidget;
	private int animationTick = -1;

	@Inject private ScheduledExecutorService executor;

	@Override
	public void bind(SoundTriggers triggers)
	{
		triggers.onTick(event -> onGameTick());
		triggers.onStop(this::shutDown);
		triggers.onSetting(key -> {
			if (key.startsWith("customBarrows"))
			{
				executor.submit(this::reloadImages);
			}
		});
	}

	@Subscribe
	public void onGameStateChanged(GameStateChanged event)
	{
		if (event.getGameState() != GameState.LOGGED_IN && event.getGameState() != GameState.LOADING)
		{
			resetAnimation();
		}
	}

	public void reloadImages() {
		randomFaceImages = Collections.emptyList();
		dharokFaceImage = null;

		File odafacesDir = new File(RuneLite.RUNELITE_DIR, "odablock-sounds" + File.separator + "odafaces");
		if (!odafacesDir.exists() || !odafacesDir.isDirectory()) {
			return;
		}

		// Load torvseta_face.png
		List<BufferedImage> loadedImages = new ArrayList<>();
		File torvsetaFile = new File(odafacesDir, "torvesta_face.png");
		if (!torvsetaFile.exists()) {
			torvsetaFile = new File(odafacesDir, "torvseta_face.png");
		}
		if (torvsetaFile.exists()) {
			try {
				dharokFaceImage = ImageIO.read(torvsetaFile);
			} catch (IOException e) {
				log.error("Failed to load torvseta_face.png", e);
			}
		}

		// Load oda_face_x.png and custom_face_x.png
		File[] imageFiles = odafacesDir.listFiles((dir, name) -> {
			String lowerName = name.toLowerCase(Locale.ROOT);
			return lowerName.startsWith("oda_face_") || lowerName.startsWith("custom_face_");
		});

		if (imageFiles != null) {
			for (File imageFile : imageFiles) {
				try {
					BufferedImage img = ImageIO.read(imageFile);
					if (img != null) {
						loadedImages.add(img);
					}
				} catch (IOException e) {
					log.error("Failed to load image: {}", imageFile.getName(), e);
				}
			}
		}
		randomFaceImages = Collections.unmodifiableList(loadedImages);
	}

	public void onGameTick() {
		Widget faceWidget = client.getWidget(24, 1); // Barrows faces widget
		if (faceWidget == null) {
			animationTick = -1;
			overlay.setVisible(false);
			return;
		}

		// If a jumpscare occurs (widget is not hidden) and we haven't started animating
		if (!faceWidget.isHidden() && animationTick == -1) {
			BarrowsRoom brother = BarrowsRoom.forFace(client);
			if (brother != null && brother.faceEnabled(config)) {
				List<BufferedImage> images = randomFaceImages;
				BufferedImage imgToRender = null;
				if (brother == BarrowsRoom.DHAROK) {
					imgToRender = dharokFaceImage;
				} else if (!images.isEmpty()) {
					int idx = ThreadLocalRandom.current().nextInt(images.size());
					imgToRender = images.get(idx);
				}

				if (imgToRender != null) {
					faceWidget.setHidden(true);
					hiddenFaceWidget = faceWidget;
					final boolean isFixedMode = !client.isResized();
					final int imageSize = isFixedMode ? IMAGE_SIZE_FIXED : IMAGE_SIZE_RESIZABLE;

					overlay.setImage(imgToRender);
					overlay.setOverlayLocation(getRandomOnScreenLocation(imageSize, imageSize));
					overlay.setSize(imageSize, imageSize);
					overlay.setAlpha(0.0f);
					overlay.setVisible(true);

					animationTick = 0;
				}
			}
		}

		if (animationTick >= 0) {
			// Make sure we keep hiding the vanilla widget
			faceWidget.setHidden(true);

			final boolean isFixedMode = !client.isResized();
			float alpha;
			switch (animationTick) {
				case 0:
					alpha = isFixedMode ? ALPHA_FADE_FIXED : ALPHA_FADE_RESIZABLE;
					break;
				case 1:
				case 2:
					alpha = isFixedMode ? ALPHA_PEAK_FIXED : ALPHA_PEAK_RESIZABLE;
					break;
				case 3:
					alpha = isFixedMode ? ALPHA_FADE_FIXED : ALPHA_FADE_RESIZABLE;
					break;
				case 4:
					alpha = 0.0f;
					break;
				default:
					overlay.setVisible(false);
					animationTick = -1;
					return;
			}
			overlay.setAlpha(alpha);
			animationTick++;
		}
	}

	public void resetAnimation() {
		overlay.setVisible(false);
		if (animationTick >= 0 && hiddenFaceWidget != null
			&& hiddenFaceWidget == client.getWidget(24, 1)) {
			hiddenFaceWidget.setHidden(false);
		}
		hiddenFaceWidget = null;
		animationTick = -1;
	}

	public void shutDown() {
		resetAnimation();
		randomFaceImages = Collections.emptyList();
		dharokFaceImage = null;
	}

	private Point getRandomOnScreenLocation(int imageWidth, int imageHeight) {
		int canvasWidth = client.getCanvasWidth();
		int canvasHeight = client.getCanvasHeight();

		int maxX = canvasWidth - imageWidth;
		int maxY = canvasHeight - imageHeight;

		int x = ThreadLocalRandom.current().nextInt(0, Math.max(1, maxX));
		int y = ThreadLocalRandom.current().nextInt(0, Math.max(1, maxY));

		return new Point(x, y);
	}
}

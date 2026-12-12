/*
 * Pixel Dungeon
 * Copyright (C) 2012-2015 Oleg Dolya
 *
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * Too Cruel Pixel Dungeon
 * Copyright (C) 2021-2022 TrashboxBobylev, Dreamfools and contributors
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <http://www.gnu.org/licenses/>
 */

package com.shatteredpixel.shatteredpixeldungeon.windows;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Challenges;
import com.shatteredpixel.shatteredpixeldungeon.Modifiers;
import com.shatteredpixel.shatteredpixeldungeon.SPDSettings;
import com.shatteredpixel.shatteredpixeldungeon.ShatteredPixelDungeon;
import com.shatteredpixel.shatteredpixeldungeon.debug.DebugTools;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.ChallengesBar;
import com.shatteredpixel.shatteredpixeldungeon.ui.CheckBox;
import com.shatteredpixel.shatteredpixeldungeon.ui.IconButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.Icons;
import com.shatteredpixel.shatteredpixeldungeon.ui.RedButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.shatteredpixel.shatteredpixeldungeon.ui.ScrollPane;
import com.shatteredpixel.shatteredpixeldungeon.ui.Window;
import com.shatteredpixel.shatteredpixeldungeon.utils.Difficulty;
import com.watabou.noosa.audio.Sample;
import com.watabou.noosa.ui.Component;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.Set;

/**
 * The challenge selection window. All challenges and modifiers are in one scrolling list, grouped by tier
 * (and, while editing, by whether they are enabled and by whether they are locked, see {@link ChallengePredicate}).
 *
 * Challenges can require other challenges (see {@link Challenges#requirements}): enabling one without its
 * requirements, or disabling one that another enabled challenge requires, asks to change those as well.
 *
 * In editable mode the given {@link Modifiers} are changed directly and saved to {@link SPDSettings} (so
 * pass {@code SPDSettings.modifiers()} or a copy that should replace them). Otherwise they are only shown.
 */
public class WndChallenges extends Window {

	//colours of the names of tier 2, 3 and 4 challenges
	public static final int[] TIER_COLORS = new int[]{0x79e3d2, 0xff8080, 0xd8a0ff, 0xFFFFFF};

	private static final int TTL_HEIGHT = 18;
	private static final int BTN_HEIGHT = 18;
	private static final int GAP        = 1;

	private static final Comparator<Challenges> TIER_ORDER = (a, b) -> {
		int tDiff = Integer.compare(a.tier, b.tier);
		if (tDiff != 0) return tDiff;
		return Integer.compare(a.ordinal(), b.ordinal());
	};

	private final int WIDTH = Math.min(160, (int) (PixelScene.uiCamera.width * 0.9));
	private final int HEIGHT = (int) (PixelScene.uiCamera.height * 0.9);

	private final boolean editable;
	private final Modifiers modifiers;
	private final boolean needIncrease;
	private final float oldDifficulty;

	private final ChallengeButton[] boxes = new ChallengeButton[Challenges.count()];
	private final ArrayList<IconButton> infos = new ArrayList<>();
	private final ArrayList<Challenges> shown = new ArrayList<>();

	private final RenderedTextBlock difficultyText;
	private final ChallengesBar difficultyBar;
	private final ScrollPane textScroll;

	public WndChallenges( Modifiers modifiers, final boolean editable ) {
		this(modifiers, editable, false, (o) -> true);
	}

	/**
	 * @param needIncrease  if true the window can only be closed once the difficulty is higher than it was on opening
	 * @param editableFilter the challenges that can be changed, the others are shown as locked
	 */
	public WndChallenges( Modifiers modifiers, final boolean editable, final boolean needIncrease, ChallengePredicate editableFilter ) {
		super();
		this.modifiers = modifiers;
		this.editable = editable;
		this.needIncrease = needIncrease;
		oldDifficulty = Difficulty.calculateDifficulty(modifiers);

		resize(WIDTH, HEIGHT);

		RenderedTextBlock title = PixelScene.renderTextBlock(Messages.get(this, needIncrease ? "title_more" : "title"), 12);
		title.hardlight(TITLE_COLOR);
		title.maxWidth(WIDTH);
		title.setPos(
				(WIDTH - title.width()) / 2,
				(TTL_HEIGHT - title.height()) / 2
		);
		PixelScene.align(title);
		add(title);

		difficultyText = PixelScene.renderTextBlock("", 8);
		difficultyText.maxWidth(WIDTH);
		difficultyBar = new ChallengesBar();

		textScroll = new ScrollPane(new Component());
		add(textScroll);
		textScroll.setRect(0, TTL_HEIGHT + GAP, WIDTH, BTN_HEIGHT);
		textScroll.content().add(difficultyText);
		updateDifficulty();

		float bottom = textScroll.bottom() + GAP * 2;

		difficultyBar.setRect(0, bottom, WIDTH, BTN_HEIGHT / 2f - 2);
		add(difficultyBar);
		bottom = difficultyBar.bottom() + GAP;

		// TCPD (T2.6): hide DEBUG modifier in release builds
		ArrayList<Challenges> visible = new ArrayList<>();
		for (Challenges c : Challenges.values()) {
			if (c == Challenges.DEBUG && !DebugTools.isDebugAvailable()) continue;
			visible.add(c);
		}
		Challenges[] sorted = visible.toArray(new Challenges[0]);
		Arrays.sort(sorted, listOrder(modifiers, editableFilter));

		final ScrollPane pane = new ScrollPane(new Component()) {
			@Override
			public void onClick(float x, float y) {
				//buttons in the list don't react on their own, so that scrolling can never toggle a challenge
				if (editable) {
					for (ChallengeButton box : boxes) {
						if (box != null && box.onClick(x, y)) break;
					}
				}
				for (int i = 0; i < infos.size(); i++) {
					if (infos.get(i).inside(x, y)) {
						Challenges challenge = shown.get(i);
						ShatteredPixelDungeon.scene().add(new WndTitledMessage(
								new TextTitle(Messages.titleCase(challenge.localizedName())),
								challenge.description()
						));
						break;
					}
				}
			}
		};
		add(pane);
		pane.setRect(0, bottom, WIDTH, HEIGHT - bottom - BTN_HEIGHT / 2f - GAP * 2);
		Component content = pane.content();

		//where each group of the list begins, for the scroll buttons
		final ArrayList<Float> scrollTos = new ArrayList<>();

		float pos = 0;
		for (int i = 0; i < sorted.length; i++) {
			Challenges challenge = sorted[i];
			ChallengeButton cb = new ChallengeButton(challenge, editableFilter);
			cb.checked(modifiers.isChallenged(challenge.id));
			cb.active = editable && !challenge.deprecated();

			boolean checked = modifiers.isChallenged(challenge.id);
			boolean filtered = editableFilter.test(challenge);
			int tier = challenge.tier;

			if (i == 0) {
				if (editable && checked) {
					pos = delimiter(content, pos, Messages.get(this, "enabled"), 9, TITLE_COLOR, scrollTos);
				} else {
					pos = delimiter(content, pos, tierMessage(tier), 10, TITLE_COLOR, scrollTos);
				}
			} else {
				pos += GAP;
				Challenges prev = sorted[i - 1];
				boolean prevFiltered = editableFilter.test(prev);
				boolean prevChecked = modifiers.isChallenged(prev.id);
				if (editable) {
					if (!filtered) {
						if (prevFiltered || (!checked && prevChecked)) {
							pos = delimiter(content, pos, Messages.get(this, checked ? "unavailable_enabled" : "unavailable_disabled"), 8, 0xaaaaaa, scrollTos);
						}
					} else if (!checked && (prevChecked || tier != prev.tier)) {
						pos = delimiter(content, pos, tierMessage(tier), 10, TITLE_COLOR, scrollTos);
					}
				} else {
					if (!checked) {
						if (prevChecked) {
							pos = delimiter(content, pos, Messages.get(this, "disabled"), 8, 0xaaaaaa, scrollTos);
						}
					} else if (tier != prev.tier) {
						pos = delimiter(content, pos, tierMessage(tier), 10, TITLE_COLOR, scrollTos);
					}
				}
			}

			cb.setRect(0, pos, WIDTH - 16, BTN_HEIGHT);
			content.add(cb);
			boxes[challenge.id] = cb;

			IconButton info = new IconButton(Icons.get(Icons.INFO)) {
				@Override
				protected void layout() {
					super.layout();
					//clicks are handled by the scroll pane
					hotArea.width = hotArea.height = 0;
				}
			};
			info.setRect(cb.right(), pos, 16, BTN_HEIGHT);
			content.add(info);
			infos.add(info);
			shown.add(challenge);
			pos = cb.bottom();
		}
		content.setSize(WIDTH, pos);

		bottom = pane.bottom() + GAP * 2;
		RedButton btnUp = new RedButton(Messages.get(this, "scroll_up"), 7) {
			@Override
			protected void onClick() {
				float cur = pane.content().camera.scroll.y;
				for (int i = scrollTos.size() - 1; i >= 0; i--) {
					if (scrollTos.get(i) + GAP < cur) {
						pane.scrollTo(0, scrollTos.get(i));
						return;
					}
				}
			}
		};
		btnUp.setRect(0, bottom, WIDTH / 3f, BTN_HEIGHT / 2f);
		add(btnUp);

		RedButton btnDown = new RedButton(Messages.get(this, "scroll_down"), 7) {
			@Override
			protected void onClick() {
				float cur = pane.content().camera.scroll.y;
				for (float to : scrollTos) {
					if (to - GAP > cur) {
						pane.scrollTo(0, to);
						return;
					}
				}
			}
		};
		btnDown.setRect(btnUp.right(), bottom, WIDTH / 3f, BTN_HEIGHT / 2f);
		add(btnDown);

		RedButton btnClear = new RedButton(Messages.get(this, "clear"), 7) {
			@Override
			protected void onClick() {
				for (ChallengeButton box : boxes) {
					if (box != null && box.active) box.checked(false);
				}
				updateCheckState();
			}
		};
		btnClear.setRect(btnDown.right(), bottom, WIDTH / 3f, BTN_HEIGHT / 2f);
		add(btnClear);
		if (needIncrease || !editable) {
			btnClear.enable(false);
		}
	}

	//enabled challenges first (unless they are locked), then by tier
	private static Comparator<Challenges> listOrder( Modifiers mods, ChallengePredicate editableFilter ) {
		return (a, b) -> {
			boolean ea = editableFilter.test(a);
			boolean eb = editableFilter.test(b);
			if (ea == eb) {
				ea = mods.isChallenged(a.id);
				eb = mods.isChallenged(b.id);
			}
			if (ea && !eb) return -1;
			if (!ea && eb) return 1;
			return TIER_ORDER.compare(a, b);
		};
	}

	private String tierMessage( int tier ) {
		if (tier < 5) return Messages.get(this, "tier", tier);
		return Messages.get(this, "modifiers");
	}

	private float delimiter( Component parent, float pos, String text, int size, int color, ArrayList<Float> scrollList ) {
		scrollList.add(pos);
		pos += GAP * 3;
		RenderedTextBlock tb = PixelScene.renderTextBlock(text, size);
		if (color >= 0) tb.hardlight(color);
		tb.maxWidth(WIDTH - GAP * 2);
		tb.setPos((int) ((WIDTH - tb.width()) / 2), pos);
		PixelScene.align(tb);
		parent.add(tb);
		return tb.bottom() + GAP * 3;
	}

	private void updateDifficulty() {
		String diff = Messages.get(Difficulty.class, Difficulty.align(modifiers).name);
		String text = Messages.get(this, "difficulty", diff, Difficulty.calculateDifficulty(modifiers));
		if (modifiers.isCheesed()) {
			text = Messages.get(this, "difficulty_mod", text);
		}
		difficultyText.text(text);
		difficultyText.setPos((WIDTH - difficultyText.width()) / 2, 1);
		PixelScene.align(difficultyText);
		textScroll.content().setSize(WIDTH, difficultyText.height() + 2);
		textScroll.scrollTo(0, 0);

		difficultyBar.update(modifiers);
	}

	//applies the boxes to the modifiers
	private void updateCheckState() {
		if (editable) {
			for (ChallengeButton box : boxes) {
				if (box != null && !box.challenge.deprecated()) {
					modifiers.set(box.challenge, box.checked());
				}
			}
			//the next run uses what is selected, which should never be lost by closing the window in a strange way
			if (!needIncrease) SPDSettings.modifiers(modifiers);
		}
		updateDifficulty();
	}

	@Override
	public void onBackPressed() {
		if (editable) {
			updateCheckState();

			if (needIncrease && Difficulty.calculateDifficulty(modifiers) <= oldDifficulty) {
				ShatteredPixelDungeon.scene().addToFront(new WndMessage(Messages.get(WndChallenges.class, "need_more", oldDifficulty)));
				return;
			}

			SPDSettings.modifiers(modifiers);
		}

		super.onBackPressed();
	}

	public interface ChallengePredicate {
		boolean test( Challenges challenge );
	}

	private class ChallengeButton extends CheckBox {

		final Challenges challenge;
		final ChallengePredicate filter;

		ChallengeButton( Challenges challenge, ChallengePredicate filter ) {
			super(Messages.titleCase(challenge.localizedName()));
			this.challenge = challenge;
			this.filter = filter;

			if (!filter.test(challenge)) icon.alpha(0.3f);
			if (challenge.tier > 1 && !challenge.isModifier()) {
				text.hardlight(TIER_COLORS[challenge.tier - 2]);
			}

			if (challenge.deprecated()) {
				enable(false);
			}
		}

		@Override
		public void checked( boolean value ) {
			super.checked(value);
			icon.copy(Icons.get(value ? tierChecked() : Icons.UNCHECKED));
		}

		private Icons tierChecked() {
			switch (challenge.tier) {
				case 2:
					return Icons.DIAMOND_CHECKED;
				case 3:
					return Icons.RED_CHECKED;
				default:
					return Icons.CHECKED;
			}
		}

		//asks to also change everything this challenge can't be changed without
		private void notification( String key, Set<Challenges> others, boolean targetState ) {
			StringBuilder sb = new StringBuilder();
			Challenges[] list = others.toArray(new Challenges[0]);
			Arrays.sort(list, TIER_ORDER);
			for (int i = 0; i < list.length; i++) {
				if (i > 0) sb.append(", ");
				sb.append("_").append(list[i].localizedName()).append("_");
			}
			ShatteredPixelDungeon.scene().addToFront(new WndOptions(
					Messages.get(WndChallenges.class, "notification_title"),
					Messages.get(WndChallenges.class, key, sb.toString()),
					Messages.get(WndChallenges.class, "yes"),
					Messages.get(WndChallenges.class, "no")
			) {
				@Override
				protected void onSelect( int index ) {
					if (index != 0) return;
					for (Challenges other : others) {
						boxes[other.id].checked(targetState);
					}
					ChallengeButton.this.checked(targetState);
					updateCheckState();
				}
			});
		}

		//called by the scroll pane, returns true if the click was on this button
		boolean onClick( float x, float y ) {
			if (!inside(x, y)) return false;
			if (!active) return false;

			Sample.INSTANCE.play(Assets.Sounds.CLICK);
			if (filter.test(challenge)) {
				if (checked()) {
					if (modifiers.canDisable(challenge)) {
						checked(false);
						updateCheckState();
					} else {
						notification("cant_disable", modifiers.recursiveDependantsFilterEnabled(challenge, modifiers), false);
					}
				} else {
					if (modifiers.canEnable(challenge)) {
						checked(true);
						updateCheckState();
					} else {
						notification("cant_enable", modifiers.recursiveRequirements(challenge), true);
					}
				}
			}
			return true;
		}

		@Override
		public void enable( boolean value ) {
			super.enable(value && !challenge.deprecated());
		}

		@Override
		protected void layout() {
			super.layout();
			//clicks are handled by the scroll pane
			hotArea.width = hotArea.height = 0;
		}
	}
}

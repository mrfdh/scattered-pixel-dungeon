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
import com.shatteredpixel.shatteredpixeldungeon.Chrome;
import com.shatteredpixel.shatteredpixeldungeon.Modifiers;
import com.shatteredpixel.shatteredpixeldungeon.Rankings;
import com.shatteredpixel.shatteredpixeldungeon.ShatteredPixelDungeon;
import com.shatteredpixel.shatteredpixeldungeon.effects.Effects;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.RankingsScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.shatteredpixel.shatteredpixeldungeon.ui.ScrollPane;
import com.shatteredpixel.shatteredpixeldungeon.ui.Window;
import com.watabou.noosa.Group;
import com.watabou.noosa.Image;
import com.watabou.noosa.NinePatch;
import com.watabou.noosa.audio.Sample;
import com.watabou.noosa.ui.Component;

import java.util.ArrayList;

import static com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene.align;

public class WndDynastyInfo extends Window {

	public static final int COLOR_NEGATIVE = 0xFF4444;
	public static final int COLOR_POSITIVE = 0x44FF44;
	private static final int GAP = 4;
	private static final int PADDINGS = 2;

	private final int WIDTH = Math.min(160, (int) (PixelScene.uiCamera.width * 0.9f));
	private final int HEIGHT = (int) (PixelScene.uiCamera.height * 0.85f);

	private final Rankings.Dynasty dynasty;
	private final Component base;
	private final ArrayList<DynastyRecordRow> recordRows = new ArrayList<>();

	public WndDynastyInfo(Rankings.Dynasty dyn) {
		super(0, 0, Chrome.get(Chrome.Type.SCROLL));
		this.dynasty = dyn;

		resize(WIDTH, HEIGHT);
		ScrollPane sp = new ScrollPane(new Component()) {
			@Override
			public void onClick(float x, float y) {
				for (DynastyRecordRow row : recordRows) {
					if (row.inside(x, y)) {
						Sample.INSTANCE.play(Assets.Sounds.CLICK);
						ShatteredPixelDungeon.scene().addToFront(new WndRanking(row.record));
						return;
					}
				}
			}
		};
		add(sp);
		base = sp.content();

		float top = PADDINGS;
		top = createInfo(top);

		if (!dynasty.records.isEmpty() && (!dynasty.finished || dynasty.records.get(dynasty.records.size() - 1).win)) {
			top = entry(dynasty.finished ? -1 : -2, top);
		}

		for (int i = dynasty.records.size() - 1; i >= 0; i--) {
			top = entry(i, top);
		}
		base.setSize(WIDTH, top + PADDINGS);
		align(base);

		//set scroll pane bounds after content height is known so the scrollbar thumb sizes accurately
		sp.setRect(0, 0, WIDTH, HEIGHT);
		sp.scrollTo(0, 0);
	}

	private float createInfo(float top) {
		NinePatch bg = Chrome.get(Chrome.Type.TOAST_TR);
		bg.hardlight(0x8e866c);
		bg.y = top;
		bg.width = WIDTH * 0.95f;
		bg.x = (WIDTH - bg.width) / 2f;
		base.add(bg);

		top += bg.marginTop() + PADDINGS;

		int mw = (int) bg.innerWidth() - PADDINGS * 2;

		top = middleText(dynasty.name, 9, TITLE_COLOR, top, mw).bottom() + GAP;
		if (dynasty.epic) {
			top = middleText(Messages.get(this, "epic"), 8, WndChallenges.TIER_COLORS[0], top, mw).bottom() + GAP;
		}
		top = middleText(Messages.get(this, dynasty.surface ? "belongs_surface" : "belongs_dungeon"), 8, -1, top, mw).bottom() + GAP;

		top += GAP * 2;

		float left = bg.x + bg.marginLeft() + PADDINGS;

		int amount = dynasty.length();
		top = infoLine(base, Messages.get(this, "runs"), Integer.toString(amount), left, top, mw);
		top = infoLine(base, Messages.get(this, "difficulty"), Messages.decimalFormat("#.##", dynasty.maxDifficulty()), left, top, mw);

		bg.height = top - bg.y + bg.marginBottom();
		bg.size(bg.width, bg.height);
		align(bg);

		top = createChains(bg.y + bg.height - 1, 3);
		return top - 1;
	}

	private float entry(int id, float top) {
		NinePatch outline = Chrome.get(id < 0 ? Chrome.Type.TOAST : Chrome.Type.TOAST_TR);
		base.add(outline);

		float mw1 = WIDTH * 0.95f - outline.marginHor() - PADDINGS * 2;
		Component row;
		Rankings.Record cur = null;
		if (id >= 0) {
			cur = dynasty.records.get(id);
			DynastyRecordRow recRow = new DynastyRecordRow(id, cur);
			recRow.setSize(Math.min(mw1, RankingsScene.MAX_ROW_WIDTH), RankingsScene.ROW_HEIGHT_MAX);
			base.add(recRow);
			recordRows.add(recRow);
			row = recRow;
		} else {
			RenderedTextBlock bl = PixelScene.renderTextBlock(Messages.get(this, id == -1 ? "lost" : "wip"), 8);
			row = bl;
			bl.maxWidth((int) mw1);
			base.add(bl);
			align(bl);
		}

		center(top + outline.marginTop() + PADDINGS, row);
		outline.size(mw1 + outline.marginHor() + PADDINGS * 2, row.height() + outline.marginVer() + PADDINGS * 2);
		outline.x = (WIDTH - outline.width) / 2f;
		outline.y = top;
		align(outline);

		top = outline.y + outline.height;

		if (id == 0) return top;

		top = createChains(top - 1, 2);

		if (cur == null) return top - 1;

		Rankings.Record prev = dynasty.records.get(id - 1);

		Modifiers.ChallengesDifference diff = Modifiers.challengesDifference(prev.modifiers(), cur.modifiers());
		if (diff.added.isEmpty() && diff.removed.isEmpty()) return top - 1;

		NinePatch textBg = Chrome.get(Chrome.Type.TOAST_TR);
		textBg.hardlight(0x8e866c);
		base.add(textBg);

		textBg.y = top;
		int mtw = (int) (WIDTH * 0.95f) - textBg.marginHor() - PADDINGS * 2;
		int mw = 0;

		top += PADDINGS + textBg.marginTop();

		for (Challenges entry : diff.added) {
			RenderedTextBlock bl = middleText("+" + entry.localizedName(), 8, COLOR_POSITIVE, top, mtw);
			mw = Math.max(mw, (int) bl.width());
			top = bl.bottom() + GAP;
		}
		for (Challenges entry : diff.removed) {
			RenderedTextBlock bl = middleText("-" + entry.localizedName(), 8, COLOR_NEGATIVE, top, mtw);
			mw = Math.max(mw, (int) bl.width());
			top = bl.bottom() + GAP;
		}

		textBg.size(mw + PADDINGS * 2 + textBg.marginHor(), top - textBg.y - GAP + PADDINGS * 2 + textBg.marginBottom());
		textBg.x = (WIDTH - textBg.width) / 2f;
		align(textBg);

		top = textBg.y + textBg.height;

		top = createChains(top - 1, 2) - 1;

		return top;
	}

	private float createChains(float top, int amount) {
		for (int i = amount; i > 0; i--) {
			Image c = new Image(Effects.get(Effects.Type.CHAIN));
			base.add(c);
			c.y = top;
			c.x = (WIDTH - c.width) / 2f;
			top += c.height;
			align(c);
		}
		return top;
	}

	private float infoLine(Group parent, String label, String value, float left, float pos, float width) {
		RenderedTextBlock txt = PixelScene.renderTextBlock(label, 7);
		txt.setPos(left, pos);
		parent.add(txt);

		txt = PixelScene.renderTextBlock(value, 7);
		txt.setPos(left + width * 0.7f, pos);
		align(txt);
		parent.add(txt);

		return pos + GAP + txt.height();
	}

	private RenderedTextBlock middleText(String text, int textSize, int color, float top, int maxWidth) {
		RenderedTextBlock block = PixelScene.renderTextBlock(text, textSize);
		if (color > 0) block.hardlight(color);
		block.align(RenderedTextBlock.CENTER_ALIGN);
		base.add(block);
		block.maxWidth(maxWidth);
		center(top, block);
		align(block);

		return block;
	}

	private void center(float y, Component c) {
		c.setPos((WIDTH - c.width()) / 2f, y);
	}

	//embedded rankings row whose own PointerArea is disabled so the parent ScrollPane handles dragging and taps
	private static class DynastyRecordRow extends RankingsScene.Record {
		final Rankings.Record record;

		DynastyRecordRow(int pos, Rankings.Record rec) {
			super(pos, false, rec, true);
			this.record = rec;
			hotArea.active = false;
		}

		@Override
		public void update() {
			super.update();
			hotArea.active = false;
		}
	}
}

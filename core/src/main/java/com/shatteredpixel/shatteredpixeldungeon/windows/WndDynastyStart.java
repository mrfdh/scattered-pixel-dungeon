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

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.Modifiers;
import com.shatteredpixel.shatteredpixeldungeon.Rankings;
import com.shatteredpixel.shatteredpixeldungeon.SPDSettings;
import com.shatteredpixel.shatteredpixeldungeon.ShatteredPixelDungeon;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.HeroSelectScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.RankingsScene;
import com.shatteredpixel.shatteredpixeldungeon.utils.NamesGenerator;
import com.watabou.noosa.Game;

public class WndDynastyStart extends WndOptions {

	private Rankings.Dynasty current;
	private boolean surface;

	public static void showOrRankings(boolean surface) {
		if (Dungeon.daily || !Dungeon.customSeedText.isEmpty()
				|| Rankings.INSTANCE.records == null
				|| Rankings.INSTANCE.lastRecord < 0
				|| Rankings.INSTANCE.lastRecord >= Rankings.INSTANCE.records.size()) {
			Game.switchScene(RankingsScene.class);
			return;
		}
		Rankings.Dynasty dyn = Dungeon.modifiers.getDynasty();
		if (dyn != null) {
			Game.scene().addToFront(new WndDynastyStart(dyn));
		} else {
			Game.scene().addToFront(new WndDynastyStart(surface));
		}
	}

	public WndDynastyStart() {
		this(false);
	}

	public WndDynastyStart(boolean surface) {
		super(
				Messages.get(WndDynastyStart.class, "title_new"),
				Messages.get(WndDynastyStart.class, "message_new"),
				Messages.get(WndDynastyStart.class, "no"),
				Messages.get(WndDynastyStart.class, "regular"),
				Messages.get(WndDynastyStart.class, "epic")
		);
		this.surface = surface;
	}

	public WndDynastyStart(Rankings.Dynasty current) {
		super(
				Messages.get(WndDynastyStart.class, "title"),
				Messages.get(WndDynastyStart.class,
						Rankings.INSTANCE.records.get(Rankings.INSTANCE.lastRecord).win ? "message" : "message_fail"),
				Messages.get(WndDynastyStart.class, "continue")
		);
		this.current = current;
	}

	@Override
	public void onBackPressed() {
		if (current == null) {
			super.onBackPressed();
			Game.switchScene(RankingsScene.class);
		}
	}

	@Override
	protected void onSelect(int index) {
		Rankings.Record cur = Rankings.INSTANCE.records.get(Rankings.INSTANCE.lastRecord);
		boolean newDynasty = false;
		if (current == null) {
			newDynasty = true;
			boolean epic = false;
			switch (index) {
				case 0:
					Game.switchScene(RankingsScene.class);
					return;
				case 1:
					epic = false;
					break;
				case 2:
					epic = true;
					break;
			}
			current = new Rankings.Dynasty();
			current.epic = epic;
			current.surface = surface;
			current.records.add(cur);
		}
		if (!cur.win) {
			ShatteredPixelDungeon.switchScene(RankingsScene.class);
			return;
		}

		if (newDynasty || current.name == null || current.name.isEmpty()) {
			current.name = NamesGenerator.dynastyName(current.epic);
		}
		if (newDynasty) {
			Rankings.INSTANCE.dynasties.put(current.id, current);
		}
		Rankings.INSTANCE.save();
		SPDSettings.modifiers(new Modifiers(Dungeon.modifiers).setDynasty(current.id));
		ShatteredPixelDungeon.switchScene(HeroSelectScene.class);
	}
}

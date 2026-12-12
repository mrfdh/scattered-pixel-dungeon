/*
 * Pixel Dungeon
 * Copyright (C) 2012-2015 Oleg Dolya
 *
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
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

package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

import com.shatteredpixel.shatteredpixeldungeon.Challenges;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.Statistics;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;

public class Countdown extends FlavourBuff implements Hero.Doom {

	public static final float DESCEND_TIME = 300;
	public static final float ASCEND_TIME = 150;

	{
		type = Buff.buffType.NEUTRAL;
	}

	public static float timeMultiplier() {
		float mult = 1.0f;
		if (Challenges.BIG_LEVELS.enabled()) mult *= 2;
		if (Challenges.BIGGER_LEVELS.enabled()) mult *= 2;
		if (Challenges.HUGE_LEVELS.enabled()) mult *= 2;
		if (Challenges.SMALL_LEVELS.enabled()) mult /= 2;
		return mult;
	}

	@Override
	public boolean act() {
		//quest branches are not part of the descent, see pause()
		if (Dungeon.branch == 0) {
			int chapter = Math.max(0, (Statistics.deepestFloor - 1) / 5);
			target.damage((chapter + 1) * 3, this);
		}
		spend(TICK);
		return true;
	}

	//called for all time the hero spends on a quest branch, so that the remaining time doesn't change
	public void pause( float time ) {
		if (cooldown() > 0) spendConstant( time );
	}

	@Override
	public float iconFadePercent() {
		float p = Math.max(0, (DESCEND_TIME / 2 - visualcooldown()) / (DESCEND_TIME / 2));
		if (Math.abs(visualcooldown() - 1) <= 1e-4) {
			p = 0;
		}
		return p;
	}

	@Override
	public int icon() {
		if (cooldown() > 0) {
			return BuffIndicator.COUNTDOWN1;
		} else {
			return BuffIndicator.COUNTDOWN2;
		}
	}

	@Override
	public String desc() {
		if (cooldown() > 0) {
			return Messages.get(this, "desc", dispTurns());
		} else {
			return Messages.get(this, "descdeadly");
		}
	}

	@Override
	public void detach() {
		//This buff can't be detached
	}

	@Override
	public void onDeath() {
		Dungeon.fail(getClass());
		GLog.n(Messages.get(this, "ondeath"));
	}
}

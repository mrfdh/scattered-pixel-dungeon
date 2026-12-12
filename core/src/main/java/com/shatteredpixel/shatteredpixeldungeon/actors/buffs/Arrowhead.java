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
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.watabou.utils.Bundle;

public class Arrowhead extends Buff implements DamageAmplificationBuff {
	private static final String STACKS = "arrowhead_stacks";
	private int stacks;

	{
		type = buffType.POSITIVE;
		//THUNDERSTRUCK stacks are only given at the start of a run, so revival must not remove them
		revivePersists = Challenges.THUNDERSTRUCK.enabled();
	}

	private float cooldownTime() {
		return Challenges.THUNDERSTRUCK.enabled() ? 420f : 20f;
	}

	@Override
	public boolean act() {
		stacks--;
		if ( stacks <= 0 ) {
			detach();
			return true;
		}
		spend( cooldownTime() );
		return true;
	}

	@Override
	public int icon() {
		return BuffIndicator.FURY;
	}

	@Override
	public String desc() {
		return Messages.get( this, "desc", stacks, Math.round( stacks * 100 * 0.3f ), Math.round( stacks * 100 * 0.1f ) );
	}

	@Override
	public float damageMultiplier( Object source ) {
		if ( source instanceof Hunger ) return 1f;
		return 1 + stacks * 0.3f;
	}

	public Arrowhead addStack() {
		stacks++;
		postpone( cooldownTime() );
		return this;
	}

	public Arrowhead set( int stacks ) {
		this.stacks = stacks;
		postpone( cooldownTime() );
		return this;
	}

	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle( bundle );
		bundle.put( STACKS, stacks );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle( bundle );
		stacks = bundle.getInt( STACKS );
	}

	public static class MobArrowhead extends Buff implements DamageAmplificationBuff {
		{
			challengeBuff = true;
		}

		@Override
		public float damageMultiplier( Object source ) {
			Arrowhead arrowhead = Dungeon.hero.buff( Arrowhead.class );
			if ( arrowhead == null ) return 1;
			return 1 + arrowhead.stacks * 0.1f;
		}
	}
}

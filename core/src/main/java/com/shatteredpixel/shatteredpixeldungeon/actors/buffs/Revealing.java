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

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;

//Keeps the mob visible through fog of war while attached. See ChampionEnemy.isAlwaysVisible,
// which Dungeon.observe and Level.updateFieldOfView consult.
public class Revealing extends FlavourBuff {

	//only refresh vision when the mob is already part of the live level (not during level gen or save restore,
	//where Dungeon.level may still be the previous level)
	private void refreshVision( Char ch ) {
		if ( ch instanceof Mob && Dungeon.level != null && Dungeon.hero != null
				&& Dungeon.level.mobs.contains( ch ) ) {
			Dungeon.observe();
			GameScene.updateFog( ch.pos, 2 );
		}
	}

	@Override
	public boolean attachTo( Char target ) {
		if ( super.attachTo( target ) ) {
			refreshVision( target );
			return true;
		}
		return false;
	}

	@Override
	public void detach() {
		Char ch = target;
		super.detach();
		refreshVision( ch );
	}
}

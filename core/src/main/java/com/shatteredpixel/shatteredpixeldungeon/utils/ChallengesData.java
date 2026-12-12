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

package com.shatteredpixel.shatteredpixeldungeon.utils;

import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ChampionEnemy;
import com.watabou.utils.Bundlable;
import com.watabou.utils.Bundle;

/**
 * Per-run data that challenges need to keep between saves.
 */
public class ChallengesData implements Bundlable {

	public ChampionEnemy.NormalChampionsDeck normalChampionsDeck;
	public ChampionEnemy.EliteChampionsDeck eliteChampionsDeck;

	public ChampionEnemy.NormalChampionsDeck kingOfAHillChampionsDeck;
	public ChampionEnemy.EliteChampionsDeck hailToTheKingChampions;

	//number of champions spawned by the champion challenges so far, every 3rd one is an elite with ELITE_CHAMPIONS
	public int championsRolled = 0;

	/** Counts a new champion spawn, and returns true if it should be an elite champion (every 3rd). */
	public boolean nextChampionIsElite() {
		return ++championsRolled % 3 == 0;
	}

	public void init() {
		championsRolled = 0;
		normalChampionsDeck = new ChampionEnemy.NormalChampionsDeck();
		eliteChampionsDeck = new ChampionEnemy.EliteChampionsDeck();
		kingOfAHillChampionsDeck = new ChampionEnemy.NormalChampionsDeck();
		hailToTheKingChampions = new ChampionEnemy.EliteChampionsDeck();
	}

	public static final String CHAMPION_DECK_NORMAL = "champion_deck_normal";
	public static final String CHAMPION_DECK_ELITE = "champion_deck_elite";
	public static final String KING_DECK_NORMAL = "king_deck_normal";
	public static final String KING_DECK_ELITE = "king_deck_elite";
	public static final String CHAMPIONS_ROLLED = "champions_rolled";

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		normalChampionsDeck = (ChampionEnemy.NormalChampionsDeck) bundle.get( CHAMPION_DECK_NORMAL );
		eliteChampionsDeck = (ChampionEnemy.EliteChampionsDeck) bundle.get( CHAMPION_DECK_ELITE );
		kingOfAHillChampionsDeck = (ChampionEnemy.NormalChampionsDeck) bundle.get( KING_DECK_NORMAL );
		hailToTheKingChampions = (ChampionEnemy.EliteChampionsDeck) bundle.get( KING_DECK_ELITE );
		championsRolled = bundle.getInt( CHAMPIONS_ROLLED );

		if ( normalChampionsDeck == null ) normalChampionsDeck = new ChampionEnemy.NormalChampionsDeck();
		if ( eliteChampionsDeck == null ) eliteChampionsDeck = new ChampionEnemy.EliteChampionsDeck();
		if ( kingOfAHillChampionsDeck == null ) kingOfAHillChampionsDeck = new ChampionEnemy.NormalChampionsDeck();
		if ( hailToTheKingChampions == null ) hailToTheKingChampions = new ChampionEnemy.EliteChampionsDeck();
	}

	@Override
	public void storeInBundle( Bundle bundle ) {
		bundle.put( CHAMPION_DECK_NORMAL, normalChampionsDeck );
		bundle.put( CHAMPION_DECK_ELITE, eliteChampionsDeck );
		bundle.put( KING_DECK_NORMAL, kingOfAHillChampionsDeck );
		bundle.put( KING_DECK_ELITE, hailToTheKingChampions );
		bundle.put( CHAMPIONS_ROLLED, championsRolled );
	}
}

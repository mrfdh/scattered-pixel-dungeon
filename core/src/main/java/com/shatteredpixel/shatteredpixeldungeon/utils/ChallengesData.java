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

import com.watabou.utils.Bundlable;
import com.watabou.utils.Bundle;

/**
 * Per-run data that challenges need to keep between saves.
 */
public class ChallengesData implements Bundlable {

	//TODO(tcpd-port T2.2): champion decks. The mod keeps four Deck<ChampionEnemy.Type> here:
	// normalChampionsDeck, eliteChampionsDeck, kingOfAHillChampionsDeck and hailToTheKingChampions
	// (note the mod's KING_DECK_* bundle keys are the same strings as the NORMAL/ELITE ones, which is a bug; use unique keys)

	public void init() {
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
	}

	@Override
	public void storeInBundle(Bundle bundle) {
	}
}

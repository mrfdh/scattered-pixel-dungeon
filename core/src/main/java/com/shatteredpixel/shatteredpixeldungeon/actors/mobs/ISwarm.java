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

package com.shatteredpixel.shatteredpixeldungeon.actors.mobs;

import com.shatteredpixel.shatteredpixeldungeon.Challenges;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Ascension;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Burning;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ChampionEnemy;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.KothBanned;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Poison;
import com.watabou.utils.Random;

import java.util.HashSet;

public interface ISwarm {

	float SPLIT_DELAY = 1f;

	static <T extends Mob, U extends Buff & ISwarm> T split( T original, T clone ) {
		return split( original, clone, null, (ISwarm) null );
	}

	static <T extends Mob, U extends Buff & ISwarm> T split( T original, T clone, ISwarm parentSwarm, Class<U> swarmBuffClass ) {
		ISwarm swarm = null;
		if ( swarmBuffClass != null ) {
			U attached = Buff.affect( clone, swarmBuffClass );
			if ( attached instanceof ChampionEnemy.EliteChampion ) {
				((ChampionEnemy.EliteChampion) attached).guardiansCooldown =
						((ChampionEnemy.EliteChampion) attached).guardsSummonCooldown();
			}
			swarm = attached;
		}
		return split( original, clone, parentSwarm, swarm );
	}

	static <T extends Mob> T split( T original, T clone, ISwarm parentSwarm, ISwarm childSwarm ) {
		if ( parentSwarm == null && original instanceof ISwarm ) {
			parentSwarm = (ISwarm) original;
		}
		if ( childSwarm == null && clone instanceof ISwarm ) {
			childSwarm = (ISwarm) clone;
		}
		if ( parentSwarm != null && childSwarm != null ) {
			childSwarm.setGeneration( parentSwarm.generation() + 1 );
		}
		clone.EXP = 0;
		if ( original.buff( Burning.class ) != null ) {
			Buff.affect( clone, Burning.class ).reignite( clone );
		}
		if ( original.buff( Poison.class ) != null ) {
			Buff.affect( clone, Poison.class ).set( 3 );
		}

		// Preserve revive-persisting non-champion buffs (e.g., AllyBuffs, AscensionChallenge)
		for (Buff b : original.buffs()) {
			if ( b != null && b.revivePersists && !(b instanceof ChampionEnemy) ) {
				Buff.affect( clone, b.getClass() );
			}
		}

		// Copy regular champion titles (preserve duplicates in DUNGEON_OF_CHAMPIONS)
		for (ChampionEnemy buff : original.buffs( ChampionEnemy.class )) {
			if ( !(buff instanceof ChampionEnemy.EliteChampion) ) {
				if ( Challenges.DUNGEON_OF_CHAMPIONS.enabled() ) {
					Buff.append( clone, buff.getClass() );
				} else {
					Buff.affect( clone, buff.getClass() );
				}
			}
		}

		// In DUNGEON_OF_CHAMPIONS, pass along one random elite title (with full guardian cooldown)
		if ( Challenges.ELITE_CHAMPIONS.enabled() && Challenges.DUNGEON_OF_CHAMPIONS.enabled() ) {
			HashSet<ChampionEnemy.EliteChampion> elites = original.buffs( ChampionEnemy.EliteChampion.class );
			ChampionEnemy.EliteChampion elite = Random.element( elites );
			if ( elite != null && (childSwarm == null || elite.getClass() != childSwarm.getClass()) ) {
				ChampionEnemy.EliteChampion copied = Buff.append( clone, elite.getClass() );
				if ( copied != null ) {
					copied.guardiansCooldown = elite.guardsSummonCooldown();
				}
			}
		}

		if ( Challenges.KING_OF_A_HILL.enabled() ) {
			Buff.prolong( clone, KothBanned.class, KothBanned.BAN_DURATION );
		}
		Buff.affect( clone, Ascension.BannedAscension.class );
		return clone;
	}

	int generation();

	void setGeneration( int generation );
}

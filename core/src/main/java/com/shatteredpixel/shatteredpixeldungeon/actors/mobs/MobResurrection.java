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

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Challenges;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.Statistics;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Ascension;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Corruption;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Doom;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Extermination;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Paralysis;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Tumblered;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.NPC;
import com.shatteredpixel.shatteredpixeldungeon.effects.CellEmitter;
import com.shatteredpixel.shatteredpixeldungeon.effects.Flare;
import com.shatteredpixel.shatteredpixeldungeon.effects.Speck;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfHealing;
import com.shatteredpixel.shatteredpixeldungeon.levels.features.Chasm;
import com.watabou.noosa.Camera;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.ColorMath;
import com.watabou.utils.Random;

/**
 * Mobs that come back to life when killed: REBIRTH (once), and the same mechanism with more
 * levels for ASCENSION and {@link Ascension.ForcedAscension}. Each resurrection doubles max HP
 * and raises the level of the mob's {@link Ascension} buff, which grants the per-level effects.
 */
public final class MobResurrection {

	private MobResurrection() {
	}

	/** @return how many times this mob may come back to life */
	public static int maxLevel( Mob mob ) {
		if ( Challenges.ASCENSION.enabled() || mob.buff( Ascension.ForcedAscension.class ) != null ) {
			return 6;
		} else if ( Challenges.REBIRTH.enabled() ) {
			return 1;
		}
		return 0;
	}

	/** @return the probability that this death does not stick */
	public static float chance( Mob mob ) {
		Ascension buff = mob.buff( Ascension.class );
		int level = buff == null ? 0 : buff.level;

		if ( level >= 2 && mob.buff( Extermination.class ) != null ) return 0;
		if ( mob.buff( Ascension.ForcedAscension.class ) != null ) return 1;

		float chance = .33f;

		float expected = Math.max( mob.maxLvl, Dungeon.scalingDepth() );
		float heroLvl = Dungeon.hero.lvl;

		if ( heroLvl > expected ) {
			float offset = Math.max( 0, 10 - expected );
			chance = .33f + ((1 - .33f) * ((heroLvl - expected + offset) * 30 / (35 - offset - expected))) / 30;
		}

		if ( Statistics.amuletObtained && chance < .66f ) {
			chance = .66f;
		}

		if ( level > 0 ) {
			if ( heroLvl <= expected )     chance *= 0.5 / Math.sqrt( level );
			if ( heroLvl <= expected + 2 ) chance *= 0.75 / Math.sqrt( level );
		}

		return chance;
	}

	/**
	 * Called from {@link Mob#die} once the death would otherwise be final.
	 *
	 * @return true if the mob came back to life and the death should be abandoned
	 */
	public static boolean tryResurrect( Mob mob, Object cause ) {
		if ( cause == Chasm.class || Dungeon.hero == null ) return false;

		int max = maxLevel( mob );
		if ( max <= 0 || !mob.canAscend() ) return false;
		if ( mob instanceof NPC || mob instanceof MirrorWraith ) return false;
		//allies stay dead, but corrupted enemies can break free by coming back
		if ( mob.alignment != Char.Alignment.ENEMY && mob.buff( Corruption.class ) == null ) return false;

		Ascension buff = Buff.affect( mob, Ascension.class );
		if ( buff.level >= max || Random.Float() >= chance( mob ) ) return false;

		buff.level++;
		mob.HT *= 2;
		mob.HP = mob.HT;

		PotionOfHealing.cure( mob );
		Buff.detachMany( mob, Paralysis.class, Corruption.class, Doom.class, Tumblered.class );

		if ( mob.sprite != null ) {
			float mult = (float) buff.level / max;
			int raysColor = max == 1 ? 0xFFFF66 : ColorMath.interpolate( 0xFFFF66, 0xFF0000, mult );

			Sample.INSTANCE.play( Assets.Sounds.CHARGEUP, 2, 1f );
			Camera.main.shake( 2 * mult, 2f * (1 + mult) );

			if ( buff.level < 6 ) {
				new Flare( 8, 32 ).color( raysColor, true ).show( mob.sprite, 2f * (1 + mult) );
				CellEmitter.get( mob.pos ).start( Speck.factory( Speck.LIGHT ), 0.2f, 3 );
			} else {
				new Flare( 8, 64 ).color( 0xFF0000, false ).show( mob.sprite, 4f );
				CellEmitter.get( mob.pos ).start( Speck.factory( Speck.RED_LIGHT ), 0.2f, 9 );
			}
		}
		return true;
	}
}

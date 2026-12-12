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

package com.shatteredpixel.shatteredpixeldungeon.items.weapon.curses.challenged;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.LevelObject;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.*;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSprite;
import com.watabou.utils.PathFinder;
import com.watabou.utils.Random;
import com.watabou.utils.Reflection;

import java.util.HashSet;
import java.util.Set;

public class Trapping extends Weapon.Enchantment {
	private static final ItemSprite.Glowing BLACK = new ItemSprite.Glowing( 0x000000 );

	private static final float CHANCE = 0.25f;
	private static final float DELAY = 2f;

	//TCPD (T2.3): the mod's Trap.trapClasses list, reduced to the traps that exist in v4
	@SuppressWarnings("unchecked")
	private static final Class<? extends Trap>[] TRAPS = new Class[]{
			AlarmTrap.class, BlazingTrap.class, BurningTrap.class, ChillingTrap.class,
			ConfusionTrap.class, CorrosionTrap.class, CursedWandTrap.class, CursingTrap.class,
			DisarmingTrap.class, DisintegrationTrap.class, DistortionTrap.class, ExplosiveTrap.class,
			FlashingTrap.class, FlockTrap.class, FrostTrap.class, GeyserTrap.class,
			GrimTrap.class, GrippingTrap.class, GuardianTrap.class, OozeTrap.class,
			PitfallTrap.class, PoisonDartTrap.class, RockfallTrap.class, ShockingTrap.class,
			StormTrap.class, SummoningTrap.class, TeleportationTrap.class, TenguDartTrap.class,
			ToxicTrap.class, WarpingTrap.class, WeakeningTrap.class, WornDartTrap.class,
	};

	@Override
	public boolean curse() {
		return true;
	}

	private static boolean canPlaceTrap( int cell ) {
		if (!Dungeon.level.insideMap( cell )) return false;
		if (Dungeon.level.traps.get( cell ) != null) return false;
		int t = Dungeon.level.map[cell];
		return t == Terrain.EMPTY || t == Terrain.EMPTY_SP || t == Terrain.EMPTY_DECO || t == Terrain.GRASS;
	}

	private static Trap randomTrap() {
		//no deadly traps too early
		int chapter = Dungeon.depth / 5 + 1;
		Trap t;
		do {
			t = Reflection.newInstance( Random.element( TRAPS ) );
			if (chapter < 4 && t instanceof GrimTrap) t = new DisintegrationTrap();
			if (chapter < 3 && t instanceof DisintegrationTrap) t = new CursedWandTrap();
			if (chapter < 3 && t instanceof DistortionTrap) t = new SummoningTrap();
			if (chapter < 2 && t instanceof TenguDartTrap) t = new CursedWandTrap();
		} while (t instanceof CursedWandTrap);
		return t;
	}

	@Override
	public int proc( Weapon weapon, Char attacker, Char defender, int damage ) {
		if ( Random.Float() < CHANCE * procChanceMultiplier( attacker ) ) {
			Set<Integer> validCells = new HashSet<>();
			for (int i : PathFinder.NEIGHBOURS8) {
				int pos = defender.pos + i;
				if ( canPlaceTrap( pos ) ) {
					validCells.add( pos );
				}
			}
			if ( !validCells.isEmpty() ) {
				TrapTrigger.plant( Random.element( validCells ), randomTrap(), DELAY );
			}
		}
		return damage;
	}

	@Override
	public ItemSprite.Glowing glowing() {
		return BLACK;
	}

	//plants a (revealed) trap that triggers by itself after a delay
	public static class TrapTrigger extends LevelObject {
		public static void plant( int pos, Trap trap, float delay ) {
			TrapTrigger trigger = new TrapTrigger();
			Dungeon.level.setObject( trigger, pos );
			trigger.postpone( delay );
			Dungeon.level.setTrap( trap, pos );
			trap.reveal();
		}

		@Override
		protected boolean act() {
			Trap t = Dungeon.level.traps.get( pos );
			if ( t != null ) {
				t.reveal();
				t.trigger();
			}
			Dungeon.level.removeObject( this );
			return true;
		}
	}
}

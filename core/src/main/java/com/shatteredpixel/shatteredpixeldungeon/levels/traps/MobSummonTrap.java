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

package com.shatteredpixel.shatteredpixeldungeon.levels.traps;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.LevelObject;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfTeleportation;
import com.shatteredpixel.shatteredpixeldungeon.journal.Bestiary;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.watabou.utils.BArray;
import com.watabou.utils.Bundlable;
import com.watabou.utils.Bundle;
import com.watabou.utils.PathFinder;
import com.watabou.utils.Random;

import java.util.ArrayList;

public abstract class MobSummonTrap extends Trap {
	public static final float DEFAULT_DELAY = 2f;
	protected int maxTries = Integer.MAX_VALUE;

	public static void placeMob( Iterable<Mob> mobs ) {
		//important to process the visuals and pressing of cells last, so spawned mobs have a chance to occupy cells first
		Trap t;
		for (Mob mob : mobs) {
			//manually trigger traps first to avoid sfx spam
			if ( (t = Dungeon.level.traps.get( mob.pos )) != null && t.active ) {
				if ( t.disarmedByActivation ) t.disarm();
				t.reveal();
				Bestiary.setSeen( t.getClass() );
				Bestiary.countEncounter( t.getClass() );
				t.activateAsTrap();
			}
			ScrollOfTeleportation.appear( mob, mob.pos );
			Dungeon.level.occupyCell( mob );
		}
	}

	public static ArrayList<Integer> getSummonCells( int center, int maxDistance ) {
		ArrayList<Integer> candidates = new ArrayList<>();

		PathFinder.buildDistanceMap( center, BArray.or( Dungeon.level.passable, Dungeon.level.avoid, null ), maxDistance );

		for (int p = 0; p < PathFinder.distance.length; p++) {
			if ( PathFinder.distance[p] <= maxDistance && Actor.findChar( p ) == null
					&& (Dungeon.level.passable[p] || Dungeon.level.avoid[p]) && !Dungeon.level.pit[p] ) {
				candidates.add( p );
			}
		}

		return candidates;
	}

	public static Mob summonMob( int point, float delay ) {
		Mob mob;
		do {
			mob = Dungeon.level.createMob();
		} while (mob != null && Char.hasProp( mob, Char.Property.LARGE ) && !Dungeon.level.openSpace[point]);
		if ( mob != null ) {
			if ( mob.state != mob.PASSIVE ) {
				mob.state = mob.WANDERING;
			}
			mob.pos = point;
			Dungeon.level.rollForChampion( mob );
			GameScene.add( mob, delay );
		}
		return mob;
	}

	public static void summonMobs( int pos, int amount, int maxDistance ) {
		if ( amount <= 0 ) return;
		summonMobs( pos, amount, maxDistance, null );
	}

	public static void summonMobs( int pos, int amount, int maxDistance, MobSpawnedAction action ) {
		summonMobs( pos, amount, maxDistance, Integer.MAX_VALUE, DEFAULT_DELAY, action );
	}

	public static void summonMobs( int pos, int amount, int maxDistance, int maxTries, float delay, MobSpawnedAction action ) {
		if ( amount <= 0 ) return;
		Dungeon.level.setObject( new GenericSpawnerActor( maxTries, amount, delay, pos, maxDistance, action ), pos );
	}

	protected abstract SpawnerActor getSpawner( int amount, int maxTries );

	protected void summonMobs( int amount ) {
		Dungeon.level.setObject( getSpawner( amount, maxTries ), pos );
	}

	public abstract static class MobSpawnedAction implements Bundlable {
		public abstract void invoke( Mob mob );

		@Override
		public void storeInBundle( Bundle bundle ) {
		}

		@Override
		public void restoreFromBundle( Bundle bundle ) {
		}

		public static class HeroBeckoner extends MobSpawnedAction {
			@Override
			public void invoke( Mob mob ) {
				if ( Dungeon.hero != null && Dungeon.hero.isAlive() ) {
					mob.beckon( Dungeon.hero.pos );
				}
			}
		}
	}

	public abstract static class SpawnerActor extends LevelObject {
		private static final String TRIES = "tries";
		private static final String COUNT = "spawnsLeft";
		protected ArrayList<Mob> mobsToPlace;
		private int tries;
		private int count;

		{
			//it's technically a visual effect, gets priority no matter what
			actPriority = VFX_PRIO;
		}

		public SpawnerActor() {
		}

		public SpawnerActor( int tries, int count ) {
			this.tries = tries;
			this.count = count;
		}

		@Override
		protected boolean act() {
			if ( tries > 0 ) {
				actBegin();
				while (count > 0) {
					if ( !spawnMob() ) {
						actEnd();
						spend( TICK );
						tries--;
						return true;
					}
					count--;
				}
				actEnd();
			}
			Dungeon.level.removeObject( this );
			return true;
		}

		protected abstract boolean spawnMob();

		protected void actBegin() {
			mobsToPlace = new ArrayList<>();
		}

		protected void actEnd() {
			placeMob( mobsToPlace );
		}

		@Override
		public void storeInBundle( Bundle bundle ) {
			super.storeInBundle( bundle );
			bundle.put( TRIES, tries );
			bundle.put( COUNT, count );
		}

		@Override
		public void restoreFromBundle( Bundle bundle ) {
			super.restoreFromBundle( bundle );
			tries = bundle.getInt( TRIES );
			count = bundle.getInt( COUNT );
		}
	}

	public static class GenericSpawnerActor extends SpawnerActor {
		private static final String DELAY = "delay";
		private static final String DISTANCE = "distance";
		private static final String ACTION = "action";
		private ArrayList<Integer> summonCells;
		private float delay;
		private int maxDistance;
		private MobSpawnedAction mobSpawned;

		public GenericSpawnerActor() {
			super();
		}

		public GenericSpawnerActor( int tries, int count, float delay, int pos, int maxDistance, MobSpawnedAction mobSpawned ) {
			super( tries, count );
			this.delay = delay;
			this.mobSpawned = mobSpawned;
			this.pos = pos;
			this.maxDistance = maxDistance;
		}

		@Override
		protected boolean spawnMob() {
			if ( summonCells.isEmpty() ) return false;
			int i = Random.index( summonCells );
			int cell = summonCells.remove( i );
			Mob mob = summonMob( cell, delay );
			if ( mob == null ) return false;
			mobsToPlace.add( mob );
			if ( mobSpawned != null ) {
				mobSpawned.invoke( mob );
			}
			return true;
		}

		@Override
		protected void actBegin() {
			super.actBegin();
			summonCells = getSummonCells( pos, maxDistance );
		}

		@Override
		public void storeInBundle( Bundle bundle ) {
			super.storeInBundle( bundle );
			bundle.put( DELAY, delay );
			bundle.put( DISTANCE, maxDistance );
			bundle.put( ACTION, mobSpawned );
		}

		@Override
		public void restoreFromBundle( Bundle bundle ) {
			super.restoreFromBundle( bundle );
			maxDistance = bundle.getInt( DISTANCE );
			delay = bundle.getFloat( DELAY );
			mobSpawned = (MobSpawnedAction) bundle.get( ACTION );
		}
	}
}

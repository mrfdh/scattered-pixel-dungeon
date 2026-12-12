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

package com.shatteredpixel.shatteredpixeldungeon.items.wands.tcpd;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blob;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.ToxicGas;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Roots;
import com.shatteredpixel.shatteredpixeldungeon.effects.CellEmitter;
import com.shatteredpixel.shatteredpixeldungeon.effects.MagicMissile;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.EarthParticle;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.LeafParticle;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfRegrowth;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.plants.Earthroot;
import com.shatteredpixel.shatteredpixeldungeon.plants.Plant;
import com.shatteredpixel.shatteredpixeldungeon.plants.Sorrowmoss;
import com.shatteredpixel.shatteredpixeldungeon.plants.Sungrass;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.watabou.utils.Bundle;
import com.watabou.utils.Callback;
import com.watabou.utils.ListUtils;
import com.watabou.utils.PathFinder;
import com.watabou.utils.Point;
import com.watabou.utils.Random;

import java.util.ArrayList;
import java.util.List;

public class FluidTriWand extends TriWand {

	{
		firstEffect = new RootEffect();
		secondEffect = new GasEffect();
		neutralEffect = new NormalEffect();
		image = ItemSpriteSheet.WAND_FLUID;
		randomizeEffect();

		collisionProperties = Ballistica.PROJECTILE;
	}

	private static final ItemSprite.Glowing GREEN = new ItemSprite.Glowing( 0x008811 );
	private static final ItemSprite.Glowing BROWN = new ItemSprite.Glowing( 0x663300 );

	private static final int SNAKES_NUM = 3;
	private int totChrgUsed = 0;

	private int maxSnakeLength( int level ) {
		// 1 additional tile every 5 levels
		return 3 + level / 5;
	}

	@Override
	public void wandUsed() {
		totChrgUsed += chargesPerCast();
		super.wandUsed();
	}

	private int chargesOverLimit() {
		int heroLvl = Dungeon.hero != null ? Dungeon.hero.lvl : 1;
		return Math.max( 0, totChrgUsed - WandOfRegrowth.chargeLimit( heroLvl, level() ) );
	}

	@Override
	public String statsDesc() {
		String desc = super.statsDesc();
		if ( isIdentified() && Dungeon.hero != null ) {
			int chargeLeft = WandOfRegrowth.chargeLimit( Dungeon.hero.lvl, level() ) - totChrgUsed;
			if ( chargeLeft < 10000 ) {
				desc += "\n\n" + Messages.get( this, "degradation", Math.max( chargeLeft, 0 ) );
			}
		}
		return desc;
	}

	private static final String TOTAL = "totChrgUsed";

	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle( bundle );
		bundle.put( TOTAL, totChrgUsed );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle( bundle );
		totChrgUsed = bundle.getInt( TOTAL );
	}

	private class RootEffect extends NormalEffect {
		@Override
		public ItemSprite.Glowing augmentGlow() {
			return BROWN;
		}

		@Override
		public int indicatorColor() {
			return 0xFFAA00;
		}

		@Override
		public Class<? extends Plant.Seed> catalyst() {
			return Earthroot.Seed.class;
		}

		@Override
		public String desc() {
			return Messages.get( this, "desc", strength( visiblyUpgraded() ), damage( visiblyUpgraded() ) );
		}

		@Override
		protected void cellFx( int cell ) {
			super.cellFx( cell );
			CellEmitter.bottom( cell ).start( EarthParticle.FACTORY, 0.05f, 8 );
		}

		@Override
		protected void affectCell( int cell ) {
			super.affectCell( cell );

			Char ch = Actor.findChar( cell );
			if ( ch != null && ch != curUser ) {
				wandProc( ch, chargesPerCast() );
				// TODO(tcpd-port T2.3): replace Roots fallback with SpikyRoots:
				// Buff.affect(ch, SpikyRoots.class).set(strength(buffedLvl()), damage(buffedLvl()));
				Buff.prolong( ch, Roots.class, strength( buffedLvl() ) );
			}
		}

		private int strength( int level ) {
			float strength = 4 + level / 5;
			if ( augmented() ) strength *= 4 / 3f;
			return Math.round( strength );
		}

		private int damage( int level ) {
			return level + 1;
		}
	}

	private class GasEffect extends NormalEffect {

		@Override
		public ItemSprite.Glowing augmentGlow() {
			return GREEN;
		}

		@Override
		public int indicatorColor() {
			return 0x00FF00;
		}

		@Override
		public Class<? extends Plant.Seed> catalyst() {
			return Sungrass.Seed.class;
		}

		@Override
		public String desc() {
			int str = strength( visiblyUpgraded() );
			// TODO(tcpd-port T2.3): delegate to DeadlyFluidGas.min(str) / DeadlyFluidGas.max(str) once merged.
			int min = Math.round( str * 0.8f );
			int max = Math.round( str * 1.2f );
			return Messages.get( this, "desc", min, max );
		}

		@Override
		protected void affectCell( int cell ) {
			super.affectCell( cell );

			// TODO(tcpd-port T2.3): replace ToxicGas fallback with DeadlyFluidGas:
			// DeadlyFluidGas g = Blob.seed(cell, seedAmount(buffedLvl()), DeadlyFluidGas.class);
			// g.setStrength(strength(buffedLvl()));
			// GameScene.add(g);
			GameScene.add( Blob.seed( cell, seedAmount( buffedLvl() ), ToxicGas.class ) );
		}

		public int strength( int level ) {
			return level + 1;
		}

		public int seedAmount( int level ) {
			float strength = 5 + 1.5f * level;
			if ( augmented() ) strength *= 4 / 3f;
			return Math.round( strength );
		}
	}

	private class NormalEffect extends WandEffect {

		@Override
		public ItemSprite.Glowing augmentGlow() {
			return null;
		}

		@Override
		public int indicatorColor() {
			return 0x003300;
		}

		int completedNum = 0;
		List<Integer> affectedCells;
		List<Integer> grassCells;
		float furrowedChance = 0;

		@Override
		public Class<? extends Plant.Seed> catalyst() {
			return Sorrowmoss.Seed.class;
		}

		@Override
		protected void fx( Ballistica bolt, Callback callback ) {
			MagicMissile.boltFromChar( curUser.sprite.parent,
					MagicMissile.FOLIAGE_SPECIFIC,
					curUser.sprite,
					bolt.collisionPos,
					() -> runSnakes( bolt.collisionPos, callback ) );
		}

		@Override
		public void onZap( Ballistica target ) {
			// All logic is applied in fx for synchronized snake visuals.
		}

		@Override
		public String desc() {
			return Messages.get( this, "desc", SNAKES_NUM, maxSnakeLength( buffedVisiblyUpgraded() ) );
		}

		@SuppressWarnings("unchecked")
		private void runSnakes( int target, Callback callback ) {
			affectedCells = new ArrayList<>();
			grassCells = new ArrayList<>();
			furrowedChance = 0;
			int maxSnakeLength = maxSnakeLength( buffedLvl() );
			PathFinder.buildDistanceMap( target, Dungeon.level.passable, maxSnakeLength );
			ArrayList<Integer>[] snakes = new ArrayList[SNAKES_NUM];

			int heroLvl = Dungeon.hero != null ? Dungeon.hero.lvl : 1;
			if ( totChrgUsed >= WandOfRegrowth.chargeLimit( heroLvl, level() ) ) {
				furrowedChance = (chargesOverLimit() + 1) / 5f;
			}

			completedNum = 0;
			affectedCells.add( target );
			for (int i = 0; i < snakes.length; i++) {

				ArrayList<Integer> snake = snakes[i] = new ArrayList<>();
				snake.add( target );

				for (int j = 0; j < maxSnakeLength; j++) {
					Integer cell = step( snake );
					if ( cell != null ) {
						snake.add( cell );
						affectedCells.add( cell );
					} else break;
				}
			}

			int grassToPlace = Math.round( (3.67f + buffedLvl() / 3f) );
			Point targetP = Dungeon.level.cellToPoint( target );
			// Shuffle list first, so cells with same sorting priority are shuffled
			Random.shuffle( affectedCells );
			// Then sort cells using Manhattan distance
			ListUtils.sort( affectedCells, c -> {
				Point p = Dungeon.level.cellToPoint( c );
				return Math.abs( targetP.x - p.x ) + Math.abs( targetP.y - p.y );
			} );

			for (int i = 0; i < affectedCells.size() && grassToPlace > 0; i++) {
				if ( !validGrassCell( affectedCells.get( i ) ) ) continue;
				grassCells.add( affectedCells.get( i ) );
				grassToPlace--;
			}

			for (ArrayList<Integer> snake : snakes) {
				moveSnake( snake, 0, callback );
			}
			if ( Dungeon.level.heroFOV[target] )
				cellFx( target );
			affectCell( target );
		}

		private void moveSnake( ArrayList<Integer> snake, int index, Callback callback ) {
			if ( index < snake.size() - 1 ) {
				MagicMissile.boltFromCell(
						MagicMissile.FOLIAGE_SNAKE,
						snake.get( index ),
						snake.get( index + 1 ),
						100,
						() -> {
							int cell = snake.get( index + 1 );
							if ( Dungeon.level.heroFOV[cell] ) {
								cellFx( cell );
							}
							affectCell( cell );
							moveSnake( snake, index + 1, callback );
						}
				);
			} else {
				synchronized (this) {
					completedNum++;
					if ( completedNum >= SNAKES_NUM ) {
						callback.call();
						completedNum = 0;
					}
				}
			}
		}

		protected void cellFx( int cell ) {
			CellEmitter.get( cell ).burst( LeafParticle.LEVEL_SPECIFIC, 10 );
		}

		protected boolean validGrassCell( int cell ) {
			int terr = Dungeon.level.map[cell];
			if ( !(terr == Terrain.EMPTY || terr == Terrain.EMBERS || terr == Terrain.EMPTY_DECO ||
					terr == Terrain.GRASS || terr == Terrain.HIGH_GRASS || terr == Terrain.FURROWED_GRASS) )
				return false;
			if ( Char.hasProp( Actor.findChar( cell ), Char.Property.IMMOVABLE ) ) return false;
			return Dungeon.level.plants.get( cell ) == null;
		}

		protected void affectCell( int cell ) {
			if ( validGrassCell( cell ) ) {
				if ( grassCells.contains( cell ) ) {
					if ( Random.Float() >= furrowedChance ) {
						Level.set( cell, Terrain.HIGH_GRASS );
					} else if ( Dungeon.level.map[cell] != Terrain.HIGH_GRASS ) {
						Level.set( cell, Terrain.FURROWED_GRASS );
					}
				} else {
					if ( Dungeon.level.map[cell] != Terrain.HIGH_GRASS &&
							Dungeon.level.map[cell] != Terrain.FURROWED_GRASS ) {
						Level.set( cell, Terrain.GRASS );
					}
				}
				GameScene.updateMap( cell );
			}
		}

		private Integer step( ArrayList<Integer> snake ) {
			float[] steps = new float[]{ 0, 0, 0, 0 };

			boolean foundCell = false;

			int c = snake.get( snake.size() - 1 );

			//Snakes can't move diagonally
			for (int i = 0; i < PathFinder.NEIGHBOURS4.length; i++) {
				int cell = c + PathFinder.NEIGHBOURS4[i];

				if ( Dungeon.level.insideMap( cell ) && Dungeon.level.passable[cell] && !snake.contains( cell ) ) {
					Char ch = Actor.findChar( cell );

					//Cells with enemies have extreme priority
					if ( ch != null && ch.alignment == Char.Alignment.ENEMY ) steps[i] = 4096;
					//Try to get as far as possible from origin
					else if ( PathFinder.distance[cell] > PathFinder.distance[c] ) steps[i] = 2;
					//We still have chance to go closer to origin
					else steps[i] = 1;

					//Only go there if have no other options
					if ( affectedCells.contains( cell ) ) steps[i] = 0.01f;
					foundCell = true;
				}
			}

			if ( foundCell ) {
				return c + PathFinder.NEIGHBOURS4[Random.chances( steps )];
			}

			return null;
		}
	}
}

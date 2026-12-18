package com.shatteredpixel.shatteredpixeldungeon.levels.traps;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.LevelGenTest;
import com.shatteredpixel.shatteredpixeldungeon.SPDSettings;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Barrier;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.items.bombs.Bomb;

import org.junit.Before;
import org.junit.BeforeClass;
import org.junit.Test;

/** The "Trap damage" setting limits direct trap damage to the hero, and nothing else. */
public class TrapDamageTest {

	private Hero hero;
	private final Trap trap = new RockfallTrap();

	private static int defaultMode;

	@BeforeClass
	public static void setUp() {
		LevelGenTest.setUp();
		defaultMode = SPDSettings.trapDamage(); //read before any test changes it
	}

	@Before
	public void newHero() {
		//there is no game scene to interrupt input on
		hero = new Hero() {
			@Override
			public void interrupt() {}
		};
		hero.HP = hero.HT = 20;
		Dungeon.hero = hero;
	}

	@Test
	public void defaultIsNone() {
		assertEquals( TrapDamage.NONE, defaultMode );
	}

	@Test
	public void normalIsUnchanged() {
		SPDSettings.trapDamage( TrapDamage.NORMAL );
		assertEquals( 100, TrapDamage.adjust( 100, hero, trap ) );
	}

	@Test
	public void reducedHalvesAndCannotKill() {
		SPDSettings.trapDamage( TrapDamage.REDUCED );
		assertEquals( 5, TrapDamage.adjust( 10, hero, trap ) );
		assertEquals( 1, TrapDamage.adjust( 1, hero, trap ) );
		assertEquals( 0, TrapDamage.adjust( 0, hero, trap ) );
		assertEquals( 19, TrapDamage.adjust( 100, hero, trap ) );

		//shields may absorb damage
		Buff.affect( hero, Barrier.class ).setShield( 5 );
		assertEquals( 24, TrapDamage.adjust( 100, hero, trap ) );

		hero.damage( 100, trap );
		assertEquals( 1, hero.HP );
		assertEquals( 0, hero.shielding() );
		hero.damage( 100, trap );
		assertEquals( 1, hero.HP );
		assertTrue( hero.isAlive() );
	}

	@Test
	public void noneDealsNothing() {
		SPDSettings.trapDamage( TrapDamage.NONE );
		assertEquals( 0, TrapDamage.adjust( 100, hero, trap ) );
		hero.damage( 100, trap );
		assertEquals( 20, hero.HP );
	}

	@Test
	public void explosiveTrapBombCounts() {
		SPDSettings.trapDamage( TrapDamage.NONE );
		Bomb bomb = new Bomb();
		assertEquals( 10, TrapDamage.adjust( 10, hero, bomb ) );
		bomb.fromTrap = true;
		assertEquals( 0, TrapDamage.adjust( 10, hero, bomb ) );
	}

	@Test
	public void otherDamageDuringATrapHitCounts() {
		SPDSettings.trapDamage( TrapDamage.NONE );
		TrapDamage.runAsTrapHit( () -> hero.damage( 10, new Object() ) );
		assertEquals( 20, hero.HP );
		assertEquals( 10, TrapDamage.adjust( 10, hero, new Object() ) );
	}

	@Test
	public void otherSourcesAndTargetsAreUntouched() {
		Char rat = new Rat();
		for (int mode : new int[]{ TrapDamage.NORMAL, TrapDamage.REDUCED, TrapDamage.NONE }) {
			SPDSettings.trapDamage( mode );
			assertEquals( 100, TrapDamage.adjust( 100, hero, new Object() ) );
			assertEquals( 100, TrapDamage.adjust( 100, rat, trap ) );
		}
	}
}

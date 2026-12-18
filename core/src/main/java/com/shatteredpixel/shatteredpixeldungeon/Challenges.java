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

package com.shatteredpixel.shatteredpixeldungeon;

import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Ascension;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ChampionEnemy;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Extermination;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Revealing;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.duelist.Feint;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.NPC;
import com.shatteredpixel.shatteredpixeldungeon.debug.DebugTools;
import com.shatteredpixel.shatteredpixeldungeon.items.Dewdrop;
import com.shatteredpixel.shatteredpixeldungeon.items.Generator;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.KindOfWeapon;
import com.shatteredpixel.shatteredpixeldungeon.items.Stylus;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.HornOfPlenty;
import com.shatteredpixel.shatteredpixeldungeon.items.bags.Bag;
import com.shatteredpixel.shatteredpixeldungeon.items.food.Food;
import com.shatteredpixel.shatteredpixeldungeon.items.food.SmallRation;
import com.shatteredpixel.shatteredpixeldungeon.items.quest.Pickaxe;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfForce;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.InventoryScroll;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfMagicMapping;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfRecharging;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.exotic.ScrollOfDivination;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.exotic.ScrollOfEnchantment;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.exotic.ScrollOfForesight;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.exotic.ScrollOfMetamorphosis;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.exotic.ScrollOfMysticalEnergy;
import com.shatteredpixel.shatteredpixeldungeon.items.stones.InventoryStone;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.Wand;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.SpiritBow;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon;
import com.shatteredpixel.shatteredpixeldungeon.killers.SharedPain;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.ui.Icons;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.utils.Random;

import java.util.ArrayList;
import java.util.HashSet;

/**
 * All challenges and modifiers of the game.
 *
 * The {@link #id} of each entry is its serialization key (see {@link Modifiers}), so ids must never be
 * changed or reused. Ids are dense (0 .. values().length-1), which is verified on class load.
 *
 * Entries with a {@link #messageKey} are the nine challenges of upstream Shattered Pixel Dungeon: they
 * keep upstream's behaviour and use upstream's message keys, so that existing translations still apply.
 */
public enum Challenges implements Hero.Doom {
	//region T1
	ON_DIET( "no_food", 0, 1, 1 ),
	FAITH_ARMOR( "no_armor", 1, 1, 2 ),
	PHARMACOPHOBIA( "no_healing", 2, 1, 2 ),
	BARREN_LAND( "no_herbalism", 3, 1, 2 ) {
		@Override
		protected boolean _isItemBlocked( Item item ) {
			return item instanceof Dewdrop;
		}
	},
	SWARM_INTELLIGENCE( "swarm_intelligence", 4, 1, 1.5f ),
	DARKNESS( "darkness", 5, 1, 1 ),
	/**
	 * 90 - {@link com.shatteredpixel.shatteredpixeldungeon.Challenges#BIOCHIP}
	 */
	CHAMPION_ENEMIES( "champion_enemies", 19, 1, 2f, reqs( 90 ) ) {
		@Override
		public String description() {
			return super.description() + "\n" + Messages.get( Challenges.class, "champion_enemies_extra" )
					+ "\n" + ChampionEnemy.description( ChampionEnemy.EXTRA_NORMAL_CHAMPIONS );
		}
	},
	STRONGER_BOSSES( "stronger_bosses", 56, 1, 2f ),
	FORBIDDEN_RUNES( "no_scrolls", 6, 1, 1.5f ),
	AMNESIA( 7, 1, 1.5f ),
	CURSED( 8, 1, 2 ),
	BLACKJACK( 9, 1, 2 ),
	HORDE( 10, 1, 1f ) {
		@Override
		protected float _nMobsMult() {
			return 2;
		}
	},
	COUNTDOWN( 11, 1, 2 ),
	ANALGESIA( 12, 1, 1.5f ),
	SMALL_LEVELS( 39, 1, 1f ) {
		@Override
		protected float _nRoomsMult() {
			return 0.5f;
		}

		@Override
		protected float _nLootMult() {
			return 0.5f;
		}
	},
	MUTAGEN( 14, 1, 2 ) {
		@Override
		protected float _rareLootChanceMultiplier() {
			if ( EVOLUTION.enabled() ) return 1 / 50f;
			return 4 / 50f;
		}
	},
	REPOPULATION( 15, 1, 2f ),
	FRACTAL_HIVE( 94, 1, 2f, REPOPULATION ),
	EXTREME_CAUTION( 16, 1, 1 ) {
		@Override
		protected float _nTrapsMult() {
			return 2;
		}
	},
	EXTREME_DANGER( 32, 1, 2f, EXTREME_CAUTION ),
	INDIFFERENT_DESIGN( 63, 1, 1f, EXTREME_CAUTION ),
	REPEATER( 75, 1, 1f, EXTREME_CAUTION ),
	DUPLICATOR( 96, 1, 2f, REPEATER ),
	CONCEALMENT( 101, 1, 1f, EXTREME_CAUTION ),
	EXTERMINATION( 17, 1, 1 ),
	STACKING( 18, 1, 1.5f ) {
		@Override
		protected float _nMobsMult() {
			return 1.5f;
		}
	},
	NO_PERKS( 20, 1, 3f ),
	BLOODBAG( 41, 1, 2f ),
	MIRROR_OF_RAGE( 45, 1, 2f ),
	RETIERED( 66, 1, 1f ),
	BARRIER_BREAKER( 68, 1, 1f ),
	TUMBLER( 71, 1, 1f ),
	REVENGE( 76, 1, 1.5f ),
	MIMICS( 86, 1, 1f ),
	//endregion


	//region T2
	FAMINE( 21, 2, 1.5f, ON_DIET ) {
		@Override
		protected boolean _isItemBlocked( Item item ) {
			if ( item instanceof Food && !(item instanceof SmallRation) ) {
				return true;
			} else return item instanceof HornOfPlenty;
		}
	},
	INSOMNIA( 44, 2, 2f, SWARM_INTELLIGENCE ),
	INTOXICATION( 22, 2, 2.5f ),
	PLAGUE( 23, 2, 3f, INTOXICATION ),
	BLINDNESS( 25, 2, 3f, DARKNESS ),
	LOBOTOMY( 26, 2, 3f, AMNESIA ),
	INVASION( 27, 2, 2f ),
	EVOLUTION( 29, 2, 5f, MUTAGEN ),
	RESURRECTION( 93, 2, 4f, REPOPULATION ),
	REBIRTH( 30, 2, 4f ),
	CHAOTIC_CONSTRUCTION( 64, 2, 2f, INDIFFERENT_DESIGN ),
	ELITE_CHAMPIONS( 33, 2, 4f, CHAMPION_ENEMIES ) {
		@Override
		public String description() {
			return super.description() + "\n" + ChampionEnemy.description( new ChampionEnemy.EliteChampionsDeck().values );
		}
	},
	STACKING_SPAWN( 57, 2, 2f, STACKING ),
	STACKING_CHAMPIONS( 60, 2, 2f, STACKING, CHAMPION_ENEMIES ),
	LEGION( 28, 2, 4f ),
	ARROWHEAD( 40, 2, 2.5f ),
	CURSE_MAGNET( 42, 2, 2f, CURSED ),
	CURSE_ENCHANT( 43, 2, 2f, CURSED ) {
		@Override
		protected boolean _isItemBlocked( Item item ) {
			return item instanceof RingOfForce;
		}
	},
	ECTOPLASM( 46, 2, 2f, MIRROR_OF_RAGE ),
	THOUGHTLESS( 48, 2, 2.5f ),
	EXHIBITIONISM( 49, 2, 2f, REPOPULATION ),
	MARATHON( 50, 2, 3f ),
	ROOM_LOCK( 59, 2, 2f ),
	SCORCHED_EARTH( 61, 2, 2f ),
	TOUCH_THE_GRASS( 100, 2, 3f, BARREN_LAND, SCORCHED_EARTH ),
	UNTIERED( 67, 2, 2f, RETIERED ),
	LIMITED_UPGRADES( 69, 2, 2f ),
	DANCE_FLOOR( 70, 2, 4f ),
	SAVING_GRACE( 72, 2, 2f, TUMBLER ),
	REVENGE_FURY( 77, 2, 2f, REVENGE ),
	KING_OF_A_HILL( 84, 2, 4f, CHAMPION_ENEMIES ) {
		@Override
		protected float _nMobsMult() {
			return 1.5f;
		}
	},
	MIMICS_2( 87, 2, 3f, MIMICS ),
	AGNOSIA( 89, 2, 2f ),
	WARM_WELCOME( 97, 2, 3f ),
	HEADSTART( 98, 2, 3f ),
	//endregion


	//region T3
	HEART_OF_HIVE( 24, 3, 7f, INSOMNIA ),
	ASCENSION( 31, 3, 7f, RESURRECTION, REBIRTH ),
	DUNGEON_OF_CHAMPIONS( 34, 3, 7f, ELITE_CHAMPIONS ),
	RACING_THE_DEATH( 35, 3, 7f ),
	MANIFESTING_MYRIADS( 36, 3, 7f, LEGION, HORDE ) {
		@Override
		protected float _nMobsMult() {
			return 1.5f;
		}
	},
	SPIRITUAL_CONNECTION( 47, 3, 5f, ECTOPLASM ),
	ON_A_BEAT( 51, 3, 7f, MARATHON, COUNTDOWN ),
	SHARED_PAIN( 58, 3, 7f ),
	DESERT( 62, 3, 6f, SCORCHED_EARTH ),
	TRAP_TESTING_FACILITY( 65, 3, 6f, EXTREME_DANGER, CHAOTIC_CONSTRUCTION ) {
		@Override
		protected float _nTrapsMult() {
			return 3;
		}
	},
	HUMPPA( 74, 3, 7f, DANCE_FLOOR ),
	HAIL_TO_THE_KING( 85, 3, 7f, KING_OF_A_HILL ),
	//endregion


	//region T4
	INFINITY_MOBS( 55, 4, 16f ) {
		@Override
		protected float _nMobsMult() {
			return 1000;
		}
	},

	THE_LAST_WALTZ( 73, 4, 11f, DANCE_FLOOR, MARATHON ),
	CRAB_RAVE( 92, 4, 0f, THE_LAST_WALTZ, AGNOSIA, HUMPPA, ON_A_BEAT ),
	//endregion


	//region Modifiers
	MOONSHINE_WANDS( 103, 5, 0 ),
	ARCHERY_SCHOOL( 78, 5, -2f ),
	SNIPER_TRAINING( 79, 5, -7f, ARCHERY_SCHOOL ),
	BIOCHIP( 90, 5, 0 ) {
		@Override
		public boolean isCheese() {
			return false;
		}
	},
	CHAOS_WIZARD( 80, 5, -4f ) {
		@Override
		protected boolean _isItemBlocked( Item item ) {
			return (item instanceof KindOfWeapon && !(item instanceof Pickaxe)) || item instanceof RingOfForce;
		}
	},
	GRINDING( 81, 5, -50f ),
	@Deprecated
	GRINDING_2( 82, 5, -300f ) {
		@Override
		public boolean deprecated() {
			return true;
		}
	},
	@Deprecated
	GRINDING_3( 83, 5, 0 ) {
		@Override
		public boolean deprecated() {
			return true;
		}
	},
	MIMICS_GRIND( 88, 5, 0, GRINDING, MIMICS_2 ),
	SLIDING( 91, 5, -2f ),
	THUNDERSTRUCK( 102, 5, -2f, ARROWHEAD ),
	SECOND_TRY( 95, 5, -4f ) {
		@Override
		protected float _nLootMult() {
			return 0;
		}
	},
	BIG_LEVELS( 13, 5, 0 ) {
		@Override
		protected float _nMobsMult() {
			return 2;
		}

		@Override
		protected float _nTrapsMult() {
			return 2;
		}

		@Override
		protected float _nRoomsMult() {
			return 2;
		}
	},
	BIGGER_LEVELS( 37, 5, 0, BIG_LEVELS ) {
		@Override
		protected float _nMobsMult() {
			return 2;
		}

		@Override
		protected float _nTrapsMult() {
			return 2;
		}

		@Override
		protected float _nRoomsMult() {
			return 2;
		}
	},
	LINEAR( 52, 5, 0, BIG_LEVELS ) {
		@Override
		protected float _nRoomsMult() {
			return 1.5f;
		}

		@Override
		protected float _nMobsMult() {
			return 1.5f;
		}
	},
	HUGE_LEVELS( 38, 5, 0, BIGGER_LEVELS ) {
		@Override
		protected float _nMobsMult() {
			return 3;
		}

		@Override
		protected float _nTrapsMult() {
			return 3;
		}

		@Override
		protected float _nRoomsMult() {
			return 3;
		}
	},
	BIG_ROOMS( 53, 5, 0 ) {
		@Override
		protected float _nMobsMult() {
			return 2;
		}

		@Override
		protected float _nTrapsMult() {
			return 2;
		}

		@Override
		protected float _nRoomsMult() {
			float mult = 1;
			if ( BIG_LEVELS.enabled() ) mult *= 0.87f;
			if ( BIGGER_LEVELS.enabled() ) mult *= 0.87f;
			if ( HUGE_LEVELS.enabled() ) mult *= 0.7;
			return mult;
		}

		@Override
		protected float _roomSizeMult() {
			return 2;
		}
	},
	BIGGER_ROOMS( 54, 5, 0, BIG_ROOMS ) {
		@Override
		protected float _nMobsMult() {
			return 2;
		}

		@Override
		protected float _nTrapsMult() {
			return 2;
		}

		@Override
		protected float _roomSizeMult() {
			return 2;
		}

		@Override
		protected float _nRoomsMult() {
			float mult = 1;
			if ( BIG_LEVELS.enabled() ) mult *= 0.87f;
			if ( BIGGER_LEVELS.enabled() ) mult *= 0.87f;
			if ( HUGE_LEVELS.enabled() ) mult *= 0.7;
			return mult;
		}
	},

	// TCPD (T2.6)
	DEBUG( 99, 5, -9001 ) {
		@Override
		public boolean enabled() {
			return DebugTools.isDebugAvailable() && super.enabled();
		}
	},

	//endregion

	//Last id 103
	;
	private static final Challenges[] mappings;
	public static int LEVEL_LIMIT = 3;

	/**
	 * The challenges of upstream Shattered Pixel Dungeon, in the order upstream's challenge window lists them.
	 */
	private static final Challenges[] UPSTREAM = {
			CHAMPION_ENEMIES, STRONGER_BOSSES, ON_DIET, FAITH_ARMOR, PHARMACOPHOBIA,
			BARREN_LAND, SWARM_INTELLIGENCE, DARKNESS, FORBIDDEN_RUNES
	};

	static {
		mappings = new Challenges[Challenges.values().length];
		try {
			for (Challenges value : Challenges.values()) {
				if ( mappings[value.id] != null ) throw new DuplicateChallengeException( mappings[value.id], value );
				mappings[value.id] = value;
			}
		} catch ( IndexOutOfBoundsException e ) {
			throw new ChallengeOutOfBoundsException( e );
		}
		for (int i = 0; i < mappings.length; i++) {
			if ( mappings[i] == null ) throw new MissingChallengeException( i );
		}
	}

	public final String name;
	public final int id;
	public final float difficulty;
	public final int tier;
	public final int[] requirements;
	/**
	 * Key used for this challenge's name (key) and description (key + "_desc") in the messages.
	 */
	public final String messageKey;
	private final boolean upstream;

	Challenges( int id, int tier, float difficulty, Challenges... requirements ) {
		this( null, id, tier, difficulty, reqs( requirements ) );
	}

	Challenges( int id, int tier, float difficulty, int[] requirements ) {
		this( null, id, tier, difficulty, requirements );
	}

	Challenges( String upstreamKey, int id, int tier, float difficulty, Challenges... requirements ) {
		this( upstreamKey, id, tier, difficulty, reqs( requirements ) );
	}

	Challenges( String upstreamKey, int id, int tier, float difficulty, int[] requirements ) {
		this.name = name().toLowerCase();
		this.upstream = upstreamKey != null;
		this.messageKey = upstream ? upstreamKey : name;
		this.id = id;
		this.difficulty = difficulty;
		this.tier = tier;
		this.requirements = requirements;
	}

	/**
	 * @return the challenge with this id, or null if there isn't one.
	 */
	public static Challenges fromId( int id ) {
		if ( id < 0 || id >= mappings.length ) return null;
		return mappings[id];
	}

	/**
	 * @return the number of ids in use, which is the size of the boolean array in {@link Modifiers}
	 */
	public static int count() {
		return mappings.length;
	}

	/**
	 * @return the nine challenges that exist in upstream Shattered Pixel Dungeon, in upstream's display order.
	 */
	public static Challenges[] upstreamChallenges() {
		return UPSTREAM.clone();
	}

	/**
	 * @return true if this is one of the challenges of upstream Shattered Pixel Dungeon
	 */
	public boolean isUpstream() {
		return upstream;
	}

	/**
	 * Probability that a dying mob resurrects via REBIRTH / ASCENSION (or {@link Ascension.ForcedAscension}).
	 */
	public static float ascendingChance( Mob m ) {
		Ascension buff = m.buff( Ascension.class );
		if ( buff != null ) {
			if ( buff.level >= 2 && m.buff( Extermination.class ) != null ) return 0;
		}
		if ( m.buff( Ascension.ForcedAscension.class ) != null ) return 1;

		float chance = .33f;

		float _m = Math.max( m.maxLvl, Dungeon.scalingDepth() );
		float h = Dungeon.hero != null ? Dungeon.hero.lvl : 1;
		float a = buff == null ? 0 : buff.level;

		if ( h > _m ) {
			float o = Math.max( 0, 10 - _m );
			float denom = 35 - o - _m;
			if ( denom > 0 ) {
				chance = .33f + ((1 - .33f) * ((h - _m + o) * 30 / denom)) / 30;
			} else {
				chance = 1f;
			}
		}

		if ( Statistics.amuletObtained && chance < .66f ) {
			chance = .66f;
		}

		if ( a > 0 ) {
			if ( h <= _m ) chance *= 0.5 / Math.sqrt( a );
			if ( h <= _m + 2 ) chance *= 0.75 / Math.sqrt( a );
		}

		return chance;
	}

	/**
	 * Maximum {@link Ascension} tier a mob may reach (6 under ASCENSION or ForcedAscension, 1 under REBIRTH, 0 otherwise).
	 */
	public static int maxAscension( Mob m ) {
		if ( ASCENSION.enabled() || m.buff( Ascension.ForcedAscension.class ) != null ) {
			return 6;
		} else if ( REBIRTH.enabled() ) {
			return 1;
		}
		return 0;
	}

	//TODO(tcpd-port T3.E): checkExterminators( boolean ) (Extermination and Revealing buffs, EXTERMINATION)

	/**
	 * @return the challenge icon for the modifiers currently selected for the next run
	 */
	public static Icons icon() {
		return icon( SPDSettings.modifiers() );
	}

	/**
	 * @return the icon of the highest tier among the enabled challenges (modifiers do not count),
	 * or the grey icon if there are none
	 */
	public static Icons icon( Modifiers modifiers ) {
		int highest = 0;
		for (Challenges challenge : values()) {
			if ( !challenge.isModifier() && modifiers.isChallenged( challenge.id ) ) {
				highest = Math.max( highest, challenge.tier );
			}
		}
		switch (highest) {
			case 0:
				return Icons.CHALLENGE_GREY;
			case 1:
				return Icons.CHALLENGE_COLOR;
			case 2:
				return Icons.CHALLENGE_HELL;
			case 3:
				return Icons.CHALLENGE_HELL2;
			default:
				return Icons.CHALLENGE_HELL3;
		}
	}

	/**
	 * EXTERMINATION: counts the targets still alive on the current level.
	 * Mobs corrupted or otherwise turned to the hero's side no longer count.
	 *
	 * @param reveal also show the remaining targets to the hero for a turn
	 */
	public static int checkExterminators( boolean reveal ) {
		int left = 0;
		if ( EXTERMINATION.enabled() && Dungeon.level != null ) {
			for (Mob m : Dungeon.level.mobs) {
				if ( m.alignment != Char.Alignment.ALLY && m.buff( Extermination.class ) != null ) {
					left++;
					if ( reveal ) Buff.affect( m, Revealing.class, 1f );
				}
			}
		}
		return left;
	}

	public static int checkExterminators() {
		return checkExterminators( false );
	}

	public static float nMobsMultiplier() {
		float mult = 1;
		for (Challenges ch : values()) {
			if ( ch.enabled() ) mult *= ch._nMobsMult();
		}
		return mult;
	}

	public static float nLootMultiplier() {
		float mult = 1;
		for (Challenges ch : values()) {
			if ( ch.enabled() ) mult *= ch._nLootMult();
		}
		return mult * grindingLootMult();
	}

	/**
	 * GRINDING: the part of the loot multiplier that comes from bigger and more rooms
	 */
	public static float grindingLootMult() {
		if ( !Challenges.GRINDING.enabled() ) return 1;
		return Math.max( 1, Challenges.roomSizeMult() * Challenges.nRoomsMult() );
	}

	public static float nRoomsMult() {
		float mult = 1;
		for (Challenges ch : values()) {
			if ( ch.enabled() ) mult *= ch._nRoomsMult();
		}
		return mult;
	}

	public static float roomSizeMult() {
		float mult = 1;
		for (Challenges ch : values()) {
			if ( ch.enabled() ) mult *= ch._roomSizeMult();
		}
		return mult;
	}

	public static float nTrapsMultiplier() {
		float mult = 1;
		for (Challenges ch : values()) {
			if ( ch.enabled() ) mult *= ch._nTrapsMult();
		}
		return mult;
	}

	public static float rareLootChanceMultiplier() {
		float mult = 1;
		for (Challenges ch : values()) {
			if ( ch.enabled() ) mult *= ch._rareLootChanceMultiplier();
		}
		return mult;
	}

	public static boolean isItemBlocked( Item item ) {
		for (Challenges ch : values()) {
			if ( ch.enabled() && ch._isItemBlocked( item ) ) return true;
		}
		return false;
	}

	public static void initGenerator() {
		for (Challenges ch : values()) {
			ch._initGenerator( ch.enabled() );
		}
	}

	public static boolean isItemAutouse( Item item ) {
		if ( THOUGHTLESS.enabled() ) {
			if ( item instanceof InventoryScroll ) return true;
			if ( item instanceof ScrollOfMagicMapping ) return true;
			if ( item instanceof ScrollOfRecharging ) return true;
			if ( item instanceof ScrollOfEnchantment ) return true;
			if ( item instanceof ScrollOfMysticalEnergy ) return true;
			if ( item instanceof ScrollOfDivination ) return true;
			if ( item instanceof ScrollOfForesight ) return true;
			if ( item instanceof ScrollOfMetamorphosis ) return true;
			if ( item instanceof Stylus ) return true;
			return item instanceof InventoryStone;
		}
		return false;
	}

	public static boolean isActionBanned( Item item, String action ) {
		if ( item.cursed ) {
			if ( Challenges.CURSE_MAGNET.enabled() ) {
				return action.equals( Item.AC_DROP ) || action.equals( Item.AC_THROW );
			}
		}
		return false;
	}

	// TCPD (T3.F): CHAOS_WIZARD helper for minimal 1-line hook in Item.collect
	public static boolean isChaosWizardWeapon( Item item ) {
		return CHAOS_WIZARD.enabled() && ((item instanceof KindOfWeapon && !(item instanceof Pickaxe)) || item instanceof RingOfForce);
	}

	public static boolean collectChaosWizardReplacement( Item item, Bag container ) {
		Wand wand = (Wand) Generator.random( Generator.Category.WAND );
		wand.cursed = true;
		if ( item.isIdentified() ) wand.identify();
		Bag dest = Dungeon.hero != null ? Dungeon.hero.belongings.backpack : container;
		if ( !wand.collect( dest ) && Dungeon.hero != null && Dungeon.level != null ) {
			Dungeon.level.drop( wand, Dungeon.hero.pos ).sprite.drop();
		}
		return true;
	}

	// TCPD (T3.A): CURSED & CURSE_ENCHANT helpers for minimal 1-line hooks in non-item files
	public static void enforceCursed( Item item, boolean cursedKnown, boolean forceCurseEnchant ) {
		if ( !CURSED.enabled() || item == null ) return;
		item.cursed = true;
		item.cursedKnown = cursedKnown;
		if ( forceCurseEnchant ) {
			if ( item instanceof Weapon && !((Weapon) item).hasCurseEnchant() ) {
				((Weapon) item).enchant( Weapon.Enchantment.randomCurse() );
			} else if ( item instanceof Armor && !((Armor) item).hasCurseGlyph() ) {
				((Armor) item).inscribe( Armor.Glyph.randomCurse() );
			}
		}
	}

	public static void applyCurseEnchantStart( Hero hero ) {
		if ( !CURSE_ENCHANT.enabled() || hero == null ) return;
		if ( hero.belongings.weapon instanceof Weapon ) {
			((Weapon) hero.belongings.weapon).enchant();
		}
		if ( hero.belongings.armor != null ) {
			hero.belongings.armor.inscribe();
		}
		SpiritBow bow = hero.belongings.getItem( SpiritBow.class );
		if ( bow != null ) {
			bow.enchant();
			bow.activate( hero ); // it is never equipped, so enchant() does not do this
		}
	}

	public static double secondsPerTurn() {
		if ( MARATHON.enabled() ) {
			if ( ON_A_BEAT.enabled() ) return 2;
			if ( HUMPPA.enabled() ) return 12;
			return 8;
		}
		return 1e64;
	}

	public static boolean isTooManyMobs() {
		return nMobsMultiplier() > 16;
	}

	public static int distributeDamage( Mob target, HashSet<Char> mobs, int amount ) {

		if ( amount <= 0 || mobs.isEmpty() ) return amount;

		HashSet<Char> cloneSet = new HashSet<>( mobs );
		for (Char mob : mobs) {
			if ( !mob.isAlive()
					|| mob instanceof NPC
					//Feint's after image ignores damage, it must not soak up a share
					|| mob instanceof Feint.AfterImage
					|| mob.properties().contains( Char.Property.BOSS )
					|| mob.properties().contains( Char.Property.OBJECT ) ) {
				cloneSet.remove( mob );
			}
		}
		if ( Dungeon.hero != null && Dungeon.hero.isAlive() ) {
			cloneSet.add( Dungeon.hero );
		}
		mobs = cloneSet;
		if ( mobs.isEmpty() ) return amount;

		int targetDmg = amount;
		amount = (int) Math.ceil( amount / 2f );
		if ( !target.properties().contains( Char.Property.BOSS ) ) {
			targetDmg = amount;
		}
		int damage = amount / mobs.size();
		int leftovers = amount % mobs.size();

		ArrayList<Char> targets = new ArrayList<>( mobs );
		if ( leftovers > 0 ) {
			Random.shuffle( targets );
		}
		for (Char targ : targets) {
			int dmg = damage;
			if ( leftovers-- > 0 ) {
				dmg++;
			}
			if ( dmg > 0 && targ.isAlive() ) {
				targ.damage( dmg, SharedPain.INSTANCE );
			}
		}
		return targetDmg;
	}

	public static int[] reqs( Challenges... chals ) {
		int[] reqs = new int[chals.length];
		for (int i = 0; i < chals.length; i++) {
			reqs[i] = chals[i].id;
		}
		return reqs;
	}

	public static int[] reqs( int... ids ) {
		return ids;
	}

	public String description() {
		return Messages.get( Challenges.class, messageKey + "_desc" );
	}

	public String localizedName() {
		return Messages.get( Challenges.class, messageKey );
	}

	public boolean deprecated() {
		return false;
	}

	protected float _nMobsMult() {
		return 1;
	}

	protected float _nLootMult() {
		return 1;
	}

	protected float _nRoomsMult() {
		return 1;
	}

	protected float _roomSizeMult() {
		return 1;
	}

	protected float _nTrapsMult() {
		return 1;
	}

	protected float _rareLootChanceMultiplier() {
		return 1;
	}

	protected void _initGenerator( boolean active ) {
	}

	protected boolean _isItemBlocked( Item item ) {
		return false;
	}

	/**
	 * Modifiers are tier 5 entries: they are not challenges but game-altering options, and do not count
	 * towards badges and score by themselves.
	 */
	public boolean isModifier() {
		return tier == 5;
	}

	public boolean isCheese() {
		return isModifier();
	}

	public boolean enabled() {
		return Dungeon.isChallenged( this.id );
	}

	/**
	 * @return true if this challenge directly or indirectly requires the other one
	 */
	public boolean requires( Challenges other ) {
		for (int requirement : this.requirements) {
			if ( requirement == other.id ) return true;
			if ( fromId( requirement ).requires( other ) ) return true;
		}
		return false;
	}

	//only used when this entry is the cause of the hero's death (SHARED_PAIN, for now)
	@Override
	public void onDeath() {
		Dungeon.fail( Challenges.class );
		GLog.n( Messages.get( Challenges.class, "ondeath" ) );
	}

	public static class DuplicateChallengeException extends Error {
		public DuplicateChallengeException( Challenges a, Challenges b ) {
			super( String.format( "Challenges %s and %s have conflicting ids.", a.name, b.name ) );
		}
	}

	public static class MissingChallengeException extends Error {
		public MissingChallengeException( int id ) {
			super( "Challenge id " + id + " is empty." );
		}
	}

	public static class ChallengeOutOfBoundsException extends Error {
		public ChallengeOutOfBoundsException( Throwable cause ) {
			super( "One of challenges is out of bounds.", cause );
		}
	}
}

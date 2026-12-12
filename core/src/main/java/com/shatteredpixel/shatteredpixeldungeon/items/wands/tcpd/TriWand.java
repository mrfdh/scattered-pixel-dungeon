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

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Challenges;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.WandEmpower;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.effects.MagicMissile;
import com.shatteredpixel.shatteredpixeldungeon.effects.TriWandIndicator;
import com.shatteredpixel.shatteredpixeldungeon.items.AlchemyPredicate;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.Recipe;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.Wand;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MagesStaff;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSprite;
import com.shatteredpixel.shatteredpixeldungeon.ui.QuickRecipe;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Bundle;
import com.watabou.utils.Callback;
import com.watabou.utils.ListUtils;
import com.watabou.utils.Random;
import com.watabou.utils.Reflection;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public abstract class TriWand extends Wand {

	public static final String AC_TOGGLE_RANDOM = "TOGGLE_FLOATING";
	public static final String AC_TOGGLE_PITY = "TOGGLE_PITY";

	public enum Effect {
		NONE,
		FIRST,
		SECOND
	}

	private static final float MAX_DISBALANCE = 4f;
	public WandEffect firstEffect;
	public WandEffect secondEffect;
	public WandEffect neutralEffect;
	// > 0 first effect, < 0 second effect
	public int balance = 0;
	// > 0 augment first, < 0 augment second
	public float augment = 0;
	public WandEffect curEffect;

	// debug toggles (Challenges.DEBUG, which is only enabled in debug builds)
	private boolean fixedChances = false;
	private boolean noNeutralPity = false;

	private TriWandIndicator indicator;

	@Override
	protected void showAimVisuals() {
		super.showAimVisuals();
		indicator = TriWandIndicator.show( curUser, this );
	}

	@Override
	protected void hideAimVisuals() {
		super.hideAimVisuals();
		if ( indicator != null ) {
			indicator.hide();
			indicator = null;
		}
	}

	@Override
	public ArrayList<String> actions( Hero hero ) {
		ArrayList<String> actions = super.actions( hero );
		if ( Challenges.DEBUG.enabled() ) {
			actions.add( AC_TOGGLE_PITY );
			actions.add( AC_TOGGLE_RANDOM );
		}
		return actions;
	}

	@Override
	public void execute( Hero hero, String action ) {
		super.execute( hero, action );
		if ( !Challenges.DEBUG.enabled() ) return;
		if ( action.equals( AC_TOGGLE_RANDOM ) ) {
			fixedChances = !fixedChances;
			if ( fixedChances ) balance = 0;
		} else if ( action.equals( AC_TOGGLE_PITY ) ) {
			noNeutralPity = !noNeutralPity;
		}
	}

	@Override
	public void wandUsed() {
		if ( !fixedChances ) {
			if ( curEffect == firstEffect ) {
				balance++;
			} else if ( curEffect == secondEffect ) {
				balance--;
			}
		}
		super.wandUsed();
	}

	@Override
	public boolean tryToZap( Hero owner, int target ) {
		if ( super.tryToZap( owner, target ) ) {
			curUser = owner;
			randomizeEffect();
			return true;
		}
		return false;
	}

	@Override
	protected int chargesPerCast() {
		return curEffect != null ? curEffect.chargesPerCast() : 1;
	}

	protected float[] effectsChances() {
		return new float[]{
				weightFirst(),  //first effect
				weightSecond(), //second effect
				weightNeutral() //neutral effect
		};
	}

	public float weightFirst() {
		float weight = Math.max( 0f, 1 - balance / MAX_DISBALANCE );
		if ( augment > 0 ) {
			weight *= 2;
		}
		return weight;
	}

	public float weightSecond() {
		float weight = Math.max( 0f, 1 + balance / MAX_DISBALANCE );
		if ( augment < 0 ) {
			weight *= 2;
		}
		return weight;
	}

	public float weightNeutral() {
		if ( level() >= 12 ) return 0;
		if ( curEffect == neutralEffect && !noNeutralPity ) return 0f;
		return (float) Math.pow( 0.85, level() );
	}

	protected void randomizeEffect() {
		int effect = Random.chances( effectsChances() );

		curEffect = new WandEffect[]{
				firstEffect,
				secondEffect,
				neutralEffect
		}[effect];
	}

	@Override
	public String statsDesc() {
		StringBuilder sb = new StringBuilder();

		float total = weightFirst() + weightSecond() + weightNeutral();

		float[] chances = new float[]{
				total > 0 ? weightNeutral() / total : 0f,
				total > 0 ? weightFirst() / total : 0f,
				total > 0 ? weightSecond() / total : 0f
		};
		WandEffect[] wandEffects = new WandEffect[]{neutralEffect, firstEffect, secondEffect};

		boolean first = true;
		for (int i = 0; i < wandEffects.length; i++) {
			WandEffect wandEffect = wandEffects[i];
			if ( first ) first = false;
			else sb.append( "\n\n" );
			int chance = Math.round( chances[i] * 100 );
			sb.append( "_" )
					.append( wandEffect.name() )
					.append( " (" )
					.append( isIdentified() ? chance : "??" )
					.append( "%):_ " )
					.append( wandEffect.desc() );
			if ( wandEffect.augmented() ) {
				sb.append( "\n_" )
						.append( Messages.get( this, "augment" ) )
						.append( "_: " ).append( wandEffect.augmentDesc() );
			}
		}
		if ( Challenges.DEBUG.enabled() ) {
			sb.append( "\n" );
			sb.append( "\nFloating effect chances: " ).append( fixedChances ? "OFF" : "ON" );
			sb.append( "\nNeutral effect pity: " ).append( noNeutralPity ? "OFF" : "ON" );
		}
		return sb.toString();
	}

	@Override
	public ItemSprite.Glowing glowing() {
		if ( firstEffect.augmented() ) return firstEffect.augmentGlow();
		if ( secondEffect.augmented() ) return secondEffect.augmentGlow();
		return super.glowing();
	}

	public TriWand augment( Effect effect ) {
		if ( effect == Effect.FIRST ) {
			augment = 1;
		} else if ( effect == Effect.SECOND ) {
			augment = -1;
		} else if ( effect == Effect.NONE ) {
			augment = 0;
		}
		return this;
	}

	public Effect augment() {
		if ( augment > 0 ) return Effect.FIRST;
		if ( augment < 0 ) return Effect.SECOND;
		return Effect.NONE;
	}

	@Override
	public boolean isSimilar( Item item ) {
		return super.isSimilar( item ) && augment() == ((TriWand) item).augment();
	}

	private AlchemyPredicate predicate() {
		return new AlchemyPredicate( this,
				( i ) -> i.getClass() == getClass()
						&& i.isIdentified()
						&& Recipe.usableInRecipe( i )
						&& ((TriWand) i).augment() == augment() );
	}

	private AlchemyPredicate anyAugmentedPredicate() {
		return new AlchemyPredicate( this,
				( i ) -> i.getClass() == getClass()
						&& i.isIdentified()
						&& Recipe.usableInRecipe( i )
						&& ((TriWand) i).augment() != Effect.NONE );
	}

	@Override
	public boolean canImbueStaff() {
		return false;
	}

	private static final String CURRENT_EFFECT = "cureffect";
	private static final String BALANCE = "balance";
	private static final String AUGMENT = "augment";
	private static final String CHANCE_TYPE = "chance_type";
	private static final String PITY = "pity";

	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle( bundle );
		if ( curEffect == firstEffect ) bundle.put( CURRENT_EFFECT, 0 );
		else if ( curEffect == secondEffect ) bundle.put( CURRENT_EFFECT, 1 );
		else bundle.put( CURRENT_EFFECT, 2 );
		bundle.put( BALANCE, balance );
		bundle.put( AUGMENT, augment );
		bundle.put( CHANCE_TYPE, fixedChances );
		bundle.put( PITY, noNeutralPity );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle( bundle );
		int effectIdx = bundle.getInt( CURRENT_EFFECT );
		if ( effectIdx == 0 ) curEffect = firstEffect;
		else if ( effectIdx == 1 ) curEffect = secondEffect;
		else curEffect = neutralEffect;
		balance = bundle.getInt( BALANCE );
		// Restore after super.restoreFromBundle(), which calls upgrade(level) and clears augment.
		augment = bundle.getFloat( AUGMENT );
		fixedChances = bundle.getBoolean( CHANCE_TYPE );
		noNeutralPity = bundle.getBoolean( PITY );
	}

	@Override
	public Item upgrade() {
		augment( Effect.NONE );
		return super.upgrade();
	}

	@Override
	public void onZap( Ballistica attack ) {
		curEffect.onZap( attack );
	}

	@Override
	public int targetingPos( Hero user, int dst ) {
		if ( cursed && cursedKnown ) {
			return super.targetingPos( user, dst );
		}
		return curEffect.targetingPos( user, dst );
	}

	@Override
	public void fx( Ballistica bolt, Callback callback ) {
		curEffect.fx( bolt, callback );
	}

	@Override
	public void onHit( MagesStaff staff, Char attacker, Char defender, int damage ) {
	}

	public abstract class WandEffect {
		protected int collisionProperties = Ballistica.MAGIC_BOLT;

		public abstract void onZap( Ballistica target );

		public abstract Class<? extends Item> catalyst();

		protected void fx( Ballistica bolt, Callback callback ) {
			MagicMissile.boltFromChar( curUser.sprite.parent,
					MagicMissile.MAGIC_MISSILE,
					curUser.sprite,
					bolt.collisionPos,
					callback );
			Sample.INSTANCE.play( Assets.Sounds.ZAP, 1, Random.Float( 0.87f, 1.15f ) );
		}

		public int chargesPerCast() {
			return 1;
		}

		public int targetingPos( Hero user, int dst ) {
			return new Ballistica( user.pos, dst, collisionProperties ).collisionPos;
		}

		public boolean augmented() {
			if ( this == firstEffect ) return augment() == Effect.FIRST;
			if ( this == secondEffect ) return augment() == Effect.SECOND;
			return false;
		}

		public abstract ItemSprite.Glowing augmentGlow();

		public int indicatorColor() {
			if ( augmentGlow() != null ) return augmentGlow().color;
			return 0xffffff;
		}

		public String name() {
			return Messages.get( this, "name" );
		}

		public String desc() {
			return Messages.get( this, "desc" );
		}

		public String augmentDesc() {
			return Messages.get( this, "augment" );
		}
	}

	public abstract class DamageWandEffect extends WandEffect implements Hero.Doom {
		public int min() {
			return min( buffedLvl() );
		}

		public abstract int min( int lvl );

		public int max() {
			return max( buffedLvl() );
		}

		public abstract int max( int lvl );

		public int damageRoll() {
			return damageRoll( buffedLvl() );
		}

		public int damageRoll( int lvl ) {
			int dmg = Dungeon.hero != null
					? Hero.heroDamageIntRange( min( lvl ), max( lvl ) )
					: Random.NormalIntRange( min( lvl ), max( lvl ) );
			if ( Dungeon.hero != null ) {
				WandEmpower emp = Dungeon.hero.buff( WandEmpower.class );
				if ( emp != null ) {
					dmg += emp.dmgBoost;
					emp.left--;
					if ( emp.left <= 0 ) {
						emp.detach();
					}
					Sample.INSTANCE.play( Assets.Sounds.HIT_STRONG, 0.75f, 1.2f );
				}
			}
			return dmg;
		}

		@Override
		public void onDeath() {
			Dungeon.fail( getClass() );
			GLog.n( Messages.get( this, "ondeath" ) );
		}
	}

	private static void transferQuickslot( Item oldItem, Item newItem ) {
		if ( Dungeon.quickslot != null ) {
			int slot = Dungeon.quickslot.getSlot( oldItem );
			if ( slot != -1 ) {
				Dungeon.quickslot.setSlot( slot, newItem );
			}
		}
	}

	public static ArrayList<QuickRecipe> recipes() {
		BasisWand basis = new BasisWand();
		basis.hideCharges();

		CraftingRecipe craft = new CraftingRecipe();
		Augmentation augment = new Augmentation();
		ClearAugment clearAugment = new ClearAugment();

		ArrayList<QuickRecipe> recipes = new ArrayList<>();

		boolean firstGroup = true;
		for (Set<Class<? extends Item>> catalysts : CraftingRecipe.recipes.keySet()) {
			if ( !firstGroup ) {
				recipes.add( null );
			}
			firstGroup = false;

			TriWand wand = Reflection.newInstance( CraftingRecipe.recipes.get( catalysts ) );
			wand.hideCharges();
			List<Item> items = ListUtils.map( new ArrayList<>( catalysts ), Reflection::newInstance );

			for (int i = 0; i < items.size(); i++) {
				for (int j = i + 1; j < items.size(); j++) {
					recipes.add( new QuickRecipe( craft, new ArrayList<>( Arrays.asList( basis, items.get( i ), items.get( j ) ) ) ) );
				}
			}

			Item neutral = Reflection.newInstance( wand.neutralEffect.catalyst() );
			Item first = Reflection.newInstance( wand.firstEffect.catalyst() );
			Item second = Reflection.newInstance( wand.secondEffect.catalyst() );
			TriWand augmented = ((TriWand) wand.duplicate()).augment( Effect.FIRST );

			recipes.add( new QuickRecipe( augment, new ArrayList<>( Arrays.asList( wand.predicate(), neutral, first ) ) ) );
			recipes.add( new QuickRecipe( augment, new ArrayList<>( Arrays.asList( wand.predicate(), neutral, second ) ) ) );
			recipes.add( new QuickRecipe( clearAugment, new ArrayList<>( Arrays.asList( augmented.anyAugmentedPredicate(), neutral ) ) ) );
		}
		return recipes;
	}

	public static class Augmentation extends Recipe {

		private static TriWand findWand( ArrayList<Item> ingredients ) {
			TriWand found = null;
			for (Item i : ingredients) {
				if ( i instanceof TriWand ) {
					if ( found != null ) return null;
					found = (TriWand) i;
				}
			}
			return found;
		}

		private static Effect getAugment( TriWand wand, ArrayList<Item> ingredients ) {
			boolean hasNeutral = false;
			Effect targetEffect = null;
			for (Item i : ingredients) {
				if ( i == wand ) continue;
				Class<? extends Item> itemClass = i.getClass();
				if ( itemClass == wand.neutralEffect.catalyst() ) {
					hasNeutral = true;
				} else if ( itemClass == wand.firstEffect.catalyst() ) {
					targetEffect = Effect.FIRST;
				} else if ( itemClass == wand.secondEffect.catalyst() ) {
					targetEffect = Effect.SECOND;
				}
			}
			return (hasNeutral && targetEffect != null) ? targetEffect : null;
		}

		@Override
		public boolean testIngredients( ArrayList<Item> ingredients ) {
			if ( ingredients.size() != 3 ) return false;
			TriWand wand = findWand( ingredients );
			if ( wand == null || !wand.isIdentified() || wand.augment() != Effect.NONE ) {
				return false;
			}
			return getAugment( wand, ingredients ) != null;
		}

		@Override
		public int cost( ArrayList<Item> ingredients ) {
			return 6;
		}

		@Override
		public Item brew( ArrayList<Item> ingredients ) {
			if ( !testIngredients( ingredients ) ) return null;
			TriWand wand = findWand( ingredients );
			TriWand result = (TriWand) sampleOutput( ingredients );
			for (Item ingredient : ingredients) {
				ingredient.quantity( ingredient.quantity() - 1 );
			}
			transferQuickslot( wand, result );
			return result;
		}

		@Override
		public Item sampleOutput( ArrayList<Item> ingredients ) {
			if ( !testIngredients( ingredients ) ) return null;
			TriWand wand = findWand( ingredients );
			TriWand clone = (TriWand) wand.duplicate();
			clone.augment( getAugment( wand, ingredients ) );
			return clone;
		}
	}

	public static class ClearAugment extends Recipe {

		private static TriWand findWand( ArrayList<Item> ingredients ) {
			TriWand found = null;
			for (Item i : ingredients) {
				if ( i instanceof TriWand ) {
					if ( found != null ) return null;
					found = (TriWand) i;
				}
			}
			return found;
		}

		@Override
		public boolean testIngredients( ArrayList<Item> ingredients ) {
			if ( ingredients.size() != 2 ) return false;
			TriWand wand = findWand( ingredients );
			if ( wand == null || !wand.isIdentified() || wand.augment() == Effect.NONE ) {
				return false;
			}
			for (Item i : ingredients) {
				if ( i != wand && i.getClass() == wand.neutralEffect.catalyst() ) {
					return true;
				}
			}
			return false;
		}

		@Override
		public int cost( ArrayList<Item> ingredients ) {
			return 6;
		}

		@Override
		public Item brew( ArrayList<Item> ingredients ) {
			if ( !testIngredients( ingredients ) ) return null;
			TriWand wand = findWand( ingredients );
			TriWand result = (TriWand) sampleOutput( ingredients );
			for (Item ingredient : ingredients) {
				ingredient.quantity( ingredient.quantity() - 1 );
			}
			transferQuickslot( wand, result );
			return result;
		}

		@Override
		public Item sampleOutput( ArrayList<Item> ingredients ) {
			if ( !testIngredients( ingredients ) ) return null;
			TriWand wand = findWand( ingredients );
			TriWand clone = (TriWand) wand.duplicate();
			clone.augment( Effect.NONE );
			return clone;
		}
	}

	public static class CraftingRecipe extends Recipe {

		private static final Map<Set<Class<? extends Item>>, Class<? extends TriWand>> recipes = new LinkedHashMap<>();

		private static void recipeFor( TriWand wand ) {
			Set<Class<? extends Item>> catalysts = new LinkedHashSet<>();
			catalysts.add( wand.neutralEffect.catalyst() );
			catalysts.add( wand.firstEffect.catalyst() );
			catalysts.add( wand.secondEffect.catalyst() );
			recipes.put( catalysts, wand.getClass() );
		}

		static {
			recipeFor( new ThermalTriWand() );
			recipeFor( new FluidTriWand() );
			recipeFor( new CircularTriWand() );
		}

		private static BasisWand findBasis( ArrayList<Item> ingredients ) {
			BasisWand found = null;
			for (Item i : ingredients) {
				if ( i instanceof BasisWand ) {
					if ( found != null ) return null;
					found = (BasisWand) i;
				}
			}
			return found;
		}

		private static Class<? extends TriWand> getResult( BasisWand basis, ArrayList<Item> ingredients ) {
			Class<? extends Item> cat1 = null;
			Class<? extends Item> cat2 = null;
			for (Item i : ingredients) {
				if ( i == basis ) continue;
				if ( cat1 == null ) cat1 = i.getClass();
				else cat2 = i.getClass();
			}
			if ( cat1 == null || cat2 == null || cat1 == cat2 ) return null;
			for (Map.Entry<Set<Class<? extends Item>>, Class<? extends TriWand>> entry : recipes.entrySet()) {
				Set<Class<? extends Item>> catalysts = entry.getKey();
				if ( catalysts.contains( cat1 ) && catalysts.contains( cat2 ) ) {
					return entry.getValue();
				}
			}
			return null;
		}

		@Override
		public boolean testIngredients( ArrayList<Item> ingredients ) {
			if ( ingredients.size() != 3 ) return false;
			BasisWand basis = findBasis( ingredients );
			if ( basis == null || !basis.isIdentified() ) return false;
			return getResult( basis, ingredients ) != null;
		}

		@Override
		public int cost( ArrayList<Item> ingredients ) {
			return 12;
		}

		@Override
		public Item brew( ArrayList<Item> ingredients ) {
			if ( !testIngredients( ingredients ) ) return null;
			BasisWand basis = findBasis( ingredients );
			TriWand wand = sampleOutput( ingredients );
			for (Item ingredient : ingredients) {
				ingredient.quantity( ingredient.quantity() - 1 );
			}
			transferQuickslot( basis, wand );
			return wand;
		}

		@Override
		public TriWand sampleOutput( ArrayList<Item> ingredients ) {
			if ( !testIngredients( ingredients ) ) return null;
			BasisWand basis = findBasis( ingredients );

			TriWand wand = Reflection.newInstance( getResult( basis, ingredients ) );

			wand.level( basis.trueLevel() );
			wand.levelKnown = basis.levelKnown;
			wand.curChargeKnown = basis.curChargeKnown;
			wand.cursedKnown = basis.cursedKnown;
			wand.cursed = basis.cursed;
			wand.curseInfusionBonus = basis.curseInfusionBonus;
			wand.resinBonus = basis.resinBonus;

			wand.curCharges = basis.curCharges;
			wand.partialCharge = basis.partialCharge;
			wand.hideCharges = basis.hideCharges;
			wand.updateLevel();
			return wand;
		}
	}
}

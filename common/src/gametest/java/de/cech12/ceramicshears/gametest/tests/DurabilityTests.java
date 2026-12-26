package de.cech12.ceramicshears.gametest.tests;

import de.cech12.ceramicshears.gametest.GameTestPlatform;
import de.cech12.ceramicshears.gametest.TestUtils;
import de.cech12.ceramicshears.gametest.CeramicShearsGameTests;
import de.cech12.ceramicshears.platform.Services;
import de.cech12.ceramicshears.platform.services.IConfigHelper;
import java.util.Map;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.Items;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;

/**
 * Config option "durability". Every test runs in a test environment that sets the config value for its batch
 * (see test_environment jsons and DurabilityConfigEnvironment).
 */
public final class DurabilityTests {

    private DurabilityTests() {}

    public static void register(CeramicShearsGameTests.TestCollector tests) {
        tests.add("durability/default_value", DurabilityTests::defaultValue);
        tests.add("durability/default_while_config_is_not_loaded", DurabilityTests::defaultWhileConfigIsNotLoaded);
        tests.add("durability/custom_value", DurabilityTests::customValue);
        tests.add("durability/other_items_keep_their_durability", DurabilityTests::otherItemsKeepTheirDurability);
        tests.add("durability/maximum_value", DurabilityTests::maximumValue);
        tests.add("durability/above_maximum_is_limited", DurabilityTests::aboveMaximumIsLimited);
        tests.add("durability/zero_makes_shears_unbreakable", DurabilityTests::zeroMakesShearsUnbreakable);
        tests.add("durability/below_zero_makes_shears_unbreakable", DurabilityTests::zeroMakesShearsUnbreakable);
        tests.add("durability/shears_break_when_used_up", DurabilityTests::shearsBreakWhenUsedUp);
        tests.add("durability/config_change_applies_to_existing_shears", DurabilityTests::configChangeAppliesToExistingShears);
        tests.add("durability/stored_max_damage_is_ignored", DurabilityTests::storedMaxDamageIsIgnored);
    }

    /** Default durability as documented (TESTING.md, config description and config tooltip). */
    private static final int DOCUMENTED_DEFAULT = 179;

    private static void assertMaxDamage(GameTestHelper helper, ItemStack stack, int expected) {
        helper.assertTrue(stack.isDamageableItem(), "ceramic shears are not damageable");
        helper.assertValueEqual(stack.getMaxDamage(), expected, "max damage of ceramic shears");
    }

    private static void assertUnbreakable(GameTestHelper helper, ItemStack stack) {
        helper.assertTrue(!stack.isDamageableItem(), "ceramic shears are damageable although durability is 0");
        helper.assertTrue(!stack.has(DataComponents.MAX_DAMAGE), "ceramic shears have a max damage although durability is 0");
    }

    /** Environment "default": durability 179 (default config value). */
    public static void defaultValue(GameTestHelper helper) {
        // the documented default is 179; it is read from the config definition of the loader, not from the environment
        helper.assertValueEqual(IConfigHelper.DURABILITY_DEFAULT, DOCUMENTED_DEFAULT, "default durability constant");
        helper.assertValueEqual(GameTestPlatform.INSTANCE.defaultDurability(), DOCUMENTED_DEFAULT, "default durability of the config definition");
        helper.assertValueEqual(Services.CONFIG.getDurability(), DOCUMENTED_DEFAULT, "configured durability");
        assertMaxDamage(helper, TestUtils.ceramicShears(), DOCUMENTED_DEFAULT);
        // direct component access (e.g. the minecraft:damage item predicate of loot tables and advancements) sees the
        // same values as vanilla shears: damage 0 and the max damage of the config
        helper.assertValueEqual(TestUtils.ceramicShears().get(DataComponents.DAMAGE), new ItemStack(Items.SHEARS).get(DataComponents.DAMAGE), "damage component of new ceramic shears");
        helper.assertValueEqual(TestUtils.ceramicShears().get(DataComponents.MAX_DAMAGE), DOCUMENTED_DEFAULT, "max damage component of new ceramic shears");
        helper.succeed();
    }

    /** Environment "durability_200": while the config is not loaded (Forge, NeoForge), the default is used instead of crashing. */
    public static void defaultWhileConfigIsNotLoaded(GameTestHelper helper) {
        int[] durability = new int[1];
        boolean unloaded = GameTestPlatform.INSTANCE.whileConfigIsNotLoaded(() -> durability[0] = Services.CONFIG.getDurability());
        helper.assertValueEqual(durability[0], unloaded ? DOCUMENTED_DEFAULT : 200, "durability without loaded config");
        helper.assertValueEqual(Services.CONFIG.getDurability(), 200, "durability after loading the config again");
        helper.succeed();
    }

    /** Environment "durability_200": a custom durability is used as max damage. */
    public static void customValue(GameTestHelper helper) {
        assertMaxDamage(helper, TestUtils.ceramicShears(), 200);
        helper.succeed();
    }

    /** Environment "durability_200": the configured durability is only used for ceramic shears. */
    public static void otherItemsKeepTheirDurability(GameTestHelper helper) {
        Map.of(Items.SHEARS, 238, Items.IRON_PICKAXE, 250, Items.ELYTRA, 432).forEach((item, maxDamage) -> {
            ItemStack stack = new ItemStack(item);
            helper.assertTrue(stack.isDamageableItem() && stack.has(DataComponents.MAX_DAMAGE), item + " is not damageable");
            helper.assertValueEqual(stack.getMaxDamage(), maxDamage, "max damage of " + item);
            helper.assertValueEqual(stack.get(DataComponents.MAX_DAMAGE), maxDamage, "max damage component of " + item);
            stack.setDamageValue(7);
            helper.assertValueEqual(stack.getDamageValue(), 7, "damage of " + item);
        });
        ItemStack stick = new ItemStack(Items.STICK);
        helper.assertTrue(!stick.isDamageableItem() && !stick.has(DataComponents.MAX_DAMAGE) && !stick.has(DataComponents.DAMAGE), "sticks are damageable");
        helper.assertValueEqual(stick.getMaxDamage(), 0, "max damage of a stick");
        helper.succeed();
    }

    /** Environment "durability_10000": the maximal allowed durability. */
    public static void maximumValue(GameTestHelper helper) {
        assertMaxDamage(helper, TestUtils.ceramicShears(), IConfigHelper.DURABILITY_MAX);
        helper.succeed();
    }

    /** Environment "durability_20000": values above the maximum are limited to 10000. */
    public static void aboveMaximumIsLimited(GameTestHelper helper) {
        helper.assertValueEqual(Services.CONFIG.getDurability(), IConfigHelper.DURABILITY_MAX, "configured durability");
        assertMaxDamage(helper, TestUtils.ceramicShears(), IConfigHelper.DURABILITY_MAX);
        helper.succeed();
    }

    /**
     * Environments "durability_0" and "durability_negative" (-1): durability 0 (or less) deactivates the durability.
     * The shears are not damaged by usage.
     */
    public static void zeroMakesShearsUnbreakable(GameTestHelper helper) {
        helper.assertValueEqual(Services.CONFIG.getDurability(), 0, "configured durability");
        ServerPlayer player = TestUtils.player(helper, GameType.SURVIVAL, TestUtils.ceramicShears());
        ItemStack stack = player.getMainHandItem();
        assertUnbreakable(helper, stack);
        stack.hurtAndBreak(10, player, EquipmentSlot.MAINHAND);
        helper.assertTrue(!player.getMainHandItem().isEmpty(), "unbreakable ceramic shears broke");
        TestUtils.assertDamage(helper, player.getMainHandItem(), 0, "after usage");
        helper.succeed();
    }

    /** Environment "default": shears break after 179 uses. */
    public static void shearsBreakWhenUsedUp(GameTestHelper helper) {
        ServerPlayer player = TestUtils.player(helper, GameType.SURVIVAL, TestUtils.ceramicShears());
        int uses = GameTestPlatform.INSTANCE.defaultDurability();
        helper.assertValueEqual(uses, DOCUMENTED_DEFAULT, "default durability of the config definition");
        player.getMainHandItem().hurtAndBreak(uses - 1, player, EquipmentSlot.MAINHAND);
        helper.assertTrue(!player.getMainHandItem().isEmpty(), "ceramic shears broke too early");
        player.getMainHandItem().hurtAndBreak(1, player, EquipmentSlot.MAINHAND);
        helper.assertTrue(player.getMainHandItem().isEmpty(), "ceramic shears did not break after " + uses + " uses");
        helper.succeed();
    }

    /**
     * Environment "durability_dynamic" (own batch, because the test changes the config while running):
     * The durability is not stored in the item stack, so config changes apply to already existing shears.
     */
    public static void configChangeAppliesToExistingShears(GameTestHelper helper) {
        ItemStack stack = TestUtils.ceramicShears();
        stack.setDamageValue(10);
        GameTestPlatform.INSTANCE.setDurability(100);
        assertMaxDamage(helper, stack, 100);
        TestUtils.assertDamage(helper, stack, 10, "after config change");
        GameTestPlatform.INSTANCE.setDurability(0);
        helper.assertTrue(!stack.isDamageableItem(), "existing ceramic shears are still damageable after durability was set to 0");
        GameTestPlatform.INSTANCE.setDurability(IConfigHelper.DURABILITY_DEFAULT);
        assertMaxDamage(helper, stack, IConfigHelper.DURABILITY_DEFAULT);
        helper.succeed();
    }

    /**
     * Environment "default": shears that store a fixed max damage (combined in a grindstone before the fix of
     * WoodenShears#51) still use the configured durability.
     */
    public static void storedMaxDamageIsIgnored(GameTestHelper helper) {
        ItemStack stack = TestUtils.ceramicShears();
        stack.set(DataComponents.MAX_DAMAGE, 50);
        stack.setDamageValue(10);
        assertMaxDamage(helper, stack, Services.CONFIG.getDurability());
        helper.assertValueEqual(stack.get(DataComponents.MAX_DAMAGE), Services.CONFIG.getDurability(), "max damage component with a stored max damage");
        helper.assertTrue(Services.CONFIG.getDurability() != 50, "test setup broken: the configured durability is 50");
        TestUtils.assertDamage(helper, stack, 10, "with a stored max damage");
        helper.succeed();
    }

}

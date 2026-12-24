package com.harmoni.pos.order.data.model;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertTrue;

import com.google.gson.Gson;

import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

public class ComboSelectionTest {

    private final Gson gson = new Gson();

    @Test
    public void catalogueComboPayloadMapsTypeAndGroups() {
        String json = "{"
                + "\"id\":7,\"name\":\"Paket Hemat\",\"categoryId\":2,"
                + "\"type\":\"COMBO\","
                + "\"comboGroups\":[{"
                + "\"id\":3,\"name\":\"Side\",\"required\":true,\"minSelect\":1,\"maxSelect\":1,"
                + "\"sortOrder\":1,\"items\":[{"
                + "\"id\":10,\"groupId\":3,\"componentProductId\":20,\"componentSkuId\":21,"
                + "\"defaultQty\":1,\"minQty\":1,\"maxQty\":1,\"sortOrder\":1,"
                + "\"componentProductName\":\"Kentang\",\"componentSkuName\":\"Regular\","
                + "\"extraCharge\":0.0}]}]"
                + "}";

        Product product = gson.fromJson(json, Product.class);

        assertTrue(product.isCombo());
        assertEquals(1, product.getSortedComboGroups().size());
        ProductComboGroup group = product.getSortedComboGroups().get(0);
        assertEquals("Side", group.getName());
        assertEquals(1, group.getMinCount());
        assertEquals(1, group.getMaxCount());
        assertFalse(group.getAllowsMultiple());
        ProductComboGroupItem item = group.getSortedItems().get(0);
        assertEquals(20, item.getComponentProductId());
        assertEquals(21, item.getComponentSkuId());
        assertEquals("Kentang · Regular", item.getDisplayName());
    }

    @Test
    public void singleSelectGroupReplacesPreviousChoiceAndMultipleHonoursMax() {
        ProductComboGroup single = group(1, "Drink", true, 1, 1,
                item(10, 1, 100, 0),
                item(11, 1, 101, 0));
        ProductComboGroup multiple = group(2, "Extra", false, 0, 2,
                item(20, 2, 200, 5000),
                item(21, 2, 201, 3000),
                item(22, 2, 202, 2000));

        ComboSelection selection = new ComboSelection();

        selection.toggle(single.getSortedItems().get(0), single);
        selection.toggle(single.getSortedItems().get(1), single);
        assertEquals(0, selection.quantity(single.getSortedItems().get(0), single));
        assertEquals(1, selection.quantity(single.getSortedItems().get(1), single));

        selection.toggle(multiple.getSortedItems().get(0), multiple);
        selection.toggle(multiple.getSortedItems().get(1), multiple);
        selection.toggle(multiple.getSortedItems().get(2), multiple);
        assertFalse(selection.isSelected(multiple.getSortedItems().get(2), multiple));
        assertEquals(2, selection.distinctCount(multiple));
    }

    @Test
    public void requiredGroupIsUnmetUntilResolved() {
        ProductComboGroup side = group(1, "Side", true, 1, 1, item(10, 1, 21, 0));
        List<ProductComboGroup> groups = Collections.singletonList(side);
        ComboSelection selection = new ComboSelection();

        assertEquals(1, selection.unmetRequirements(groups).size());

        selection.toggle(side.getSortedItems().get(0), side);
        assertTrue(selection.unmetRequirements(groups).isEmpty());

        List<SelectedComboComponent> resolved = selection.resolved(groups);
        assertEquals(1, resolved.size());
        assertEquals(20, resolved.get(0).getComponentProductId());
        assertEquals(21, resolved.get(0).getComponentSkuId());
        assertEquals(1, resolved.get(0).getQuantity());
        assertEquals("Side: Kentang Regular", resolved.get(0).getGroupedDisplayName());
    }

    @Test
    public void quantityBoundedByItemMinAndMax() {
        ProductComboGroup group = group(1, "Side", true, 1, 1,
                item(10, 1, 21, 1000, 1, 3));
        ComboSelection selection = new ComboSelection();
        ProductComboGroupItem item = group.getSortedItems().get(0);

        selection.toggle(item, group);
        selection.increment(item, group);
        selection.increment(item, group);
        selection.increment(item, group);
        assertEquals(3, selection.quantity(item, group));
        assertFalse(selection.canIncrement(item, group));

        selection.decrement(item, group);
        assertEquals(2, selection.quantity(item, group));
        selection.decrement(item, group);
        assertEquals(1, selection.quantity(item, group));
        selection.decrement(item, group);
        assertFalse(selection.isSelected(item, group));
    }

    @Test
    public void cartLineKeySeparatesDifferentComboChoicesAndKeepsNote() {
        List<SelectedComboComponent> a = Collections.singletonList(
                new SelectedComboComponent(1, "Side", 20, "Kentang", 21, "Regular", 1, 0));
        List<SelectedComboComponent> b = Collections.singletonList(
                new SelectedComboComponent(1, "Side", 20, "Fries", 22, "Large", 1, 0));

        String keyA = CartItem.lineKey(7, 1, Collections.emptyList(), null, comboKeys(a));
        String keyB = CartItem.lineKey(7, 1, Collections.emptyList(), null, comboKeys(b));
        String noted = CartItem.lineKey(7, 1, Collections.emptyList(), "no sauce", comboKeys(a));

        assertNotEquals(keyA, keyB);
        assertNotEquals(keyA, noted);
        assertTrue(keyA.contains("|c:1_21_1"));
    }

    @Test
    public void cartItemIncludesComboExtraChargeAndRequests() {
        List<SelectedComboComponent> combo = Arrays.asList(
                new SelectedComboComponent(1, "Side", 20, "Kentang", 21, "Regular", 2, 5000),
                new SelectedComboComponent(2, "Drink", 30, "Teh", 31, "Manis", 1, 2000));
        CartItem item = new CartItem(7, "Paket Hemat", 2, 1, "Paket", 25_000, 2,
                Collections.emptyList(), combo, null);

        assertEquals(12_000, item.getComboExtraCharge(), 0.001);
        assertEquals(37_000, item.getUnitPrice(), 0.001);
        assertEquals(74_000, item.getLineTotal(), 0.001);
        assertEquals("Side: Kentang Regular x2 • Drink: Teh Manis",
                item.getComboSummary());
        assertEquals("Side: Kentang Regular x2 • Drink: Teh Manis",
                item.getOptionsSummary());

        List<OrderComboGroupRequest> requests = item.getComboRequests();
        assertEquals(2, requests.size());
        assertEquals(1, requests.get(0).getGroupId());
        assertEquals(2, requests.get(0).getItems().get(0).getQuantity());
        assertEquals(2, requests.get(1).getGroupId());
    }

    // --- helpers -----------------------------------------------------------

    private static ProductComboGroup group(int id, String name, boolean required,
                                           int min, int max, ProductComboGroupItem... items) {
        ProductComboGroup group = new ProductComboGroup();
        set(ProductComboGroup.class, group, "id", id);
        set(ProductComboGroup.class, group, "nameValue", name);
        set(ProductComboGroup.class, group, "requiredValue", required);
        set(ProductComboGroup.class, group, "minSelect", min);
        set(ProductComboGroup.class, group, "maxSelect", max);
        set(ProductComboGroup.class, group, "items", Arrays.asList(items));
        return group;
    }

    private static ProductComboGroupItem item(int id, int groupId, int skuId, double extraCharge) {
        return item(id, groupId, skuId, extraCharge, 1, 1);
    }

    private static ProductComboGroupItem item(int id, int groupId, int skuId, double extraCharge,
                                              int minQty, int maxQty) {
        ProductComboGroupItem item = new ProductComboGroupItem();
        set(ProductComboGroupItem.class, item, "id", id);
        set(ProductComboGroupItem.class, item, "groupId", groupId);
        set(ProductComboGroupItem.class, item, "componentProductId", 20);
        set(ProductComboGroupItem.class, item, "componentSkuId", skuId);
        set(ProductComboGroupItem.class, item, "componentProductNameValue", "Kentang");
        set(ProductComboGroupItem.class, item, "componentSkuNameValue", "Regular");
        set(ProductComboGroupItem.class, item, "extraChargeValue", extraCharge);
        set(ProductComboGroupItem.class, item, "minQty", minQty);
        set(ProductComboGroupItem.class, item, "maxQty", maxQty);
        set(ProductComboGroupItem.class, item, "defaultQty", minQty);
        return item;
    }

    private static List<String> comboKeys(List<SelectedComboComponent> selections) {
        return SelectedComboComponentKt.getComboKeys(selections);
    }

    private static void set(Class<?> clazz, Object target, String field, Object value) {
        try {
            java.lang.reflect.Field f = clazz.getDeclaredField(field);
            f.setAccessible(true);
            f.set(target, value);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }
}

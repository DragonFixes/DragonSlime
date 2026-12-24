package io.github.mooy1.infinityexpansion.items.storage;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

import javax.annotation.Nonnull;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.Sign;
import org.bukkit.entity.Player;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import io.github.mooy1.infinityexpansion.InfinityExpansion;
import io.github.mooy1.infinityexpansion.MaterialCompat;
import io.github.mooy1.infinityexpansion.utils.Messages;
import io.github.mooy1.infinityexpansion.utils.CompatUtils;
import io.github.mooy1.infinitylib.machines.MachineLore;
import io.github.thebusybiscuit.slimefun5.libraries.xseries.XMaterial;
import io.github.thebusybiscuit.slimefun5.libraries.dough.common.ChatColors;
import io.github.thebusybiscuit.slimefun5.libraries.dough.items.CustomItemStack;
import io.github.thebusybiscuit.slimefun5.libraries.dough.items.ItemUtils;
import io.github.thebusybiscuit.slimefun5.utils.compatibility.InventoryCompat;
import me.mrCookieSlime.CSCoreLibPlugin.Configuration.Config;
import me.mrCookieSlime.Slimefun.api.BlockStorage;
import me.mrCookieSlime.Slimefun.api.inventory.BlockMenu;

import static io.github.mooy1.infinityexpansion.items.storage.StorageUnit.DISPLAY_KEY;
import static io.github.mooy1.infinityexpansion.items.storage.StorageUnit.DISPLAY_SLOT;
import static io.github.mooy1.infinityexpansion.items.storage.StorageUnit.EMPTY_KEY;
import static io.github.mooy1.infinityexpansion.items.storage.StorageUnit.INPUT_SLOT;
import static io.github.mooy1.infinityexpansion.items.storage.StorageUnit.INTERACT_SLOT;
import static io.github.mooy1.infinityexpansion.items.storage.StorageUnit.OUTPUT_SLOT;
import static io.github.mooy1.infinityexpansion.items.storage.StorageUnit.STATUS_SLOT;

/**
 * Represents a single storage unit with cached data
 *
 * @author Mooy1
 */
public final class StorageCache {

    private static final String EMPTY_DISPLAY_NAME = ChatColor.WHITE + "Empty";
    private static final String VOID_EXCESS_TRUE = ChatColors.color("&7Void Excess:&e true");
    private static final String VOID_EXCESS_FALSE = ChatColors.color("&7Void Excess:&e false");

    private static final String STORED_AMOUNT = "stored";
    private static final String VOID_EXCESS = "void_excess";

    private static final ItemStack EMPTY_ITEM = CustomItemStack.create(MaterialCompat.safe(XMaterial.BARRIER), meta -> {
        meta.setDisplayName(ChatColor.WHITE + "Empty");
        CompatUtils.setPdcByte(meta, EMPTY_KEY, (byte) 1);
    });

    private static final Pattern SPACE = Pattern.compile(" ");

    private final StorageUnit storageUnit;
    private final BlockMenu menu;

    private final String[] signDisplay = new String[2];
    private String displayName;
    private Material material;
    private ItemMeta meta;
    private boolean voidExcess;
    private int amount;

    public void setAmount(int amount) {
        this.amount = amount;
    }

    StorageCache(StorageUnit storageUnit, BlockMenu menu) {
        this.storageUnit = storageUnit;
        this.menu = menu;

        reloadData();

        if (isEmpty()) {
            setEmptyDisplayName();
            menu.replaceExistingItem(DISPLAY_SLOT, EMPTY_ITEM);
        }
        else {
            ItemStack display = menu.getItemInSlot(DISPLAY_SLOT);
            if (display != null) {
                ItemMeta copy = display.getItemMeta();
                // fix if they somehow store the empty item
                if (CompatUtils.hasPdc(copy, EMPTY_KEY, "BYTE")) {
                    ItemStack output = menu.getItemInSlot(OUTPUT_SLOT);
                    if (output != null) {
                        setStored(output);
                        menu.replaceExistingItem(OUTPUT_SLOT, null);
                    }
                    else {
                        menu.replaceExistingItem(DISPLAY_SLOT, EMPTY_ITEM);
                        setEmptyDisplayName();
                        this.amount = 0;
                    }
                }
                else {
                    load(display, copy);
                }
            }
        }

        menu.addMenuClickHandler(STATUS_SLOT, (p, slot, item, action) -> {
            this.voidExcess = !this.voidExcess;
            BlockStorage.addBlockInfo(this.menu.getLocation(), VOID_EXCESS, this.voidExcess ? "true" : null);
            updateStatus();
            return false;
        });

        menu.addMenuClickHandler(INTERACT_SLOT, (p, slot, item, action) -> {
            if (this.amount == 1) {
                if (action.isShiftClicked() && !action.isRightClicked()) {
                    depositAll(p);
                }
                else {
                    withdrawLast(p);
                }
            }
            else if (!isEmpty()) {
                if (action.isRightClicked()) {
                    if (action.isShiftClicked()) {
                        withdraw(p, this.amount - 1);
                    }
                    else {
                        withdraw(p, Math.min(this.material.getMaxStackSize(), this.amount - 1));
                    }
                }
                else {
                    if (action.isShiftClicked()) {
                        depositAll(p);
                    }
                    else {
                        withdraw(p, 1);
                    }
                }
            }
            return false;
        });

        updateStatus();
    }

    private void setDisplayName(String name) {
        this.displayName = name;

        int len = name.length();
        if (len == 0) {
            this.signDisplay[0] = "";
            this.signDisplay[1] = "";
            return;
        }

        String color;
        if (len >= 2 && name.charAt(0) == ChatColor.COLOR_CHAR) {
            char second = name.charAt(1);
            if (len >= 14 && second == 'x') {
                color = name.substring(0, 14);
            }
            else {
                color = new String(new char[] {
                        ChatColor.COLOR_CHAR, second
                });
            }
        }
        else {
            color = null;
        }

        if (name.length() <= 15) {
            this.signDisplay[0] = color != null ? name : ChatColor.WHITE + name;
            this.signDisplay[1] = "";
            return;
        }

        String[] words = SPACE.split(name);
        int i = 1;
        StringBuilder firstLine = new StringBuilder();
        if (color == null) {
            firstLine.append(ChatColor.WHITE);
        }
        firstLine.append(words[0]);
        while (i < words.length && words[i].length() + firstLine.length() < 15) {
            firstLine.append(' ').append(words[i++]);
        }
        this.signDisplay[0] = firstLine.toString();

        if (i < words.length) {
            StringBuilder secondLine = new StringBuilder();
            String first = words[i++];
            if (first.length() <= 1 || first.charAt(0) != ChatColor.COLOR_CHAR) {
                if (color == null) {
                    secondLine.append(ChatColor.WHITE);
                }
                else {
                    secondLine.append(color);
                }
            }
            secondLine.append(first);
            while (i < words.length) {
                secondLine.append(' ').append(words[i++]);
            }
            this.signDisplay[1] = secondLine.toString();
        }
        else {
            this.signDisplay[1] = "";
        }
    }

    private void setEmptyDisplayName() {
        this.displayName = EMPTY_DISPLAY_NAME;
        this.signDisplay[0] = EMPTY_DISPLAY_NAME;
        this.signDisplay[1] = "";
    }

    void destroy(BlockBreakEvent e, List<ItemStack> drops) {

        ItemStack output = this.menu.getItemInSlot(OUTPUT_SLOT);
        if (output != null && matches(output)) {
            int add = Math.min(this.storageUnit.max - this.amount, output.getAmount());
            if (add != 0) {
                this.amount += add;
                this.menu.consumeItem(OUTPUT_SLOT, add);
            }
        }

        ItemStack drop = this.storageUnit.getItem().clone();
        drop.setItemMeta(StorageUnit.saveToStack(drop.getItemMeta(), this.menu.getItemInSlot(DISPLAY_SLOT), this.amount));
        Messages.send(e.getPlayer(), ChatColor.GREEN, "storage.transferred-to-drop", "Stored items transferred to dropped item");
        drops.add(drop);
    }

    void reloadData() {
        Config config = BlockStorage.getLocationInfo(this.menu.getLocation());
        String amt = config.getString(STORED_AMOUNT);
        this.amount = amt == null ? 0 : Integer.parseInt(amt);
        this.voidExcess = "true".equals(config.getString(VOID_EXCESS));
    }

    void load(ItemStack stored, ItemMeta copy) {
        this.menu.replaceExistingItem(DISPLAY_SLOT, stored);

        CompatUtils.removePdc(copy, DISPLAY_KEY);

        if (copy.equals(Bukkit.getItemFactory().getItemMeta(stored.getType()))) {
            this.meta = null;
        }
        else {
            this.meta = copy;
        }
        setDisplayName(ItemUtils.getItemName(stored));
        this.material = stored.getType();
    }

    /**
     * @implNote The slot is written back after the count takes from it: on 1.8 to 1.10 a live stack set to
     *           amount 0 stays in the slot, so every deposit into a unit already holding the item was counted and
     *           kept (see core's {@code InventoryCompat#consumeSlot}).
     */
    void input() {
        ItemStack input = this.menu.getItemInSlot(INPUT_SLOT);
        if (input == null) {
            return;
        }
        if (isEmpty()) {
            this.amount = input.getAmount();
            setStored(input);
            this.menu.replaceExistingItem(INPUT_SLOT, null, false);
        }
        else if (matches(input)) {
            if (this.voidExcess) {
                if (this.amount < this.storageUnit.max) {
                    this.amount = Math.min(this.amount + input.getAmount(), this.storageUnit.max);
                }
                input.setAmount(0);
            }
            else if (this.amount < this.storageUnit.max) {
                if (input.getAmount() + this.amount >= this.storageUnit.max) {
                    input.setAmount(input.getAmount() - (this.storageUnit.max - this.amount));
                    this.amount = this.storageUnit.max;
                }
                else {
                    this.amount += input.getAmount();
                    input.setAmount(0);
                }
            }
            if (input.getAmount() <= 0) {
                this.menu.replaceExistingItem(INPUT_SLOT, null, false);
            }
        }
    }

    private void output() {
        if (this.amount == 0) {
            return;
        }
        ItemStack outputSlot = this.menu.getItemInSlot(OUTPUT_SLOT);
        if (outputSlot == null) {
            if (this.amount == 1) {
                this.menu.replaceExistingItem(OUTPUT_SLOT, createItem(1), false);
                setEmpty();
            }
            else {
                int amt = Math.min(this.material.getMaxStackSize(), this.amount - 1);
                this.menu.replaceExistingItem(OUTPUT_SLOT, createItem(amt), false);
                this.amount -= amt;
            }
        }
        else if (this.amount > 1) {
            int amt = Math.min(this.material.getMaxStackSize() - outputSlot.getAmount(), this.amount - 1);
            if (amt != 0 && matches(outputSlot)) {
                outputSlot.setAmount(outputSlot.getAmount() + amt);
                this.amount -= amt;
            }
        }
    }

    void tick(Block block) {
        input();
        output();

        BlockStorage.addBlockInfo(this.menu.getLocation(), STORED_AMOUNT, String.valueOf(this.amount));

        if (this.menu.hasViewer()) {
            updateStatus();
        }

        if (InfinityExpansion.slimefunTickCount() % 20 == 0) {
            Block check = block.getRelative(0, 1, 0);
            if (check.getType().name().endsWith("_SIGN") && !check.getType().name().endsWith("_WALL_SIGN")
                    || checkWallSign(check = block.getRelative(1, 0, 0), block)
                    || checkWallSign(check = block.getRelative(-1, 0, 0), block)
                    || checkWallSign(check = block.getRelative(0, 0, 1), block)
                    || checkWallSign(check = block.getRelative(0, 0, -1), block)
            ) {
                Sign sign = (Sign) check.getState();
                sign.setLine(0, this.signDisplay[0]);
                sign.setLine(1, this.signDisplay[1]);
                sign.setLine(2, ChatColor.GRAY + "------------");
                sign.setLine(3, ChatColor.YELLOW.toString() + this.amount);
                sign.update();
            }
        }
    }

    private void updateStatus() {
        this.menu.replaceExistingItem(STATUS_SLOT, CustomItemStack.create(MaterialCompat.safe(XMaterial.CYAN_STAINED_GLASS_PANE), meta -> {
            meta.setDisplayName(ChatColor.AQUA + "Status");
            List<String> lore = new ArrayList<>();
            if (this.amount == 0) {
                lore.add(ChatColors.color("&6Stored: &e0 / " + MachineLore.format(this.storageUnit.max) + " &7(0%)"));
            }
            else {
                lore.add(ChatColors.color("&6Stored: &e" + MachineLore.format(this.amount)
                        + " / " + MachineLore.format(this.storageUnit.max)
                        + " &7(" + MachineLore.format((double) this.amount * 100.D / this.storageUnit.max) + "%)"
                ));
            }
            lore.add(this.voidExcess ? VOID_EXCESS_TRUE : VOID_EXCESS_FALSE);
            lore.add(ChatColor.GRAY + "(Click to toggle)");
            meta.setLore(lore);
        }), false);
    }

    private static boolean checkWallSign(Block sign, Block block) {
        if (!sign.getType().name().endsWith("_WALL_SIGN")) {
            return false;
        }
        // WallSign / BlockData are 1.13+; resolve the directional facing reflectively for legacy safety.
        BlockFace facing = CompatUtils.getDirectionalFacing(sign);
        return facing != null && sign.getRelative(facing.getOppositeFace()).equals(block);
    }

    private void setStored(ItemStack input) {
        this.meta = input.hasItemMeta() ? input.getItemMeta() : null;
        setDisplayName(ItemUtils.getItemName(input));
        this.material = input.getType();

        ItemMeta meta = input.getItemMeta();
        CompatUtils.setPdcByte(meta, DISPLAY_KEY, (byte) 1);
        input.setItemMeta(meta);
        input.setAmount(1);

        this.menu.replaceExistingItem(DISPLAY_SLOT, input);
    }

    private void setEmpty() {
        setEmptyDisplayName();
        this.meta = null;
        this.material = null;
        this.menu.replaceExistingItem(DISPLAY_SLOT, EMPTY_ITEM);
        this.amount = 0;
    }

    boolean matches(ItemStack item) {
        return item.getType() == this.material
                && item.hasItemMeta() == (this.meta != null)
                && (this.meta == null || this.meta.equals(item.getItemMeta()));
    }

    private ItemStack createItem(int amount) {
        ItemStack item = new ItemStack(this.material, amount);
        if (this.meta != null) {
            item.setItemMeta(this.meta);
        }
        return item;
    }

    boolean isEmpty() {
        return this.amount == 0;
    }

    /** What the unit holds as its count; the stack in the output slot is not part of it until the block breaks. */
    @Nonnull
    Map<ItemStack, Long> virtuallyStored() {
        return isEmpty() || this.material == null ? Collections.emptyMap() : Collections.singletonMap(createItem(1), (long) this.amount);
    }

    private void withdraw(Player p, int withdraw) {
        if (this.material.getMaxStackSize() == 64) {
            ItemStack remaining = p.getInventory().addItem(createItem(withdraw)).get(0);
            if (remaining != null) {
                if (remaining.getAmount() != withdraw) {
                    this.amount += remaining.getAmount() - withdraw;
                }
            }
            else {
                this.amount -= withdraw;
            }
            return;
        }

        Inventory inv = p.getInventory();
        int toWithdraw = withdraw;
        do {
            int amt = Math.min(this.material.getMaxStackSize(), toWithdraw);
            ItemStack remaining = inv.addItem(createItem(amt)).get(0);
            if (remaining != null) {
                toWithdraw -= amt - remaining.getAmount();
                break;
            }
            else {
                toWithdraw -= amt;
            }
        }
        while (toWithdraw > 0);
        if (toWithdraw != withdraw) {
            this.amount += toWithdraw - withdraw;
        }
    }

    private void withdrawLast(Player p) {
        if (p.getInventory().addItem(createItem(1)).get(0) == null) {
            setEmpty();
        }
    }

    /**
     * @implNote Deposits from copies and writes each changed slot back with {@code setItem}: on 1.8 to 1.10 a live
     *           inventory stack set to amount 0 stays in the inventory, which left every deposited item with the
     *           player as well (see core's {@code InventoryCompat#consumeSlot}).
     */
    private void depositAll(Player p) {
        Inventory inventory = p.getInventory();
        ItemStack[] contents = InventoryCompat.getStorageContents(inventory);
        ItemStack[] copies = new ItemStack[contents.length];
        for (int slot = 0; slot < contents.length; slot++) {
            copies[slot] = contents[slot] == null ? null : contents[slot].clone();
        }
        depositAll(copies);
        for (int slot = 0; slot < contents.length; slot++) {
            if (contents[slot] != null && copies[slot].getAmount() != contents[slot].getAmount()) {
                inventory.setItem(slot, copies[slot].getAmount() <= 0 ? null : copies[slot]);
            }
        }
    }

    public void depositAll(ItemStack[] itemStacks) {
        depositAll(itemStacks, false);
    }

    public void depositAll(ItemStack[] itemStacks, boolean observeVoiding) {
        if (this.amount < this.storageUnit.max) {
            for (ItemStack item : itemStacks) {
                if (item != null && matches(item)) {
                    if (item.getAmount() + this.amount >= this.storageUnit.max) {
                        item.setAmount(item.getAmount() - (this.storageUnit.max - this.amount));
                        this.amount = this.storageUnit.max;
                    }
                    else {
                        this.amount += item.getAmount();
                        item.setAmount(0);
                    }
                }
            }
        }
        if (observeVoiding && this.voidExcess) {
            for (ItemStack item : itemStacks) {
                if (item != null && matches(item)) {
                    item.setAmount(0);
                }
            }
        }
    }

}

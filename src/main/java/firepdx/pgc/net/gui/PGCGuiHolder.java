package firepdx.pgc.net.gui;

import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;

public final class PGCGuiHolder implements InventoryHolder {
    private final Type type;
    private Inventory inventory;

    public PGCGuiHolder(Type type) {
        this.type = type;
    }

    @Override
    public Inventory getInventory() {
        return inventory;
    }

    public void setInventory(Inventory inventory) {
        this.inventory = inventory;
    }

    public Type type() {
        return type;
    }

    public enum Type {
        MAIN,
        RANKS,
        VISIBILITY
    }
}

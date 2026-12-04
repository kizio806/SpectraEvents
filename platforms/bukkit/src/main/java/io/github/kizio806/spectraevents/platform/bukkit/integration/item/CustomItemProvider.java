package io.github.kizio806.spectraevents.platform.bukkit.integration.item;

import java.util.List;
import org.bukkit.inventory.ItemStack;

/** Abstraction for resolving custom item stacks from external plugins. */
public interface CustomItemProvider {
  /**
   * Resolves a custom item stack.
   *
   * @param id the custom item ID (e.g. nexo:my_item)
   * @param amount the amount
   * @return the ItemStack, or null if not found/unsupported
   */
  ItemStack resolveItem(String id, int amount);

  /**
   * Returns true if this provider is active and available.
   *
   * @return true if this provider is active and available
   */
  boolean isAvailable();

  /**
   * Creates a composite provider that delegates to the first available provider returning a hit.
   */
  static CustomItemProvider composite(List<CustomItemProvider> providers) {
    List<CustomItemProvider> copy = List.copyOf(providers);
    return new CustomItemProvider() {
      @Override
      public ItemStack resolveItem(String id, int amount) {
        for (CustomItemProvider provider : copy) {
          if (provider.isAvailable()) {
            ItemStack item = provider.resolveItem(id, amount);
            if (item != null) {
              return item;
            }
          }
        }
        return null;
      }

      @Override
      public boolean isAvailable() {
        return copy.stream().anyMatch(CustomItemProvider::isAvailable);
      }
    };
  }
}

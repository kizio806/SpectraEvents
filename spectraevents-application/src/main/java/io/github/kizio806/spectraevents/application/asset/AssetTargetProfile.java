package io.github.kizio806.spectraevents.application.asset;

/**
 * Defines the strict resource pack target profile for Minecraft 1.21.x:
 *
 * <ul>
 *   <li>Minecraft 1.21 / 1.21.1 -> pack_format: 34
 *   <li>Minecraft 1.21.2 / 1.21.3 -> pack_format: 42
 *   <li>Minecraft 1.21.4 -> pack_format: 46
 *   <li>Minecraft 1.21.5 -> pack_format: 55
 *   <li>Minecraft 1.21.6 -> pack_format: 63
 *   <li>Minecraft 1.21.7 / 1.21.8 -> pack_format: 64
 *   <li>Minecraft 1.21.9 / 1.21.10 -> min_format: [69, 0], max_format: [69, 0]
 *   <li>Minecraft 1.21.11 -> min_format: [75, 0], max_format: [75, 0]
 * </ul>
 */
public enum AssetTargetProfile {
  PROFILE_1_21(34, 0),
  PROFILE_1_21_2(42, 0),
  PROFILE_1_21_4(46, 0),
  PROFILE_1_21_5(55, 0),
  PROFILE_1_21_6(63, 0),
  PROFILE_1_21_7(64, 0),
  PROFILE_1_21_9(69, 0),
  PROFILE_1_21_11(75, 0);

  private final int majorFormat;
  private final int minorFormat;

  AssetTargetProfile(int majorFormat, int minorFormat) {
    this.majorFormat = majorFormat;
    this.minorFormat = minorFormat;
  }

  public int getMajorFormat() {
    return majorFormat;
  }

  public int getMinorFormat() {
    return minorFormat;
  }

  /** Returns the Modrinth/Minecraft release line represented by this pack format. */
  public String minecraftReleaseLine() {
    return name().replace("PROFILE_", "").replace('_', '.');
  }

  /** Returns the deterministic Modrinth version number for this target profile. */
  public String resourcePackVersion(String pluginVersion) {
    if (pluginVersion == null || pluginVersion.isBlank()) {
      throw new IllegalArgumentException("Plugin version must not be blank");
    }
    return pluginVersion.trim() + "+" + minecraftReleaseLine();
  }

  /** Resolves the exact resource-pack format supported by a declared Minecraft release line. */
  public static AssetTargetProfile forMinecraftVersion(String minecraftVersion) {
    if (minecraftVersion == null || minecraftVersion.isBlank()) {
      throw new IllegalArgumentException("Minecraft version must not be blank");
    }
    return switch (minecraftVersion) {
      case "1.21", "1.21.1" -> PROFILE_1_21;
      case "1.21.2", "1.21.3" -> PROFILE_1_21_2;
      case "1.21.4" -> PROFILE_1_21_4;
      case "1.21.5" -> PROFILE_1_21_5;
      case "1.21.6" -> PROFILE_1_21_6;
      case "1.21.7", "1.21.8" -> PROFILE_1_21_7;
      case "1.21.9", "1.21.10" -> PROFILE_1_21_9;
      case "1.21.11" -> PROFILE_1_21_11;
      default ->
          throw new IllegalArgumentException(
              "Unsupported Minecraft version for resource-pack output: " + minecraftVersion);
    };
  }
}

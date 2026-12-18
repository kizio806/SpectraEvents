package io.github.kizio806.spectraevents.application.asset;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

class AssetTargetProfileTest {
  @Test
  void resolvesEachSupportedReleaseLine() {
    Assertions.assertEquals(
        AssetTargetProfile.PROFILE_1_21, AssetTargetProfile.forMinecraftVersion("1.21"));
    Assertions.assertEquals(
        AssetTargetProfile.PROFILE_1_21, AssetTargetProfile.forMinecraftVersion("1.21.1"));
    Assertions.assertEquals(
        AssetTargetProfile.PROFILE_1_21_4, AssetTargetProfile.forMinecraftVersion("1.21.4"));
    Assertions.assertEquals(
        AssetTargetProfile.PROFILE_1_21_7, AssetTargetProfile.forMinecraftVersion("1.21.8"));
    Assertions.assertEquals(
        AssetTargetProfile.PROFILE_1_21_9, AssetTargetProfile.forMinecraftVersion("1.21.10"));
    Assertions.assertEquals(
        AssetTargetProfile.PROFILE_1_21_11, AssetTargetProfile.forMinecraftVersion("1.21.11"));
  }

  @Test
  void rejectsUnknownOrMissingVersions() {
    Assertions.assertThrows(
        IllegalArgumentException.class, () -> AssetTargetProfile.forMinecraftVersion("26.1"));
    Assertions.assertThrows(
        IllegalArgumentException.class, () -> AssetTargetProfile.forMinecraftVersion(" "));
  }

  @Test
  void exposesStableModrinthReleaseLineAndVersion() {
    Assertions.assertEquals("1.21", AssetTargetProfile.PROFILE_1_21.minecraftReleaseLine());
    Assertions.assertEquals(
        "1.2.3+1.21.11", AssetTargetProfile.PROFILE_1_21_11.resourcePackVersion("1.2.3"));
  }
}

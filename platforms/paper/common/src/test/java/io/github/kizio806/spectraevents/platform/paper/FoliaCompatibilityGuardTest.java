package io.github.kizio806.spectraevents.platform.paper;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class FoliaCompatibilityGuardTest {
  @Test
  void acceptsTheVerifiedFoliaMinecraftBand() {
    assertTrue(FoliaCompatibilityGuard.isSupportedFoliaMinecraftVersion("1.21"));
    assertTrue(FoliaCompatibilityGuard.isSupportedFoliaMinecraftVersion("1.21.4"));
    assertTrue(FoliaCompatibilityGuard.isSupportedFoliaMinecraftVersion("1.21.8"));
    assertTrue(FoliaCompatibilityGuard.isSupportedFoliaMinecraftVersion("1.21.11"));
  }

  @Test
  void rejectsTheUnavailableAndFutureFoliaMinecraftBands() {
    assertFalse(FoliaCompatibilityGuard.isSupportedFoliaMinecraftVersion("1.20.6"));
    assertFalse(FoliaCompatibilityGuard.isSupportedFoliaMinecraftVersion("26.1"));
  }

  @Test
  void testShouldRefuse() {
    io.papermc.paper.ServerBuildInfo foliaSupported =
        (io.papermc.paper.ServerBuildInfo)
            java.lang.reflect.Proxy.newProxyInstance(
                io.papermc.paper.ServerBuildInfo.class.getClassLoader(),
                new Class<?>[] {io.papermc.paper.ServerBuildInfo.class},
                (proxy, method, args) -> {
                  if ("isBrandCompatible".equals(method.getName())) return true;
                  if ("minecraftVersionId".equals(method.getName())) return "1.21.11";
                  return null;
                });
    assertFalse(FoliaCompatibilityGuard.shouldRefuse(foliaSupported));

    io.papermc.paper.ServerBuildInfo foliaUnsupported =
        (io.papermc.paper.ServerBuildInfo)
            java.lang.reflect.Proxy.newProxyInstance(
                io.papermc.paper.ServerBuildInfo.class.getClassLoader(),
                new Class<?>[] {io.papermc.paper.ServerBuildInfo.class},
                (proxy, method, args) -> {
                  if ("isBrandCompatible".equals(method.getName())) return true;
                  if ("minecraftVersionId".equals(method.getName())) return "26.5";
                  return null;
                });
    assertTrue(FoliaCompatibilityGuard.shouldRefuse(foliaUnsupported));

    io.papermc.paper.ServerBuildInfo nonFolia =
        (io.papermc.paper.ServerBuildInfo)
            java.lang.reflect.Proxy.newProxyInstance(
                io.papermc.paper.ServerBuildInfo.class.getClassLoader(),
                new Class<?>[] {io.papermc.paper.ServerBuildInfo.class},
                (proxy, method, args) -> {
                  if ("isBrandCompatible".equals(method.getName())) return false;
                  return null;
                });
    assertFalse(FoliaCompatibilityGuard.shouldRefuse(nonFolia));
  }
}

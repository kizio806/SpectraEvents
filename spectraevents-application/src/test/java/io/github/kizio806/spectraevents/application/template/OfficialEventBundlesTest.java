package io.github.kizio806.spectraevents.application.template;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class OfficialEventBundlesTest {

  @Test
  void testIdsAndResourcePath() {
    assertFalse(OfficialEventBundles.ids().isEmpty());
    assertTrue(OfficialEventBundles.ids().contains("metin"));

    assertEquals("templates/metin.spectra.zip", OfficialEventBundles.resourcePath("metin"));
    assertEquals("templates/meteor.spectra.zip", OfficialEventBundles.resourcePath("meteor"));

    assertThrows(
        IllegalArgumentException.class, () -> OfficialEventBundles.resourcePath("unknown"));
  }

  @Test
  void allFiveOfficialBundlesArePackagedAndInstallCleanly(
      @org.junit.jupiter.api.io.TempDir java.nio.file.Path tempDir) throws java.io.IOException {
    SpectraBundleInstaller installer = new SpectraBundleInstaller(tempDir, "1.0.0+mc26.x");
    for (String id : OfficialEventBundles.ids()) {
      String resourcePath = OfficialEventBundles.resourcePath(id);
      java.nio.file.Path archive = tempDir.resolve(id + ".spectra.zip");
      try (var in = OfficialEventBundles.class.getClassLoader().getResourceAsStream(resourcePath)) {
        org.junit.jupiter.api.Assertions.assertNotNull(in, "Missing resource: " + resourcePath);
        java.nio.file.Files.copy(in, archive);
      }
      var result = installer.install(archive);
      assertEquals(id, result.id());
    }
  }
}

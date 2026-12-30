// Copyright 2026 Petri Koistinen
// SPDX-License-Identifier: Apache-2.0

package fi.refineid.signer.sign;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class TimestampSettingsTest {
  // RFC 9110 sections 4.2.1 and 4.2.2.
  private static final int HTTP_PORT = 80;
  private static final int HTTPS_PORT = 443;
  private static final int CUSTOM_PORT = 8443;

  @Test
  void resolvesAuthorityPorts() {
    assertEquals(HTTP_PORT, new TimestampSettings("http://tsa.example", "", "").port());
    assertEquals(HTTPS_PORT, new TimestampSettings("HTTPS://tsa.example", "", "").port());
    assertEquals(CUSTOM_PORT, new TimestampSettings("https://tsa.example:8443", "", "").port());
  }

  @Test
  void invalidEndpointsCannotSelectACredentialPort() {
    for (String uri : new String[] {"ftp://tsa.example", "https:///no-host", "//tsa.example",
        "http://@tsa.example", "https://@tsa.example", "https://bad host",
        "http://tsa.example:0", "https://tsa.example:65536"}) {
      TimestampSettings settings = new TimestampSettings(uri, "", "");
      assertFalse(settings.isAddressUsable());
      var error = assertThrows(IllegalArgumentException.class, settings::port);
      assertNull(error.getCause());
      assertEquals("Invalid timestamp authority", error.getMessage());
    }
  }
}

package dev.jaonoctus.easykeychain.ui;


import java.io.ByteArrayInputStream;
import java.io.File;
import java.nio.charset.StandardCharsets;
import java.security.KeyStore;
import java.security.cert.Certificate;
import java.security.cert.CertificateFactory;

import android.content.Context;

import dev.jaonoctus.easykeychain.KeychainTestRunner;
import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RuntimeEnvironment;


@RunWith(KeychainTestRunner.class)
public class SmartPGPAuthoritiesKeystoreTest {
    private static final String CERTIFICATE =
            "-----BEGIN CERTIFICATE-----\n" +
            "MIIBaDCCAQ6gAwIBAgIUYoPp/5JdggutqRTCLnfL3XJqODkwCgYIKoZIzj0EAwIw\n" +
            "GTEXMBUGA1UEAwwOVGVzdCBBdXRob3JpdHkwIBcNMjYxMjI2MjIzNjQ3WhgPMjEy\n" +
            "NjEyMDIyMjM2NDdaMBkxFzAVBgNVBAMMDlRlc3QgQXV0aG9yaXR5MFkwEwYHKoZI\n" +
            "zj0CAQYIKoZIzj0DAQcDQgAEEQlRLkYityc1KDY89e/0U6vbXy8HwRoWN0Q/juD2\n" +
            "qy6zMKhUaROugK3bs8F6wLWxPMxnogRJayOc+nBQ6Uxu56MyMDAwHQYDVR0OBBYE\n" +
            "FKYWj3M+U60zJrVADYSItGSJ5yRIMA8GA1UdEwEB/wQFMAMBAf8wCgYIKoZIzj0E\n" +
            "AwIDSAAwRQIgAplMuayMcdvwCh/nsut/zuLEbMnunTN218tmroPTbOICIQDuGJrq\n" +
            "JVAiwMjg5JePsxzoiqa3/nOKrzBzyvN1Cm6O0Q==\n" +
            "-----END CERTIFICATE-----\n";

    private Context context;
    private Certificate certificate;

    @Before
    public void setUp() throws Exception {
        context = RuntimeEnvironment.getApplication();
        certificate = CertificateFactory.getInstance("X.509").generateCertificate(
                new ByteArrayInputStream(CERTIFICATE.getBytes(StandardCharsets.US_ASCII)));
    }

    @Test
    public void writeKeystore__replacesTheOldOne() throws Exception {
        saveAuthority("first");

        KeyStore ks = SettingsSmartPGPAuthoritiesActivity.readKeystore(context);
        ks.deleteEntry("first");
        ks.setCertificateEntry("second", certificate);
        Assert.assertTrue(SettingsSmartPGPAuthoritiesActivity.writeKeystore(context, ks));

        KeyStore saved = SettingsSmartPGPAuthoritiesActivity.readKeystore(context);
        Assert.assertEquals(1, saved.size());
        Assert.assertEquals(certificate, saved.getCertificate("second"));
        assertNoTemporaryFile();
    }

    @Test
    public void writeKeystore__failureKeepsTheOldOne() throws Exception {
        saveAuthority("first");

        // storing a keystore that was never loaded throws
        KeyStore broken = KeyStore.getInstance(KeyStore.getDefaultType());
        Assert.assertFalse(SettingsSmartPGPAuthoritiesActivity.writeKeystore(context, broken));

        KeyStore saved = SettingsSmartPGPAuthoritiesActivity.readKeystore(context);
        Assert.assertEquals(1, saved.size());
        Assert.assertEquals(certificate, saved.getCertificate("first"));
        assertNoTemporaryFile();
    }

    private void saveAuthority(String alias) throws Exception {
        KeyStore ks = SettingsSmartPGPAuthoritiesActivity.readKeystore(context);
        ks.setCertificateEntry(alias, certificate);
        Assert.assertTrue(SettingsSmartPGPAuthoritiesActivity.writeKeystore(context, ks));
    }

    private void assertNoTemporaryFile() {
        for (File file : context.getFilesDir().listFiles()) {
            Assert.assertFalse(file.getName(), file.getName().endsWith(".tmp"));
        }
    }
}

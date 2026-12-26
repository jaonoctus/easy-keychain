package dev.jaonoctus.easykeychain.ui;


import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.nio.charset.StandardCharsets;
import java.security.KeyStore;
import java.security.cert.Certificate;
import java.security.cert.CertificateFactory;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import android.app.Activity;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.net.Uri;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;
import androidx.recyclerview.widget.RecyclerView;

import com.nispok.snackbar.SnackbarManager;
import dev.jaonoctus.easykeychain.KeychainTestRunner;
import dev.jaonoctus.easykeychain.R;
import dev.jaonoctus.easykeychain.support.OpenFiles;
import dev.jaonoctus.easykeychain.ui.dialog.AddEditSmartPGPAuthorityDialogFragment;
import org.junit.After;
import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.shadows.ShadowLooper;
import org.robolectric.util.ReflectionHelpers;

import static org.robolectric.Shadows.shadowOf;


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

    private static final String KEYSTORE_FILE = "smartpgp_authorities.keystore";
    private static final Uri CERTIFICATE_URI = Uri.parse("content://dev.jaonoctus.test/certificate");

    private Context context;
    private Certificate certificate;
    private ActivityController<SettingsSmartPGPAuthoritiesActivity> controller;

    @Before
    public void setUp() throws Exception {
        context = RuntimeEnvironment.getApplication();
        certificate = CertificateFactory.getInstance("X.509").generateCertificate(
                new ByteArrayInputStream(CERTIFICATE.getBytes(StandardCharsets.US_ASCII)));
        // a snackbar of the previous test would have to be dismissed first
        ReflectionHelpers.setStaticField(SnackbarManager.class, "snackbarReference", null);
    }

    @After
    public void tearDown() {
        if (controller != null) {
            controller.pause().stop().destroy();
        }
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

    @Test
    public void readKeystore__corruptFileIsClosed() throws Exception {
        try (FileOutputStream out = new FileOutputStream(new File(context.getFilesDir(), KEYSTORE_FILE))) {
            out.write("not a keystore".getBytes(StandardCharsets.US_ASCII));
        }

        OpenFiles.assertNoneLeftOpenBy(() ->
                Assert.assertNull(SettingsSmartPGPAuthoritiesActivity.readKeystore(context)));
    }

    @Test
    public void writeKeystore__failureClosesTheFile() throws Exception {
        KeyStore broken = KeyStore.getInstance(KeyStore.getDefaultType());

        OpenFiles.assertNoneLeftOpenBy(() ->
                Assert.assertFalse(SettingsSmartPGPAuthoritiesActivity.writeKeystore(context, broken)));
    }

    @Test
    public void add__isSavedAndListed() throws Exception {
        openScreen();

        addAuthority("first", CERTIFICATE);

        assertListed("first");
        assertSaved("first");
        assertShown("Authority first added");
    }

    @Test
    public void add__failedSaveIsReportedAndNotListed() throws Exception {
        saveAuthority("first");
        openScreen();
        makeSavingFail();

        addAuthority("second", CERTIFICATE);

        assertListed("first");
        assertSaved("first");
        assertShown("Failed to save authorities");
    }

    @Test
    public void edit__replacesTheOldAlias() throws Exception {
        saveAuthority("first");
        openScreen();

        editFirstAuthority("renamed", null);

        assertListed("renamed");
        assertSaved("renamed");
        assertShown("Authority first modified");
    }

    @Test
    public void edit__failedSaveIsReportedAndKeepsTheOldAlias() throws Exception {
        saveAuthority("first");
        openScreen();
        makeSavingFail();

        editFirstAuthority("renamed", null);

        assertListed("first");
        assertSaved("first");
        assertShown("Failed to save authorities");
    }

    @Test
    public void edit__invalidCertificateKeepsTheOldAlias() throws Exception {
        saveAuthority("first");
        openScreen();

        editFirstAuthority("renamed", "not a certificate");

        assertListed("first");
        assertSaved("first");
    }

    @Test
    public void delete__isSavedAndRemovedFromTheList() throws Exception {
        saveAuthority("first");
        openScreen();

        deleteFirstAuthority();

        assertListed();
        assertSaved();
    }

    @Test
    public void delete__failedSaveIsReportedAndStaysListed() throws Exception {
        saveAuthority("first");
        openScreen();
        makeSavingFail();

        deleteFirstAuthority();

        assertListed("first");
        assertSaved("first");
        assertShown("Failed to save authorities");
    }

    private void openScreen() {
        controller = Robolectric.buildActivity(SettingsSmartPGPAuthoritiesActivity.class).setup();
        ShadowLooper.idleMainLooper();
    }

    private void addAuthority(String alias, String certificateData) {
        shadowOf(controller.get()).clickMenuItem(R.id.menu_add_smartpgp_authority);
        submitDialog(alias, certificateData);
    }

    private void editFirstAuthority(String alias, String certificateData) {
        getFragment().onItemClick(null, 0);
        submitDialog(alias, certificateData);
    }

    private void deleteFirstAuthority() {
        getFragment().onItemClick(null, 0);
        click(getDialog(), DialogInterface.BUTTON_NEUTRAL);
    }

    private void submitDialog(String alias, String certificateData) {
        AddEditSmartPGPAuthorityDialogFragment dialog = getDialog();
        dialog.getDialog().<EditText>findViewById(R.id.smartpgp_authority_alias_edit_text).setText(alias);
        if (certificateData != null) {
            shadowOf(context.getContentResolver()).registerInputStream(CERTIFICATE_URI,
                    new ByteArrayInputStream(certificateData.getBytes(StandardCharsets.US_ASCII)));
            dialog.onActivityResult(EncryptFilesFragment.REQUEST_CODE_INPUT, Activity.RESULT_OK,
                    new Intent().setData(CERTIFICATE_URI));
        }
        click(dialog, DialogInterface.BUTTON_POSITIVE);
    }

    private static void click(AddEditSmartPGPAuthorityDialogFragment dialog, int button) {
        ((AlertDialog) dialog.getDialog()).getButton(button).performClick();
        ShadowLooper.idleMainLooper();
    }

    private SettingsSmartPGPAuthorityFragment getFragment() {
        return (SettingsSmartPGPAuthorityFragment) controller.get().getSupportFragmentManager()
                .findFragmentById(R.id.smartpgp_authorities_settings_fragment_container);
    }

    private AddEditSmartPGPAuthorityDialogFragment getDialog() {
        ShadowLooper.idleMainLooper();
        return (AddEditSmartPGPAuthorityDialogFragment) controller.get().getSupportFragmentManager()
                .findFragmentByTag("addSmartPGPAuthorityDialog");
    }

    /** Puts a directory that cannot be deleted where the temporary file would go. */
    private void makeSavingFail() {
        Assert.assertTrue(new File(context.getFilesDir(), KEYSTORE_FILE + ".tmp/blocker").mkdirs());
    }

    private void assertListed(String... aliases) {
        RecyclerView list = controller.get().findViewById(R.id.smartpgp_authority_recycler_view);
        SettingsSmartPGPAuthorityFragment.AuthorityListAdapter adapter =
                (SettingsSmartPGPAuthorityFragment.AuthorityListAdapter) list.getAdapter();
        List<String> listed = new ArrayList<>();
        for (int i = 0; i < adapter.getItemCount(); i++) {
            SettingsSmartPGPAuthorityFragment.AuthorityListAdapter.ViewHolder holder =
                    adapter.onCreateViewHolder(list, 0);
            adapter.onBindViewHolder(holder, i);
            listed.add(holder.authorityName.getText().toString());
        }
        Assert.assertEquals(Arrays.asList(aliases), listed);
    }

    private void assertSaved(String... aliases) throws Exception {
        KeyStore saved = SettingsSmartPGPAuthoritiesActivity.readKeystore(context);
        Assert.assertEquals(Arrays.asList(aliases), Collections.list(saved.aliases()));
    }

    private void assertShown(String text) {
        Assert.assertTrue("not shown: " + text, hasText(controller.get().getWindow().getDecorView(), text));
    }

    private static boolean hasText(View view, String text) {
        if (view instanceof TextView && text.contentEquals(((TextView) view).getText())) {
            return true;
        }
        if (view instanceof ViewGroup) {
            for (int i = 0; i < ((ViewGroup) view).getChildCount(); i++) {
                if (hasText(((ViewGroup) view).getChildAt(i), text)) {
                    return true;
                }
            }
        }
        return false;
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

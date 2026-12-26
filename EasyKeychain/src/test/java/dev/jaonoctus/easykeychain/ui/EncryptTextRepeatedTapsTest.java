package dev.jaonoctus.easykeychain.ui;


import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import android.app.Application;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.os.AsyncTask;
import android.widget.EditText;

import dev.jaonoctus.easykeychain.KeychainTestRunner;
import dev.jaonoctus.easykeychain.R;
import org.junit.After;
import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.shadows.ShadowLooper;

import static org.robolectric.Shadows.shadowOf;


/** Encrypts text with a password on the real screen, tapping its buttons faster than it can keep up. */
@RunWith(KeychainTestRunner.class)
public class EncryptTextRepeatedTapsTest {
    private final Application application = RuntimeEnvironment.getApplication();
    private ActivityController<EncryptTextActivity> controller;

    @Before
    public void setUp() {
        Intent intent = new Intent(application, EncryptTextActivity.class)
                .putExtra(EncryptTextActivity.EXTRA_TEXT, "some text");
        controller = Robolectric.buildActivity(EncryptTextActivity.class, intent).setup();
        ShadowLooper.idleMainLooper();
        tap(R.id.check_use_symmetric);
        ShadowLooper.idleMainLooper();
        controller.get().<EditText>findViewById(R.id.passphrase).setText("password");
        controller.get().<EditText>findViewById(R.id.passphraseAgain).setText("password");
    }

    @After
    public void tearDown() {
        controller.close();
    }

    @Test
    public void share__twiceOpensOneShareSheet() {
        tap(R.id.encrypt_share);
        tap(R.id.encrypt_share);
        finishOperations();

        assertShareSheets(1);
    }

    @Test
    public void copy__whileSharingIsIgnored() {
        tap(R.id.encrypt_share);
        tap(R.id.encrypt_copy);
        finishOperations();

        assertShareSheets(1);
        ClipboardManager clipboard =
                (ClipboardManager) application.getSystemService(Context.CLIPBOARD_SERVICE);
        Assert.assertFalse(clipboard.hasPrimaryClip());
    }

    @Test
    public void share__whileTheShareSheetOpensIsIgnored() {
        tap(R.id.encrypt_share);
        finishOperations();
        assertShareSheets(1);

        controller.pause();
        tap(R.id.encrypt_share);
        finishOperations();

        assertShareSheets(0);
    }

    @Test
    public void share__worksAgainAfterComingBack() {
        tap(R.id.encrypt_share);
        finishOperations();
        assertShareSheets(1);

        controller.pause().resume();
        tap(R.id.encrypt_share);
        finishOperations();

        assertShareSheets(1);
    }

    @Test
    public void share__worksAfterInvalidInput() {
        EditText passphrase = controller.get().findViewById(R.id.passphrase);
        passphrase.setText("different");
        tap(R.id.encrypt_share);
        finishOperations();
        assertShareSheets(0);

        passphrase.setText("password");
        tap(R.id.encrypt_share);
        finishOperations();

        assertShareSheets(1);
    }

    private void tap(int menuItem) {
        shadowOf(controller.get()).clickMenuItem(menuItem);
    }

    private void finishOperations() {
        CountDownLatch latch = new CountDownLatch(1);
        AsyncTask.SERIAL_EXECUTOR.execute(latch::countDown);
        try {
            Assert.assertTrue(latch.await(30, TimeUnit.SECONDS));
        } catch (InterruptedException e) {
            throw new AssertionError(e);
        }
        ShadowLooper.idleMainLooper(1, TimeUnit.SECONDS);
    }

    private void assertShareSheets(int expected) {
        int count = 0;
        Intent intent;
        while ((intent = shadowOf(application).getNextStartedActivity()) != null) {
            Assert.assertEquals(Intent.ACTION_CHOOSER, intent.getAction());
            count++;
        }
        Assert.assertEquals(expected, count);
    }
}

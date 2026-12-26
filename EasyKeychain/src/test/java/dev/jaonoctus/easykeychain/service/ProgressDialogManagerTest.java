package dev.jaonoctus.easykeychain.service;


import java.util.ArrayList;
import java.util.List;

import android.app.ProgressDialog;
import android.os.Bundle;

import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentActivity;

import dev.jaonoctus.easykeychain.KeychainTestRunner;
import dev.jaonoctus.easykeychain.R;
import dev.jaonoctus.easykeychain.ui.dialog.ProgressDialogFragment;
import org.junit.After;
import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.shadows.ShadowLooper;
import timber.log.Timber;


@RunWith(KeychainTestRunner.class)
public class ProgressDialogManagerTest {
    private ActivityController<FragmentActivity> controller;
    private FragmentActivity activity;
    private final List<String> logged = new ArrayList<>();
    private final Timber.Tree logTree = new Timber.Tree() {
        @Override
        protected void log(int priority, String tag, String message, Throwable t) {
            logged.add(message);
        }
    };

    @Before
    public void setUp() {
        Timber.plant(logTree);
        controller = Robolectric.buildActivity(FragmentActivity.class);
        activity = controller.get();
        activity.setTheme(R.style.Theme_Keychain_Light);
        controller.setup();
    }

    @After
    public void tearDown() {
        Timber.uproot(logTree);
        controller.close();
    }

    @Test
    public void dismiss__closesTheDialog() {
        ProgressDialogManager manager = show("first");
        ShadowLooper.idleMainLooper();
        assertShowing("first");

        manager.dismissAllowingStateLoss();
        ShadowLooper.idleMainLooper();

        assertShowing();
    }

    @Test
    public void dismiss__beforeTheDialogIsShown() {
        ProgressDialogManager manager = show("first");

        manager.dismissAllowingStateLoss();
        ShadowLooper.idleMainLooper();

        assertShowing();
    }

    @Test
    public void dismiss__whileTheDialogIsBeingAdded() {
        ProgressDialogManager manager = show("first");
        // calls show() on the fragment, which only schedules adding it to the activity
        ShadowLooper.shadowMainLooper().runOneTask();

        manager.dismissAllowingStateLoss();
        ShadowLooper.idleMainLooper();

        assertShowing();
    }

    @Test
    public void dismiss__twoOperationsAtOnce() {
        ProgressDialogManager first = show("first");
        ProgressDialogManager second = show("second");
        ShadowLooper.idleMainLooper();
        assertShowing("first", "second");

        first.dismissAllowingStateLoss();
        second.dismissAllowingStateLoss();
        ShadowLooper.idleMainLooper();

        assertShowing();
    }

    @Test
    public void dismiss__leavesTheDialogOfAnotherOperation() {
        ProgressDialogManager first = show("first");
        show("second");
        ShadowLooper.idleMainLooper();

        first.dismissAllowingStateLoss();
        ShadowLooper.idleMainLooper();

        assertShowing("second");
    }

    @Test
    public void show__afterTheStateWasSaved() {
        show("first");
        controller.pause().stop().saveInstanceState(new Bundle());

        ShadowLooper.idleMainLooper();

        assertShowing();
    }

    @Test
    public void onSetProgress__beforeTheDialogIsShown() {
        ProgressDialogManager manager = show("first");

        manager.onSetProgress(R.string.progress_processing, 1, 2);
        ShadowLooper.idleMainLooper();
        assertShowing("first");

        manager.onSetProgress(R.string.progress_processing, 1, 2);
        ProgressDialog dialog = (ProgressDialog) showing().get(0).getDialog();
        Assert.assertEquals(1, dialog.getProgress());
        Assert.assertEquals(2, dialog.getMax());
    }

    @Test
    public void onSetProgress__whileTheDialogIsBeingAdded() {
        ProgressDialogManager manager = show("first");
        ShadowLooper.shadowMainLooper().runOneTask();

        manager.onSetProgress(R.string.progress_processing, 1, 2);
        ShadowLooper.idleMainLooper();

        assertShowing("first");
    }

    @Test
    public void dismiss__beforeTheDialogIsShownLeavesTheOneOfAnotherOperation() {
        show("first");
        ShadowLooper.idleMainLooper();
        ProgressDialogManager second = show("second");

        second.dismissAllowingStateLoss();
        ShadowLooper.idleMainLooper();

        assertShowing("first");
    }

    @Test
    public void dismiss__afterTheActivityWasDestroyed() {
        ProgressDialogManager manager = show("first");
        ShadowLooper.idleMainLooper();
        controller.pause().stop().destroy();

        manager.dismissAllowingStateLoss();
        ShadowLooper.idleMainLooper();

        assertNothingLogged();
    }

    private void assertNothingLogged() {
        Assert.assertEquals(List.of(), logged);
    }

    private ProgressDialogManager show(String message) {
        ProgressDialogManager manager = new ProgressDialogManager(activity);
        manager.showProgressDialog(message, ProgressDialog.STYLE_HORIZONTAL, null);
        return manager;
    }

    private List<ProgressDialogFragment> showing() {
        List<ProgressDialogFragment> result = new ArrayList<>();
        for (Fragment fragment : activity.getSupportFragmentManager().getFragments()) {
            if (fragment instanceof ProgressDialogFragment) {
                result.add((ProgressDialogFragment) fragment);
            }
        }
        return result;
    }

    private void assertShowing(String... messages) {
        List<String> actual = new ArrayList<>();
        for (ProgressDialogFragment fragment : showing()) {
            actual.add(fragment.getArguments().getString("message"));
        }
        Assert.assertEquals(List.of(messages), actual);
        assertNothingLogged();
    }
}

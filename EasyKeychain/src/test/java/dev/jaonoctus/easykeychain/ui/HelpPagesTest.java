package dev.jaonoctus.easykeychain.ui;


import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.os.Bundle;
import android.os.Parcel;
import android.text.Spanned;
import android.text.TextUtils;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.fragment.app.FragmentActivity;

import dev.jaonoctus.easykeychain.KeychainTestRunner;
import dev.jaonoctus.easykeychain.R;
import dev.jaonoctus.easykeychain.ui.util.ListNumberSpan;
import org.junit.After;
import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.Mockito;
import org.robolectric.Robolectric;
import org.robolectric.android.controller.ActivityController;


@RunWith(KeychainTestRunner.class)
public class HelpPagesTest {
    private ActivityController<FragmentActivity> controller;

    @Before
    public void setUp() {
        controller = Robolectric.buildActivity(FragmentActivity.class);
        controller.get().setTheme(R.style.Theme_Keychain_Light);
        controller.setup();
    }

    @After
    public void tearDown() {
        controller.close();
    }

    /** Android does this to hand the text to accessibility services. */
    @Test
    public void pages__canBeSentToOtherProcesses() {
        int[] pages = { R.raw.help_start, R.raw.help_certification, R.raw.help_faq,
                R.raw.help_changelog, R.raw.help_licenses };
        for (int page : pages) {
            CharSequence text = openPage(page);
            Assert.assertTrue(text.length() > 0);

            Parcel parcel = Parcel.obtain();
            TextUtils.writeToParcel(text, parcel, 0);
            parcel.writeString("end");
            parcel.setDataPosition(0);

            Assert.assertEquals(text.toString(),
                    TextUtils.CHAR_SEQUENCE_CREATOR.createFromParcel(parcel).toString());
            Assert.assertEquals("end", parcel.readString());
            parcel.recycle();
        }
    }

    @Test
    public void numberedLists__drawTheirNumbers() {
        Spanned text = (Spanned) openPage(R.raw.help_start);
        ListNumberSpan[] spans = text.getSpans(0, text.length(), ListNumberSpan.class);
        Assert.assertEquals(3, spans.length);

        for (int i = 0; i < spans.length; i++) {
            Canvas canvas = Mockito.spy(new Canvas(Bitmap.createBitmap(10, 10, Bitmap.Config.ARGB_8888)));
            int start = text.getSpanStart(spans[i]);
            spans[i].drawLeadingMargin(canvas, new Paint(), 0, 1, 0, 0, 0, text, start, start + 1, true, null);
            Mockito.verify(canvas).drawText(Mockito.eq((i + 1) + "."), Mockito.anyFloat(), Mockito.anyFloat(),
                    Mockito.any(Paint.class));
        }
    }

    private CharSequence openPage(int page) {
        Bundle args = new Bundle();
        args.putInt(HelpMarkdownFragment.ARG_MARKDOWN_RES, page);
        HelpMarkdownFragment fragment = new HelpMarkdownFragment();
        fragment.setArguments(args);
        controller.get().getSupportFragmentManager().beginTransaction()
                .replace(android.R.id.content, fragment).commitNow();
        return ((TextView) ((ViewGroup) fragment.getView()).getChildAt(0)).getText();
    }
}
